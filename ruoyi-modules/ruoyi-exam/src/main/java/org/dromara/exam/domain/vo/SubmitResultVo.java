package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 交卷结果返回对象
 *
 * @author spring-exam-test
 */
@Data
public class SubmitResultVo {

    private Long recordId;

    private Integer attemptNo;

    private Integer score;

    private Integer passScore;

    private Boolean passed;

    private String status;

    private Integer firstScore;

    private LocalDateTime retakeDeadline;

    private Long retakeRemainSeconds;

    private Boolean autoSubmit;

    private Long serverTime;
}
