package cn.oyzh.easyshell.wsl;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WSL 命令行工具：解析 wsl.exe 路径、探测已安装发行版并构造会话命令。
 *
 * <p>参考 Windows Terminal 的 profile 启动方式：以 wsl.exe 的 -d/-u/--cd 参数
 * 指定发行版、用户与起始目录，由 ConPTY 承载交互终端。wsl.exe 默认以 UTF-16LE
 * 输出管理命令结果，解析时按 BOM 或奇数位 NUL 特征自动识别编码。</p>
 *
 * @author oyzh
 * @since 2026-12-23
 */
public final class ShellWslCommand {

    /**
     * wsl.exe 文件名。
     */
    public static final String WSL_EXE = "wsl.exe";

    /**
     * 管理命令超时秒数。
     */
    private static final long LIST_TIMEOUT_SECONDS = 15;

    /**
     * Windows 盘符路径前缀，例如 C:\Users\name。
     */
    private static final Pattern WINDOWS_PATH = Pattern.compile("^([A-Za-z]):[\\\\/](.*)$");

    /**
     * 私有构造，禁止实例化。
     */
    private ShellWslCommand() {
    }

    /**
     * 解析 wsl.exe 绝对路径。
     *
     * <p>32 位进程在 WOW64 下访问 System32 会被重定向到 SysWOW64，
     * 因此优先尝试 Sysnative，再回退 System32。</p>
     *
     * @return 存在时返回 wsl.exe 路径，否则返回 null
     */
    public static Path executable() {
        if (!OSUtil.isWindows()) {
            return null;
        }
        String systemRoot = System.getenv("SystemRoot");
        if (StringUtil.isBlank(systemRoot)) {
            systemRoot = System.getenv("WINDIR");
        }
        if (StringUtil.isNotBlank(systemRoot)) {
            Path root = Path.of(systemRoot);
            boolean wow64 = System.getenv("PROCESSOR_ARCHITEW6432") != null
                    || "x86".equalsIgnoreCase(System.getProperty("os.arch"));
            if (wow64) {
                Path nativeExe = root.resolve("Sysnative").resolve(WSL_EXE);
                if (Files.isRegularFile(nativeExe)) {
                    return nativeExe;
                }
            }
            Path systemExe = root.resolve("System32").resolve(WSL_EXE);
            if (Files.isRegularFile(systemExe)) {
                return systemExe;
            }
        }
        return null;
    }

    /**
     * WSL 运行库是否可用。
     *
     * @return 可用返回 true
     */
    public static boolean isAvailable() {
        return executable() != null;
    }

    /**
     * 校验 WSL 运行库可用性，不可用时抛出英文异常。
     */
    public static void checkAvailable() {
        if (!OSUtil.isWindows()) {
            throw new IllegalStateException("WSL is only available on Windows");
        }
        if (executable() == null) {
            throw new IllegalStateException("wsl.exe was not found; install Windows Subsystem for Linux first");
        }
    }

    /**
     * 构造 WSL 会话启动命令。
     *
     * @param connect 连接配置
     * @return 命令行数组，首元素为 wsl.exe 路径
     */
    public static String[] buildCommand(ShellConnect connect) {
        checkAvailable();
        return buildArguments(executable(), connect);
    }

    /**
     * 按连接配置构造命令参数数组（纯函数，便于跨平台校验）。
     *
     * @param executable wsl.exe 路径
     * @param connect    连接配置
     * @return 命令行数组
     */
    public static String[] buildArguments(Path executable, ShellConnect connect) {
        return buildArguments(executable, connect, ShellWslOptions.getWorkingDir(connect));
    }

