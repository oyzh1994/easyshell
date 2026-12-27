package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;

/**
 * 非 SQL 协议矩阵公共脚手架：连通性探测、断言包装与统一跳过。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public final class NoSqlSupport {

    private NoSqlSupport() {
    }

    /**
     * 断言并记录到矩阵，允许场景步骤抛出受检异常。
     */
    public static void checkThrows(String protocol, CoverageMatrix matrix,
                                   String scenario, String step, ScenarioAssert.ThrowingRunnable check) {
        ScenarioAssert.checkThrows(protocol, matrix, scenario, step, check);
    }

    /**
     * 断言并记录到矩阵（终端冒烟，无受检异常）。
     */
    public static void checkTerminal(String protocol, CoverageMatrix matrix,
                                     String scenario, String step, Runnable check) {
        ScenarioAssert.check(protocol, matrix, scenario, step, check);
    }

    /**
     * 断言两值相等（字符串化，容忍数值类型差异）。
     */
    public static void equals(Object expected, Object actual, String message) {
        ScenarioAssert.equals(expected, actual, message);
    }

    /**
     * 端点连通性探测（host:port，1 秒超时）。
     */
    public static boolean reachable(String hostPort) {
        String host;
        int port;
        try {
            int idx = hostPort.lastIndexOf(':');
            if (idx <= 0) {
                return false;
            }
            host = hostPort.substring(0, idx);
            port = Integer.parseInt(hostPort.substring(idx + 1));
        } catch (Exception ex) {
            return false;
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 对指定协议的全部场景记录跳过（连不上时显式 SKIP，绝不静默跳过）。
     */
    public static void skipAll(String protocol, CoverageMatrix matrix, String scenario, String reason) {
        ScenarioAssert.skip(protocol, matrix, scenario, "connection", reason);
    }

    /**
     * 随机键后缀。
     */
    public static String suffix() {
        return java.util.UUID.randomUUID().toString().substring(0, 8);
    }

    /**
     * 空值安全字符串化。
     */
    public static String str(Object value) {
        return Objects.toString(value, "");
    }
}
