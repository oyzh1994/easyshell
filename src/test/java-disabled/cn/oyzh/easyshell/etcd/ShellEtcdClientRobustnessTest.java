package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * etcd客户端健壮性测试（使用本地伪服务端覆盖认证重试、流式响应超时、自定义网关前缀等真实客户端路径）
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdClientRobustnessTest {

    /**
     * 启动伪etcd服务端
     *
     * @param context 路径
     * @param handler 处理器
     * @return 服务端
     * @throws IOException 异常
     */
    private static HttpServer startServer(String context, HttpHandler handler) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(context, handler);
        server.setExecutor(Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "etcd-mock-server");
            thread.setDaemon(true);
            return thread;
        }));
        server.start();
        return server;
    }

    /**
     * 创建连接
     *
     * @param port  端口
     * @param user  用户名
     * @param pass  密码
     * @param timeout 执行超时（秒）
     * @return 连接
     */
    private static ShellConnect connect(int port, String user, String pass, int timeout) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("etcd-robust-test");
        connect.setHost("127.0.0.1:" + port);
        connect.setUser(user);
        connect.setPassword(pass);
        connect.setConnectTimeOut(3);
        connect.setExecuteTimeOut(timeout);
        return connect;
    }

    /**
     * 写入响应
     *
     * @param exchange 交换
     * @param status   状态码
     * @param body     响应体
     * @throws IOException 异常
     */
    private static void response(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /**
     * 令牌失效后应重新认证并重试一次
     *
     * @throws Exception 异常
     */
    @Test
    public void reAuthenticateAndRetryOn401() throws Exception {
        AtomicInteger authCount = new AtomicInteger();
        AtomicInteger putCount = new AtomicInteger();
        HttpServer server = startServer("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            exchange.getRequestBody().readAllBytes();
            if ("/version".equals(path)) {
                response(exchange, 200, "{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}");
            } else if ("/v3/auth/authenticate".equals(path)) {
                response(exchange, 200, "{\"token\":\"tok-" + authCount.incrementAndGet() + "\"}");
            } else if ("/v3/kv/put".equals(path)) {
                putCount.incrementAndGet();
                String token = exchange.getRequestHeaders().getFirst("Authorization");
                if ("tok-1".equals(token)) {
                    response(exchange, 401, "{\"message\":\"etcdserver: invalid auth token\"}");
                } else {
                    response(exchange, 200, "{\"header\":{\"cluster_id\":\"14841639068965178418\","
                            + "\"member_id\":\"10276657743932975437\",\"revision\":\"7\",\"raft_term\":\"2\"}}");
                }
            } else {
                response(exchange, 404, "{\"message\":\"not found: " + path + "\"}");
            }
        });
        ShellEtcdClient client = new ShellEtcdClient(connect(server.getAddress().getPort(), "root", "123456", 3));
        try {
            client.start(3000);
            assertTrue("应已连接", client.isConnected());
            assertEquals("启动时应完成一次认证", 1, authCount.get());
            ShellEtcdHeader header = client.put("a", "b".getBytes(StandardCharsets.UTF_8), null);
            assertNotNull("写入应返回响应头", header);
            assertEquals("重试后的写入应成功", 7, header.getRevision());
            assertEquals("应携带超大无符号成员ID", "10276657743932975437", header.getMemberId());
            assertEquals("401后应重新认证一次", 2, authCount.get());
            assertEquals("写入应请求两次", 2, putCount.get());
        } finally {
            client.close();
            server.stop(0);
        }
    }

    /**
     * 重新认证后仍失败时不应无限重试
     *
     * @throws Exception 异常
     */
    @Test
    public void reAuthenticateRetryOnlyOnce() throws Exception {
        AtomicInteger authCount = new AtomicInteger();
        AtomicInteger putCount = new AtomicInteger();
        HttpServer server = startServer("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            exchange.getRequestBody().readAllBytes();
            if ("/version".equals(path)) {
                response(exchange, 200, "{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}");
            } else if ("/v3/auth/authenticate".equals(path)) {
                authCount.incrementAndGet();
                response(exchange, 200, "{\"token\":\"tok-" + authCount.get() + "\"}");
            } else if ("/v3/kv/put".equals(path)) {
                putCount.incrementAndGet();
                response(exchange, 401, "{\"message\":\"etcdserver: invalid auth token\"}");
            } else {
                response(exchange, 404, "{\"message\":\"not found\"}");
            }
        });
        ShellEtcdClient client = new ShellEtcdClient(connect(server.getAddress().getPort(), "root", "123456", 3));
        try {
            client.start(3000);
            try {
                client.put("a", "b".getBytes(StandardCharsets.UTF_8), null);
                throw new AssertionError("持续401时应抛出异常");
            } catch (ShellException expected) {
                assertEquals("etcdserver: invalid auth token", expected.getMessage());
            }
            assertEquals("只应重试一次认证", 2, authCount.get());
            assertEquals("只应重试一次写入", 2, putCount.get());
        } finally {
            client.close();
            server.stop(0);
        }
    }

    /**
     * 未配置用户时401不应触发认证重试
     *
     * @throws Exception 异常
     */
    @Test
    public void noRetryWhenUserAbsent() throws Exception {
        AtomicInteger authCount = new AtomicInteger();
        HttpServer server = startServer("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            exchange.getRequestBody().readAllBytes();
            if ("/version".equals(path)) {
                response(exchange, 200, "{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}");
            } else if ("/v3/auth/authenticate".equals(path)) {
                authCount.incrementAndGet();
                response(exchange, 200, "{\"token\":\"tok\"}");
            } else {
                response(exchange, 401, "{\"message\":\"etcdserver: user name is empty\"}");
            }
        });
        ShellEtcdClient client = new ShellEtcdClient(connect(server.getAddress().getPort(), null, null, 3));
        try {
            client.start(3000);
            try {
                client.put("a", "b".getBytes(StandardCharsets.UTF_8), null);
                throw new AssertionError("未认证写入应抛出异常");
            } catch (ShellException expected) {
                assertEquals("etcdserver: user name is empty", expected.getMessage());
            }
            assertEquals("未配置用户不应触发认证", 0, authCount.get());
        } finally {
            client.close();
            server.stop(0);
        }
    }

    /**
     * keepalive流式响应首帧读取应有界等待，服务端挂起时应超时结束
     *
     * @throws Exception 异常
     */
    @Test
    public void keepAliveStalledStreamTimesOut() throws Exception {
        HttpServer server = startServer("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            exchange.getRequestBody().readAllBytes();
            if ("/version".equals(path)) {
                response(exchange, 200, "{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}");
            } else if ("/v3/lease/keepalive".equals(path)) {
                // 发送响应头和部分首帧后挂起，模拟服务端不发送完整首帧
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, 0);
                exchange.getResponseBody().write("{\"result\":".getBytes(StandardCharsets.UTF_8));
                exchange.getResponseBody().flush();
                try {
                    Thread.sleep(6000);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                exchange.close();
            } else {
                response(exchange, 404, "{\"message\":\"not found\"}");
            }
        });
        ShellEtcdClient client = new ShellEtcdClient(connect(server.getAddress().getPort(), null, null, 1));
        try {
            client.start(3000);
            long start = System.currentTimeMillis();
            try {
                client.keepAlive("1");
                throw new AssertionError("首帧读取应超时");
            } catch (ShellException expected) {
                long cost = System.currentTimeMillis() - start;
                assertNotNull("超时错误信息不应为空", expected.getMessage());
                assertTrue("超时信息应包含 timed out: " + expected.getMessage(),
                        expected.getMessage().contains("timed out"));
                assertTrue("应在超时时间附近返回，实际耗时: " + cost, cost < 5000);
            }
        } finally {
            client.close();
            server.stop(0);
        }
    }

    /**
     * keepalive首帧解析应跳过字符串内的花括号
     *
     * @throws Exception 异常
     */
    @Test
    public void keepAliveSkipsBracesInString() throws Exception {
        HttpServer server = startServer("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            exchange.getRequestBody().readAllBytes();
            if ("/version".equals(path)) {
                response(exchange, 200, "{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}");
            } else if ("/v3/lease/keepalive".equals(path)) {
                response(exchange, 200, "{\"result\":{\"ID\":\"18446744073709551615\",\"TTL\":\"30\"},\"note\":\"}}}\"}");
            } else {
                response(exchange, 404, "{\"message\":\"not found\"}");
            }
        });
        ShellEtcdClient client = new ShellEtcdClient(connect(server.getAddress().getPort(), null, null, 3));
        try {
            client.start(3000);
            ShellEtcdLease lease = client.keepAlive("18446744073709551615");
            assertNotNull("续期结果不应为空", lease);
            assertEquals("租约ID应为无符号64位字符串", "18446744073709551615", lease.getId());
            assertEquals("续期TTL应解析正确", 30, lease.getTtl());
        } finally {
            client.close();
            server.stop(0);
        }
    }

    /**
     * 自定义网关前缀应作用于接口路径，版本探测仍使用根路径
     *
     * @throws Exception 异常
     */
    @Test
    public void customApiPrefixIsUsed() throws Exception {
        List<String> paths = Collections.synchronizedList(new ArrayList<>());
        HttpServer server = startServer("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            paths.add(path);
            exchange.getRequestBody().readAllBytes();
            if ("/version".equals(path)) {
                response(exchange, 200, "{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}");
            } else if ("/custom/kv/put".equals(path)) {
                response(exchange, 200, "{\"header\":{\"cluster_id\":\"1\",\"member_id\":\"2\",\"revision\":\"3\",\"raft_term\":\"4\"}}");
            } else if ("/v3/kv/put".equals(path)) {
                response(exchange, 404, "{\"message\":\"wrong api prefix\"}");
            } else {
                response(exchange, 404, "{\"message\":\"not found: " + path + "\"}");
            }
        });
        ShellConnect connect = connect(server.getAddress().getPort(), null, null, 3);
        ShellEtcdOptions.setApiPrefix(connect, "custom/");
        ShellEtcdClient client = new ShellEtcdClient(connect);
        try {
            assertEquals("网关前缀应规范化", "/custom", ShellEtcdOptions.getApiPrefix(connect));
            client.start(3000);
            ShellEtcdHeader header = client.put("k", "v".getBytes(StandardCharsets.UTF_8), null);
            assertNotNull("写入应返回响应头", header);
            assertEquals("应使用自定义前缀", "/custom/kv/put", paths.get(paths.size() - 1));
            assertEquals("版本探测应使用根路径", "/version", paths.get(0));
        } finally {
            client.close();
            server.stop(0);
        }
    }

    /**
     * 关闭后调用应抛出明确异常且重复关闭幂等
     *
     * @throws Exception 异常
     */
    @Test
    public void closeIsIdempotentAndGuardsCalls() throws Exception {
        HttpServer server = startServer("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            if ("/version".equals(exchange.getRequestURI().getPath())) {
                response(exchange, 200, "{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}");
            } else {
                response(exchange, 200, "{}");
            }
        });
        ShellEtcdClient client = new ShellEtcdClient(connect(server.getAddress().getPort(), null, null, 3));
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
                client.get("a");
                throw new AssertionError("关闭后调用应抛出异常");
            } catch (ShellException expected) {
                assertTrue("关闭后应提示未连接: " + expected.getMessage(),
                        expected.getMessage().contains("not connected"));
            }
            // 关闭后允许重新启动
            client.start(3000);
            assertTrue("关闭后应可重新连接", client.isConnected());
        } finally {
            client.close();
            server.stop(0);
        }
    }
}