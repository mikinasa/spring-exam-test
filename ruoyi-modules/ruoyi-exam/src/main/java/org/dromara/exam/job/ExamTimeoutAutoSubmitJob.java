package org.dromara.exam.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.exam.domain.ExamRecord;
import org.dromara.exam.enums.RecordStatus;
import org.dromara.exam.mapper.ExamRecordMapper;
import org.dromara.exam.service.IExamRecordService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 超时自动交卷兜底任务
 * <p>
 * 扫描答题截止时间已过但仍在作答中的记录，调用交卷服务自动判分
 *
 * @author spring-exam-test
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamTimeoutAutoSubmitJob {

    private final ExamRecordMapper recordMapper;

    private final IExamRecordService examRecordService;

    @XxlJob("examTimeoutAutoSubmitHandler")
    public void examTimeoutAutoSubmitHandler() {
        LocalDateTime now = LocalDateTime.now();
        XxlJobHelper.log("超时自动交卷开始，当前时间：{}", now);
        List<ExamRecord> records = recordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
            .in(ExamRecord::getStatus, RecordStatus.IN_PROGRESS.name(), RecordStatus.RETAKE_IN_PROGRESS.name())
            .lt(ExamRecord::getDeadlineTime, now)
            .orderByAsc(ExamRecord::getDeadlineTime)
            .last("LIMIT 100"));
        int success = 0;
        int fail = 0;
        for (ExamRecord record : records) {
            try {
                examRecordService.autoSubmit(record.getId());
                success++;
                XxlJobHelper.log("自动交卷成功，recordId={}", record.getId());
            } catch (Exception e) {
                fail++;
                log.error("[xxl-job] 自动交卷失败，recordId={}", record.getId(), e);
                XxlJobHelper.log("自动交卷失败，recordId={}，原因：{}", record.getId(), e.getMessage());
            }
        }
        String summary = String.format("处理超时记录 %d 条，成功 %d 条，失败 %d 条", records.size(), success, fail);
        log.info("[xxl-job] examTimeoutAutoSubmitHandler {}", summary);
        XxlJobHelper.log(summary);
    }
}
