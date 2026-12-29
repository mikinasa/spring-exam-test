package org.dromara.exam.enums;

/**
 * 考试记录状态枚举
 *
 * @author spring-exam-test
 */
public enum RecordStatus {

    IN_PROGRESS("首考中"),
    RETAKE_AVAILABLE("待补考"),
    RETAKE_IN_PROGRESS("补考中"),
    PASSED("最终及格"),
    FAILED("最终不及格"),
    ABSENT("缺考");

    private final String label;

    RecordStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
