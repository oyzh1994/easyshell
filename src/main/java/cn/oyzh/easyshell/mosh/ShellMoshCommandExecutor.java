package cn.oyzh.easyshell.mosh;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.ssh.ShellSSHClient;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mosh 命令执行器。
 *
 * <p>Mosh 自身只提供终端渲染与按键通道，命令执行复用连接配置中的 SSH 凭据，
 * 每次新建独立的 SSH 连接通过 exec 通道执行命令，不读取、不写入当前 Mosh 终端的输入输出。</p>
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellMoshCommandExecutor implements AutoCloseable {

    /**
     * 默认超时秒数
     */
    public static final long DEFAULT_TIMEOUT_SECONDS = 120;

    /**
     * 最大超时秒数
     */
    public static final long MAX_TIMEOUT_SECONDS = 600;

    /**
     * 输出最大字符数
     */
    public static final int MAX_OUTPUT_LENGTH = 128 * 1024;

    /**
     * 连接配置
     */
    private final ShellConnect connect;

    /**
     * 运行中的 SSH 客户端
     */
    private final Set<ShellSSHClient> clients = ConcurrentHashMap.newKeySet();

    /**
     * 是否已关闭
     */
    private volatile boolean closed;

    /**
     * 构造ShellMoshCommandExecutor实例
     *
     * @param connect 连接配置
     */
    public ShellMoshCommandExecutor(ShellConnect connect) {
        this.connect = connect;
    }

    /**
     * 获取连接配置
     *
     * @return 连接配置
     */
    public ShellConnect getConnect() {
        return this.connect;
    }

    /**
     * 是否具备独立 SSH 命令执行条件
     *
     * @param connect 连接配置
     * @return 具备返回 true
     */
    public static boolean isExecAvailable(ShellConnect connect) {
        if (connect == null) {
            return false;
        }
        if (StringUtil.isBlank(connect.hostIp()) || StringUtil.isBlank(connect.getUser())) {
            return false;
        }
        if (connect.isPasswordAuth()) {
            return StringUtil.isNotBlank(connect.getPassword());
        }
        if (connect.isCertificateAuth()) {
            return StringUtil.isNotBlank(connect.getCertificate());
        }
        if (connect.isSSHAgentAuth()) {
            return true;
        }
        if (connect.isManagerAuth()) {
            return StringUtil.isNotBlank(connect.getKeyId());
        }
        return false;
    }

    /**
     * 执行命令
     *
     * @param command        命令
     * @param timeoutSeconds 超时秒数
     * @return 执行结果
     */
    public CommandResult execute(String command, long timeoutSeconds) {
        if (this.closed) {
            return CommandResult.failure("Mosh command executor is closed.");
        }
        if (this.connect == null) {
            return CommandResult.failure("Mosh connection is unavailable.");
        }
        if (StringUtil.isBlank(command)) {
            return CommandResult.failure("Command is required.");
        }
        if (!isExecAvailable(this.connect)) {
            return CommandResult.failure("Mosh SSH exec is unavailable: this connection has no SSH credentials; "
                    + "configure SSH user authentication to execute commands");
        }
        long timeout = normalizeTimeout(timeoutSeconds);
        int timeoutMs = toTimeoutMillis(timeout);
        ShellSSHClient sshClient = new ShellSSHClient(this.connect);
        // 工具执行不弹出交互确认：未知主机密钥或二次验证直接失败，要求先通过终端完成确认
        sshClient.setHostKeyConfirmCallback(message -> Boolean.FALSE);
        sshClient.setVerificationCodeSupplier(() -> null);
        this.clients.add(sshClient);
        try {
            sshClient.start(this.connectTimeoutMillis());
            if (!sshClient.isConnected()) {
                return CommandResult.failure("Mosh SSH exec connection failed: unable to connect to "
                        + this.connect.hostIp());
            }
            String output = sshClient.exec(command, timeoutMs);
            if (output == null) {
                return CommandResult.failure("Mosh SSH exec failed: no output was returned");
            }
            boolean truncated = false;
            if (output.length() > MAX_OUTPUT_LENGTH) {
                output = output.substring(0, MAX_OUTPUT_LENGTH);
                truncated = true;
            }
            return new CommandResult(output, null, truncated);
        } catch (Exception ex) {
            return CommandResult.failure(failureMessage(ex));
        } finally {
            this.clients.remove(sshClient);
            try {
                sshClient.close();
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 格式化失败信息
     *
     * @param ex 异常
     * @return 失败信息
     */
    private static String failureMessage(Exception ex) {
        Throwable cause = ex;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        if (StringUtil.isBlank(message)) {
            message = cause.getClass().getSimpleName();
        }
        if (StringUtil.containsIgnoreCase(message, "reject HostKey")
                || StringUtil.containsIgnoreCase(message, "HostKey has been changed")
                || StringUtil.containsIgnoreCase(message, "UnknownHostKey")) {
            return "Mosh SSH exec failed: SSH host key is not trusted or has changed; "
                    + "connect once through the Mosh/SSH terminal to verify it first";
        }
        return "Mosh command failed: " + message;
    }

    /**
     * 获取连接超时毫秒数
     *
     * @return 连接超时毫秒数
     */
    private int connectTimeoutMillis() {
        Integer timeout = this.connect == null ? null : this.connect.getConnectTimeOut();
        if (timeout == null || timeout <= 0) {
            return 10000;
        }
        return (int) Math.min((long) timeout * 1000L, Integer.MAX_VALUE);
    }

    /**
     * 规范化超时秒数
     *
     * @param timeoutSeconds 超时秒数
     * @return 处理结果
     */
    private static long normalizeTimeout(long timeoutSeconds) {
        if (timeoutSeconds <= 0) {
            return DEFAULT_TIMEOUT_SECONDS;
        }
        return Math.min(timeoutSeconds, MAX_TIMEOUT_SECONDS);
    }

    /**
     * 转换超时毫秒数
     *
     * @param timeoutSeconds 超时秒数
     * @return 超时毫秒数
     */
    private static int toTimeoutMillis(long timeoutSeconds) {
        return (int) Math.min(timeoutSeconds * 1000L, Integer.MAX_VALUE);
    }

    @Override
    public void close() {
        this.closed = true;
        for (ShellSSHClient client : this.clients) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
        this.clients.clear();
    }

    /**
     * Mosh 命令执行结果
     *
     * @param output    命令输出
     * @param error     失败信息
     * @param truncated 输出是否截断
     */
    public record CommandResult(String output, String error, boolean truncated) {

        /**
         * 构造失败结果
         *
         * @param error 失败信息
         * @return 处理结果
         */
        public static CommandResult failure(String error) {
            return new CommandResult("", error, false);
        }

        /**
         * 格式化
         *
         * @return 结果字符串
         */
        public String format() {
            StringBuilder result = new StringBuilder(256);
            if (StringUtil.isNotBlank(this.error)) {
                result.append("error: ").append(this.error).append('\n');
            }
            if (this.truncated) {
                result.append("outputTruncated: true\n");
            }
            result.append("OUTPUT:\n");
            if (StringUtil.isEmpty(this.output)) {
                result.append("(empty)\n");
            } else {
                result.append(this.output);
                if (!this.output.endsWith("\n")) {
                    result.append('\n');
                }
            }
            return result.toString();
        }
    }
}
