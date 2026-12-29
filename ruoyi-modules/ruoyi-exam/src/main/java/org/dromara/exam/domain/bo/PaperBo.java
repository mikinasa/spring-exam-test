package org.dromara.exam.domain.bo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 试卷保存入参
 *
 * @author spring-exam-test
 */
@Data
public class PaperBo {

    private Long id;

    private String title;

    private String description;

    private LocalDateTime openStartTime;

    private LocalDateTime openEndTime;

    private Integer durationMinutes;

    private Integer passScore;

    /**
     * 列表查询用：状态筛选
     */
    private String status;

    private String composeType;

    private List<PaperQuestionItemBo> questions;

    private List<RandomRuleBo> randomRules;
}
