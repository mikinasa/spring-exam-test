package org.dromara.exam.domain.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 答题页题目（不包含正确答案与解析）
 *
 * @author spring-exam-test
 */
@Data
public class TakeQuestionVo {

    private Long id;

    private String questionType;

    private String content;

    private Integer score;

    private List<QuestionOptionVo> options = new ArrayList<>();
}
