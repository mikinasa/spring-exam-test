package org.dromara.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.exam.constant.ExamConstants;
import org.dromara.exam.domain.ExamAnswer;
import org.dromara.exam.domain.ExamPaper;
import org.dromara.exam.domain.ExamPaperQuestion;
import org.dromara.exam.domain.ExamRecord;
import org.dromara.exam.domain.vo.SubmitResultVo;
import org.dromara.exam.enums.RecordStatus;
import org.dromara.exam.mapper.ExamAnswerMapper;
import org.dromara.exam.mapper.ExamPaperMapper;
import org.dromara.exam.mapper.ExamPaperQuestionMapper;
import org.dromara.exam.mapper.ExamRecordMapper;
import org.dromara.exam.mq.ExamMessageProducer;
import org.dromara.exam.mq.dto.ExamResultMessage;
import org.dromara.exam.util.ExamUtils;
import org.dromara.system.api.RemoteUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 交卷判分事务服务
 * <p>
 * 判分、答案回填、记录状态更新在一个事务内完成；事务提交后再删除 Redis 作答缓存并发送 RabbitMQ 消息
 *
 * @author spring-exam-test
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ExamSubmitTxService {

    private final ExamRecordMapper recordMapper;

    private final ExamPaperMapper paperMapper;

    private final ExamPaperQuestionMapper paperQuestionMapper;

    private final ExamAnswerMapper answerMapper;

    private final ExamMessageProducer messageProducer;

    private final RemoteUserService remoteUserService;

    /**
     * 判分并更新考试记录（调用方需保证已加锁且记录处于作答中状态）
     */
    @Transactional(rollbackFor = Exception.class)
    public SubmitResultVo gradeAndUpdate(ExamRecord record, boolean autoSubmit) {
        LocalDateTime now = LocalDateTime.now();
        ExamPaper paper = paperMapper.selectById(record.getPaperId());
        if (paper == null) {
            throw new org.dromara.common.core.exception.ServiceException("试卷不存在");
        }
        int attemptNo = record.getCurrentAttempt() == null ? 1 : record.getCurrentAttempt();
        List<ExamPaperQuestion> questions = paperQuestionMapper.selectList(new LambdaQueryWrapper<ExamPaperQuestion>()
            .eq(ExamPaperQuestion::getPaperId, record.getPaperId())
            .orderByAsc(ExamPaperQuestion::getSortOrder)
            .orderByAsc(ExamPaperQuestion::getId));
        if (questions.isEmpty()) {
            throw new org.dromara.common.core.exception.ServiceException("试卷没有题目，无法判分");
        }
        List<ExamAnswer> answers = answerMapper.selectList(new LambdaQueryWrapper<ExamAnswer>()
            .eq(ExamAnswer::getRecordId, record.getId())
            .eq(ExamAnswer::getAttemptNo, attemptNo));
        Map<Long, ExamAnswer> answerMap = new HashMap<>();
        for (ExamAnswer answer : answers) {
            answerMap.put(answer.getQuestionId(), answer);
        }

        int totalScore = 0;
        List<ExamAnswer> toInsert = new ArrayList<>();
        List<ExamAnswer> toUpdate = new ArrayList<>();
        for (ExamPaperQuestion question : questions) {
            ExamAnswer answer = answerMap.get(question.getId());
            String myAnswer = answer == null ? null : answer.getMyAnswer();
            boolean correct = ExamUtils.isCorrect(question.getQuestionType(), myAnswer, question.getCorrectAnswer());
            int gotScore = correct ? (question.getScore() == null ? 0 : question.getScore()) : 0;
            totalScore += gotScore;
            if (answer == null) {
                ExamAnswer newAnswer = new ExamAnswer();
                newAnswer.setRecordId(record.getId());
                newAnswer.setPaperId(record.getPaperId());
                newAnswer.setQuestionId(question.getId());
                newAnswer.setAttemptNo(attemptNo);
                newAnswer.setMyAnswer(null);
                newAnswer.setIsCorrect(correct);
                newAnswer.setScore(gotScore);
                newAnswer.setTenantId(record.getTenantId());
                toInsert.add(newAnswer);
            } else {
                answer.setIsCorrect(correct);
                answer.setScore(gotScore);
                toUpdate.add(answer);
            }
        }
        for (ExamAnswer answer : toInsert) {
            answerMapper.insert(answer);
        }
        for (ExamAnswer answer : toUpdate) {
            answerMapper.updateById(answer);
        }

        int passScore = paper.getPassScore() == null ? 0 : paper.getPassScore();
        boolean passed = totalScore >= passScore;
        if (attemptNo == 1) {
            record.setFirstScore(totalScore);
            record.setFirstSubmitTime(now);
            if (passed) {
                record.setStatus(RecordStatus.PASSED.name());
                record.setFinalScore(totalScore);
                record.setRetakeDeadline(null);
            } else {
                record.setStatus(RecordStatus.RETAKE_AVAILABLE.name());
                record.setFinalScore(null);
                record.setRetakeDeadline(now.plusMinutes(ExamConstants.RETAKE_WINDOW_MINUTES));
            }
        } else {
            record.setRetakeScore(totalScore);
            record.setFinalScore(totalScore);
            record.setStatus(passed ? RecordStatus.PASSED.name() : RecordStatus.FAILED.name());
        }
        recordMapper.updateById(record);

        SubmitResultVo result = new SubmitResultVo();
        result.setRecordId(record.getId());
        result.setAttemptNo(attemptNo);
        result.setScore(totalScore);
        result.setPassScore(passScore);
        result.setPassed(passed);
        result.setStatus(record.getStatus());
        result.setFirstScore(record.getFirstScore());
        result.setRetakeDeadline(record.getRetakeDeadline());
        if (RecordStatus.RETAKE_AVAILABLE.name().equals(record.getStatus()) && record.getRetakeDeadline() != null) {
            result.setRetakeRemainSeconds(ExamUtils.remainingSeconds(now, record.getRetakeDeadline()));
        }
        result.setAutoSubmit(autoSubmit);
        result.setServerTime(System.currentTimeMillis());

        final int finalAttemptNo = attemptNo;
        final int finalScore = totalScore;
        final boolean finalPassed = passed;
        final String finalStatus = record.getStatus();
        final LocalDateTime finalRetakeDeadline = record.getRetakeDeadline();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    afterSubmitCommit(record, paper, finalAttemptNo, finalScore, passScore,
                        finalPassed, finalStatus, finalRetakeDeadline, now, autoSubmit);
                }
            });
        } else {
            afterSubmitCommit(record, paper, finalAttemptNo, finalScore, passScore,
                finalPassed, finalStatus, finalRetakeDeadline, now, autoSubmit);
        }
        log.info("交卷判分完成，recordId={}, attemptNo={}, score={}, passed={}, status={}, autoSubmit={}",
            record.getId(), attemptNo, totalScore, passed, record.getStatus(), autoSubmit);
        return result;
    }

    /**
     * 事务提交后：删除作答缓存 + 发送考试结果消息
     */
    private void afterSubmitCommit(ExamRecord record, ExamPaper paper, int attemptNo, int score, int passScore,
                                   boolean passed, String status, LocalDateTime retakeDeadline,
                                   LocalDateTime submitTime, boolean autoSubmit) {
        try {
            String cacheKey = ExamConstants.answerCacheKey(record.getId(), attemptNo);
            if (StringUtils.isNotBlank(record.getTenantId())) {
                // 定时任务等后台线程没有登录租户上下文，需显式指定租户，保证删除的是带租户前缀的同一缓存 key
                TenantHelper.dynamic(record.getTenantId(), () -> RedisUtils.deleteObject(cacheKey));
            } else {
                RedisUtils.deleteObject(cacheKey);
            }
        } catch (Exception e) {
            log.error("删除作答缓存失败，recordId={}, attemptNo={}", record.getId(), attemptNo, e);
        }
        ExamResultMessage message = new ExamResultMessage();
        message.setRecordId(record.getId());
        message.setPaperId(record.getPaperId());
        message.setPaperTitle(paper.getTitle());
        message.setUserId(record.getUserId());
        try {
            message.setUsername(remoteUserService.selectUserNameById(record.getUserId()));
        } catch (Exception e) {
            log.warn("远程查询用户名失败，userId={}", record.getUserId(), e);
        }
        message.setAttemptNo(attemptNo);
        message.setScore(score);
        message.setPassScore(passScore);
        message.setPassed(passed);
        message.setRetakeAvailable(RecordStatus.RETAKE_AVAILABLE.name().equals(status));
        message.setRetakeDeadline(retakeDeadline);
        message.setSubmitTime(submitTime);
        message.setAutoSubmit(autoSubmit);
        Exception lastError = null;
        for (int i = 1; i <= 3; i++) {
            try {
                messageProducer.sendExamResult(message);
                return;
            } catch (Exception e) {
                lastError = e;
                log.warn("发送考试结果消息第 {} 次失败，recordId={}", i, record.getId(), e);
            }
        }
        log.error("发送考试结果消息最终失败，成绩已保存不回滚，recordId={}, attemptNo={}",
            record.getId(), attemptNo, lastError);
    }
}
