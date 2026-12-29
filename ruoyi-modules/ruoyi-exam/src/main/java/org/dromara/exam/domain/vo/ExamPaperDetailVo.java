package org.dromara.exam.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 试卷详情返回对象（教师查看/编辑）
 *
 * @author spring-exam-test
 */
@Data
public class ExamPaperDetailVo {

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

    /**
     * 试卷题目快照（随机组卷时为已抽题目）
     */
    private List<PaperQuestionVo> questions = new ArrayList<>();
}
