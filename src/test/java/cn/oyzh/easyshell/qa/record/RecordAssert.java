package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.qa.CoverageMatrix;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 记录页断言辅助：把断言结果落到覆盖矩阵。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class RecordAssert {

    private RecordAssert() {
    }

    /**
     * 断言并记录。
     *
     * @param driver   驱动
     * @param matrix   矩阵
     * @param scenario 场景
     * @param step     步骤
     * @param check    断言
     */
    public static void check(RecordDriver driver, CoverageMatrix matrix,
                             String scenario, String step, Runnable check) {
        try {
            check.run();
            matrix.record(scenario, driver.id(), CoverageMatrix.Status.PASS, step);
        } catch (AssertionError ex) {
            matrix.record(scenario, driver.id(), CoverageMatrix.Status.FAIL,
                    step + " -> " + ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            matrix.record(scenario, driver.id(), CoverageMatrix.Status.FAIL,
                    step + " -> " + ex);
            throw new AssertionError(step + " 执行异常: " + ex, ex);
        }
    }

    /**
     * 记录一个能力跳过。
     */
    public static void skip(RecordDriver driver, CoverageMatrix matrix,
                            String scenario, String step, String reason) {
        matrix.record(scenario, driver.id(), CoverageMatrix.Status.SKIP, step + " -> " + reason);
    }

    /**
     * 断言为真。
     */
    public static void isTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 断言相等（字符串化，容忍数值类型差异）。
     */
    public static void equals(Object expected, Object actual, String message) {
        String a = expected == null ? null : Objects.toString(expected, null);
        String b = actual == null ? null : Objects.toString(actual, null);
        if (!Objects.equals(a, b)) {
            throw new AssertionError(message + "，期望=" + a + " 实际=" + b);
        }
    }

    /**
     * 忽略大小写断言字符串相等。
     */
    public static void equalsIgnoreCase(String expected, Object actual, String message) {
        String b = actual == null ? null : Objects.toString(actual, null);
        if (expected == null ? b != null : !expected.equalsIgnoreCase(b)) {
            throw new AssertionError(message + "，期望=" + expected + " 实际=" + b);
        }
    }

    /**
     * 断言布尔语义相等（兼容 TRUE/FALSE 与 1/0 两种回读格式）。
     */
    public static void equalsBoolean(boolean expected, Object actual, String message) {
        String value = actual == null ? null : Objects.toString(actual, null).trim();
        boolean parsed;
        if ("1".equals(value) || "true".equalsIgnoreCase(value) || "t".equalsIgnoreCase(value)) {
            parsed = true;
        } else if ("0".equals(value) || "false".equalsIgnoreCase(value) || "f".equalsIgnoreCase(value)) {
            parsed = false;
        } else {
            throw new AssertionError(message + "，无法解析布尔值: " + value);
        }
        if (parsed != expected) {
            throw new AssertionError(message + "，期望=" + expected + " 实际=" + value);
        }
    }

    /**
     * 断言数值相等。
     *
     * <p>不同方言的 DECIMAL/NUMERIC 回读字符串精度可能不同（如 99.75 与 99.7500），
     * 数值比较只校验语义值，避免被显示格式误导。</p>
     */
    public static void equalsNumber(Object expected, Object actual, String message) {
        if (expected == null || actual == null) {
            throw new AssertionError(message + "，期望=" + expected + " 实际=" + actual);
        }
        BigDecimal left;
        BigDecimal right;
        try {
            left = new BigDecimal(Objects.toString(expected));
            right = new BigDecimal(Objects.toString(actual));
        } catch (NumberFormatException ex) {
            throw new AssertionError(message + "，非数值：期望=" + expected + " 实际=" + actual, ex);
        }
        if (left.compareTo(right) != 0) {
            throw new AssertionError(message + "，期望=" + left.toPlainString()
                    + " 实际=" + right.toPlainString());
        }
    }

    /**
     * 断言执行抛出异常（用于 NOT NULL / 重复主键等失败场景）。
     */
    public static void rejects(Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable ex) {
            return;
        }
        throw new AssertionError(message);
    }
}
