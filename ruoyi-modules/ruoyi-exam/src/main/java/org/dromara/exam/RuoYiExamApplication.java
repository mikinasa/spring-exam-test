package org.dromara.exam;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;

/**
 * 考试系统业务模块
 *
 * @author spring-exam-test
 */
@EnableDubbo
@SpringBootApplication
public class RuoYiExamApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(RuoYiExamApplication.class);
        application.setApplicationStartup(new BufferingApplicationStartup(2048));
        application.run(args);
        System.out.println("(♥◠‿◠)ﾉﾞ  考试系统模块启动成功   ლ(´ڡ`ლ)ﾞ  ");
    }
}
