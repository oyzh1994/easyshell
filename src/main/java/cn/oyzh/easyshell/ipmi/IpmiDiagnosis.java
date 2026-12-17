package cn.oyzh.easyshell.ipmi;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import org.metricshub.ipmi.client.IpmiAuthenticationException;
import org.metricshub.ipmi.client.IpmiConnectionException;
import org.metricshub.ipmi.client.IpmiTimeoutException;

import java.util.Locale;

/**
 * IPMI 连接失败诊断：将底层异常归类为认证失败、加密套件不匹配、超时、端口不可达或未知，
 * 供界面给出针对性的排查建议。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class IpmiDiagnosis {

    /**
     * 诊断类别
     */
    public enum Category {
        /**
         * 认证失败（用户名/密码错误、特权级别被拒绝）
         */
        AUTHENTICATION_FAILED,
        /**
         * 加密套件或 IPMI 2.0/RMCP+ 算法协商失败
         */
        CIPHER_SUITE_MISMATCH,
        /**
         * 连接或操作超时（BMC 未在超时窗口内响应）
         */
        TIMEOUT,
        /**
         * 主机/端口不可达（UDP 端口关闭或被过滤、地址无法解析）
         */
        PORT_UNREACHABLE,
        /**
         * 无法归类的其它失败
         */
        UNKNOWN
    }

    /**
     * 私有构造
     */
    private IpmiDiagnosis() {
    }

    /**
     * 对连接异常进行分类
     *
     * @param error 异常
     * @return 诊断类别
     */
    public static Category diagnose(Throwable error) {
        if (error == null) {
            return Category.UNKNOWN;
        }
        boolean authentication = false;
        boolean timeout = false;
        boolean connection = false;
        boolean cipherText = false;
        boolean unreachableText = false;
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof IpmiAuthenticationException) {
                authentication = true;
            }
            if (current instanceof IpmiTimeoutException) {
                timeout = true;
            }
            if (current instanceof IpmiConnectionException) {
                connection = true;
            }
            String className = current.getClass().getName().toLowerCase(Locale.ROOT);
            if (className.contains("portunreachable") || className.contains("connectexception")
                    || className.contains("unknownhost") || className.contains("noroutetohost")
                    || className.contains("sockettimeout")) {
                unreachableText = true;
            }
            String message = current.getMessage();
            if (message == null) {
                continue;
            }
            String text = message.toLowerCase(Locale.ROOT);
            if (text.contains("refused the login") || text.contains("authentication check failed")
                    || text.contains("could not set the session to the")) {
                authentication = true;
            }
            if (text.contains("cipher suite") || text.contains("authentication algorithm")
                    || text.contains("integrity algorithm") || text.contains("confidentiality algorithm")
                    || text.contains("ipmi 2.0") || text.contains("rmcp+")) {
                cipherText = true;
            }
            if (text.contains("no reply from") || text.contains("filtered") || text.contains("cannot connect")
                    || text.contains("unknown host") || text.contains("connection refused")
                    || text.contains("unreachable") || text.contains("no route")) {
                unreachableText = true;
            }
        }
        if (authentication) {
            return Category.AUTHENTICATION_FAILED;
        }
        if (cipherText) {
            return Category.CIPHER_SUITE_MISMATCH;
        }
        if (timeout) {
            return Category.TIMEOUT;
        }
        if (connection || unreachableText) {
            return Category.PORT_UNREACHABLE;
        }
        return Category.UNKNOWN;
    }

    /**
     * 获取异常的诊断排查建议
     *
     * @param error 异常
     * @return 排查建议
     */
    public static String advice(Throwable error) {
        return advice(diagnose(error));
    }

    /**
     * 获取诊断类别的排查建议
     *
     * @param category 诊断类别
     * @return 排查建议
     */
    public static String advice(Category category) {
        if (category == null) {
            return ShellI18nHelper.ipmiDiagnosisUnknown();
        }
        return switch (category) {
            case AUTHENTICATION_FAILED -> ShellI18nHelper.ipmiDiagnosisAuth();
            case CIPHER_SUITE_MISMATCH -> ShellI18nHelper.ipmiDiagnosisCipher();
            case TIMEOUT -> ShellI18nHelper.ipmiDiagnosisTimeout();
            case PORT_UNREACHABLE -> ShellI18nHelper.ipmiDiagnosisUnreachable();
            default -> ShellI18nHelper.ipmiDiagnosisUnknown();
        };
    }
}
