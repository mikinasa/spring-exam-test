package org.dromara.exam.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 补考超时缺考判定任务
 * <p>
 * 由 xxl-job-admin 定时调度：
 * 首次考试未及格后，3 小时内未参加补考的学生，判定为缺考并记 0 分
 *
 * @author spring-exam-test
 */
@Slf4j
@Component
public class ExamRetakeTimeoutJob {

    @XxlJob("examRetakeTimeoutHandler")
    public void examRetakeTimeoutHandler() {
        log.info("[xxl-job] examRetakeTimeoutHandler 执行，业务逻辑待实现");
        XxlJobHelper.log("补考超时缺考判定任务：骨架占位，业务逻辑待实现");
    }
}
