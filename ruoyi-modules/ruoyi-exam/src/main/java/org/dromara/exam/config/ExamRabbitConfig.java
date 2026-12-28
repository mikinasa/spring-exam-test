package org.dromara.exam.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 考试系统 RabbitMQ 基础配置
 * <p>
 * 交换机、队列、路由键统一定义在此处，业务代码通过常量引用
 *
 * @author spring-exam-test
 */
@Configuration
public class ExamRabbitConfig {

    /**
     * 考试交换机
     */
    public static final String EXAM_EXCHANGE = "exam.exchange";

    /**
     * 考试结果处理队列(占位，后续可拆分为交卷判分、成绩通知等队列)
     */
    public static final String EXAM_RESULT_QUEUE = "exam.result.queue";

    /**
     * 考试结果路由键
     */
    public static final String EXAM_RESULT_ROUTING_KEY = "exam.result";

    @Bean
    public DirectExchange examExchange() {
        return new DirectExchange(EXAM_EXCHANGE, true, false);
    }

    @Bean
    public Queue examResultQueue() {
        return QueueBuilder.durable(EXAM_RESULT_QUEUE).build();
    }

    @Bean
    public Binding examResultBinding(Queue examResultQueue, DirectExchange examExchange) {
        return BindingBuilder.bind(examResultQueue).to(examExchange).with(EXAM_RESULT_ROUTING_KEY);
    }
}
