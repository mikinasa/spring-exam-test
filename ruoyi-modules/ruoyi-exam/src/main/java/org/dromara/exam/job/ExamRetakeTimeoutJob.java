package org.dromara.exam.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.exam.constant.ExamConstants;
import org.dromara.exam.domain.ExamPaper;
import org.dromara.exam.domain.ExamRecord;
import org.dromara.exam.enums.PaperStatus;
import org.dromara.exam.enums.RecordStatus;
import org.dromara.exam.mapper.ExamPaperMapper;
import org.dromara.exam.mapper.ExamRecordMapper;
import org.dromara.system.api.RemoteUserService;
import org.dromara.system.api.domain.vo.RemoteUserVo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 补考超时与缺考判定任务
 * <p>
 * 1. 结束已超过开放结束时间的已发布试卷；2. 补考超时未参加的记录判缺考 0 分；3. 已结束试卷中未参加首次考试的学生补缺考记录
 *
 * @author spring-exam-test
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExamRetakeTimeoutJob {

    private final ExamPaperMapper paperMapper;

    private final ExamRecordMapper recordMapper;

    private final RemoteUserService remoteUserService;

    @XxlJob("examRetakeTimeoutHandler")
    public void examRetakeTimeoutHandler() {
        LocalDateTime now = LocalDateTime.now();
        XxlJobHelper.log("补考超时与缺考判定任务开始，当前时间：{}", now);
        int endedPapers = endExpiredPapers(now);
        int retakeAbsent = markRetakeExpiredAbsent(now);
        int firstAbsent = markFirstExamAbsent(now);
        String summary = String.format("结束试卷 %d 份，补考超时判缺考 %d 条，首次未考新增缺考 %d 条",
            endedPapers, retakeAbsent, firstAbsent);
        log.info("[xxl-job] examRetakeTimeoutHandler {}", summary);
        XxlJobHelper.log(summary);
    }

    /**
     * 结束到期试卷（条件更新保证幂等）
     */
    private int endExpiredPapers(LocalDateTime now) {
        LambdaUpdateWrapper<ExamPaper> update = new LambdaUpdateWrapper<ExamPaper>()
            .eq(ExamPaper::getStatus, PaperStatus.PUBLISHED.name())
            .lt(ExamPaper::getOpenEndTime, now)
            .set(ExamPaper::getStatus, PaperStatus.ENDED.name())
            .set(ExamPaper::getUpdateTime, new Date());
        return paperMapper.update(null, update);
    }

    /**
     * 补考截止时间已过仍未开始补考的记录判缺考（带状态条件，重复执行安全）
     */
    private int markRetakeExpiredAbsent(LocalDateTime now) {
        List<ExamRecord> records = recordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
            .eq(ExamRecord::getStatus, RecordStatus.RETAKE_AVAILABLE.name())
            .lt(ExamRecord::getRetakeDeadline, now));
        int count = 0;
        for (ExamRecord record : records) {
            LambdaUpdateWrapper<ExamRecord> update = new LambdaUpdateWrapper<ExamRecord>()
                .eq(ExamRecord::getId, record.getId())
                .eq(ExamRecord::getStatus, RecordStatus.RETAKE_AVAILABLE.name())
                .set(ExamRecord::getStatus, RecordStatus.ABSENT.name())
                .set(ExamRecord::getFinalScore, 0)
                .set(ExamRecord::getUpdateTime, new Date());
            int rows = recordMapper.update(null, update);
            if (rows > 0) {
                count++;
                XxlJobHelper.log("补考超时判缺考，recordId={}, userId={}", record.getId(), record.getUserId());
            }
        }
        return count;
    }

    /**
     * 已结束试卷中未参加首次考试的学生补缺考记录
     */
    private int markFirstExamAbsent(LocalDateTime now) {
        List<ExamPaper> papers = paperMapper.selectList(new LambdaQueryWrapper<ExamPaper>()
            .eq(ExamPaper::getStatus, PaperStatus.ENDED.name()));
        if (papers.isEmpty()) {
            return 0;
        }
        List<RemoteUserVo> students;
        try {
            students = remoteUserService.selectUsersByRoleIds(List.of(ExamConstants.STUDENT_ROLE_ID));
        } catch (Exception e) {
            log.error("[xxl-job] 查询学生列表失败，跳过首次缺考判定", e);
            XxlJobHelper.log("查询学生列表失败，跳过首次缺考判定：{}", e.getMessage());
            return 0;
        }
        if (students == null || students.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (ExamPaper paper : papers) {
            Set<Long> existingUserIds = new HashSet<>();
            List<ExamRecord> existing = recordMapper.selectList(new LambdaQueryWrapper<ExamRecord>()
                .eq(ExamRecord::getPaperId, paper.getId()));
            for (ExamRecord record : existing) {
                existingUserIds.add(record.getUserId());
            }
            for (RemoteUserVo student : students) {
                if (student.getUserId() == null || existingUserIds.contains(student.getUserId())) {
                    continue;
                }
                ExamRecord absent = new ExamRecord();
                absent.setPaperId(paper.getId());
                absent.setUserId(student.getUserId());
                absent.setStatus(RecordStatus.ABSENT.name());
                absent.setCurrentAttempt(1);
                absent.setFinalScore(0);
                absent.setTenantId(paper.getTenantId() == null
                    ? ExamConstants.DEFAULT_TENANT_ID : paper.getTenantId());
                absent.setCreateBy(-1L);
                absent.setUpdateBy(-1L);
                Date date = new Date();
                absent.setCreateTime(date);
                absent.setUpdateTime(date);
                try {
                    recordMapper.insert(absent);
                    existingUserIds.add(student.getUserId());
                    count++;
                    XxlJobHelper.log("首次未考判缺考，paperId={}, userId={}", paper.getId(), student.getUserId());
                } catch (DuplicateKeyException e) {
                    log.info("[xxl-job] 缺考记录已存在，忽略，paperId={}, userId={}",
                        paper.getId(), student.getUserId());
                }
            }
        }
        return count;
    }
}
