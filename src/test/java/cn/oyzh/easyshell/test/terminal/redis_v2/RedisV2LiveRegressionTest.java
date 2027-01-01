package cn.oyzh.easyshell.test.terminal.redis_v2;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.resp.ShellRespCommandSession;
import cn.oyzh.easyshell.terminal.resp.RespCommandBuilder;
import cn.oyzh.easyshell.terminal.resp.RespCommandExecutor;
import cn.oyzh.easyshell.terminal.resp.RespCommandRegistry;
import cn.oyzh.easyshell.terminal.resp.RespResponseFormatter;
import org.junit.Assume;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 可选的本地 Redis v2 端到端回归测试。
 *
 * @author oyzh
 * @since 2026-10-20
 */
public class RedisV2LiveRegressionTest {

    /**
     * 执行executesDynamicRedisCommands处理
     *
     * @throws Exception 异常
     */
    @Test
    public void executesDynamicRedisCommands() throws Exception {
        Assume.assumeTrue("Enable with -Dredis.v2.live=true",
                Boolean.getBoolean("redis.v2.live"));
        String host = System.getProperty("redis.host", "127.0.0.1:8379");
        String user = System.getProperty("redis.user");
        String password = System.getProperty("redis.password");
        Assume.assumeTrue("Provide -Dredis.user and -Dredis.password",
                user != null && password != null);
        ShellConnect connect = new ShellConnect();
        connect.setName("redis-v2-live");
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(3);
        connect.setExecuteTimeOut(3);
        connect.setReadonly(false);

        ShellRedisClientV2 client = new ShellRedisClientV2(connect);
        String suffix = UUID.randomUUID().toString();
        String key = "easyshell:redis-v2:regression:" + suffix;
        String transactionKey = key + ":tx";
        try {
            client.startDatabase(0);
            RespCommandRegistry registry = RespCommandRegistry.load(client);
            assertNotNull(registry.find(List.of("get")));
            assertNotNull(registry.find(List.of("set")));
            assertNotNull(registry.find(List.of("command", "docs")));

            try (ShellRespCommandSession session = client.openCommandSession(0)) {
                RespCommandExecutor executor = new RespCommandExecutor();
                assertTrue(response(executor, List.of("ping"), registry, session).contains("PONG"));
                assertTrue(response(executor, List.of("set", key, "value-" + suffix), registry, session).contains("OK"));
                assertTrue(response(executor, List.of("get", key), registry, session).contains("value-" + suffix));

                assertTrue(response(executor, List.of("multi"), registry, session).contains("OK"));
                assertTrue(response(executor, List.of("set", transactionKey, "tx"), registry, session).contains("QUEUED"));
                assertTrue(response(executor, List.of("exec"), registry, session).contains("OK"));
                assertTrue(response(executor, List.of("get", transactionKey), registry, session).contains("tx"));

                assertTrue(response(executor, List.of("select", "1"), registry, session).contains("OK"));
                assertTrue(response(executor, List.of("set", key + ":db1", "db1"), registry, session).contains("OK"));
                assertTrue(response(executor, List.of("get", key + ":db1"), registry, session).contains("db1"));
                assertTrue(response(executor, List.of("select", "0"), registry, session).contains("OK"));

                assertTrue(response(executor, List.of("acl", "whoami"), registry, session).contains("admin"));
                assertTrue(response(executor, List.of("command", "docs", "get"), registry, session).contains("get"));
                assertTrue(session.commandGetKeys(List.of("mget", key, transactionKey)).contains(key));
            }
        } finally {
            try (ShellRespCommandSession cleanup = client.openCommandSession(0)) {
                cleanup.execute(List.of("unlink", key, transactionKey, key + ":db1"), List.of(1, 2, 3));
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    /**
     * 获取响应
     *
     * @param executor 执行器
     * @param command 命令
     * @param registry 参数
     * @param session 会话
     * @return 结果字符串
     * @throws Exception 异常
     */
    private String response(RespCommandExecutor executor, List<String> command,
                            RespCommandRegistry registry, ShellRespCommandSession session) throws Exception {
        return RespResponseFormatter.format(
                executor.execute(command, registry.find(command), session), "\n");
    }
}