    /**
     * 按连接配置与指定工作目录构造命令参数数组。
     *
     * @param executable wsl.exe 路径
     * @param connect    连接配置
     * @param workingDir 工作目录，空白或 null 时不指定；Windows 路径会自动归一化为 /mnt 路径
     * @return 命令行数组
     */
    public static String[] buildArguments(Path executable, ShellConnect connect, String workingDir) {
        List<String> command = new ArrayList<>();
        command.add(executable.toString());
        String distribution = connect.getHost();
        if (StringUtil.isNotBlank(distribution)) {
            validateOptionValue(distribution, "distribution");
            command.add("-d");
            command.add(distribution.trim());
        }
        String user = connect.getUser();
        if (StringUtil.isNotBlank(user)) {
            validateOptionValue(user, "user");
            command.add("-u");
            command.add(user.trim());
        }
        String normalized = normalizeWorkingDirectory(workingDir);
        if (StringUtil.isNotBlank(normalized)) {
            command.add("--cd");
            command.add(normalized);
        }
        return command.toArray(new String[0]);
    }

    /**
     * 把 Windows 绝对路径归一化为 WSL 的 /mnt/&lt;drive&gt; 路径；
     * Linux 路径与 ~ 原样返回。
     *
     * @param dir 原始目录
     * @return 归一化目录，空白返回 null
     */
    public static String normalizeWorkingDirectory(String dir) {
        if (StringUtil.isBlank(dir)) {
            return null;
        }
        String value = dir.trim();
        Matcher matcher = WINDOWS_PATH.matcher(value);
        if (matcher.matches()) {
            String drive = matcher.group(1).toLowerCase(Locale.ROOT);
            String rest = matcher.group(2).replace('\\', '/');
            if (rest.startsWith("/")) {
                rest = rest.substring(1);
            }
            return "/mnt/" + drive + "/" + rest;
        }
        return value;
    }

    /**
     * 解析 wsl.exe --list --quiet 的输出字节。
     *
     * @param bytes 原始输出
     * @return UTF-16LE 或 UTF-8 解码后的文本
     */
    public static String decodeOutput(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        boolean utf16 = bytes.length >= 2
                && ((bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xFE)
                || (bytes[1] == 0 && bytes[0] != 0));
        if (utf16) {
            int offset = (bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xFE) ? 2 : 0;
            return new String(bytes, offset, bytes.length - offset, StandardCharsets.UTF_16LE);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * 列出已安装的 WSL 发行版。
     *
     * @return 发行版名称列表
     * @throws IOException 命令执行失败或超时
     */
    public static List<String> listDistributions() throws IOException {
        checkAvailable();
        ProcessBuilder builder = new ProcessBuilder(executable().toString(), "--list", "--quiet");
        builder.redirectErrorStream(true);
        // 强制 wsl.exe 以 UTF-8 输出，避免混用 UTF-16LE 与本地代码页导致解析乱码
        builder.environment().put("WSL_UTF8", "1");
        Process process = builder.start();
        byte[] output;
        try (InputStream input = process.getInputStream();
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            input.transferTo(buffer);
            output = buffer.toByteArray();
        } finally {
            boolean finished;
            try {
                finished = process.waitFor(LIST_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                process.destroyForcibly();
                throw new IOException("Interrupted while listing WSL distributions", ex);
            }
            if (!finished) {
                process.destroyForcibly();
                throw new IOException("Timed out while listing WSL distributions");
            }
        }
        String text = decodeOutput(output);
        List<String> names = new ArrayList<>();
        for (String line : text.split("\\R")) {
            String name = line.replace("\uFEFF", "").replace("\0", "").trim();
            if (!name.isEmpty() && !names.contains(name)) {
                names.add(name);
            }
        }
        if (process.exitValue() != 0 && names.isEmpty()) {
            throw new IOException("wsl.exe --list --quiet failed with exit code "
                    + process.exitValue() + ": " + text.trim());
        }
        JulLog.debug("WSL distributions discovered: " + names);
        return names;
    }

    /**
     * 校验发行版名或用户名不会与 wsl.exe 选项混淆。
     *
     * @param value 参数值
     * @param name  参数名
     */
    private static void validateOptionValue(String value, String name) {
        String trimmed = value.trim();
        if (trimmed.startsWith("-") || trimmed.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Invalid WSL " + name + ": " + value);
        }
    }
}
