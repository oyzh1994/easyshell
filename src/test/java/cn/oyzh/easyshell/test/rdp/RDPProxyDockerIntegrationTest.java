package cn.oyzh.easyshell.test.rdp;

import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.rdp.ShellRDPProxyTunnel;
import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * RDPProxyDockerIntegrationTest 测试类。
 *
 * @author oyzh
 * @since 2026-10-23
 */
public class RDPProxyDockerIntegrationTest {

    private static final String HOST = System.getProperty("rdp.proxy.host", "192.168.22.157");
    private static final int PORT = Integer.getInteger("rdp.proxy.port", 3389);

    /**
     * 执行dockerHttpOpen处理
     *
     * @throws Exception 异常
     */
    @Test
    public void dockerHttpOpen() throws Exception {
        Assume.assumeTrue("enable with -Drdp.proxy.it=true", Boolean.getBoolean("rdp.proxy.it"));
        ShellRDPProxyTunnel.verifyConnectivity(config("HTTP", 31280, false, null, null), HOST, PORT, 5000);
    }

    /**
     * 执行dockerHttpAuthentication处理
     *
     * @throws Exception 异常
     */
    @Test
    public void dockerHttpAuthentication() throws Exception {
        Assume.assumeTrue("enable with -Drdp.proxy.it=true", Boolean.getBoolean("rdp.proxy.it"));
        ShellRDPProxyTunnel.verifyConnectivity(config("HTTP", 31281, true, "proxyuser", "proxy-pass"), HOST, PORT, 5000);
    }

    /**
     * 执行dockerSocksOpen处理
     *
     * @throws Exception 异常
     */
    @Test
    public void dockerSocksOpen() throws Exception {
        Assume.assumeTrue("enable with -Drdp.proxy.it=true", Boolean.getBoolean("rdp.proxy.it"));
        ShellRDPProxyTunnel.verifyConnectivity(config("SOCKS5", 31282, false, null, null), HOST, PORT, 5000);
    }

    /**
     * 执行dockerSocksAuthentication处理
     *
     * @throws Exception 异常
     */
    @Test
    public void dockerSocksAuthentication() throws Exception {
        Assume.assumeTrue("enable with -Drdp.proxy.it=true", Boolean.getBoolean("rdp.proxy.it"));
        ShellRDPProxyTunnel.verifyConnectivity(config("SOCKS5", 31283, true, "proxyuser", "proxy-pass"), HOST, PORT, 5000);
    }

    /**
     * 执行dockerAuthenticationFailures处理
     */
    @Test
    public void dockerAuthenticationFailures() {
        Assume.assumeTrue("enable with -Drdp.proxy.it=true", Boolean.getBoolean("rdp.proxy.it"));
        assertRejected(config("HTTP", 31281, true, "proxyuser", "wrong"), HOST, PORT);
        assertRejected(config("SOCKS5", 31283, true, "proxyuser", "wrong"), HOST, PORT);
    }

    /**
     * 基准测试RdpProxyConnectivity
     */
    @Test
    public void benchmarkRdpProxyConnectivity() {
        Assume.assumeTrue("enable with -Drdp.proxy.it=true", Boolean.getBoolean("rdp.proxy.it"));
        List<String> scenarios = new ArrayList<>();
        scenarios.add("direct");
        scenarios.add("http-open");
        scenarios.add("http-auth");
        scenarios.add("socks-open");
        scenarios.add("socks-auth");
        for (String scenario : scenarios) {
            for (int i = 0; i < 3; i++) {
                runScenario(scenario);
            }
            List<Long> samples = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                long started = System.nanoTime();
                runScenario(scenario);
                samples.add((System.nanoTime() - started) / 1_000_000);
            }
            Collections.sort(samples);
            long min = samples.getFirst();
            long max = samples.getLast();
            double average = samples.stream().mapToLong(Long::longValue).average().orElse(0);
            long p95 = samples.get(Math.min(samples.size() - 1, (int) Math.ceil(samples.size() * 0.95) - 1));
            System.out.printf("BENCH %-12s min=%d ms avg=%.1f ms p95=%d ms max=%d ms%n", scenario, min, average, p95, max);
        }
        assertTrue(true);
    }

    /**
     * 运行Scenario
     *
     * @param scenario 参数
     */
    private static void runScenario(String scenario) {
        try {
            switch (scenario) {
                case "direct" -> ShellRDPProxyTunnel.verifyConnectivity(null, HOST, PORT, 5000);
                case "http-open" -> ShellRDPProxyTunnel.verifyConnectivity(config("HTTP", 31280, false, null, null), HOST, PORT, 5000);
                case "http-auth" -> ShellRDPProxyTunnel.verifyConnectivity(config("HTTP", 31281, true, "proxyuser", "proxy-pass"), HOST, PORT, 5000);
                case "socks-open" -> ShellRDPProxyTunnel.verifyConnectivity(config("SOCKS5", 31282, false, null, null), HOST, PORT, 5000);
                case "socks-auth" -> ShellRDPProxyTunnel.verifyConnectivity(config("SOCKS5", 31283, true, "proxyuser", "proxy-pass"), HOST, PORT, 5000);
                default -> throw new IllegalArgumentException(scenario);
            }
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * 断言Rejected
     *
     * @param config 配置
     * @param host 主机
     * @param port 端口
     */
    private static void assertRejected(ShellProxyConfig config, String host, int port) {
        try {
            ShellRDPProxyTunnel.verifyConnectivity(config, host, port, 5000);
            fail("authentication should fail");
        } catch (IOException expected) {
        }
    }

    /**
     * 获取配置
     *
     * @param protocol 参数
     * @param port 端口
     * @param auth 参数
     * @param user 用户
     * @param password 密码
     * @return 处理结果
     */
    private static ShellProxyConfig config(String protocol, int port, boolean auth, String user, String password) {
        ShellProxyConfig config = new ShellProxyConfig();
        config.setHost("127.0.0.1");
        config.setPort(port);
        config.setProtocol(protocol);
        config.setAuthType(auth ? "password" : "none");
        config.setUser(user);
        config.setPassword(password);
        return config;
    }
}
