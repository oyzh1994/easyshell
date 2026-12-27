package cn.oyzh.easyshell.qa.file;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/**
 * 文件协议矩阵公共脚手架：端点规格、连通性探测、断言包装与统一跳过。
 *
 * <p>覆盖 S3（标准/MinIO/OSS/COS/OBS）、WebDAV、SFTP、SMB 四类文件协议。
 * 端点优先从 -D 系统属性读取，缺省指向本地 docker 服务；云厂商端点从连接导出
 * JSON 读取（由 -Dfile.connects 指定路径），缺失或不可达时对场景显式 SKIP。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public final class FileProtocolSupport {

    private FileProtocolSupport() {
    }

    /**
     * 断言并记录到矩阵（场景步骤允许抛受检异常）。
     */
    public static void check(String protocol, CoverageMatrix matrix,
                             String scenario, String step, ScenarioAssert.ThrowingRunnable check) {
        ScenarioAssert.checkThrows(protocol, matrix, scenario, step, check);
    }

    /**
     * 记录一个跳过单元格。
     */
    public static void skip(String protocol, CoverageMatrix matrix,
                            String scenario, String step, String reason) {
        ScenarioAssert.skip(protocol, matrix, scenario, step, reason);
    }

    /**
     * 对指定协议的全部场景记录跳过（连不上时显式 SKIP，绝不静默跳过）。
     */
    public static void skipAll(String protocol, CoverageMatrix matrix,
                               String[] scenarios, String reason) {
        for (String scenario : scenarios) {
            skip(protocol, matrix, scenario, "connection", reason);
        }
    }

    /**
     * 断言两值相等（字符串化，容忍数值类型差异）。
     */
    public static void equals(Object expected, Object actual, String message) {
        ScenarioAssert.equals(expected, actual, message);
    }

    /**
     * 断言条件为真。
     */
    public static void isTrue(boolean condition, String message) {
        ScenarioAssert.isTrue(condition, message);
    }

    /**
     * 随机键后缀。
     */
    public static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    /**
     * UTF-8 字节。
     */
    public static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 读尽输入流为字节数组。
     */
    public static byte[] readAll(InputStream input) throws Exception {
        // 显式关闭读流：SMB/SFTP/WebDAV 的 getStream 可能持有远端句柄，
        // 不关闭会导致测试收尾删除目录时报目录非空或连接残留。
        // 旧实现：
        // ByteArrayOutputStream out = new ByteArrayOutputStream();
        // byte[] buffer = new byte[4096];
        // int len;
        // while ((len = input.read(buffer)) != -1) {
        //     out.write(buffer, 0, len);
        // }
        // return out.toByteArray();
        try (InputStream in = input) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            return out.toByteArray();
        }
    }

    /**
     * 字节数组转 UTF-8 字符串。
     */
    public static String text(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * 二进制透明测试负载：覆盖 0x00..0xFF 全字节、NUL、CR/LF，重复多轮跨越 4KB 缓冲区。
     * 对标 litmus put_get 的逐字节比较、OpenSSH regress sftp.sh 的多种 BUFFERSIZE、
     * smbtorture RW 家族的随机偏移读写。
     */
    public static byte[] binaryPayload() {
        byte[] data = new byte[256 * 5 + 4];
        int pos = 0;
        for (int round = 0; round < 5; round++) {
            for (int b = 0; b < 256; b++) {
                data[pos++] = (byte) b;
            }
        }
        data[pos++] = 0x00;
        data[pos++] = 0x0D;
        data[pos++] = 0x0A;
        data[pos] = (byte) 0xFF;
        return data;
    }

    /**
     * 从 host:port / http(s)://host:port/path 提取 host:port 用于连通探测。
     */
    public static String hostPort(String endpoint) {
        if (endpoint == null) {
            return "";
        }
        String value = endpoint.trim();
        int scheme = value.indexOf("://");
        if (scheme >= 0) {
            value = value.substring(scheme + 3);
        }
        int slash = value.indexOf('/');
        if (slash >= 0) {
            value = value.substring(0, slash);
        }
        return value;
    }

    /**
     * 端点连通性探测（host:port，2 秒超时）。
     */
    public static boolean reachable(String endpoint) {
        String hostPort = hostPort(endpoint);
        String host;
        int port;
        try {
            int idx = hostPort.lastIndexOf(':');
            if (idx <= 0) {
                // 无显式端口：按 scheme 取默认端口（https=443，其余 80）
                host = hostPort;
                port = endpoint != null && endpoint.trim().startsWith("https://") ? 443 : 80;
            } else {
                host = hostPort.substring(0, idx);
                port = Integer.parseInt(hostPort.substring(idx + 1));
            }
            if (host.isEmpty()) {
                return false;
            }
        } catch (Exception ex) {
            return false;
        }
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 构造一个基础文件协议连接。
     */
    public static ShellConnect connect(String type, String host, String user, String password) {
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-file-" + type);
        connect.setType(type);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setCharset("utf-8");
        connect.setConnectTimeOut(15);
        connect.setExecuteTimeOut(15);
        connect.setReadonly(false);
        return connect;
    }

    /**
     * 空值安全字符串化。
     */
    public static String str(Object value) {
        return Objects.toString(value, "");
    }
}
