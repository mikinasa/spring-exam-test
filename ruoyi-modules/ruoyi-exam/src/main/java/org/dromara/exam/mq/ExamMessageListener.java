package org.dromara.exam.mq;

import lombok.extern.slf4j.Slf4j;
import org.dromara.exam.config.ExamRabbitConfig;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 考试消息消费者
 * <p>
 * 当前仅打印日志，用于验证 RabbitMQ 链路是否打通
 *
 * @author spring-exam-test
 */
@Slf4j
@Component
public class ExamMessageListener {

    @RabbitListener(queues = ExamRabbitConfig.EXAM_RESULT_QUEUE)
    public void onMessage(String message) {
        log.info("收到考试消息: {}", message);
    }
}
