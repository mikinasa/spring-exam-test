package org.dromara.exam.domain.vo;

import lombok.Data;

/**
 * 试卷题目快照返回对象
 *
 * @author spring-exam-test
 */
@Data
public class PaperQuestionVo {

    /**
     * 试卷题目行 ID
     */
    private Long id;

    /**
     * 题库题目 ID
     */
    private Long questionId;

    private String questionType;

    private String content;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    private String correctAnswer;

    private String analysis;

    private Integer score;

    private Integer sortOrder;
}
