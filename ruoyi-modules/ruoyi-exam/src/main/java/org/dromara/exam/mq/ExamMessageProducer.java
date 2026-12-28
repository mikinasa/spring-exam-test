package org.dromara.exam.mq;

import lombok.RequiredArgsConstructor;
import org.dromara.exam.config.ExamRabbitConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 考试消息生产者
 * <p>
 * 示例：发送一条考试相关消息到 exam.exchange
 *
 * @author spring-exam-test
 */
@Component
@RequiredArgsConstructor
public class ExamMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 发送考试结果消息
     *
     * @param message 消息内容(后续可替换为业务 DTO)
     */
    public void sendExamResultMessage(String message) {
        rabbitTemplate.convertAndSend(ExamRabbitConfig.EXAM_EXCHANGE, ExamRabbitConfig.EXAM_RESULT_ROUTING_KEY, message);
    }
}
