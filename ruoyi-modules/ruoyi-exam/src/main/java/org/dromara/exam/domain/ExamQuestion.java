package org.dromara.exam.domain;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

/**
 * 题库表 exam_question
 *
 * @author spring-exam-test
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("exam_question")
public class ExamQuestion extends TenantEntity {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 题型 SINGLE/MULTI/JUDGE
     */
    private String questionType;

    /**
     * 题干
     */
    private String content;

    private String optionA;

    private String optionB;

    /**
     * 判断题时 C/D 为 null，更新时允许置空
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String optionC;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String optionD;

    /**
     * 正确答案（选项字母，多选排序如 ACD）
     */
    private String correctAnswer;

    /**
     * 答案解析（允许清空）
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String analysis;

    /**
     * 删除标志（0 正常 1 删除）
     */
    @TableLogic(value = "0", delval = "1")
    private String delFlag;
}
