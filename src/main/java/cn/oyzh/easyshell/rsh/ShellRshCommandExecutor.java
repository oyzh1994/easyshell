package cn.oyzh.easyshell.rsh;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.util.ShellProxyUtil;
import org.apache.commons.net.bsd.RCommandClient;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.nio.charset.Charset;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rsh 命令执行器。
 *
 * <p>每次调用都新建独立的 Rsh 连接执行单条非交互命令，读取输出后关闭连接，
 * 不读取、不写入当前 Rsh 终端标签页的输入输出流。</p>
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellRshCommandExecutor implements AutoCloseable {

    /**
     * 默认超时秒数
     */
    public static final long DEFAULT_TIMEOUT_SECONDS = 120;

    /**
     * 最大超时秒数
     */
    public static final long MAX_TIMEOUT_SECONDS = 600;

    /**
     * 单路输出最大字节数
     */
    public static final int MAX_OUTPUT_BYTES = 128 * 1024;

    /**
     * 连接配置
     */
    private final ShellConnect connect;

    /**
     * 运行中的客户端
     */
    private final Set<RCommandClient> clients = ConcurrentHashMap.newKeySet();

    /**
     * 是否已关闭
     */
    private volatile boolean closed;

    /**
     * 构造ShellRshCommandExecutor实例
     *
     * @param connect 连接配置
     */
    public ShellRshCommandExecutor(ShellConnect connect) {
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
     * 执行命令
     *
     * @param command        命令
     * @param timeoutSeconds 超时秒数
     * @return 执行结果
     */
    public CommandResult execute(String command, long timeoutSeconds) {
        if (this.closed) {
            return CommandResult.failure("Rsh command executor is closed.");
        }
        if (this.connect == null) {
            return CommandResult.failure("Rsh connection is unavailable.");
        }
        if (StringUtil.isBlank(command)) {
            return CommandResult.failure("Command is required.");
        }
        String host = this.connect.hostIp();
        int port = this.connect.hostPort();
        if (StringUtil.isBlank(host)) {
            return CommandResult.failure("Rsh host is not configured.");
        }
        if (port <= 0) {
            return CommandResult.failure("Rsh port is not configured.");
        }
        String user = this.connect.getUser();
        if (StringUtil.isBlank(user)) {
            return CommandResult.failure("Rsh user is not configured.");
        }
        long timeout = normalizeTimeout(timeoutSeconds);
        int timeoutMs = toTimeoutMillis(timeout);
        Charset charset = this.charset();
        RCommandClient client = null;
        try {
            client = this.newClient();
            client.setCharset(charset);
            if (this.connect.isEnableProxy()) {
                client.setProxy(ShellProxyUtil.initProxy1(this.connect.getProxyConfig()));
            }
            client.setConnectTimeout(this.connectTimeoutMillis());
            this.clients.add(client);
            client.connect(host, port);
            client.setSoTimeout(timeoutMs);
            client.rcommand(user, user, command);
            InputStream inputStream = client.getInputStream();
            if (inputStream == null) {
                return CommandResult.failure("Rsh output stream is unavailable.");
            }
            OutputCollector collector = new OutputCollector();
            long deadline = System.currentTimeMillis() + timeoutMs;
            byte[] buffer = new byte[4096];
            boolean timedOut = false;
            while (true) {
                long remaining = deadline - System.currentTimeMillis();
                if (remaining <= 0) {
                    timedOut = true;
                    break;
                }
                client.setSoTimeout((int) Math.max(1, Math.min(remaining, Integer.MAX_VALUE)));
                try {
                    int length = inputStream.read(buffer);
                    if (length == -1) {
                        break;
                    }
                    collector.append(buffer, length);
                    if (collector.isTruncated()) {
                        break;
                    }
                } catch (SocketTimeoutException ex) {
                    timedOut = true;
                    break;
                }
            }
            return new CommandResult(collector.text(charset), null, timedOut, collector.isTruncated());
        } catch (SocketTimeoutException ex) {
            return new CommandResult("", "Rsh command timed out after " + timeout + " seconds.",
                    true, false);
        } catch (Exception ex) {
            String message = ex.getMessage();
            return CommandResult.failure("Rsh command failed: "
                    + (StringUtil.isBlank(message) ? ex.getClass().getSimpleName() : message));
        } finally {
            if (client != null) {
                this.clients.remove(client);
                try {
                    client.disconnect();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 创建客户端。
     *
     * <p>与现有 Rsh 连接一致：非标准端口使用修正版客户端，避免本地源端口回连受限。</p>
     *
     * @return 客户端
     */
    protected RCommandClient newClient() {
        if (this.connect != null && this.connect.hostPort() >= 1024) {
            return new PatchedRCommandClient();
        }
        return new RCommandClient();
    }

    /**
     * 获取字符集
     *
     * @return 字符集
     */
    private Charset charset() {
        String charset = this.connect == null ? null : this.connect.getCharset();
        if (StringUtil.isBlank(charset)) {
            return Charset.defaultCharset();
        }
        try {
            return Charset.forName(charset.trim());
        } catch (Exception ex) {
            return Charset.defaultCharset();
        }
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
        for (RCommandClient client : this.clients) {
            try {
                client.disconnect();
            } catch (Exception ignored) {
            }
        }
        this.clients.clear();
    }

    /**
     * Rsh 命令执行结果
     *
     * @param output    命令输出（未启用独立错误端口时包含标准错误）
     * @param error     失败信息
     * @param timedOut  是否超时
     * @param truncated 输出是否截断
     */
    public record CommandResult(String output, String error, boolean timedOut, boolean truncated) {

        /**
         * 构造失败结果
         *
         * @param error 失败信息
         * @return 处理结果
         */
        public static CommandResult failure(String error) {
            return new CommandResult("", error, false, false);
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
            if (this.timedOut) {
                result.append("timedOut: true\n");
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

    /**
     * 限制输出大小的字节收集器
     */
    private static final class OutputCollector {

        /**
         * 缓冲区
         */
        private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        /**
         * 是否已截断
         */
        private boolean truncated;

        /**
         * 追加字节
         *
         * @param data   数据
         * @param length 长度
         */
        void append(byte[] data, int length) {
            int remaining = MAX_OUTPUT_BYTES - this.buffer.size();
            if (remaining > 0) {
                this.buffer.write(data, 0, Math.min(length, remaining));
            }
            if (length > remaining) {
                this.truncated = true;
            }
        }

        /**
         * 是否已截断
         *
         * @return 是否已截断
         */
        boolean isTruncated() {
            return this.truncated;
        }

        /**
         * 获取文本
         *
         * @param charset 字符集
         * @return 结果字符串
         */
        String text(Charset charset) {
            String text = new String(this.buffer.toByteArray(), charset);
            return this.truncated ? text + "\n... (output truncated)" : text;
        }
    }
}
