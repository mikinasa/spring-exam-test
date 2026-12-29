package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 试卷列表返回对象
 *
 * @author spring-exam-test
 */
@Data
public class ExamPaperVo {

    private Long id;

    private String title;

    private String description;

    private LocalDateTime openStartTime;

    private LocalDateTime openEndTime;

    private Integer durationMinutes;

    private String composeType;

    private Integer totalScore;

    private Integer passScore;

    private String status;

    private LocalDateTime publishTime;

    private Long createBy;

    private LocalDateTime createTime;

    private Long questionCount;
}
