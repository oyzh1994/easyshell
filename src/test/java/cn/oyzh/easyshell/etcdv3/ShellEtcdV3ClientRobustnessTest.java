package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * etcdv3客户端健壮性测试（jetcd gRPC 路径：不可达端点、握手挂起超时、失败后状态保护、关闭幂等与租约ID校验）
 * <p>
 * 不使用伪HTTP服务端：jetcd 走 gRPC（HTTP/2），与旧版HTTP/JSON网关的协议差异较大，
 * 旧版健壮性测试已归档到 legacy/src/test/java/cn/oyzh/easyshell/etcdv3/ShellEtcdV3ClientRobustnessTest.java。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3ClientRobustnessTest {

    /**
     * 测试用键前缀
     */
    private final static String PREFIX = "/easyshell-robust-test/";

    /**
     * 检查本地etcdv3是否可用
     *
     * @param port 端口
     * @return 是否可用
     */
    private static boolean available(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 800);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * 创建一个当前未被占用的本地端口
     *
     * @return 端口
     * @throws IOException 异常
     */
    private static int freePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    /**
     * 创建连接
     *
     * @param host   主机端口
     * @param user   用户名
     * @param pass   密码
     * @param timeout 执行超时（秒）
     * @return 连接
     */
    private static ShellConnect connect(String host, String user, String pass, int timeout) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCDV3);
        connect.setName("etcdv3-robust-test");
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(pass);
        connect.setConnectTimeOut(1);
        connect.setExecuteTimeOut(timeout);
        return connect;
    }

    /**
     * 不可达端点应快速失败并抛出明确的连接异常
     *
     * @throws Exception 异常
     */
    @Test
    public void unreachableEndpointFailsWithinBoundedTime() throws Exception {
        int port = freePort();
        ShellEtcdV3Client client = new ShellEtcdV3Client(connect("127.0.0.1:" + port, null, null, 2));
        long begin = System.currentTimeMillis();
        try {
            client.start(1500);
            fail("连接不可达端点应失败");
        } catch (ShellException expected) {
            String message = expected.getMessage();
            assertNotNull("异常消息不应为空", message);
            assertTrue("异常消息应指明端点或传输错误: " + message,
                    message.contains("Unable to connect") || message.contains("unavailable")
                            || message.contains("Connection refused") || message.contains("timed out"));
        } finally {
            client.close();
        }
        long elapsed = System.currentTimeMillis() - begin;
        assertTrue("失败耗时应受超时约束，实际: " + elapsed + "ms", elapsed < 15000);
        assertFalse("失败后不应处于连接状态", client.isConnected());
    }

    /**
     * 启动失败后继续调用业务方法应抛出“未连接”异常，而不是空指针
     *
     * @throws Exception 异常
     */
    @Test
    public void callsAfterFailedStartThrowNotConnected() throws Exception {
        int port = freePort();
        ShellEtcdV3Client client = new ShellEtcdV3Client(connect("127.0.0.1:" + port, null, null, 2));
        try {
            try {
                client.start(1500);
                fail("连接不可达端点应失败");
            } catch (ShellException expected) {
                // 预期失败
            }
            try {
                client.get(PREFIX + "k");
                fail("未连接时读取应抛出异常");
            } catch (ShellException expected) {
                assertTrue("应提示未连接: " + expected.getMessage(), expected.getMessage().contains("not connected"));
            }
            try {
                client.put(PREFIX + "k", "v".getBytes(StandardCharsets.UTF_8), null);
                fail("未连接时写入应抛出异常");
            } catch (ShellException expected) {
                assertTrue("应提示未连接: " + expected.getMessage(), expected.getMessage().contains("not connected"));
            }
        } finally {
            client.close();
        }
    }

    /**
     * 对端只建立TCP连接不回HTTP/2握手时应受执行超时约束，不会无限挂起
     *
     * @throws Exception 异常
     */
    @Test
    public void stalledHandshakeTimesOut() throws Exception {
        List<Socket> accepted = new ArrayList<>();
        try (ServerSocket server = new ServerSocket(0)) {
            Thread acceptor = new Thread(() -> {
                try {
                    while (!server.isClosed()) {
                        Socket socket = server.accept();
                        synchronized (accepted) {
                            accepted.add(socket);
                        }
                    }
                } catch (IOException ignored) {
                }
            }, "etcdv3-stall-acceptor");
            acceptor.setDaemon(true);
            acceptor.start();
            ShellEtcdV3Client client = new ShellEtcdV3Client(connect("127.0.0.1:" + server.getLocalPort(), null, null, 1));
            long begin = System.currentTimeMillis();
            try {
                client.start(1000);
                fail("握手挂起时连接应超时失败");
            } catch (ShellException expected) {
                assertNotNull("超时应给出异常消息", expected.getMessage());
            } finally {
                client.close();
            }
            long elapsed = System.currentTimeMillis() - begin;
            assertTrue("握手挂起应在超时窗口内结束，实际: " + elapsed + "ms", elapsed < 12000);
        } finally {
            synchronized (accepted) {
                for (Socket socket : accepted) {
                    try {
                        socket.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
    }

    /**
     * 非法租约ID应在本地校验阶段被拒绝，不发起远程请求
     */
    @Test
    public void invalidLeaseIdIsRejectedLocally() {
        Assume.assumeTrue("本地 etcdv3(127.0.0.1:2379) 未运行，跳过", available(2379));
        ShellEtcdV3Client client = new ShellEtcdV3Client(connect("127.0.0.1:2379", null, null, 3));
        try {
            client.start(3000);
            String key = PREFIX + "invalid-lease";
            try {
                client.put(key, "v".getBytes(StandardCharsets.UTF_8), "not-a-number");
                fail("非法租约ID写入应被拒绝");
            } catch (ShellException expected) {
                assertTrue("应提示租约ID非法: " + expected.getMessage(), expected.getMessage().contains("Invalid lease ID"));
            }
            assertNull("写入被拒绝后键不应存在", client.get(key));
            try {
                client.revokeLease("abc");
                fail("非法租约ID撤销应被拒绝");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage().contains("Invalid lease ID"));
            }
            try {
                client.timeToLive("", false);
                fail("空租约ID查询应被拒绝");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage().contains("Invalid lease ID"));
            }
            try {
                client.keepAlive("-1x");
                fail("非法租约ID续期应被拒绝");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage().contains("Invalid lease ID"));
            }
        } finally {
            client.close();
        }
    }

    /**
     * 空值写入应按空字节处理，不出现空指针
     */
    @Test
    public void putNullValueTreatedAsEmpty() {
        Assume.assumeTrue("本地 etcdv3(127.0.0.1:2379) 未运行，跳过", available(2379));
        ShellEtcdV3Client client = new ShellEtcdV3Client(connect("127.0.0.1:2379", null, null, 3));
        String key = PREFIX + "null-value";
        try {
            client.start(3000);
            client.delete(key);
            client.put(key, null, null);
            ShellEtcdV3KV kv = client.get(key);
            assertNotNull("空值键应存在", kv);
            assertEquals("空值应按空字节保存", 0, kv.valueSize());
            assertEquals("", kv.valueText());
            assertEquals(1, client.delete(key));
        } finally {
            client.close();
        }
    }

    /**
     * 关闭应幂等，关闭后调用应抛出明确异常，且允许重新连接
     */
    @Test
    public void closeIsIdempotentAndGuardsCalls() {
        Assume.assumeTrue("本地 etcdv3(127.0.0.1:2379) 未运行，跳过", available(2379));
        ShellEtcdV3Client client = new ShellEtcdV3Client(connect("127.0.0.1:2379", null, null, 3));
        String key = PREFIX + "after-restart";
        try {
            client.start(3000);
            assertTrue("应已连接", client.isConnected());
            // 重复启动应保持连接
            client.start(3000);
            assertTrue("重复启动后应保持连接", client.isConnected());
            client.close();
            assertFalse("关闭后不应处于连接状态", client.isConnected());
            // 重复关闭应安全
            client.close();
            try {
                client.get(PREFIX + "after-close");
                fail("关闭后调用应抛出异常");
            } catch (ShellException expected) {
                assertTrue("关闭后应提示未连接: " + expected.getMessage(),
                        expected.getMessage().contains("not connected"));
            }
            // 关闭后允许重新启动
            client.start(3000);
            assertTrue("关闭后应可重新连接", client.isConnected());
            client.put(key, "ok".getBytes(StandardCharsets.UTF_8), null);
            ShellEtcdV3KV kv = client.get(key);
            assertNotNull(kv);
            assertEquals("ok", kv.valueText());
            assertEquals(1, client.delete(key));
        } finally {
            client.close();
        }
    }
}