package org.dromara.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.exam.domain.ExamPaper;
import org.dromara.exam.domain.ExamPaperQuestion;
import org.dromara.exam.domain.ExamQuestion;
import org.dromara.exam.domain.ExamRecord;
import org.dromara.exam.domain.bo.PaperBo;
import org.dromara.exam.domain.bo.PaperQuestionItemBo;
import org.dromara.exam.domain.bo.RandomRuleBo;
import org.dromara.exam.domain.vo.ExamPaperDetailVo;
import org.dromara.exam.domain.vo.ExamPaperVo;
import org.dromara.exam.domain.vo.PaperQuestionVo;
import org.dromara.exam.enums.ComposeType;
import org.dromara.exam.enums.PaperStatus;
import org.dromara.exam.enums.QuestionType;
import org.dromara.exam.mapper.ExamPaperMapper;
import org.dromara.exam.mapper.ExamPaperQuestionMapper;
import org.dromara.exam.mapper.ExamQuestionMapper;
import org.dromara.exam.mapper.ExamRecordMapper;
import org.dromara.exam.service.IExamPaperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 试卷/考试管理服务实现
 *
 * @author spring-exam-test
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ExamPaperServiceImpl implements IExamPaperService {

    private final ExamPaperMapper baseMapper;

    private final ExamPaperQuestionMapper paperQuestionMapper;

    private final ExamQuestionMapper questionMapper;

    private final ExamRecordMapper recordMapper;

    @Override
    public TableDataInfo<ExamPaperVo> selectPagePaperList(PaperBo bo, PageQuery pageQuery) {
        Long userId = LoginHelper.getUserId();
        LambdaQueryWrapper<ExamPaper> lqw = Wrappers.lambdaQuery();
        lqw.eq(ExamPaper::getCreateBy, userId);
        if (bo != null) {
            lqw.like(StringUtils.isNotBlank(bo.getTitle()), ExamPaper::getTitle, bo.getTitle());
            lqw.eq(StringUtils.isNotBlank(bo.getComposeType()), ExamPaper::getComposeType, bo.getComposeType());
            if (StringUtils.isNotBlank(bo.getStatus())) {
                if (PaperStatus.PUBLISHED.name().equals(bo.getStatus())) {
                    // 已发布但超过开放结束时间的试卷，展示状态视为已结束
                    lqw.in(ExamPaper::getStatus, PaperStatus.PUBLISHED.name(), PaperStatus.ENDED.name());
                } else {
                    lqw.eq(ExamPaper::getStatus, bo.getStatus());
                }
            }
        }
        lqw.orderByDesc(ExamPaper::getCreateTime).orderByDesc(ExamPaper::getId);
        Page<ExamPaper> page = baseMapper.selectPage(pageQuery.build(), lqw);
        LocalDateTime now = LocalDateTime.now();
        List<ExamPaperVo> voList = new ArrayList<>();
        for (ExamPaper paper : page.getRecords()) {
            ExamPaperVo vo = toVo(paper, now);
            vo.setQuestionCount(paperQuestionMapper.selectCount(new LambdaQueryWrapper<ExamPaperQuestion>()
                .eq(ExamPaperQuestion::getPaperId, paper.getId())));
            voList.add(vo);
        }
        Page<ExamPaperVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(voList);
        return TableDataInfo.build(voPage);
    }

    @Override
    public ExamPaperDetailVo selectPaperDetail(Long id) {
        ExamPaper paper = requireOwnedPaper(id);
        ExamPaperDetailVo vo = new ExamPaperDetailVo();
        vo.setId(paper.getId());
        vo.setTitle(paper.getTitle());
        vo.setDescription(paper.getDescription());
        vo.setOpenStartTime(paper.getOpenStartTime());
        vo.setOpenEndTime(paper.getOpenEndTime());
        vo.setDurationMinutes(paper.getDurationMinutes());
        vo.setComposeType(paper.getComposeType());
        vo.setTotalScore(paper.getTotalScore());
        vo.setPassScore(paper.getPassScore());
        vo.setStatus(effectiveStatus(paper, LocalDateTime.now()));
        vo.setPublishTime(paper.getPublishTime());
        vo.setCreateBy(paper.getCreateBy());
        vo.setCreateTime(org.dromara.exam.util.ExamUtils.toLocalDateTime(paper.getCreateTime()));
        List<ExamPaperQuestion> questions = listPaperQuestions(paper.getId());
        List<PaperQuestionVo> questionVos = new ArrayList<>();
        for (ExamPaperQuestion question : questions) {
            questionVos.add(toPaperQuestionVo(question));
        }
        vo.setQuestions(questionVos);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long savePaper(PaperBo bo) {
        if (bo == null) {
            throw new ServiceException("试卷信息不能为空");
        }
        LocalDateTime now = LocalDateTime.now();
        ExamPaper existing = null;
        if (bo.getId() != null) {
            existing = requireOwnedPaper(bo.getId());
            if (PaperStatus.ENDED.name().equals(effectiveStatus(existing, now))) {
                throw new ServiceException("考试已结束，无法修改试卷");
            }
            if (PaperStatus.PUBLISHED.name().equals(existing.getStatus())) {
                boolean hasRecord = recordMapper.exists(new LambdaQueryWrapper<ExamRecord>()
                    .eq(ExamRecord::getPaperId, existing.getId()));
                if (hasRecord) {
                    throw new ServiceException("已有考生开始考试，无法修改试卷");
                }
            }
        }

        validateBaseInfo(bo);
        ComposeType composeType = ComposeType.of(bo.getComposeType().trim());
        List<ExamPaperQuestion> snapshots = buildSnapshots(composeType, bo);
        if (snapshots.isEmpty()) {
            throw new ServiceException("试卷至少需要包含一道题目");
        }
        int totalScore = snapshots.stream().mapToInt(ExamPaperQuestion::getScore).sum();
        if (totalScore <= 0) {
            throw new ServiceException("试卷总分必须大于 0");
        }
        int passScore = bo.getPassScore() == null ? Math.round(totalScore * 0.6f) : bo.getPassScore();
        if (passScore <= 0 || passScore > totalScore) {
            throw new ServiceException("及格分必须大于 0 且不能超过试卷总分");
        }

        ExamPaper paper;
        if (existing == null) {
            paper = new ExamPaper();
            paper.setTitle(bo.getTitle().trim());
            paper.setDescription(bo.getDescription());
            paper.setOpenStartTime(bo.getOpenStartTime());
            paper.setOpenEndTime(bo.getOpenEndTime());
            paper.setDurationMinutes(bo.getDurationMinutes());
            paper.setComposeType(composeType.name());
            paper.setTotalScore(totalScore);
            paper.setPassScore(passScore);
            paper.setStatus(PaperStatus.DRAFT.name());
            paper.setDelFlag("0");
            baseMapper.insert(paper);
        } else {
            paper = existing;
            paper.setTitle(bo.getTitle().trim());
            paper.setDescription(bo.getDescription());
            paper.setOpenStartTime(bo.getOpenStartTime());
            paper.setOpenEndTime(bo.getOpenEndTime());
            paper.setDurationMinutes(bo.getDurationMinutes());
            paper.setComposeType(composeType.name());
            paper.setTotalScore(totalScore);
            paper.setPassScore(passScore);
            baseMapper.updateById(paper);
            paperQuestionMapper.delete(new LambdaQueryWrapper<ExamPaperQuestion>()
                .eq(ExamPaperQuestion::getPaperId, paper.getId()));
        }

        for (ExamPaperQuestion snapshot : snapshots) {
            snapshot.setPaperId(paper.getId());
            paperQuestionMapper.insert(snapshot);
        }
        log.info("保存试卷成功，paperId={}, composeType={}, totalScore={}, passScore={}",
            paper.getId(), composeType, totalScore, passScore);
        return paper.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishPaper(Long id) {
        ExamPaper paper = requireOwnedPaper(id);
        if (!PaperStatus.DRAFT.name().equals(paper.getStatus())) {
            throw new ServiceException("只有草稿状态的试卷可以发布");
        }
        if (StringUtils.isBlank(paper.getTitle())) {
            throw new ServiceException("考试名称不能为空");
        }
        if (paper.getOpenStartTime() == null || paper.getOpenEndTime() == null
            || !paper.getOpenStartTime().isBefore(paper.getOpenEndTime())) {
            throw new ServiceException("开放开始时间必须早于开放结束时间");
        }
        if (paper.getDurationMinutes() == null || paper.getDurationMinutes() <= 0) {
            throw new ServiceException("答题时长必须大于 0");
        }
        List<ExamPaperQuestion> questions = listPaperQuestions(paper.getId());
        if (questions.isEmpty()) {
            throw new ServiceException("试卷没有题目，无法发布");
        }
        int totalScore = questions.stream().mapToInt(ExamPaperQuestion::getScore).sum();
        if (totalScore <= 0) {
            throw new ServiceException("试卷总分必须大于 0");
        }
        int passScore = paper.getPassScore() == null ? 0 : paper.getPassScore();
        if (passScore <= 0 || passScore > totalScore) {
            throw new ServiceException("及格分必须大于 0 且不能超过试卷总分");
        }
        paper.setStatus(PaperStatus.PUBLISHED.name());
        paper.setPublishTime(LocalDateTime.now());
        paper.setTotalScore(totalScore);
        baseMapper.updateById(paper);
        log.info("发布试卷成功，paperId={}, title={}", paper.getId(), paper.getTitle());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePaperByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        for (Long id : ids) {
            ExamPaper paper = baseMapper.selectById(id);
            if (paper == null) {
                continue;
            }
            checkOwner(paper);
            if (!PaperStatus.DRAFT.name().equals(paper.getStatus())) {
                throw new ServiceException("只有草稿状态的试卷可以删除");
            }
            baseMapper.deleteById(id);
            paperQuestionMapper.delete(new LambdaQueryWrapper<ExamPaperQuestion>()
                .eq(ExamPaperQuestion::getPaperId, id));
        }
    }

    private ExamPaper requireOwnedPaper(Long id) {
        if (id == null) {
            throw new ServiceException("试卷ID不能为空");
        }
        ExamPaper paper = baseMapper.selectById(id);
        if (paper == null) {
            throw new ServiceException("试卷不存在");
        }
        checkOwner(paper);
        return paper;
    }

    private void checkOwner(ExamPaper paper) {
        Long userId = LoginHelper.getUserId();
        if (userId == null || !Objects.equals(paper.getCreateBy(), userId)) {
            throw new ServiceException("无权操作该试卷");
        }
    }

    private void validateBaseInfo(PaperBo bo) {
        if (StringUtils.isBlank(bo.getTitle())) {
            throw new ServiceException("考试名称不能为空");
        }
        if (bo.getTitle().trim().length() > 100) {
            throw new ServiceException("考试名称不能超过100个字符");
        }
        if (bo.getDescription() != null && bo.getDescription().length() > 500) {
            throw new ServiceException("考试说明不能超过500个字符");
        }
        if (bo.getOpenStartTime() == null || bo.getOpenEndTime() == null) {
            throw new ServiceException("开放开始时间和开放结束时间不能为空");
        }
        if (!bo.getOpenStartTime().isBefore(bo.getOpenEndTime())) {
            throw new ServiceException("开放开始时间必须早于开放结束时间");
        }
        if (bo.getDurationMinutes() == null || bo.getDurationMinutes() <= 0) {
            throw new ServiceException("答题时长必须大于 0");
        }
        if (StringUtils.isBlank(bo.getComposeType())) {
            throw new ServiceException("组卷方式不能为空");
        }
    }

    private List<ExamPaperQuestion> buildSnapshots(ComposeType composeType, PaperBo bo) {
        if (composeType == ComposeType.MANUAL) {
            return buildManualSnapshots(bo);
        }
        return buildRandomSnapshots(bo);
    }

    private List<ExamPaperQuestion> buildManualSnapshots(PaperBo bo) {
        List<PaperQuestionItemBo> items = bo.getQuestions();
        if (items == null || items.isEmpty()) {
            throw new ServiceException("手动组卷至少需要选择一道题目");
        }
        Set<Long> seenIds = new HashSet<>();
        List<Long> questionIds = new ArrayList<>();
        for (PaperQuestionItemBo item : items) {
            if (item == null || item.getQuestionId() == null) {
                throw new ServiceException("题目ID不能为空");
            }
            if (!seenIds.add(item.getQuestionId())) {
                throw new ServiceException("试卷中不能重复添加同一道题目");
            }
            if (item.getScore() == null || item.getScore() <= 0) {
                throw new ServiceException("题目分值必须大于 0");
            }
            questionIds.add(item.getQuestionId());
        }
        List<ExamQuestion> questions = questionMapper.selectBatchIds(questionIds);
        Map<Long, ExamQuestion> questionMap = new LinkedHashMap<>();
        for (ExamQuestion question : questions) {
            questionMap.put(question.getId(), question);
        }
        List<ExamPaperQuestion> snapshots = new ArrayList<>();
        int sort = 1;
        for (PaperQuestionItemBo item : items) {
            ExamQuestion question = questionMap.get(item.getQuestionId());
            if (question == null) {
                throw new ServiceException("题目不存在或已删除，题目ID：" + item.getQuestionId());
            }
            snapshots.add(buildSnapshot(question, item.getScore(), sort++));
        }
        return snapshots;
    }

    private List<ExamPaperQuestion> buildRandomSnapshots(PaperBo bo) {
        List<RandomRuleBo> rules = bo.getRandomRules();
        if (rules == null || rules.isEmpty()) {
            throw new ServiceException("随机组卷至少需要配置一条抽题规则");
        }
        // 按题型分组，保持规则提交顺序
        Map<QuestionType, List<RandomRuleBo>> grouped = new LinkedHashMap<>();
        Map<QuestionType, Integer> typeCounts = new LinkedHashMap<>();
        for (RandomRuleBo rule : rules) {
            if (rule == null || StringUtils.isBlank(rule.getQuestionType())) {
                throw new ServiceException("随机组卷的题型不能为空");
            }
            QuestionType type = QuestionType.of(rule.getQuestionType().trim());
            if (rule.getCount() == null || rule.getCount() <= 0) {
                throw new ServiceException("抽取数量必须大于 0");
            }
            if (rule.getScore() == null || rule.getScore() <= 0) {
                throw new ServiceException("题目分值必须大于 0");
            }
            grouped.computeIfAbsent(type, k -> new ArrayList<>()).add(rule);
            typeCounts.merge(type, rule.getCount(), Integer::sum);
        }

        List<ExamPaperQuestion> snapshots = new ArrayList<>();
        int sort = 1;
        for (Map.Entry<QuestionType, List<RandomRuleBo>> entry : grouped.entrySet()) {
            QuestionType type = entry.getKey();
            int needed = typeCounts.get(type);
            List<ExamQuestion> pool = questionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getQuestionType, type.name()));
            if (pool.size() < needed) {
                throw new ServiceException(String.format("「%s」题量不足，需要 %d 道，当前题库仅有 %d 道",
                    type.getLabel(), needed, pool.size()));
            }
            Collections.shuffle(pool);
            int cursor = 0;
            for (RandomRuleBo rule : entry.getValue()) {
                for (int i = 0; i < rule.getCount(); i++) {
                    ExamQuestion question = pool.get(cursor++);
                    snapshots.add(buildSnapshot(question, rule.getScore(), sort++));
                }
            }
        }
        return snapshots;
    }

    private ExamPaperQuestion buildSnapshot(ExamQuestion question, Integer score, int sort) {
        ExamPaperQuestion snapshot = new ExamPaperQuestion();
        snapshot.setQuestionId(question.getId());
        snapshot.setQuestionType(question.getQuestionType());
        snapshot.setContent(question.getContent());
        snapshot.setOptionA(question.getOptionA());
        snapshot.setOptionB(question.getOptionB());
        snapshot.setOptionC(question.getOptionC());
        snapshot.setOptionD(question.getOptionD());
        snapshot.setCorrectAnswer(question.getCorrectAnswer());
        snapshot.setAnalysis(question.getAnalysis());
        snapshot.setScore(score);
        snapshot.setSortOrder(sort);
        return snapshot;
    }

    private List<ExamPaperQuestion> listPaperQuestions(Long paperId) {
        return paperQuestionMapper.selectList(new LambdaQueryWrapper<ExamPaperQuestion>()
            .eq(ExamPaperQuestion::getPaperId, paperId)
            .orderByAsc(ExamPaperQuestion::getSortOrder)
            .orderByAsc(ExamPaperQuestion::getId));
    }

    private String effectiveStatus(ExamPaper paper, LocalDateTime now) {
        if (PaperStatus.PUBLISHED.name().equals(paper.getStatus())
            && paper.getOpenEndTime() != null && now.isAfter(paper.getOpenEndTime())) {
            return PaperStatus.ENDED.name();
        }
        return paper.getStatus();
    }

    private ExamPaperVo toVo(ExamPaper paper, LocalDateTime now) {
        ExamPaperVo vo = new ExamPaperVo();
        vo.setId(paper.getId());
        vo.setTitle(paper.getTitle());
        vo.setDescription(paper.getDescription());
        vo.setOpenStartTime(paper.getOpenStartTime());
        vo.setOpenEndTime(paper.getOpenEndTime());
        vo.setDurationMinutes(paper.getDurationMinutes());
        vo.setComposeType(paper.getComposeType());
        vo.setTotalScore(paper.getTotalScore());
        vo.setPassScore(paper.getPassScore());
        vo.setStatus(effectiveStatus(paper, now));
        vo.setPublishTime(paper.getPublishTime());
        vo.setCreateBy(paper.getCreateBy());
        vo.setCreateTime(org.dromara.exam.util.ExamUtils.toLocalDateTime(paper.getCreateTime()));
        return vo;
    }

    private PaperQuestionVo toPaperQuestionVo(ExamPaperQuestion question) {
        PaperQuestionVo vo = new PaperQuestionVo();
        vo.setId(question.getId());
        vo.setQuestionId(question.getQuestionId());
        vo.setQuestionType(question.getQuestionType());
        vo.setContent(question.getContent());
        vo.setOptionA(question.getOptionA());
        vo.setOptionB(question.getOptionB());
        vo.setOptionC(question.getOptionC());
        vo.setOptionD(question.getOptionD());
        vo.setCorrectAnswer(question.getCorrectAnswer());
        vo.setAnalysis(question.getAnalysis());
        vo.setScore(question.getScore());
        vo.setSortOrder(question.getSortOrder());
        return vo;
    }
}
