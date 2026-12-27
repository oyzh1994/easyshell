package cn.oyzh.easyshell.wsl;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellProtocolDriverGuard;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;
import com.pty4j.PtyProcess;
import com.pty4j.PtyProcessBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * WSL 连接测试工具。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslConnectUtil {

    /**
     * 探针命令；输入中不直接出现成功标记，避免把终端回显误判为执行成功。
     */
    private static final String PROBE_COMMAND = "printf '___EASYSHELL_WSL_%s___\\n' OK\r";

    /**
     * 探针输出标记
     */
    private static final String PROBE_TOKEN = "___EASYSHELL_WSL_OK___";

    /**
     * 默认超时（毫秒）
     */
    private static final int DEFAULT_TIMEOUT = 15_000;

    /**
     * 私有构造，禁止实例化
     */
    private ShellWslConnectUtil() {
    }

    /**
     * 测试 WSL 连接。
     *
     * <p>由调用方负责遮罩与线程调度，需在后台线程执行。</p>
     *
     * @param adapter 页面
     * @param connect 连接信息
     * @param timeout 超时（毫秒）
     */
    public static void testConnect(StageAdapter adapter, ShellConnect connect, int timeout) {
        if (!ShellProtocolDriverGuard.verifyBeforeTerminal()) {
            return;
        }
        try {
            verifyShell(connect, timeout);
            MessageBox.okToast(I18nHelper.connectSuccess(), adapter);
        } catch (Throwable ex) {
            JulLog.warn("test WSL connection failed", ex);
            MessageBox.warn(I18nHelper.connectFail() + "\n" + ex.getMessage(), adapter);
        }
    }

    /**
     * 真实启动 wsl.exe 并等待 shell 执行探针命令；失败时抛出带原因的异常。
     *
     * @param connect 连接信息
     * @param timeout 超时（毫秒）
     * @throws IOException 连接或探测失败
     */
    public static void verifyShell(ShellConnect connect, int timeout) throws IOException {
        String[] command = ShellWslCommand.buildCommand(connect);
        Map<String, String> env = new HashMap<>(System.getenv());
        String termType = connect.getTermType();
        env.put("TERM", termType == null || termType.isBlank() ? "xterm-256color" : termType);
        String charset = connect.getCharset();
        if (charset != null && !charset.isBlank()) {
            env.put("LANG", "en_US." + charset);
        }
        // 强制 wsl.exe 以 UTF-8 输出，避免本地化错误信息编码混用
        env.put("WSL_UTF8", "1");
        PtyProcess started;
        try {
            started = startProbeProcess(command, env, OSUtil.isWindows());
        } catch (IOException ex) {
            String message = ex.getMessage();
            // 某些无控制台/旧版 Windows 环境无法创建 ConPTY，探针命令不依赖伪终端，回退到管道模式
            if (!OSUtil.isWindows() || message == null || !message.contains("CreatePseudoConsole")) {
                throw ex;
            }
            JulLog.debug("WSL ConPTY unavailable, fallback to pipe mode", ex);
            started = startProbeProcess(command, env, false);
        }
        final PtyProcess process = started;
        StringBuilder output = new StringBuilder();
        CountDownLatch done = new CountDownLatch(1);
        Thread reader = new Thread(() -> {
            byte[] buffer = new byte[4096];
            try (InputStream in = process.getInputStream()) {
                int len;
                while ((len = in.read(buffer)) > 0) {
                    synchronized (output) {
                        output.append(new String(buffer, 0, len, StandardCharsets.UTF_8));
                    }
                    if (output.indexOf(PROBE_TOKEN) >= 0) {
                        break;
                    }
                }
            } catch (IOException ex) {
                JulLog.debug("WSL probe stream closed", ex);
            } finally {
                done.countDown();
            }
        }, "wsl-connect-probe");
        reader.setDaemon(true);
        reader.start();
        try {
            OutputStream out = process.getOutputStream();
            out.write(PROBE_COMMAND.getBytes(StandardCharsets.UTF_8));
            out.flush();
            int waitMs = timeout > 0 ? timeout : DEFAULT_TIMEOUT;
            done.await(waitMs, TimeUnit.MILLISECONDS);
            String text;
            synchronized (output) {
                text = output.toString();
            }
            if (text.contains(PROBE_TOKEN)) {
                return;
            }
            if (!process.isAlive()) {
                throw new IOException(describeFailure(text));
            }
            throw new IOException("WSL shell did not respond within " + waitMs + " ms");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("WSL connection test was interrupted", ex);
        } finally {
            process.destroy();
        }
    }

    /**
     * 启动 WSL 探针进程
     *
     * @param command 命令
     * @param env 环境变量
     * @param useWinConPty 是否使用 Windows ConPTY
     * @return 进程
     * @throws IOException 异常
     */
    private static PtyProcess startProbeProcess(String[] command, Map<String, String> env, boolean useWinConPty) throws IOException {
        return new PtyProcessBuilder()
                .setDirectory(Path.of(".").toAbsolutePath().normalize().toString())
                .setInitialColumns(80)
                .setInitialRows(24)
                .setCommand(command)
                .setEnvironment(env)
                .setConsole(false)
                .setCygwin(false)
                .setUseWinConPty(useWinConPty)
                .setRedirectErrorStream(false)
                .setWindowsAnsiColorEnabled(true)
                .start();
    }

    /**
     * 从进程输出中提取失败原因；优先提取 WSL 错误码，避免本地化描述编码乱码。
     *
     * @param text 进程输出
     * @return 失败原因
     */
    private static String describeFailure(String text) {
        String cleaned = text.replaceAll("\\u001B\\[[;?0-9]*[A-Za-z]", "")
                .replace("\r", "\n");
        Matcher errorCode = Pattern.compile("Wsl/[A-Za-z0-9_./-]+|0x[0-9a-fA-F]{8}").matcher(cleaned);
        if (errorCode.find()) {
            return errorCode.group();
        }
        String[] lines = cleaned.split("\n");
        String detail = "";
        for (String line : lines) {
            String value = line.replace("\uFFFD", "").trim();
            if (value.isEmpty() || value.startsWith("printf ") || value.contains(PROBE_COMMAND.trim())) {
                continue;
            }
            if (value.contains("Error") || value.contains("error")
                    || value.contains("not found") || value.contains("failed")) {
                detail = value;
                break;
            }
            if (detail.isEmpty()) {
                detail = value;
            }
        }
        return detail.isEmpty() ? "WSL process exited before shell was ready" : detail;
    }
}
