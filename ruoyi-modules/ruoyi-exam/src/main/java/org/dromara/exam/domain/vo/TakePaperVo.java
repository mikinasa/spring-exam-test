package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 答题页卷面返回对象
 *
 * @author spring-exam-test
 */
@Data
public class TakePaperVo {

    private Long recordId;

    private Long paperId;

    private String title;

    private String description;

    private Integer attemptNo;

    private Integer durationMinutes;

    private LocalDateTime deadlineTime;

    private Long remainingSeconds;

    private Long serverTime;

    private List<TakeQuestionVo> questions = new ArrayList<>();

    /**
     * 已保存答案：key 为试卷题目 ID 字符串，value 为答案字母串
     */
    private Map<String, String> savedAnswers = new HashMap<>();
}
