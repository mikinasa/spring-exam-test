package org.dromara.exam.enums;

import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 题型枚举
 *
 * @author spring-exam-test
 */
public enum QuestionType {

    SINGLE("单选"),
    MULTI("多选"),
    JUDGE("判断");

    private final String label;

    QuestionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static QuestionType of(String code) {
        return Arrays.stream(values())
            .filter(item -> item.name().equalsIgnoreCase(code))
            .findFirst()
            .orElseThrow(() -> new ServiceException("不支持的题型：" + code));
    }

    public static String labelOf(String code) {
        return Arrays.stream(values())
            .filter(item -> item.name().equalsIgnoreCase(code))
            .map(QuestionType::getLabel)
            .findFirst()
            .orElse(code);
    }
}
