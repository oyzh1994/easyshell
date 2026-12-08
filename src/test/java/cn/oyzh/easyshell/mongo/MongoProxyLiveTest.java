package cn.oyzh.easyshell.mongo;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * MongoDB 走 SOCKS5 代理的真机回归。
 *
 * <p>代理接入有两条互斥的实现，取决于运行期驱动的能力：</p>
 * <ul>
 *     <li>4.11+ 有官方 {@code ProxySettings}（编译目标 4.7.2 上只能反射调用）；</li>
 *     <li>4.7.2 没有，只能挂自定义 {@code StreamFactory} + 自建 socket。</li>
 * </ul>
 *
 * <p>验证手法：代理要求用户名密码，用对凭据能连通、用错凭据连不上。若代理没真正参与
 * （例如退化成直连），错凭据也能连上，测试就会失败。</p>
 *
 * <p>运行示例：{@code mvn -o -Dtest=MongoProxyLiveTest -Dproxy.port=11081 -Dproxy.user=u -Dproxy.password=p test}</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class MongoProxyLiveTest {

    private static final String HOST = property("mongo.host", "MONGO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mongo.port", "MONGO_PORT", "27077"));

    private static final String PROXY_HOST = property("proxy.host", "PROXY_HOST", "127.0.0.1");

    private static final int PROXY_PORT = Integer.parseInt(property("proxy.port", "PROXY_PORT", "11081"));

    private static final String PROXY_USER = property("proxy.user", "PROXY_USER", "u");

    private static final String PROXY_PASSWORD = property("proxy.password", "PROXY_PASSWORD", "p");

    private static final String MONGO_USER = property("mongo.user", "MONGO_USER", "");

    private static final String MONGO_PASSWORD = property("mongo.password", "MONGO_PASSWORD", "");

    private static final String MONGO_AUTH_DB = property("mongo.authDatabase", "MONGO_AUTH_DB", "");

    /**
     * 正确的代理凭据：能连上，且读写正常。
     *
     * @throws Throwable 异常
     */
    @Test
    public void connectsThroughSocks5() throws Throwable {
        Assume.assumeTrue("MongoDB is not reachable: " + HOST + ":" + PORT, isReachable(HOST, PORT));
        Assume.assumeTrue("SOCKS5 proxy is not reachable: " + PROXY_HOST + ":" + PROXY_PORT,
                isReachable(PROXY_HOST, PROXY_PORT));
        ShellConnect connect = connect(PROXY_USER, PROXY_PASSWORD);
        ShellMongoClient client = new ShellMongoClient(connect);
        try {
            client.start(8000);
            assertTrue("经代理连接失败", client.isConnected());
            assertNotNull(client.serverVersion());
            assertTrue(client.ping("admin"));
        } finally {
            client.close();
        }
    }

    /**
     * 错误的代理凭据：必须连不上。用来证明流量确实经过代理而不是直连。
     *
     * @throws Throwable 异常
     */
    @Test
    public void failsWithWrongProxyCredential() throws Throwable {
        Assume.assumeTrue("MongoDB is not reachable: " + HOST + ":" + PORT, isReachable(HOST, PORT));
        Assume.assumeTrue("SOCKS5 proxy is not reachable: " + PROXY_HOST + ":" + PROXY_PORT,
                isReachable(PROXY_HOST, PROXY_PORT));
        ShellConnect connect = connect(PROXY_USER, PROXY_PASSWORD + "_wrong");
        ShellMongoClient client = new ShellMongoClient(connect);
        try {
            client.start(5000);
            fail("代理凭据错误却连上了，说明代理没有真正参与（退化成直连）");
        } catch (Throwable ex) {
            // 期望路径：认证失败导致连接起不来，异常链里应能看到代理认证失败
            assertTrue("异常里没有代理认证失败的痕迹: " + ex, mentionsProxyAuth(ex));
        } finally {
            client.close();
        }
    }

    /**
     * 构造带代理的连接
     *
     * @param user     代理用户名
     * @param password 代理密码
     * @return 连接
     */
    private static ShellConnect connect(String user, String password) {
        ShellProxyConfig proxyConfig = new ShellProxyConfig();
        proxyConfig.setHost(PROXY_HOST);
        proxyConfig.setPort(PROXY_PORT);
        proxyConfig.setProtocol("socks5");
        proxyConfig.setUser(user);
        proxyConfig.setPassword(password);
        // isPasswordAuth() 判的是 authType 字段，不设就不会下发凭据
        proxyConfig.setAuthType("password");

        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MONGO);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(MONGO_USER);
        connect.setPassword(MONGO_PASSWORD);
        connect.setMongoAuthDatabase(MONGO_AUTH_DB);
        connect.setConnectTimeOut(5);
        connect.setEnableProxy(true);
        connect.setProxyConfig(proxyConfig);
        return connect;
    }

    /**
     * 异常链里是否有代理认证失败的痕迹
     *
     * @param throwable 异常
     * @return 有则 true
     */
    private static boolean mentionsProxyAuth(Throwable throwable) {
        Throwable current = throwable;
        for (int i = 0; current != null && i < 16; i++) {
            String message = String.valueOf(current.getMessage()).toLowerCase(Locale.ROOT);
            // legacy 路径由 ProxyUtil 抛英文（SOCKS5 handshake failed / proxy authentication failed），
            // native 路径是驱动的英文提示（Proxy server / Proxy authentication），统一按关键词判
            if (message.contains("socks5") || message.contains("proxy")) {
                return true;
            }
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
        }
        return false;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 800);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        value = System.getenv(env);
        return value == null ? defaultValue : value;
    }
}
