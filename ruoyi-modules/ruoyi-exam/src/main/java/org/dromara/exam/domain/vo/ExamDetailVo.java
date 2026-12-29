package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 学生成绩详情返回对象
 *
 * @author spring-exam-test
 */
@Data
public class ExamDetailVo {

    private Long recordId;

    private Long paperId;

    private String paperTitle;

    private Integer totalScore;

    private Integer passScore;

    private String status;

    private Integer firstScore;

    private Integer retakeScore;

    private Integer finalScore;

    private LocalDateTime firstSubmitTime;

    private LocalDateTime retakeDeadline;

    private List<ExamAttemptVo> attempts = new ArrayList<>();
}
