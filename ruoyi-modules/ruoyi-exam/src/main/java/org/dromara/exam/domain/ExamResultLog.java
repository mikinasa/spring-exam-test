package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 交卷结果消息消费流水表 exam_result_log
 *
 * @author spring-exam-test
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_result_log")
public class ExamResultLog extends TenantEntity {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    private Long recordId;

    private Integer attemptNo;

    private Long paperId;

    private Long userId;

    private Integer score;

    private Boolean passed;

    /**
     * 原始消息 JSON
     */
    private String payload;
}
