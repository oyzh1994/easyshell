package cn.oyzh.easyshell.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;

import java.util.Locale;
import java.util.Set;

/**
 * IPMI 连接高级选项（加密套件、特权级别、消息超时、重试次数）。
 *
 * <p>选项保存在连接记录的 {@link ShellConnect#getExtras()} 扩展字段中，不新增连接表字段：
 * {@link #EXTRA_CIPHER_SUITE}（整数，默认 3）、{@link #EXTRA_PRIVILEGE}（PrivilegeLevel 枚举名，
 * 默认 Administrator）、{@link #EXTRA_RETRIES}（整数，默认 2）、
 * {@link #EXTRA_MESSAGE_TIMEOUT}（毫秒，默认 2000）。缺失或非法值回退默认值并限制在合法区间。</p>
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class ShellIpmiOptions {

    /**
     * 加密套件扩展键
     */
    public static final String EXTRA_CIPHER_SUITE = "ipmiCipherSuite";

    /**
     * 特权级别扩展键
     */
    public static final String EXTRA_PRIVILEGE = "ipmiPrivilege";

    /**
     * 重试次数扩展键
     */
    public static final String EXTRA_RETRIES = "ipmiRetries";

    /**
     * 消息超时（毫秒）扩展键
     */
    public static final String EXTRA_MESSAGE_TIMEOUT = "ipmiMessageTimeout";

    /**
     * 默认加密套件（RAKP-HMAC-SHA1 / AES-CBC-128 / HMAC-SHA1-96）
     */
    public static final int DEFAULT_CIPHER_SUITE = 3;

    /**
     * 默认特权级别
     */
    public static final PrivilegeLevel DEFAULT_PRIVILEGE = PrivilegeLevel.Administrator;

    /**
     * 默认消息重试次数
     */
    public static final int DEFAULT_RETRIES = 2;

    /**
     * 最小重试次数
     */
    public static final int MIN_RETRIES = 0;

    /**
     * 最大重试次数
     */
    public static final int MAX_RETRIES = 10;

    /**
     * 默认单条消息超时（毫秒）
     */
    public static final int DEFAULT_MESSAGE_TIMEOUT_MS = 2000;

    /**
     * 最小单条消息超时（毫秒）
     */
    public static final int MIN_MESSAGE_TIMEOUT_MS = 200;

    /**
     * 最大单条消息超时（毫秒）
     */
    public static final int MAX_MESSAGE_TIMEOUT_MS = 30000;

    /**
     * ipmi-java 支持的标准加密套件（2/3/7/8/11/12/16/17，其余因无完整性保护或 xRC4 不支持）
     */
    private static final Set<Integer> SUPPORTED_CIPHER_SUITES = Set.of(2, 3, 7, 8, 11, 12, 16, 17);

    /**
     * 私有构造
     */
    private ShellIpmiOptions() {
    }

    /**
     * 判断加密套件编号是否受支持
     *
     * @param id 套件编号
     * @return 受支持返回 true
     */
    public static boolean isSupportedCipherSuite(int id) {
        return SUPPORTED_CIPHER_SUITES.contains(id);
    }

    /**
     * 解析加密套件编号
     *
     * @param connect 连接
     * @return 加密套件编号，缺失或非法返回默认值 3
     */
    public static int getCipherSuite(ShellConnect connect) {
        Integer value = toInteger(connect == null ? null : connect.getExtra(EXTRA_CIPHER_SUITE));
        if (value == null || !isSupportedCipherSuite(value)) {
            return DEFAULT_CIPHER_SUITE;
        }
        return value;
    }

    /**
     * 写入加密套件编号
     *
     * @param connect 连接
     * @param id      套件编号
     */
    public static void setCipherSuite(ShellConnect connect, int id) {
        if (connect != null) {
            connect.putExtra(EXTRA_CIPHER_SUITE, id);
        }
    }

    /**
     * 解析特权级别
     *
     * @param connect 连接
     * @return 特权级别，缺失或非法返回默认 Administrator
     */
    public static PrivilegeLevel getPrivilege(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_PRIVILEGE);
        if (value == null) {
            return DEFAULT_PRIVILEGE;
        }
        String text = value.toString().trim().toUpperCase(Locale.ROOT);
        return switch (text) {
            case "ADMIN", "ADMINISTRATOR" -> PrivilegeLevel.Administrator;
            case "OPERATOR" -> PrivilegeLevel.Operator;
            case "USER" -> PrivilegeLevel.User;
            default -> DEFAULT_PRIVILEGE;
        };
    }

    /**
     * 写入特权级别
     *
     * @param connect 连接
     * @param level   特权级别
     */
    public static void setPrivilege(ShellConnect connect, PrivilegeLevel level) {
        if (connect != null) {
            connect.putExtra(EXTRA_PRIVILEGE, (level == null ? DEFAULT_PRIVILEGE : level).name());
        }
    }

    /**
     * 解析重试次数
     *
     * @param connect 连接
     * @return 重试次数（0-10）
     */
    public static int getRetries(ShellConnect connect) {
        Integer value = toInteger(connect == null ? null : connect.getExtra(EXTRA_RETRIES));
        if (value == null) {
            return DEFAULT_RETRIES;
        }
        return Math.max(MIN_RETRIES, Math.min(MAX_RETRIES, value));
    }

    /**
     * 写入重试次数
     *
     * @param connect 连接
     * @param retries 重试次数
     */
    public static void setRetries(ShellConnect connect, int retries) {
        if (connect != null) {
            connect.putExtra(EXTRA_RETRIES, Math.max(MIN_RETRIES, Math.min(MAX_RETRIES, retries)));
        }
    }

    /**
     * 解析消息超时（毫秒）
     *
     * @param connect 连接
     * @return 消息超时毫秒（200-30000）
     */
    public static int getMessageTimeout(ShellConnect connect) {
        Integer value = toInteger(connect == null ? null : connect.getExtra(EXTRA_MESSAGE_TIMEOUT));
        if (value == null) {
            return DEFAULT_MESSAGE_TIMEOUT_MS;
        }
        return Math.max(MIN_MESSAGE_TIMEOUT_MS, Math.min(MAX_MESSAGE_TIMEOUT_MS, value));
    }

    /**
     * 写入消息超时（毫秒）
     *
     * @param connect 连接
     * @param ms      毫秒
     */
    public static void setMessageTimeout(ShellConnect connect, int ms) {
        if (connect != null) {
            connect.putExtra(EXTRA_MESSAGE_TIMEOUT,
                    Math.max(MIN_MESSAGE_TIMEOUT_MS, Math.min(MAX_MESSAGE_TIMEOUT_MS, ms)));
        }
    }

    /**
     * 一次性写入全部高级选项
     *
     * @param connect      连接
     * @param cipherSuite  加密套件
     * @param privilege    特权级别
     * @param retries      重试次数
     * @param messageTimeout 消息超时毫秒
     */
    public static void apply(ShellConnect connect, int cipherSuite, PrivilegeLevel privilege,
                             int retries, int messageTimeout) {
        setCipherSuite(connect, cipherSuite);
        setPrivilege(connect, privilege);
        setRetries(connect, retries);
        setMessageTimeout(connect, messageTimeout);
    }

    /**
     * 解析整数（兼容 JSON 数字与字符串）
     *
     * @param value 原始值
     * @return 整数，无法解析返回 null
     */
    private static Integer toInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(value.toString().trim());
            } catch (NumberFormatException ignore) {
                return null;
            }
        }
        return null;
    }
}
