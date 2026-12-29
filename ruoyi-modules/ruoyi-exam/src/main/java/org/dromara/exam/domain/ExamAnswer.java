package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 作答明细表 exam_answer
 *
 * @author spring-exam-test
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_answer")
public class ExamAnswer extends TenantEntity {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 考试记录 ID
     */
    private Long recordId;

    /**
     * 试卷 ID
     */
    private Long paperId;

    /**
     * 试卷题目 ID（exam_paper_question.id）
     */
    private Long questionId;

    /**
     * 轮次：1 首考、2 补考
     */
    private Integer attemptNo;

    /**
     * 学生答案（规范化后的字母串，未作答为空；允许清空）
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String myAnswer;

    /**
     * 是否正确
     */
    private Boolean isCorrect;

    /**
     * 本题得分
     */
    private Integer score;
}
