package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 题库题目返回对象
 *
 * @author spring-exam-test
 */
@Data
public class ExamQuestionVo {

    private Long id;

    private String questionType;

    private String content;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    private String correctAnswer;

    private String analysis;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
