package org.dromara.exam.mq;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.exam.config.ExamRabbitConfig;
import org.dromara.exam.mq.dto.ExamResultMessage;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 考试消息生产者
 *
 * @author spring-exam-test
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    private final ObjectMapper objectMapper;

    /**
     * 发送考试结果消息（JSON 字符串）
     *
     * @param message 考试结果消息体
     */
    public void sendExamResult(ExamResultMessage message) {
        try {
            String payload = objectMapper.writeValueAsString(message);
            rabbitTemplate.convertAndSend(ExamRabbitConfig.EXAM_EXCHANGE,
                ExamRabbitConfig.EXAM_RESULT_ROUTING_KEY, payload);
            log.info("发送考试结果消息成功，recordId={}, attemptNo={}", message.getRecordId(), message.getAttemptNo());
        } catch (Exception e) {
            throw new ServiceException("发送考试结果消息失败：" + e.getMessage());
        }
    }

    /**
     * 发送文本测试消息（保留用于验证 RabbitMQ 链路）
     */
    public void sendExamResultMessage(String message) {
        rabbitTemplate.convertAndSend(ExamRabbitConfig.EXAM_EXCHANGE, ExamRabbitConfig.EXAM_RESULT_ROUTING_KEY, message);
    }
}
