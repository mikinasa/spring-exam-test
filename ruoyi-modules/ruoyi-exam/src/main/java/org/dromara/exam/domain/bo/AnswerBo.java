package org.dromara.exam.domain.bo;

import lombok.Data;

/**
 * 保存答案入参
 *
 * @author spring-exam-test
 */
@Data
public class AnswerBo {

    private Long recordId;

    private Long questionId;

    private String answer;
}
