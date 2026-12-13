package cn.oyzh.easyshell.qa.term;

import cn.oyzh.easyshell.qa.CoverageMatrix;

import java.util.Arrays;
import java.util.Objects;

/**
 * 终端协议场景断言辅助：统一「断言 → 矩阵单元格」的记录方式。
 *
 * <p>每个断言点都通过 {@link #check} 包裹：成功记 PASS，失败记 FAIL 并抛出
 * {@link AssertionError}；协议不支持记 SKIP。这样矩阵始终反映真实执行情况。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class TermAssert {

    private TermAssert() {
    }

    /**
     * 可抛异常的断言体。
     */
    @FunctionalInterface
    public interface CheckBody {
        void run() throws Exception;
    }

    /**
     * 断言并记录到矩阵。
     */
    public static void check(TermDriver driver, CoverageMatrix matrix,
                             String scenario, String step, CheckBody body) {
        try {
            body.run();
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
     * 记录一个跳过单元格。
     */
    public static void skip(TermDriver driver, CoverageMatrix matrix,
                            String scenario, String step, String reason) {
        matrix.record(scenario, driver.id(), CoverageMatrix.Status.SKIP, step + " -> " + reason);
    }

    /**
     * 断言条件为真。
     */
    public static void isTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 断言两值相等（字符串化比较，容忍数值类型差异）。
     */
    public static void equals(Object expected, Object actual, String message) {
        String a = expected == null ? null : Objects.toString(expected, null);
        String b = actual == null ? null : Objects.toString(actual, null);
        if (!Objects.equals(a, b)) {
            throw new AssertionError(message + "，期望=" + a + " 实际=" + b);
        }
    }

    /**
     * 断言字节数组相等。
     */
    public static void arrayEquals(byte[] expected, byte[] actual, String message) {
        if (!Arrays.equals(expected, actual)) {
            throw new AssertionError(message + "，期望=" + Arrays.toString(expected)
                    + " 实际=" + Arrays.toString(actual));
        }
    }
}
