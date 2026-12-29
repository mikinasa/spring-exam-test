package org.dromara.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.exam.constant.ExamConstants;
import org.dromara.exam.domain.ExamAnswer;
import org.dromara.exam.domain.ExamPaper;
import org.dromara.exam.domain.ExamPaperQuestion;
import org.dromara.exam.domain.ExamRecord;
import org.dromara.exam.domain.bo.AnswerBo;
import org.dromara.exam.domain.vo.ExamAnswerDetailVo;
import org.dromara.exam.domain.vo.ExamAttemptVo;
import org.dromara.exam.domain.vo.ExamDetailVo;
import org.dromara.exam.domain.vo.ExamScoreVo;
import org.dromara.exam.domain.vo.MyExamVo;
import org.dromara.exam.domain.vo.QuestionOptionVo;
import org.dromara.exam.domain.vo.SubmitResultVo;
import org.dromara.exam.domain.vo.TakePaperVo;
import org.dromara.exam.domain.vo.TakeQuestionVo;
import org.dromara.exam.enums.PaperStatus;
import org.dromara.exam.enums.RecordStatus;
import org.dromara.exam.mapper.ExamAnswerMapper;
import org.dromara.exam.mapper.ExamPaperMapper;
import org.dromara.exam.mapper.ExamPaperQuestionMapper;
import org.dromara.exam.mapper.ExamRecordMapper;
import org.dromara.exam.service.IExamRecordService;
import org.dromara.exam.util.ExamUtils;
import org.dromara.system.api.RemoteUserService;
import org.dromara.system.api.domain.vo.RemoteUserVo;
import org.redisson.api.RLock;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 学生考试与成绩查询服务实现
 *
 * @author spring-exam-test
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ExamRecordServiceImpl implements IExamRecordService {

    private final ExamRecordMapper recordMapper;

    private final ExamPaperMapper paperMapper;

    private final ExamPaperQuestionMapper paperQuestionMapper;

    private final ExamAnswerMapper answerMapper;

    private final ExamSubmitTxService submitTxService;

    private final RemoteUserService remoteUserService;

    @Override
    public List<MyExamVo> selectMyExamList() {
        Long userId = LoginHelper.getUserId();
        LocalDateTime now = LocalDateTime.now();
        List<ExamPaper> papers = paperMapper.selectList(new LambdaQueryWrapper<ExamPaper>()
            .in(ExamPaper::getStatus, PaperStatus.PUBLISHED.name(), PaperStatus.ENDED.name())
            .orderByDesc(ExamPaper::getCreateTime)
            .orderByDesc(ExamPaper::getId));
        List<MyExamVo> result = new ArrayList<>();
        for (ExamPaper paper : papers) {
            ExamRecord record = findRecord(paper.getId(), userId);
            if (record != null) {
                // 作答中超时：查询时兜底自动交卷（与定时任务双重保险）
                if (isAnswering(record) && record.getDeadlineTime() != null && now.isAfter(record.getDeadlineTime())) {
                    try {
                        autoSubmit(record.getId());
                    } catch (Exception e) {
                        log.warn("列表查询兜底自动交卷失败，recordId={}", record.getId(), e);
                    }
                    record = recordMapper.selectById(record.getId());
                }
                // 待补考已超过补考截止时间：兜底判定缺考
                if (record != null && RecordStatus.RETAKE_AVAILABLE.name().equals(record.getStatus())
                    && record.getRetakeDeadline() != null && now.isAfter(record.getRetakeDeadline())) {
                    saveAbsentIfRetakeExpired(record);
                    record.setStatus(RecordStatus.ABSENT.name());
                    record.setFinalScore(0);
                }
            }
            result.add(buildMyExamVo(paper, record, now));
        }
        return result;
    }

    @Override
    public TakePaperVo startExam(Long paperId) {
        if (paperId == null) {
            throw new ServiceException("试卷ID不能为空");
        }
        Long userId = LoginHelper.getUserId();
        RLock lock = RedisUtils.getClient().getLock(ExamConstants.startLockKey(paperId, userId));
        boolean locked = false;
        try {
            locked = lock.tryLock(2, 15, TimeUnit.SECONDS);
            if (!locked) {
                throw new ServiceException("操作太频繁，请稍后重试");
            }
            return doStartExam(paperId, userId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("操作太频繁，请稍后重试");
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private TakePaperVo doStartExam(Long paperId, Long userId) {
        LocalDateTime now = LocalDateTime.now();
        ExamPaper paper = paperMapper.selectById(paperId);
        if (paper == null) {
            throw new ServiceException("试卷不存在");
        }
        if (PaperStatus.DRAFT.name().equals(paper.getStatus())) {
            throw new ServiceException("考试尚未发布，无法开始考试");
        }
        if (!PaperStatus.PUBLISHED.name().equals(paper.getStatus())
            && !PaperStatus.ENDED.name().equals(paper.getStatus())) {
            throw new ServiceException("考试状态异常，无法开始考试");
        }

        ExamRecord record = findRecord(paperId, userId);
        if (record == null) {
            if (!PaperStatus.PUBLISHED.name().equals(paper.getStatus())) {
                throw new ServiceException("考试已结束，无法开始考试");
            }
            if (paper.getOpenStartTime() != null && now.isBefore(paper.getOpenStartTime())) {
                throw new ServiceException("考试尚未开始，请在开放时间内参加");
            }
            if (paper.getOpenEndTime() != null && now.isAfter(paper.getOpenEndTime())) {
                throw new ServiceException("考试已结束，无法开始考试");
            }
            ExamRecord newRecord = new ExamRecord();
            newRecord.setPaperId(paperId);
            newRecord.setUserId(userId);
            newRecord.setStatus(RecordStatus.IN_PROGRESS.name());
            newRecord.setCurrentAttempt(1);
            newRecord.setStartTime(now);
            newRecord.setDeadlineTime(now.plusMinutes(paper.getDurationMinutes()));
            try {
                recordMapper.insert(newRecord);
                record = newRecord;
            } catch (DuplicateKeyException e) {
                // 并发重复点击：唯一键兜底，重新读取已有记录
                record = findRecord(paperId, userId);
                if (record == null) {
                    throw new ServiceException("开始考试失败，请重试");
                }
            }
        }

        if (RecordStatus.IN_PROGRESS.name().equals(record.getStatus())
            || RecordStatus.RETAKE_IN_PROGRESS.name().equals(record.getStatus())) {
            if (record.getDeadlineTime() != null && now.isAfter(record.getDeadlineTime())) {
                autoSubmit(record.getId());
                throw new ServiceException("考试已超时，已自动交卷，请查看成绩详情");
            }
            return buildTakePaper(record, paper, now);
        }
        if (RecordStatus.RETAKE_AVAILABLE.name().equals(record.getStatus())) {
            if (record.getRetakeDeadline() == null || now.isAfter(record.getRetakeDeadline())) {
                saveAbsentIfRetakeExpired(record);
                throw new ServiceException("补考时间已过，已判定缺考");
            }
            record.setStatus(RecordStatus.RETAKE_IN_PROGRESS.name());
            record.setCurrentAttempt(2);
            record.setStartTime(now);
            record.setDeadlineTime(now.plusMinutes(paper.getDurationMinutes()));
            recordMapper.updateById(record);
            log.info("学生开始补考，recordId={}, userId={}, paperId={}", record.getId(), userId, paperId);
            return buildTakePaper(record, paper, now);
        }
        if (RecordStatus.PASSED.name().equals(record.getStatus())) {
            throw new ServiceException("您已通过本次考试，无需再次参加");
        }
        if (RecordStatus.FAILED.name().equals(record.getStatus())) {
            throw new ServiceException("补考机会已用完，本次考试未通过");
        }
        if (RecordStatus.ABSENT.name().equals(record.getStatus())) {
            if (record.getFirstScore() != null) {
                throw new ServiceException("补考时间已过，已判定缺考");
            }
            throw new ServiceException("本次考试已缺考，无法参加考试");
        }
        throw new ServiceException("当前考试状态不允许开始考试");
    }

    @Override
    public TakePaperVo getTakePaper(Long recordId) {
        Long userId = LoginHelper.getUserId();
        ExamRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new ServiceException("考试记录不存在");
        }
        if (!Objects.equals(record.getUserId(), userId)) {
            throw new ServiceException("无权查看该考试记录");
        }
        if (!isAnswering(record)) {
            throw new ServiceException("该场考试已交卷，请查看成绩详情");
        }
        LocalDateTime now = LocalDateTime.now();
        if (record.getDeadlineTime() != null && now.isAfter(record.getDeadlineTime())) {
            autoSubmit(recordId);
            throw new ServiceException("考试已超时，已自动交卷，请查看成绩详情");
        }
        ExamPaper paper = paperMapper.selectById(record.getPaperId());
        if (paper == null) {
            throw new ServiceException("试卷不存在");
        }
        return buildTakePaper(record, paper, now);
    }

    @Override
    public void saveAnswer(AnswerBo bo) {
        if (bo == null || bo.getRecordId() == null || bo.getQuestionId() == null) {
            throw new ServiceException("参数不完整");
        }
        Long userId = LoginHelper.getUserId();
        ExamRecord record = recordMapper.selectById(bo.getRecordId());
        if (record == null) {
            throw new ServiceException("考试记录不存在");
        }
        if (!Objects.equals(record.getUserId(), userId)) {
            throw new ServiceException("无权操作该考试记录");
        }
        if (!isAnswering(record)) {
            throw new ServiceException("当前考试不在作答状态");
        }
        LocalDateTime now = LocalDateTime.now();
        if (record.getDeadlineTime() != null && now.isAfter(record.getDeadlineTime())) {
            throw new ServiceException("考试已超时，正在为您交卷");
        }
        ExamPaperQuestion question = paperQuestionMapper.selectById(bo.getQuestionId());
        if (question == null || !Objects.equals(question.getPaperId(), record.getPaperId())) {
            throw new ServiceException("题目不属于当前试卷");
        }
        String normalized = ExamUtils.normalizeAndValidateMyAnswer(question.getQuestionType(), bo.getAnswer());
        int attemptNo = record.getCurrentAttempt() == null ? 1 : record.getCurrentAttempt();
        String dbAnswer = normalized.isEmpty() ? null : normalized;

        ExamAnswer existing = answerMapper.selectOne(new LambdaQueryWrapper<ExamAnswer>()
            .eq(ExamAnswer::getRecordId, record.getId())
            .eq(ExamAnswer::getAttemptNo, attemptNo)
            .eq(ExamAnswer::getQuestionId, question.getId()));
        if (existing == null) {
            ExamAnswer answer = new ExamAnswer();
            answer.setRecordId(record.getId());
            answer.setPaperId(record.getPaperId());
            answer.setQuestionId(question.getId());
            answer.setAttemptNo(attemptNo);
            answer.setMyAnswer(dbAnswer);
            answer.setIsCorrect(false);
            answer.setScore(0);
            answer.setTenantId(record.getTenantId());
            try {
                answerMapper.insert(answer);
            } catch (DuplicateKeyException e) {
                existing = answerMapper.selectOne(new LambdaQueryWrapper<ExamAnswer>()
                    .eq(ExamAnswer::getRecordId, record.getId())
                    .eq(ExamAnswer::getAttemptNo, attemptNo)
                    .eq(ExamAnswer::getQuestionId, question.getId()));
                if (existing != null) {
                    existing.setMyAnswer(dbAnswer);
                    existing.setIsCorrect(false);
                    existing.setScore(0);
                    answerMapper.updateById(existing);
                }
            }
        } else {
            existing.setMyAnswer(dbAnswer);
            existing.setIsCorrect(false);
            existing.setScore(0);
            answerMapper.updateById(existing);
        }

        // 写 Redis 作答缓存（先 DB 后 Redis）
        String cacheKey = ExamConstants.answerCacheKey(record.getId(), attemptNo);
        String hashKey = String.valueOf(question.getId());
        if (normalized.isEmpty()) {
            if (RedisUtils.isExistsObject(cacheKey)) {
                RedisUtils.delCacheMapValue(cacheKey, hashKey);
            }
        } else {
            RedisUtils.setCacheMapValue(cacheKey, hashKey, normalized);
        }
        long ttl = ExamUtils.remainingSeconds(now, record.getDeadlineTime())
            + ExamConstants.ANSWER_CACHE_EXTRA_SECONDS;
        RedisUtils.expire(cacheKey, Duration.ofSeconds(Math.max(ttl, 60L)));
    }

    @Override
    public SubmitResultVo submitExam(Long recordId) {
        Long userId = LoginHelper.getUserId();
        return doSubmit(recordId, userId, false);
    }

    @Override
    public SubmitResultVo autoSubmit(Long recordId) {
        return doSubmit(recordId, null, true);
    }

    private SubmitResultVo doSubmit(Long recordId, Long userId, boolean forceAutoSubmit) {
        if (recordId == null) {
            throw new ServiceException("考试记录ID不能为空");
        }
        RLock lock = RedisUtils.getClient().getLock(ExamConstants.submitLockKey(recordId));
        boolean locked = false;
        try {
            locked = lock.tryLock(2, 30, TimeUnit.SECONDS);
            if (!locked) {
                throw new ServiceException("操作太频繁，请稍后重试");
            }
            ExamRecord record = recordMapper.selectById(recordId);
            if (record == null) {
                throw new ServiceException("考试记录不存在");
            }
            if (userId != null && !Objects.equals(record.getUserId(), userId)) {
                throw new ServiceException("无权操作该考试记录");
            }
            LocalDateTime now = LocalDateTime.now();
            boolean expired = record.getDeadlineTime() != null && now.isAfter(record.getDeadlineTime());
            if (isTerminal(record.getStatus())) {
                // 幂等：已交卷直接返回当前结果，不重新判分、不重复发消息
                return buildExistingSubmitResult(record, forceAutoSubmit || expired);
            }
            if (!isAnswering(record)) {
                throw new ServiceException("当前考试状态不允许交卷");
            }
            boolean autoSubmit = forceAutoSubmit || expired;
            return submitTxService.gradeAndUpdate(record, autoSubmit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("操作太频繁，请稍后重试");
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private SubmitResultVo buildExistingSubmitResult(ExamRecord record, boolean autoSubmit) {
        ExamPaper paper = paperMapper.selectById(record.getPaperId());
        int passScore = paper == null || paper.getPassScore() == null ? 0 : paper.getPassScore();
        int attemptNo = record.getCurrentAttempt() == null ? 1 : record.getCurrentAttempt();
        Integer score = attemptNo == 1 ? record.getFirstScore() : record.getRetakeScore();
        if (score == null && record.getFinalScore() != null) {
            score = record.getFinalScore();
        }
        SubmitResultVo vo = new SubmitResultVo();
        vo.setRecordId(record.getId());
        vo.setAttemptNo(attemptNo);
        vo.setScore(score == null ? 0 : score);
        vo.setPassScore(passScore);
        vo.setPassed(RecordStatus.PASSED.name().equals(record.getStatus()));
        vo.setStatus(record.getStatus());
        vo.setFirstScore(record.getFirstScore());
        vo.setRetakeDeadline(record.getRetakeDeadline());
        if (RecordStatus.RETAKE_AVAILABLE.name().equals(record.getStatus()) && record.getRetakeDeadline() != null) {
            vo.setRetakeRemainSeconds(ExamUtils.remainingSeconds(LocalDateTime.now(), record.getRetakeDeadline()));
        }
        vo.setAutoSubmit(autoSubmit);
        vo.setServerTime(System.currentTimeMillis());
        return vo;
    }

    @Override
    public ExamDetailVo selectExamDetail(Long recordId) {
        Long userId = LoginHelper.getUserId();
        ExamRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new ServiceException("考试记录不存在");
        }
        if (!Objects.equals(record.getUserId(), userId)) {
            throw new ServiceException("无权查看该考试记录");
        }
        if (isAnswering(record)) {
            throw new ServiceException("考试尚未交卷，无法查看成绩详情");
        }
        ExamPaper paper = paperMapper.selectById(record.getPaperId());
        if (paper == null) {
            throw new ServiceException("试卷不存在");
        }
        List<ExamPaperQuestion> questions = listQuestions(record.getPaperId());
        List<ExamAnswer> answers = answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>()
            .eq(ExamAnswer::getRecordId, record.getId()));
        Map<Integer, Map<Long, ExamAnswer>> answerGroup = new HashMap<>();
        for (ExamAnswer answer : answers) {
            answerGroup.computeIfAbsent(answer.getAttemptNo(), k -> new HashMap<>())
                .put(answer.getQuestionId(), answer);
        }
        int passScore = paper.getPassScore() == null ? 0 : paper.getPassScore();

        ExamDetailVo vo = new ExamDetailVo();
        vo.setRecordId(record.getId());
        vo.setPaperId(record.getPaperId());
        vo.setPaperTitle(paper.getTitle());
        vo.setTotalScore(paper.getTotalScore());
        vo.setPassScore(passScore);
        vo.setStatus(record.getStatus());
        vo.setFirstScore(record.getFirstScore());
        vo.setRetakeScore(record.getRetakeScore());
        Integer finalScore = record.getFinalScore();
        if (finalScore == null && RecordStatus.ABSENT.name().equals(record.getStatus())) {
            finalScore = 0;
        }
        vo.setFinalScore(finalScore);
        vo.setFirstSubmitTime(record.getFirstSubmitTime());
        vo.setRetakeDeadline(record.getRetakeDeadline());

        // 首考轮次
        boolean hasFirstAttempt = record.getFirstSubmitTime() != null || record.getFirstScore() != null;
        if (hasFirstAttempt) {
            int firstScore = record.getFirstScore() == null ? 0 : record.getFirstScore();
            ExamAttemptVo attemptVo = buildAttemptVo(1, firstScore, firstScore >= passScore,
                record.getFirstSubmitTime(), questions, answerGroup.get(1));
            vo.getAttempts().add(attemptVo);
        }
        // 补考轮次（已参加并交卷）
        boolean hasRetakeAttempt = record.getCurrentAttempt() != null && record.getCurrentAttempt() == 2
            && record.getRetakeScore() != null;
        if (hasRetakeAttempt) {
            int retakeScore = record.getRetakeScore();
            LocalDateTime retakeSubmitTime = maxAnswerUpdateTime(answerGroup.get(2));
            if (retakeSubmitTime == null) {
                retakeSubmitTime = ExamUtils.toLocalDateTime(record.getUpdateTime());
            }
            ExamAttemptVo attemptVo = buildAttemptVo(2, retakeScore, retakeScore >= passScore,
                retakeSubmitTime, questions, answerGroup.get(2));
            vo.getAttempts().add(attemptVo);
        }
        return vo;
    }

    private ExamAttemptVo buildAttemptVo(int attemptNo, int score, boolean passed, LocalDateTime submitTime,
                                         List<ExamPaperQuestion> questions, Map<Long, ExamAnswer> answerMap) {
        ExamAttemptVo attemptVo = new ExamAttemptVo();
        attemptVo.setAttemptNo(attemptNo);
        attemptVo.setScore(score);
        attemptVo.setPassed(passed);
        attemptVo.setSubmitTime(submitTime);
        List<ExamAnswerDetailVo> details = new ArrayList<>();
        for (ExamPaperQuestion question : questions) {
            ExamAnswer answer = answerMap == null ? null : answerMap.get(question.getId());
            ExamAnswerDetailVo detail = new ExamAnswerDetailVo();
            detail.setQuestionId(question.getId());
            detail.setQuestionType(question.getQuestionType());
            detail.setContent(question.getContent());
            detail.setOptions(ExamUtils.buildOptions(question.getOptionA(), question.getOptionB(),
                question.getOptionC(), question.getOptionD()));
            detail.setScore(question.getScore());
            detail.setMyAnswer(answer == null ? null : answer.getMyAnswer());
            detail.setCorrectAnswer(question.getCorrectAnswer());
            detail.setIsCorrect(answer != null && Boolean.TRUE.equals(answer.getIsCorrect()));
            detail.setGotScore(answer == null || answer.getScore() == null ? 0 : answer.getScore());
            detail.setAnalysis(question.getAnalysis());
            details.add(detail);
        }
        attemptVo.setQuestions(details);
        return attemptVo;
    }

    @Override
    public TableDataInfo<ExamScoreVo> selectScoreList(Long paperId, String status, PageQuery pageQuery) {
        if (paperId == null) {
            throw new ServiceException("试卷ID不能为空");
        }
        ExamPaper paper = paperMapper.selectById(paperId);
        if (paper == null) {
            throw new ServiceException("试卷不存在");
        }
        Long userId = LoginHelper.getUserId();
        if (userId == null || !Objects.equals(paper.getCreateBy(), userId)) {
            throw new ServiceException("无权操作该试卷");
        }
        LambdaQueryWrapper<ExamRecord> lqw = new LambdaQueryWrapper<ExamRecord>()
            .eq(ExamRecord::getPaperId, paperId)
            .eq(StringUtils.isNotBlank(status), ExamRecord::getStatus, status)
            .orderByDesc(ExamRecord::getCreateTime)
            .orderByDesc(ExamRecord::getId);
        PageQuery query = pageQuery == null ? new PageQuery() : pageQuery;
        Page<ExamRecord> page = recordMapper.selectPage(query.build(), lqw);
        List<Long> userIds = new ArrayList<>();
        for (ExamRecord record : page.getRecords()) {
            if (record.getUserId() != null && !userIds.contains(record.getUserId())) {
                userIds.add(record.getUserId());
            }
        }
        Map<Long, RemoteUserVo> userMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            try {
                List<RemoteUserVo> users = remoteUserService.selectListByIds(userIds);
                if (users != null) {
                    for (RemoteUserVo user : users) {
                        userMap.put(user.getUserId(), user);
                    }
                }
            } catch (Exception e) {
                log.warn("远程查询用户信息失败，userIds={}", userIds, e);
            }
        }
        LocalDateTime now = LocalDateTime.now();
        List<ExamScoreVo> voList = new ArrayList<>();
        for (ExamRecord record : page.getRecords()) {
            ExamScoreVo vo = new ExamScoreVo();
            vo.setRecordId(record.getId());
            vo.setPaperId(record.getPaperId());
            vo.setUserId(record.getUserId());
            RemoteUserVo user = userMap.get(record.getUserId());
            if (user != null) {
                vo.setUsername(user.getUserName());
                vo.setNickname(user.getNickName());
            }
            String displayStatus = record.getStatus();
            Integer finalScore = record.getFinalScore();
            if (RecordStatus.RETAKE_AVAILABLE.name().equals(record.getStatus())
                && record.getRetakeDeadline() != null && now.isAfter(record.getRetakeDeadline())) {
                displayStatus = RecordStatus.ABSENT.name();
                finalScore = 0;
            }
            if (RecordStatus.ABSENT.name().equals(displayStatus) && finalScore == null) {
                finalScore = 0;
            }
            vo.setStatus(displayStatus);
            vo.setCurrentAttempt(record.getCurrentAttempt());
            vo.setFirstScore(record.getFirstScore());
            vo.setRetakeScore(record.getRetakeScore());
            vo.setFinalScore(finalScore);
            vo.setFirstSubmitTime(record.getFirstSubmitTime());
            vo.setRetakeDeadline(record.getRetakeDeadline());
            if (Integer.valueOf(2).equals(record.getCurrentAttempt())
                && (RecordStatus.PASSED.name().equals(record.getStatus())
                || RecordStatus.FAILED.name().equals(record.getStatus()))) {
                vo.setRetakeSubmitTime(ExamUtils.toLocalDateTime(record.getUpdateTime()));
            }
            voList.add(vo);
        }
        Page<ExamScoreVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(voList);
        return TableDataInfo.build(voPage);
    }

    private TakePaperVo buildTakePaper(ExamRecord record, ExamPaper paper, LocalDateTime now) {
        int attemptNo = record.getCurrentAttempt() == null ? 1 : record.getCurrentAttempt();
        List<ExamPaperQuestion> questions = listQuestions(record.getPaperId());
        if (questions.isEmpty()) {
            throw new ServiceException("试卷没有题目");
        }
        TakePaperVo vo = new TakePaperVo();
        vo.setRecordId(record.getId());
        vo.setPaperId(paper.getId());
        vo.setTitle(paper.getTitle());
        vo.setDescription(paper.getDescription());
        vo.setAttemptNo(attemptNo);
        vo.setDurationMinutes(paper.getDurationMinutes());
        vo.setDeadlineTime(record.getDeadlineTime());
        vo.setRemainingSeconds(ExamUtils.remainingSeconds(now, record.getDeadlineTime()));
        vo.setServerTime(System.currentTimeMillis());
        List<TakeQuestionVo> questionVos = new ArrayList<>();
        for (ExamPaperQuestion question : questions) {
            TakeQuestionVo qVo = new TakeQuestionVo();
            qVo.setId(question.getId());
            qVo.setQuestionType(question.getQuestionType());
            qVo.setContent(question.getContent());
            qVo.setScore(question.getScore());
            qVo.setOptions(ExamUtils.buildOptions(question.getOptionA(), question.getOptionB(),
                question.getOptionC(), question.getOptionD()));
            questionVos.add(qVo);
        }
        vo.setQuestions(questionVos);

        // 作答进度恢复：Redis Hash 优先，为空时查数据库并回填 Redis
        String cacheKey = ExamConstants.answerCacheKey(record.getId(), attemptNo);
        Map<String, String> saved = new LinkedHashMap<>();
        Map<String, String> cache = RedisUtils.getCacheMap(cacheKey);
        if (cache != null && !cache.isEmpty()) {
            saved.putAll(cache);
        } else {
            List<ExamAnswer> answers = answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>()
                .eq(ExamAnswer::getRecordId, record.getId())
                .eq(ExamAnswer::getAttemptNo, attemptNo));
            Map<String, String> dbMap = new LinkedHashMap<>();
            for (ExamAnswer answer : answers) {
                if (StringUtils.isNotBlank(answer.getMyAnswer())) {
                    dbMap.put(String.valueOf(answer.getQuestionId()), answer.getMyAnswer());
                }
            }
            if (!dbMap.isEmpty()) {
                saved.putAll(dbMap);
                RedisUtils.setCacheMap(cacheKey, dbMap);
                long ttl = ExamUtils.remainingSeconds(now, record.getDeadlineTime())
                    + ExamConstants.ANSWER_CACHE_EXTRA_SECONDS;
                RedisUtils.expire(cacheKey, Duration.ofSeconds(Math.max(ttl, 60L)));
            }
        }
        vo.setSavedAnswers(saved);
        return vo;
    }

    private MyExamVo buildMyExamVo(ExamPaper paper, ExamRecord record, LocalDateTime now) {
        MyExamVo vo = new MyExamVo();
        vo.setPaperId(paper.getId());
        vo.setTitle(paper.getTitle());
        vo.setDescription(paper.getDescription());
        vo.setOpenStartTime(paper.getOpenStartTime());
        vo.setOpenEndTime(paper.getOpenEndTime());
        vo.setDurationMinutes(paper.getDurationMinutes());
        vo.setTotalScore(paper.getTotalScore());
        vo.setPassScore(paper.getPassScore());
        String paperStatus = paper.getStatus();
        if (PaperStatus.PUBLISHED.name().equals(paperStatus)
            && paper.getOpenEndTime() != null && now.isAfter(paper.getOpenEndTime())) {
            paperStatus = PaperStatus.ENDED.name();
        }
        vo.setStatus(paperStatus);
        vo.setServerTime(System.currentTimeMillis());
        if (record == null) {
            if (paper.getOpenStartTime() != null && now.isBefore(paper.getOpenStartTime())) {
                vo.setDisplayStatus("NOT_STARTED");
            } else if (paper.getOpenEndTime() != null && now.isAfter(paper.getOpenEndTime())) {
                vo.setDisplayStatus(RecordStatus.ABSENT.name());
                vo.setFinalScore(0);
            } else {
                vo.setDisplayStatus("AVAILABLE");
            }
            return vo;
        }
        vo.setRecordId(record.getId());
        vo.setCurrentAttempt(record.getCurrentAttempt());
        vo.setDeadlineTime(record.getDeadlineTime());
        vo.setFirstScore(record.getFirstScore());
        vo.setRetakeScore(record.getRetakeScore());
        vo.setFinalScore(record.getFinalScore());
        vo.setRetakeDeadline(record.getRetakeDeadline());
        vo.setDisplayStatus(record.getStatus());
        if (RecordStatus.ABSENT.name().equals(record.getStatus()) && vo.getFinalScore() == null) {
            vo.setFinalScore(0);
        }
        if (RecordStatus.RETAKE_AVAILABLE.name().equals(record.getStatus()) && record.getRetakeDeadline() != null) {
            vo.setRemainingRetakeSeconds(ExamUtils.remainingSeconds(now, record.getRetakeDeadline()));
        }
        return vo;
    }

    private void saveAbsentIfRetakeExpired(ExamRecord record) {
        LambdaUpdateWrapper<ExamRecord> update = new LambdaUpdateWrapper<ExamRecord>()
            .eq(ExamRecord::getId, record.getId())
            .eq(ExamRecord::getStatus, RecordStatus.RETAKE_AVAILABLE.name())
            .set(ExamRecord::getStatus, RecordStatus.ABSENT.name())
            .set(ExamRecord::getFinalScore, 0)
            .set(ExamRecord::getUpdateTime, new Date());
        recordMapper.update(null, update);
    }

    private ExamRecord findRecord(Long paperId, Long userId) {
        return recordMapper.selectOne(new LambdaQueryWrapper<ExamRecord>()
            .eq(ExamRecord::getPaperId, paperId)
            .eq(ExamRecord::getUserId, userId));
    }

    private List<ExamPaperQuestion> listQuestions(Long paperId) {
        return paperQuestionMapper.selectList(new LambdaQueryWrapper<ExamPaperQuestion>()
            .eq(ExamPaperQuestion::getPaperId, paperId)
            .orderByAsc(ExamPaperQuestion::getSortOrder)
            .orderByAsc(ExamPaperQuestion::getId));
    }

    private boolean isAnswering(ExamRecord record) {
        return RecordStatus.IN_PROGRESS.name().equals(record.getStatus())
            || RecordStatus.RETAKE_IN_PROGRESS.name().equals(record.getStatus());
    }

    private boolean isTerminal(String status) {
        return RecordStatus.PASSED.name().equals(status)
            || RecordStatus.FAILED.name().equals(status)
            || RecordStatus.RETAKE_AVAILABLE.name().equals(status)
            || RecordStatus.ABSENT.name().equals(status);
    }

    private LocalDateTime maxAnswerUpdateTime(Map<Long, ExamAnswer> answerMap) {
        if (answerMap == null || answerMap.isEmpty()) {
            return null;
        }
        return answerMap.values().stream()
            .map(ExamAnswer::getUpdateTime)
            .filter(Objects::nonNull)
            .max(Comparator.naturalOrder())
            .map(ExamUtils::toLocalDateTime)
            .orElse(null);
    }
}
