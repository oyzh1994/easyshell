package cn.oyzh.easyshell.zk;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.exception.ShellException;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.ZooDefs;
import org.junit.Assume;
import org.junit.Test;

import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * ZooKeeper 客户端（base-zookeeper 补丁层）在 3.4.x / 3.9.x Docker 服务端上的接入验证。
 *
 * <p>这里验证的是外置驱动双版本声明（3.4.14 / 3.10.0）背后的核心能力：同一套客户端
 * 能接入 3.4.x 与最新版服务端，且高版本命令按服务端版本屏蔽。官方 zk 类库由驱动包提供，
 * base-zookeeper 保留私有补丁层（ZkCompatSupport、ShellZKClientCnxnSocketNIO）与 3.4
 * 官方包缺失的少量兼容类（CLI / ZKClientConfig / X509Exception / ClientInfo），
 * 两版驱动均可运行。</p>
 *
 * <p>运行前启动：</p>
 * <pre>
 * docker run -d --name zk34-compat -p 21814:2181 zookeeper:3.4.14
 * docker run -d --name zk39-compat -p 21903:2181 -e ZOO_4LW_COMMANDS_WHITELIST='*' zookeeper:latest
 * </pre>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ZkOfficialDriverCompatTest {

    @Test
    public void officialClientWorksWith34Server() throws Exception {
        runAgainst("localhost", 21814, true);
    }

    @Test
    public void officialClientWorksWith39Server() throws Exception {
        runAgainst("localhost", 21903, false);
    }

    /**
     * 代理 socket 走的是 base-zookeeper 的 ShellZKClientCnxnSocketNIO（继承官方 NIO 的薄补丁），
     * 需要本地 SOCKS5 代理时用 -Deasyshell.zk.proxy.port=1080 打开。
     */
    @Test
    public void officialClientWorksThroughSocksProxy() throws Exception {
        int proxyPort = Integer.getInteger("easyshell.zk.proxy.port", 0);
        if (proxyPort <= 0) {
            return;
        }
        String host = "localhost";
        int port = 21903;
        assumeServer(host, port);
        ShellConnect connect = new ShellConnect();
        connect.setId("compat-proxy");
        connect.setName("compat-proxy");
        connect.setHost(host + ":" + port);
        ShellProxyConfig proxy = new ShellProxyConfig();
        proxy.setHost("127.0.0.1");
        proxy.setPort(proxyPort);
        proxy.setProtocol("socks5");
        connect.setEnableProxy(true);
        connect.setProxyConfig(proxy);
        ShellZKClient client = new ShellZKClient(connect);
        client.start(15_000);
        try {
            assertTrue("经 SOCKS5 代理应连接成功", client.isConnected());
            String path = "/compat-proxy-" + System.currentTimeMillis();
            client.create(path, "proxy", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT);
            assertEquals("proxy", new String(client.getData(path), StandardCharsets.UTF_8));
            client.delete(path);
        } finally {
            client.close();
        }
    }

    private void runAgainst(String host, int port, boolean legacy) throws Exception {
        assumeServer(host, port);
        String version = ZkCompat.serverVersion(host, port);
        assertNotNull("4lw 应能读到服务端版本", version);
        assertEquals("版本探测应与预期一致", legacy, ZkCompat.isLegacy(host, port));

        ShellConnect connect = new ShellConnect();
        connect.setId("compat-" + port);
        connect.setName("compat-" + port);
        connect.setHost(host + ":" + port);
        ShellZKClient client = new ShellZKClient(connect);
        client.start(15_000);
        try {
            assertTrue("客户端应连接成功", client.isConnected());
            String root = "/compat-official-" + port + "-" + System.currentTimeMillis();
            String leaf = root + "/a/b/c";
            client.create(root, (byte[]) null, ZooDefs.Ids.OPEN_ACL_UNSAFE, null, CreateMode.PERSISTENT, true);
            client.create(leaf, "v1", ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT, true);
            assertEquals("v1", new String(client.getData(leaf), StandardCharsets.UTF_8));
            assertNotNull(client.setData(leaf, "v2"));
            assertEquals("v2", new String(client.getData(leaf), StandardCharsets.UTF_8));
            assertTrue(client.getChildren(root + "/a/b").contains("c"));
            assertFalse(client.getACL(leaf).isEmpty());
            client.sync(leaf);

            // 配额助手在官方包签名不同，由兼容层适配
            assertTrue(client.createQuota(root, 1024L, 10));
            assertNotNull(client.listQuota(root));
            assertTrue(client.delQuota(root, true, true));

            if (legacy) {
                assertNull("3.4.x 没有动态配置", client.getCurrentConfig());
                assertUnsupported(() -> client.getEphemerals());
                assertUnsupported(() -> client.getAllChildrenNumber("/"));
                assertUnsupported(() -> client.create(root + "/container",
                        (byte[]) null, ZooDefs.Ids.OPEN_ACL_UNSAFE, null, CreateMode.CONTAINER, false));
                assertFalse(ZkCompat.cliSupported("getconfig", host, port));
                assertFalse(ZkCompat.cliSupported("addwatch", host, port));
            } else {
                // standalone 模式没有动态配置字节，getConfig 返回空数组，解析结果为 null；不能据此判失败
                assertNull("standalone 模式没有动态配置", client.getCurrentConfig());
                assertNotNull(client.getEphemerals());
                assertTrue(client.getAllChildrenNumber("/") >= 1);
                assertNotNull(client.create(root + "/container",
                        (byte[]) null, ZooDefs.Ids.OPEN_ACL_UNSAFE, null, CreateMode.CONTAINER, false));
                assertTrue(ZkCompat.cliSupported("getconfig", host, port));
                assertTrue(ZkCompat.cliSupported("addwatch", host, port));
            }

            client.delete(root, null, true);
            assertNull(client.checkExists(root));
        } finally {
            client.close();
        }
    }

    private void assumeServer(String host, int port) {
        try (Socket socket = new Socket(host, port)) {
            socket.setSoTimeout(2_000);
        } catch (Exception ex) {
            Assume.assumeNoException("Docker zk 服务端 " + host + ":" + port + " 未启动", ex);
        }
    }

    private void assertUnsupported(ThrowingRunnable runnable) throws Exception {
        try {
            runnable.run();
            fail("老服务端不支持的操作应被前置拦截");
        } catch (ShellException ex) {
            assertTrue(ex.getMessage().contains("does not support"));
        }
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
