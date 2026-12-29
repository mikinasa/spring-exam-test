package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生“我的考试”列表项
 *
 * @author spring-exam-test
 */
@Data
public class MyExamVo {

    private Long paperId;

    private String title;

    private String description;

    private LocalDateTime openStartTime;

    private LocalDateTime openEndTime;

    private Integer durationMinutes;

    private Integer totalScore;

    private Integer passScore;

    /**
     * 试卷状态 DRAFT/PUBLISHED/ENDED
     */
    private String status;

    /**
     * 展示状态：NOT_STARTED/AVAILABLE/IN_PROGRESS/RETAKE_AVAILABLE/RETAKE_IN_PROGRESS/PASSED/FAILED/ABSENT
     */
    private String displayStatus;

    private Long recordId;

    private Integer currentAttempt;

    private LocalDateTime deadlineTime;

    private Integer firstScore;

    private Integer retakeScore;

    private Integer finalScore;

    private LocalDateTime retakeDeadline;

    /**
     * 待补考剩余秒数
     */
    private Long remainingRetakeSeconds;

    /**
     * 服务器当前时间（毫秒时间戳），用于前端校准倒计时
     */
    private Long serverTime;
}
