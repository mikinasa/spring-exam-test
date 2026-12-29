package org.dromara.exam.domain.bo;

import lombok.Data;

/**
 * 题库查询/新增/编辑入参
 *
 * @author spring-exam-test
 */
@Data
public class ExamQuestionBo {

    private Long id;

    private String questionType;

    private String content;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    private String correctAnswer;

    private String analysis;
}
