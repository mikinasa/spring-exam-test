package org.dromara.exam.domain.bo;

import lombok.Data;

/**
 * 随机组卷规则
 *
 * @author spring-exam-test
 */
@Data
public class RandomRuleBo {

    private String questionType;

    private Integer count;

    private Integer score;
}
