package cn.oyzh.easyshell.wsl;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * WSL 命令执行器。
 *
 * <p>每次调用以独立的 wsl.exe 进程在指定发行版中执行命令，
 * 可靠获取输出、退出码和命令结束状态。</p>
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslCommandExecutor implements AutoCloseable {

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
     * 运行中的进程
     */
    private final Set<Process> processes = ConcurrentHashMap.newKeySet();

    /**
     * 是否已关闭
     */
    private volatile boolean closed;

    /**
     * 构造ShellWslCommandExecutor实例
     *
     * @param connect 连接配置
     */
    public ShellWslCommandExecutor(ShellConnect connect) {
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
     * @param command 命令
     * @return 处理结果
     */
    public CommandResult execute(String command) {
        return this.execute(command, null, DEFAULT_TIMEOUT_SECONDS);
    }

    /**
     * 执行命令
     *
     * @param command          命令
     * @param workingDirectory 工作目录，空白时使用连接配置
     * @param timeoutSeconds   超时秒数
     * @return 处理结果
     */
    public CommandResult execute(String command, String workingDirectory, long timeoutSeconds) {
        if (this.closed) {
            return CommandResult.failure(command, "WSL command executor is closed.");
        }
        if (this.connect == null) {
            return CommandResult.failure(command, "WSL connection is unavailable.");
        }
        if (StringUtil.isBlank(command)) {
            return CommandResult.failure(command, "Command is required.");
        }
        Path executable = ShellWslCommand.executable();
        if (executable == null) {
            return CommandResult.failure(command, "wsl.exe was not found; install Windows Subsystem for Linux first");
        }
        String workingDir = StringUtil.isBlank(workingDirectory)
                ? ShellWslOptions.getWorkingDir(this.connect)
                : workingDirectory;
        List<String> commandLine = new ArrayList<>();
        try {
            commandLine.addAll(List.of(ShellWslCommand.buildArguments(executable, this.connect, workingDir)));
        } catch (Exception ex) {
            String message = ex.getMessage();
            return CommandResult.failure(command, StringUtil.isBlank(message)
                    ? "Invalid WSL command arguments" : message);
        }
        commandLine.add("sh");
        commandLine.add("-lc");
        commandLine.add(command);
        Process process;
        try {
            ProcessBuilder builder = new ProcessBuilder(commandLine)
                    .directory(Path.of(System.getProperty("user.dir")).toFile())
                    .redirectErrorStream(false);
            // 强制 wsl.exe 以 UTF-8 输出，避免混用 UTF-16LE 与本地代码页导致输出乱码
            builder.environment().put("WSL_UTF8", "1");
            process = builder.start();
        } catch (IOException ex) {
            return CommandResult.failure(command, "Failed to start WSL command: " + ex.getMessage());
        }
        this.processes.add(process);
        LimitedByteCollector stdout = new LimitedByteCollector();
        LimitedByteCollector stderr = new LimitedByteCollector();
        Thread stdoutReader = this.startReader(process.getInputStream(), stdout);
        Thread stderrReader = this.startReader(process.getErrorStream(), stderr);
        try {
            process.getOutputStream().close();
        } catch (IOException ignored) {
        }
        boolean timedOut = false;
        boolean interrupted = false;
        try {
            if (!process.waitFor(this.normalizeTimeout(timeoutSeconds), TimeUnit.SECONDS)) {
                timedOut = true;
                this.destroy(process);
                this.waitAfterDestroy(process);
            }
        } catch (InterruptedException ex) {
            interrupted = true;
            this.destroy(process);
            this.waitAfterDestroy(process);
            Thread.currentThread().interrupt();
        } finally {
            this.finishReaders(process, stdoutReader, stderrReader);
            this.processes.remove(process);
        }
        int exitCode = this.exitCode(process);
        return new CommandResult(command, exitCode, stdout.text(), stderr.text(), timedOut, interrupted);
    }

    /**
     * 获取WSL环境信息
     *
     * @return 结果映射
     */
    public Map<String, String> environment() {
        return environment(this.connect);
    }

    /**
     * 获取WSL环境信息
     *
     * @param connect 连接配置
     * @return 结果映射
     */
    public static Map<String, String> environment(ShellConnect connect) {
        Map<String, String> environment = new LinkedHashMap<>();
        environment.put("hostOs", System.getProperty("os.name") + " " + System.getProperty("os.version"));
        String distribution = connect == null ? null : connect.getHost();
        environment.put("distribution", StringUtil.isBlank(distribution)
                ? "(default distribution)" : distribution.trim());
        String user = connect == null ? null : connect.getUser();
        environment.put("user", StringUtil.isBlank(user) ? "(distribution default user)" : user.trim());
        String workingDir = ShellWslCommand.normalizeWorkingDirectory(
                connect == null ? null : ShellWslOptions.getWorkingDir(connect));
        environment.put("workingDirectory", StringUtil.isBlank(workingDir)
                ? "(distribution default)" : workingDir);
        Path executable = ShellWslCommand.executable();
        environment.put("wslExecutable", executable == null ? "(unavailable)" : executable.toString());
        environment.put("maxCommandTimeoutSeconds", String.valueOf(MAX_TIMEOUT_SECONDS));
        return environment;
    }

    /**
     * 规范化超时秒数
     *
     * @param timeoutSeconds 超时秒数
     * @return 处理结果
     */
    private long normalizeTimeout(long timeoutSeconds) {
        if (timeoutSeconds <= 0) {
            return DEFAULT_TIMEOUT_SECONDS;
        }
        return Math.min(timeoutSeconds, MAX_TIMEOUT_SECONDS);
    }

    /**
     * 启动读取器
     *
     * @param inputStream 输入流
     * @param collector   收集器
     * @return 读取器线程
     */
    private Thread startReader(InputStream inputStream, LimitedByteCollector collector) {
        return Thread.ofVirtual().name("wsl-tool-output").start(() -> {
            byte[] buffer = new byte[4096];
            try (InputStream in = inputStream) {
                int length;
                while ((length = in.read(buffer)) != -1) {
                    collector.append(buffer, length);
                }
            } catch (IOException ignored) {
            }
        });
    }

    /**
     * 结束读取器
     *
     * @param process      进程
     * @param stdoutReader stdout读取器
     * @param stderrReader stderr读取器
     */
    private void finishReaders(Process process, Thread stdoutReader, Thread stderrReader) {
        this.joinReader(stdoutReader);
        this.joinReader(stderrReader);
        if (stdoutReader.isAlive() || stderrReader.isAlive()) {
            this.closeQuietly(process.getInputStream());
            this.closeQuietly(process.getErrorStream());
            this.joinReader(stdoutReader);
            this.joinReader(stderrReader);
        }
        if (stdoutReader.isAlive()) {
            stdoutReader.interrupt();
        }
        if (stderrReader.isAlive()) {
            stderrReader.interrupt();
        }
    }

    /**
     * 拼接读取器
     *
     * @param reader 读取器
     */
    private void joinReader(Thread reader) {
        try {
            reader.join(2000);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 关闭输入流
     *
     * @param inputStream 输入流
     */
    private void closeQuietly(InputStream inputStream) {
        try {
            inputStream.close();
        } catch (IOException ignored) {
        }
    }

    /**
     * 等待进程退出
     *
     * @param process 进程
     */
    private void waitAfterDestroy(Process process) {
        try {
            process.waitFor(2, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
    }

    /**
     * 获取退出码
     *
     * @param process 进程
     * @return 处理结果
     */
    private int exitCode(Process process) {
        if (process.isAlive()) {
            return -1;
        }
        try {
            return process.exitValue();
        } catch (IllegalThreadStateException ex) {
            return -1;
        }
    }

    /**
     * 销毁进程
     *
     * @param process 进程
     */
    private void destroy(Process process) {
        process.descendants().forEach(handle -> {
            try {
                handle.destroyForcibly();
            } catch (Exception ignored) {
            }
        });
        process.destroyForcibly();
    }

    @Override
    public void close() {
        this.closed = true;
        for (Process process : this.processes) {
            this.destroy(process);
        }
        this.processes.clear();
    }

    /**
     * WSL 命令执行结果
     *
     * @param command     命令
     * @param exitCode    退出码
     * @param stdout      标准输出
     * @param stderr      标准错误
     * @param timedOut    是否超时
     * @param interrupted 是否中断
     */
    public record CommandResult(String command, int exitCode, String stdout, String stderr,
                                boolean timedOut, boolean interrupted) {

        /**
         * 构造失败结果
         *
         * @param command 命令
         * @param message 消息
         * @return 处理结果
         */
        public static CommandResult failure(String command, String message) {
            return new CommandResult(command, -1, "", message, false, false);
        }

        /**
         * 格式化
         *
         * @return 结果字符串
         */
        public String format() {
            StringBuilder result = new StringBuilder(256);
            result.append("exitCode: ").append(this.exitCode).append('\n');
            if (this.timedOut) {
                result.append("timedOut: true\n");
            }
            if (this.interrupted) {
                result.append("interrupted: true\n");
            }
            appendSection(result, "STDOUT", this.stdout);
            appendSection(result, "STDERR", this.stderr);
            return result.toString();
        }

        /**
         * 追加输出段
         *
         * @param result  结果
         * @param name    名称
         * @param content 内容
         */
        private static void appendSection(StringBuilder result, String name, String content) {
            result.append(name).append(":\n");
            if (StringUtil.isEmpty(content)) {
                result.append("(empty)\n");
            } else {
                result.append(content);
                if (!content.endsWith("\n")) {
                    result.append('\n');
                }
            }
        }
    }

    /**
     * 限制输出大小的字节收集器
     */
    private static final class LimitedByteCollector {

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
        synchronized void append(byte[] data, int length) {
            int remaining = MAX_OUTPUT_BYTES - this.buffer.size();
            if (remaining > 0) {
                this.buffer.write(data, 0, Math.min(length, remaining));
            }
            if (length > remaining) {
                this.truncated = true;
            }
        }

        /**
         * 获取文本
         *
         * @return 结果字符串
         */
        synchronized String text() {
            String text = ShellWslCommand.decodeOutput(this.buffer.toByteArray());
            return this.truncated ? text + "\n... (output truncated)" : text;
        }
    }
}
