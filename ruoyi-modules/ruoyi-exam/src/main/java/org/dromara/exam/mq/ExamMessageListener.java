package org.dromara.exam.mq;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.exam.config.ExamRabbitConfig;
import org.dromara.exam.constant.ExamConstants;
import org.dromara.exam.domain.ExamRecord;
import org.dromara.exam.domain.ExamResultLog;
import org.dromara.exam.mapper.ExamRecordMapper;
import org.dromara.exam.mapper.ExamResultLogMapper;
import org.dromara.exam.mq.dto.ExamResultMessage;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 考试结果消息消费者
 * <p>
 * 幂等保证：Redis SETNX 标记 + exam_result_log 唯一键（record_id, attempt_no）双保险
 *
 * @author spring-exam-test
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamMessageListener {

    private final ObjectMapper objectMapper;

    private final ExamResultLogMapper resultLogMapper;

    private final ExamRecordMapper recordMapper;

    @RabbitListener(queues = ExamRabbitConfig.EXAM_RESULT_QUEUE)
    public void onMessage(String payload) {
        ExamResultMessage message;
        try {
            message = objectMapper.readValue(payload, ExamResultMessage.class);
        } catch (Exception e) {
            log.info("收到非考试结果 JSON 消息，忽略处理: {}", payload);
            return;
        }
        if (message == null || message.getRecordId() == null || message.getAttemptNo() == null) {
            log.warn("考试结果消息缺少必要字段，忽略处理: {}", payload);
            return;
        }
        String idempotentKey = ExamConstants.mqResultKey(message.getRecordId(), message.getAttemptNo());
        boolean first = RedisUtils.setObjectIfAbsent(idempotentKey, "1", Duration.ofHours(24));
        if (!first) {
            log.info("重复的考试结果消息，已幂等忽略，recordId={}, attemptNo={}",
                message.getRecordId(), message.getAttemptNo());
            return;
        }
        try {
            boolean exists = resultLogMapper.exists(new LambdaQueryWrapper<ExamResultLog>()
                .eq(ExamResultLog::getRecordId, message.getRecordId())
                .eq(ExamResultLog::getAttemptNo, message.getAttemptNo()));
            if (exists) {
                log.info("考试结果流水已存在，忽略，recordId={}, attemptNo={}",
                    message.getRecordId(), message.getAttemptNo());
                return;
            }
            ExamRecord record = recordMapper.selectById(message.getRecordId());
            ExamResultLog logEntity = new ExamResultLog();
            logEntity.setRecordId(message.getRecordId());
            logEntity.setAttemptNo(message.getAttemptNo());
            logEntity.setPaperId(message.getPaperId());
            logEntity.setUserId(message.getUserId());
            logEntity.setScore(message.getScore());
            logEntity.setPassed(message.getPassed());
            logEntity.setPayload(payload);
            String tenantId = record != null && StringUtils.isNotBlank(record.getTenantId())
                ? record.getTenantId() : ExamConstants.DEFAULT_TENANT_ID;
            logEntity.setTenantId(tenantId);
            resultLogMapper.insert(logEntity);
            log.info("考试结果消息处理成功，recordId={}, attemptNo={}, userId={}, score={}, passed={}",
                message.getRecordId(), message.getAttemptNo(), message.getUserId(),
                message.getScore(), message.getPassed());
        } catch (DuplicateKeyException e) {
            log.info("考试结果流水唯一键冲突，按重复消息忽略，recordId={}, attemptNo={}",
                message.getRecordId(), message.getAttemptNo());
        } catch (Exception e) {
            // 处理失败释放幂等标记，便于后续重试；本次不阻断消费链路
            RedisUtils.deleteObject(idempotentKey);
            log.error("处理考试结果消息失败，recordId={}, attemptNo={}",
                message.getRecordId(), message.getAttemptNo(), e);
        }
    }
}
