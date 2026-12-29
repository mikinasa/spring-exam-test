package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 试卷题目表(含题目快照) exam_paper_question
 *
 * @author spring-exam-test
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_paper_question")
public class ExamPaperQuestion extends TenantEntity {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 试卷 ID
     */
    private Long paperId;

    /**
     * 题库题目 ID
     */
    private Long questionId;

    /**
     * 题型快照
     */
    private String questionType;

    /**
     * 题干快照
     */
    private String content;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    /**
     * 正确答案快照
     */
    private String correctAnswer;

    /**
     * 解析快照
     */
    private String analysis;

    /**
     * 本题分值
     */
    private Integer score;

    /**
     * 题目顺序（从 1 开始）
     */
    private Integer sortOrder;
}
