package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDateTime;

/**
 * 学生考试汇总记录 exam_record
 *
 * @author spring-exam-test
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_record")
public class ExamRecord extends TenantEntity {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 试卷 ID
     */
    private Long paperId;

    /**
     * 学生用户 ID
     */
    private Long userId;

    /**
     * 状态：IN_PROGRESS/RETAKE_AVAILABLE/RETAKE_IN_PROGRESS/PASSED/FAILED/ABSENT
     */
    private String status;

    /**
     * 当前/最近作答轮次：1 首考、2 补考
     */
    private Integer currentAttempt;

    /**
     * 当前轮次开始作答时间
     */
    private LocalDateTime startTime;

    /**
     * 当前轮次答题截止时间
     */
    private LocalDateTime deadlineTime;

    /**
     * 首次交卷时间
     */
    private LocalDateTime firstSubmitTime;

    /**
     * 补考截止时间（首次交卷时间 + 180 分钟）
     */
    private LocalDateTime retakeDeadline;

    /**
     * 首考得分
     */
    private Integer firstScore;

    /**
     * 补考得分
     */
    private Integer retakeScore;

    /**
     * 最终成绩（缺考为 0，待补考阶段为空）
     */
    private Integer finalScore;
}
