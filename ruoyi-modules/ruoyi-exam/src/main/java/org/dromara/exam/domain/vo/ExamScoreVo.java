package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 教师成绩查询列表项
 *
 * @author spring-exam-test
 */
@Data
public class ExamScoreVo {

    private Long recordId;

    private Long paperId;

    private Long userId;

    private String username;

    private String nickname;

    /**
     * 展示状态：NOT_STARTED/IN_PROGRESS/RETAKE_AVAILABLE/RETAKE_IN_PROGRESS/PASSED/FAILED/ABSENT
     */
    private String status;

    private Integer currentAttempt;

    private Integer firstScore;

    private Integer retakeScore;

    private Integer finalScore;

    private LocalDateTime firstSubmitTime;

    private LocalDateTime retakeDeadline;

    /**
     * 补考交卷时间（参加补考并交卷后才有值）
     */
    private LocalDateTime retakeSubmitTime;
}
