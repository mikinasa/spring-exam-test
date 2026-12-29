package org.dromara.exam.domain.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 成绩详情中的单题作答
 *
 * @author spring-exam-test
 */
@Data
public class ExamAnswerDetailVo {

    private Long questionId;

    private String questionType;

    private String content;

    private List<QuestionOptionVo> options = new ArrayList<>();

    /**
     * 本题满分
     */
    private Integer score;

    private String myAnswer;

    private String correctAnswer;

    private Boolean isCorrect;

    /**
     * 本题得分
     */
    private Integer gotScore;

    private String analysis;
}
