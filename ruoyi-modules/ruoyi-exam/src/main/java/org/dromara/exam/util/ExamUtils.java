package org.dromara.exam.util;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.exam.domain.vo.QuestionOptionVo;
import org.dromara.exam.enums.QuestionType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * 考试模块通用工具
 *
 * @author spring-exam-test
 */
public final class ExamUtils {

    private ExamUtils() {
    }

    /**
     * 新增/编辑题目时校验并规范化正确答案
     */
    public static String normalizeAndValidateCorrectAnswer(String questionType, String rawAnswer) {
        QuestionType type = QuestionType.of(questionType);
        String answer = normalizeRaw(rawAnswer);
        if (StringUtils.isBlank(answer)) {
            throw new ServiceException("正确答案不能为空");
        }
        if (type == QuestionType.JUDGE) {
            answer = convertJudgeAnswer(answer);
            if (!"A".equals(answer) && !"B".equals(answer)) {
                throw new ServiceException("判断题答案只能是 A(是) 或 B(否)");
            }
            return answer;
        }
        validateLetters(answer, "A", "D", "答案只能包含 A~D 选项字母");
        if (type == QuestionType.SINGLE) {
            if (answer.length() != 1) {
                throw new ServiceException("单选题答案只能有 1 个选项");
            }
            return answer;
        }
        // 多选题：去重并按字母升序排序
        String sorted = sortDistinctLetters(answer);
        if (sorted.length() < 2) {
            throw new ServiceException("多选题答案至少需要选择 2 个选项");
        }
        return sorted;
    }

    /**
     * 学生作答保存时校验并规范化答案（允许空答案，允许多选中途只选一个）
     */
    public static String normalizeAndValidateMyAnswer(String questionType, String rawAnswer) {
        QuestionType type = QuestionType.of(questionType);
        String answer = normalizeRaw(rawAnswer);
        if (StringUtils.isBlank(answer)) {
            return "";
        }
        if (type == QuestionType.JUDGE) {
            answer = convertJudgeAnswer(answer);
            if (!"A".equals(answer) && !"B".equals(answer)) {
                throw new ServiceException("判断题答案只能是 A 或 B");
            }
            return answer;
        }
        validateLetters(answer, "A", "D", "答案只能包含 A~D 选项字母");
        if (type == QuestionType.SINGLE) {
            if (answer.length() != 1) {
                throw new ServiceException("单选题只能选择 1 个选项");
            }
            return answer;
        }
        return sortDistinctLetters(answer);
    }

    /**
     * 判分时对答案做宽松规范化比较（多选统一排序，保证顺序不影响结果）
     */
    public static String normalizeForGrade(String questionType, String rawAnswer) {
        if (StringUtils.isBlank(rawAnswer)) {
            return "";
        }
        String answer = normalizeRaw(rawAnswer);
        if (QuestionType.JUDGE.name().equalsIgnoreCase(questionType)) {
            answer = convertJudgeAnswer(answer);
        }
        if (QuestionType.MULTI.name().equalsIgnoreCase(questionType)) {
            return sortDistinctLetters(answer);
        }
        return answer;
    }

    /**
     * 判断学生答案是否正确
     */
    public static boolean isCorrect(String questionType, String myAnswer, String correctAnswer) {
        String mine = normalizeForGrade(questionType, myAnswer);
        if (StringUtils.isBlank(mine)) {
            return false;
        }
        String right = normalizeForGrade(questionType, correctAnswer);
        return mine.equals(right);
    }

    /**
     * 根据快照选项构建前端展示选项
     */
    public static List<QuestionOptionVo> buildOptions(String optionA, String optionB, String optionC, String optionD) {
        List<QuestionOptionVo> options = new ArrayList<>();
        addOption(options, "A", optionA);
        addOption(options, "B", optionB);
        addOption(options, "C", optionC);
        addOption(options, "D", optionD);
        return options;
    }

    private static void addOption(List<QuestionOptionVo> options, String key, String label) {
        if (StringUtils.isNotBlank(label)) {
            QuestionOptionVo vo = new QuestionOptionVo();
            vo.setKey(key);
            vo.setLabel(label);
            options.add(vo);
        }
    }

    private static String convertJudgeAnswer(String answer) {
        if ("是".equals(answer)) {
            return "A";
        }
        if ("否".equals(answer)) {
            return "B";
        }
        return answer;
    }

    private static String normalizeRaw(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        return value.replaceAll("[,\\s]", "");
    }

    private static void validateLetters(String letters, String min, String max, String message) {
        for (char c : letters.toCharArray()) {
            if (c < min.charAt(0) || c > max.charAt(0)) {
                throw new ServiceException(message);
            }
        }
    }

    private static String sortDistinctLetters(String letters) {
        Set<Character> set = new TreeSet<>();
        for (char c : letters.toCharArray()) {
            set.add(c);
        }
        return set.stream().map(String::valueOf).collect(Collectors.joining());
    }

    /**
     * 当前时间距目标时间剩余秒数（不足按 0 计算）
     */
    public static long remainingSeconds(LocalDateTime now, LocalDateTime target) {
        if (target == null) {
            return 0L;
        }
        long seconds = Duration.between(now, target).getSeconds();
        return Math.max(seconds, 0L);
    }

    /**
     * Date 转 LocalDateTime（审计字段使用 java.util.Date）
     */
    public static LocalDateTime toLocalDateTime(Date date) {
        if (date == null) {
            return null;
        }
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 将选项字母串转成选项标签（如 AC -> A、C）
     */
    public static String lettersText(String letters) {
        if (StringUtils.isBlank(letters)) {
            return "";
        }
        return Arrays.stream(letters.split(""))
            .collect(Collectors.joining("、"));
    }
}
