package org.dromara.exam.constant;

/**
 * 考试系统常量定义
 *
 * @author spring-exam-test
 */
public final class ExamConstants {

    private ExamConstants() {
    }

    /**
     * 补考窗口时长（分钟）：首次交卷不及格后 3 小时内可补考
     */
    public static final long RETAKE_WINDOW_MINUTES = 180L;

    /**
     * 作答缓存额外过期时间（秒）：截止时间之后仍保留 30 分钟
     */
    public static final long ANSWER_CACHE_EXTRA_SECONDS = 1800L;

    /**
     * 默认租户编号
     */
    public static final String DEFAULT_TENANT_ID = "000000";

    /**
     * 学生角色 ID（与 script/sql/exam-init.sql 中初始化数据保持一致）
     */
    public static final long STUDENT_ROLE_ID = 102L;

    /**
     * Redis：开始考试锁
     */
    public static final String REDIS_LOCK_START = "exam:lock:start:";

    /**
     * Redis：交卷锁
     */
    public static final String REDIS_LOCK_SUBMIT = "exam:lock:submit:";

    /**
     * Redis：作答进度缓存（Hash）
     */
    public static final String REDIS_ANSWER = "exam:answer:";

    /**
     * Redis：MQ 消费幂等标记
     */
    public static final String REDIS_MQ_RESULT = "exam:mq:result:";

    public static String startLockKey(Long paperId, Long userId) {
        return REDIS_LOCK_START + paperId + ":" + userId;
    }

    public static String submitLockKey(Long recordId) {
        return REDIS_LOCK_SUBMIT + recordId;
    }

    public static String answerCacheKey(Long recordId, Integer attemptNo) {
        return REDIS_ANSWER + recordId + ":" + attemptNo;
    }

    public static String mqResultKey(Long recordId, Integer attemptNo) {
        return REDIS_MQ_RESULT + recordId + ":" + attemptNo;
    }
}
