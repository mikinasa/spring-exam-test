package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 单轮次作答结果
 *
 * @author spring-exam-test
 */
@Data
public class ExamAttemptVo {

    private Integer attemptNo;

    private Integer score;

    private Boolean passed;

    private LocalDateTime submitTime;

    private List<ExamAnswerDetailVo> questions = new ArrayList<>();
}
