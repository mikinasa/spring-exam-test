package org.dromara.exam.domain.bo;

import lombok.Data;

/**
 * 手动组卷题目项
 *
 * @author spring-exam-test
 */
@Data
public class PaperQuestionItemBo {

    private Long questionId;

    private Integer score;
}
