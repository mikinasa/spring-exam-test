package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.time.LocalDateTime;

/**
 * 试卷/考试表 exam_paper
 *
 * @author spring-exam-test
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_paper")
public class ExamPaper extends TenantEntity {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考试名称
     */
    private String title;

    /**
     * 考试说明
     */
    private String description;

    /**
     * 开放开始时间
     */
    private LocalDateTime openStartTime;

    /**
     * 开放结束时间
     */
    private LocalDateTime openEndTime;

    /**
     * 答题时长（分钟）
     */
    private Integer durationMinutes;

    /**
     * 组卷方式 MANUAL/RANDOM
     */
    private String composeType;

    /**
     * 试卷总分
     */
    private Integer totalScore;

    /**
     * 及格分
     */
    private Integer passScore;

    /**
     * 状态 DRAFT/PUBLISHED/ENDED
     */
    private String status;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 删除标志（0 正常 1 删除）
     */
    @TableLogic(value = "0", delval = "1")
    private String delFlag;
}
