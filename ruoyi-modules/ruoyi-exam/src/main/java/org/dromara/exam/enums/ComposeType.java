package org.dromara.exam.enums;

import org.dromara.common.core.exception.ServiceException;

import java.util.Arrays;

/**
 * 组卷方式枚举
 *
 * @author spring-exam-test
 */
public enum ComposeType {

    MANUAL("手动组卷"),
    RANDOM("随机组卷");

    private final String label;

    ComposeType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static ComposeType of(String code) {
        return Arrays.stream(values())
            .filter(item -> item.name().equalsIgnoreCase(code))
            .findFirst()
            .orElseThrow(() -> new ServiceException("不支持的组卷方式：" + code));
    }
}
