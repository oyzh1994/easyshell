package cn.oyzh.easyshell.postgresql;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.util.ShellProxyUtil;

import javax.net.SocketFactory;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * PostgreSQL代理连接工厂
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellPostgresqlProxySocketFactory extends SocketFactory {

    /**
     * 代理配置
     */
    private final ShellProxyConfig proxyConfig;

    /**
     * 连接超时
     */
    private final int connectTimeout;

    /**
     * 目标主机（驱动在无参 createSocket() 后由工厂直接建连所需）
     */
    private final String targetHost;

    /**
     * 目标端口
     */
    private final int targetPort;

    /**
     * 构造PostgreSQL代理连接工厂
     */
    public ShellPostgresqlProxySocketFactory() {
        this.proxyConfig = null;
        this.connectTimeout = 5000;
        this.targetHost = null;
        this.targetPort = 0;
    }

    /**
     * 构造PostgreSQL代理连接工厂
     *
     * @param arg 参数，格式为：代理类型|代理地址|代理端口|代理用户|代理密码|连接超时[|目标主机|目标端口]
     */
    public ShellPostgresqlProxySocketFactory(String arg) {
        ShellProxyConfig config = new ShellProxyConfig();
        int timeout = 5000;
        String host = null;
        int port = 0;
        if (StringUtil.isNotBlank(arg)) {
            String[] arr = arg.split("\\|", -1);
            if (arr.length >= 5) {
                config.setProtocol(this.decode(arr[0]));
                config.setHost(arr[1]);
                config.setPort(this.parseInt(arr[2], 0));
                String user = this.decode(arr[3]);
                String password = this.decode(arr[4]);
                config.setUser(user);
                config.setPassword(password);
                // isPasswordAuth() 判的是 authType 字段，不设就不会向代理下发凭据
                config.setAuthType(StringUtil.isNotBlank(user) || StringUtil.isNotBlank(password)
                        ? "password" : "none");
            }
            if (arr.length >= 6) {
                timeout = this.parseInt(arr[5], 5000);
            }
            if (arr.length >= 8) {
                host = arr[6];
                port = this.parseInt(arr[7], 0);
            }
        }
        this.proxyConfig = config;
        this.connectTimeout = timeout;
        this.targetHost = host;
        this.targetPort = port;
    }

    /**
     * 解析int
     *
     * @param val          值
     * @param defaultValue 默认值
     * @return 结果
     */
    private int parseInt(String val, int defaultValue) {
        try {
            return Integer.parseInt(val);
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    /**
     * 解码
     *
     * @param val 值
     * @return 结果
     */
    private String decode(String val) {
        if (StringUtil.isEmpty(val)) {
            return val;
        }
        try {
            return new String(Base64.getUrlDecoder().decode(val), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return val;
        }
    }

    /**
     * 生成代理参数
     *
     * @param config         代理配置
     * @param connectTimeout 连接超时
     * @param targetHost     目标主机
     * @param targetPort     目标端口
     * @return 参数
     */
    public static String buildArg(ShellProxyConfig config, int connectTimeout, String targetHost, int targetPort) {
        if (config == null) {
            return "";
        }
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String type = config.getProtocol() == null ? "" : encoder.encodeToString(config.getProtocol().getBytes(StandardCharsets.UTF_8));
        String user = config.getUser() == null ? "" : encoder.encodeToString(config.getUser().getBytes(StandardCharsets.UTF_8));
        String password = config.getPassword() == null ? "" : encoder.encodeToString(config.getPassword().getBytes(StandardCharsets.UTF_8));
        return type + "|" + (config.getHost() == null ? "" : config.getHost())
                + "|" + config.getPort()
                + "|" + user + "|" + password + "|" + connectTimeout
                + "|" + (targetHost == null ? "" : targetHost) + "|" + targetPort;
    }

    /**
     * 生成代理参数（不含目标主机端口，已被带目标重载取代，保留兼容）。
     *
     * @param config         代理配置
     * @param connectTimeout 连接超时
     * @return 参数
     * @deprecated 驱动在 {@code createSocket()} 无参重载后再 {@code connect}，必须携带目标主机端口；
     * 请使用 {@link #buildArg(ShellProxyConfig, int, String, int)}。
     */
    @Deprecated
    public static String buildArg(ShellProxyConfig config, int connectTimeout) {
        return buildArg(config, connectTimeout, null, 0);
    }

    /**
     * pgjdbc 42.7+ 在 PGStream#createSocket 中调用无参 {@code createSocket()} 后再 connect；
     * JDK 的 SocketFactory#createSocket() 默认抛出 "Unconnected sockets not implemented"，
     * 因此必须返回已通过代理连到目标主机的 socket（携带目标来自 socketFactoryArg）。
     */
    @Override
    public Socket createSocket() throws IOException {
        if (StringUtil.isBlank(this.targetHost) || this.targetPort <= 0) {
            throw new IOException("PostgreSQL proxy socket factory requires target host/port in socketFactoryArg");
        }
        return ShellProxyUtil.createSocket(this.proxyConfig, this.targetHost, this.targetPort, this.connectTimeout);
    }

    @Override
    public Socket createSocket(String host, int port) throws IOException {
        return ShellProxyUtil.createSocket(this.proxyConfig, host, port, this.connectTimeout);
    }

    @Override
    public Socket createSocket(String host, int port, InetAddress localHost, int localPort) throws IOException {
        return this.createSocket(host, port);
    }

    @Override
    public Socket createSocket(InetAddress host, int port) throws IOException {
        return this.createSocket(host.getHostAddress(), port);
    }

    @Override
    public Socket createSocket(InetAddress address, int port, InetAddress localAddress, int localPort) throws IOException {
        return this.createSocket(address.getHostAddress(), port);
    }
}
