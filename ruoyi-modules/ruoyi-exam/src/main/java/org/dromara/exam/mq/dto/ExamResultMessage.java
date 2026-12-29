package org.dromara.exam.mq.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 交卷结果消息体（发送到 exam.result.queue）
 *
 * @author spring-exam-test
 */
@Data
public class ExamResultMessage {

    private Long recordId;

    private Long paperId;

    private String paperTitle;

    private Long userId;

    private String username;

    private Integer attemptNo;

    private Integer score;

    private Integer passScore;

    private Boolean passed;

    private Boolean retakeAvailable;

    private LocalDateTime retakeDeadline;

    private LocalDateTime submitTime;

    private Boolean autoSubmit;
}
