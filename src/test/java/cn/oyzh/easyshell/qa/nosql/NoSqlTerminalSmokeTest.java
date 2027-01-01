package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.terminal.mongo.MongoTerminalPane;
import cn.oyzh.easyshell.terminal.redis2.RedisTerminalPane;
import cn.oyzh.easyshell.terminal.valkey.ValkeyTerminalPane;
import cn.oyzh.easyshell.terminal.tendis.TendisTerminalPane;
import cn.oyzh.easyshell.terminal.kvrocks.KVRocksTerminalPane;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.terminal.garnet.GarnetTerminalPane;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.terminal.zk2.ZKTerminalPane;
import cn.oyzh.easyshell.util.mongo.ShellMongoColumnUtil;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.zk.ShellZKClient;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.ZooDefs;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;
import cn.oyzh.easyshell.terminal.mongo.MongoTerminalManager;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 非 SQL 终端冒烟：Mongo / ZK / Redis / Valkey / Tendis / KVRocks / Garnet 各自构造真实终端面板、
 * 注入真服务 client、eval 真实命令，断言输出来自真服务。
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class NoSqlTerminalSmokeTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 输出矩阵
     */
    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("非 SQL 终端冒烟存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 执行 eval 并取输出字符串；命令异常时抛出 AssertionError。
     */
    private static String eval(TerminalExecuteResult result) {
        if (result == null) {
            throw new AssertionError("eval 返回 null");
        }
        if (result.getException() != null) {
            throw new AssertionError("终端命令异常", result.getException());
        }
        return String.valueOf(result.getResult());
    }

    /**
     * 测试 Redis 终端
     */
    @Test
    public void redisTerminal() throws Throwable {
        String host = System.getProperty("redis.host", "127.0.0.1:16379");
        Assume.assumeTrue("Redis 不可达", NoSqlSupport.reachable(host));
        ShellConnect connect = redisConnect(host, "qa-term-redis");
        ShellRedisClientV2 client = new ShellRedisClientV2(connect);
        client.startDatabase(0);
        String key = "qa:term:redis:" + UUID.randomUUID().toString().substring(0, 8);
        try {
            assertTrue("应已连接", client.isConnected());
            String out = runOnFx(() -> {
                RedisTerminalPane pane = new RedisTerminalPane();
                pane.init(client, 0);
                String set = eval(pane.eval("SET " + key + " redis-value"));
                String get = eval(pane.eval("GET " + key));
                return set + "|" + get;
            });
            NoSqlSupport.checkTerminal("redis", MATRIX, "term-cmd-crud",
                    "SET/GET 走真实命令处理器回读真值", () ->
                            assertTrue("终端应回读 redis-value: " + out, out.contains("redis-value")));
            String name = runOnFx(() -> new RedisTerminalPane().terminalName());
            NoSqlSupport.checkTerminal("redis", MATRIX, "term-open",
                    "终端面板可构造且有终端名", () ->
                            assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试 Valkey 终端
     */
    @Test
    public void valkeyTerminal() throws Throwable {
        String host = System.getProperty("valkey.host", "127.0.0.1:16380");
        Assume.assumeTrue("Valkey 不可达", NoSqlSupport.reachable(host));
        ShellConnect connect = redisConnect(host, "qa-term-valkey");
        ShellValkeyClient client = new ShellValkeyClient(connect);
        client.startDatabase(0);
        String key = "qa:term:valkey:" + UUID.randomUUID().toString().substring(0, 8);
        try {
            assertTrue("应已连接", client.isConnected());
            String out = runOnFx(() -> {
                ValkeyTerminalPane pane = new ValkeyTerminalPane();
                pane.init(client, 0);
                eval(pane.eval("SET " + key + " valkey-value"));
                return eval(pane.eval("GET " + key));
            });
            NoSqlSupport.checkTerminal("valkey", MATRIX, "term-cmd-crud",
                    "SET/GET 走真实命令处理器回读真值", () ->
                            assertTrue("终端应回读 valkey-value: " + out, out.contains("valkey-value")));
            String name = runOnFx(() -> new ValkeyTerminalPane().terminalName());
            NoSqlSupport.checkTerminal("valkey", MATRIX, "term-open",
                    "终端面板可构造且有终端名", () ->
                            assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试 Tendis 终端
     */
    @Test
    public void tendisTerminal() throws Throwable {
        String host = System.getProperty("tendis.host", "127.0.0.1:16381");
        Assume.assumeTrue("Tendis 不可达", NoSqlSupport.reachable(host));
        ShellConnect connect = tendisConnect(host, "qa-term-tendis");
        ShellTendisClient client = new ShellTendisClient(connect);
        client.startDatabase(0);
        String key = "qa:term:tendis:" + UUID.randomUUID().toString().substring(0, 8);
        try {
            assertTrue("应已连接", client.isConnected());
            String out = runOnFx(() -> {
                TendisTerminalPane pane = new TendisTerminalPane();
                pane.init(client, 0);
                eval(pane.eval("SET " + key + " tendis-value"));
                return eval(pane.eval("GET " + key));
            });
            NoSqlSupport.checkTerminal("tendis", MATRIX, "term-cmd-crud",
                    "SET/GET 走真实命令处理器回读真值", () ->
                            assertTrue("终端应回读 tendis-value: " + out, out.contains("tendis-value")));
            String ping = runOnFx(() -> {
                TendisTerminalPane pane = new TendisTerminalPane();
                pane.init(client, 0);
                return eval(pane.eval("PING"));
            });
            NoSqlSupport.checkTerminal("tendis", MATRIX, "term-cmd-ping",
                    "终端 eval PING 回读 PONG", () ->
                            assertTrue("终端 PING 应含 PONG: " + ping, ping.toUpperCase().contains("PONG")));
            String name = runOnFx(() -> new TendisTerminalPane().terminalName());
            NoSqlSupport.checkTerminal("tendis", MATRIX, "term-open",
                    "终端面板可构造且有终端名", () ->
                            assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试 Garnet 终端
     */
    @Test
    public void garnetTerminal() throws Throwable {
        String host = System.getProperty("garnet.host", "127.0.0.1:16383");
        Assume.assumeTrue("Garnet 不可达", NoSqlSupport.reachable(host));
        ShellConnect connect = garnetConnect(host, "qa-term-garnet");
        ShellGarnetClient client = new ShellGarnetClient(connect);
        client.startDatabase(0);
        String key = "qa:term:garnet:" + UUID.randomUUID().toString().substring(0, 8);
        try {
            assertTrue("应已连接", client.isConnected());
            String out = runOnFx(() -> {
                GarnetTerminalPane pane = new GarnetTerminalPane();
                pane.init(client, 0);
                eval(pane.eval("SET " + key + " garnet-value"));
                return eval(pane.eval("GET " + key));
            });
            NoSqlSupport.checkTerminal("garnet", MATRIX, "term-cmd-crud",
                    "SET/GET 走真实命令处理器回读真值", () ->
                            assertTrue("终端应回读 garnet-value: " + out, out.contains("garnet-value")));
            String ping = runOnFx(() -> {
                GarnetTerminalPane pane = new GarnetTerminalPane();
                pane.init(client, 0);
                return eval(pane.eval("PING"));
            });
            NoSqlSupport.checkTerminal("garnet", MATRIX, "term-cmd-ping",
                    "终端 eval PING 回读 PONG", () ->
                            assertTrue("终端 PING 应含 PONG: " + ping, ping.toUpperCase().contains("PONG")));
            String name = runOnFx(() -> new GarnetTerminalPane().terminalName());
            NoSqlSupport.checkTerminal("garnet", MATRIX, "term-open",
                    "终端面板可构造且有终端名", () ->
                            assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试 KVRocks 终端
     */
    @Test
    public void kvrocksTerminal() throws Throwable {
        String host = System.getProperty("kvrocks.host", "127.0.0.1:16382");
        Assume.assumeTrue("KVRocks 不可达", NoSqlSupport.reachable(host));
        ShellConnect connect = kvrocksConnect(host, "qa-term-kvrocks");
        ShellKVRocksClient client = new ShellKVRocksClient(connect);
        client.startDatabase(0);
        String key = "qa:term:kvrocks:" + UUID.randomUUID().toString().substring(0, 8);
        try {
            assertTrue("应已连接", client.isConnected());
            String out = runOnFx(() -> {
                KVRocksTerminalPane pane = new KVRocksTerminalPane();
                pane.init(client, 0);
                eval(pane.eval("SET " + key + " kvrocks-value"));
                return eval(pane.eval("GET " + key));
            });
            NoSqlSupport.checkTerminal("kvrocks", MATRIX, "term-cmd-crud",
                    "SET/GET 走真实命令处理器回读真值", () ->
                            assertTrue("终端应回读 kvrocks-value: " + out, out.contains("kvrocks-value")));
            String ping = runOnFx(() -> {
                KVRocksTerminalPane pane = new KVRocksTerminalPane();
                pane.init(client, 0);
                return eval(pane.eval("PING"));
            });
            NoSqlSupport.checkTerminal("kvrocks", MATRIX, "term-cmd-ping",
                    "终端 eval PING 回读 PONG", () ->
                            assertTrue("终端 PING 应含 PONG: " + ping, ping.toUpperCase().contains("PONG")));
            String name = runOnFx(() -> new KVRocksTerminalPane().terminalName());
            NoSqlSupport.checkTerminal("kvrocks", MATRIX, "term-open",
                    "终端面板可构造且有终端名", () ->
                            assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.del(0, key);
            client.close();
        }
    }

    /**
     * 测试 ZooKeeper 终端
     */
    @Test
    public void zookeeperTerminal() throws Throwable {
        String host = System.getProperty("zk.host", "127.0.0.1:2181");
        Assume.assumeTrue("ZooKeeper 不可达", NoSqlSupport.reachable(host));
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-term-zk");
        connect.setHost(host);
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        ShellZKClient client = new ShellZKClient(connect);
        client.start(5000);
        String path = "/qa-zk-term-" + UUID.randomUUID().toString().substring(0, 8);
        try {
            assertTrue("应已连接", client.isConnected());
            String out = runOnFx(() -> {
                ZKTerminalPane pane = new ZKTerminalPane();
                pane.init(client);
                eval(pane.eval("create " + path + " zk-value"));
                return eval(pane.eval("get " + path));
            });
            NoSqlSupport.checkTerminal("zk", MATRIX, "term-cmd-crud",
                    "create/get 走真实命令处理器回读真值", () ->
                            assertTrue("终端应回读 zk-value: " + out, out.contains("zk-value")));
            String name = runOnFx(() -> new ZKTerminalPane().terminalName());
            NoSqlSupport.checkTerminal("zk", MATRIX, "term-open",
                    "终端面板可构造且有终端名", () ->
                            assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            try {
                if (client.exists(path)) {
                    client.delete(path, null, true);
                }
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    /**
     * 测试 MongoDB 终端
     */
    @Test
    public void mongoTerminal() throws Throwable {
        String host = System.getProperty("mongo.host", "127.0.0.1:27017");
        String user = System.getProperty("mongo.user", "admin");
        String password = System.getProperty("mongo.password", "mongo@2026");
        String authDb = System.getProperty("mongo.authDatabase", "admin");
        Assume.assumeTrue("MongoDB 不可达", NoSqlSupport.reachable(host));
        MongoTerminalManager.registerHandlers();
        ShellMongoColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-term-mongo");
        connect.setType(ShellPrototype.MONGO);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setMongoAuthDatabase(authDb);
        connect.setConnectTimeOut(5);
        ShellMongoClient client = new ShellMongoClient(connect);
        client.start(5000);
        String db = "qa_mongo_term_" + UUID.randomUUID().toString().substring(0, 8);
        try {
            assertTrue("应已连接", client.isConnected());
            String cmdOut = runOnFx(() -> {
                MongoTerminalPane pane = new MongoTerminalPane();
                pane.init(client, db);
                TerminalCommandHandler handler =
                        TerminalManager.findHandler(
                                MongoTerminalPane.TERMINAL_NAME, "show dbs;");
                if (handler == null) {
                    throw new AssertionError("未找到 show dbs 命令处理器");
                }
                TerminalCommand command = handler.parseCommand("show dbs;");
                TerminalExecuteResult result = handler.execute(command, pane);
                if (result.getException() != null) {
                    throw new AssertionError("show dbs 执行异常", result.getException());
                }
                return String.valueOf(result.getResult());
            });
            NoSqlSupport.checkTerminal("mongo", MATRIX, "term-metadata",
                    "show dbs 走真实命令处理器返回库列表", () ->
                            assertTrue("show dbs 输出不应为空: " + cmdOut, cmdOut != null && !cmdOut.isBlank()));
            String jsOut = runOnFx(() -> {
                MongoTerminalPane pane = new MongoTerminalPane();
                pane.init(client, db);
                return eval(pane.eval("1 + 1"));
            });
            NoSqlSupport.checkTerminal("mongo", MATRIX, "term-eval-script",
                    "eval 走真实 JS 脚本引擎求值", () ->
                            assertTrue("eval(1+1) 应返回 2: " + jsOut, jsOut.contains("2")));
            String name = runOnFx(() -> new MongoTerminalPane().terminalName());
            NoSqlSupport.checkTerminal("mongo", MATRIX, "term-open",
                    "终端面板可构造且有终端名", () ->
                            assertTrue("终端名不应为空", name != null && !name.isBlank()));
        } finally {
            client.close();
        }
    }

    private static ShellConnect redisConnect(String host, String name) {
        String user = System.getProperty("redis.user", "admin");
        String password = System.getProperty("redis.password", "123456");
        ShellConnect connect = new ShellConnect();
        connect.setName(name);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        return connect;
    }

    private static ShellConnect garnetConnect(String host, String name) {
        String user = System.getProperty("garnet.user", "");
        String password = System.getProperty("garnet.password", "123456");
        ShellConnect connect = new ShellConnect();
        connect.setName(name);
        connect.setType(ShellPrototype.GARNET);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        return connect;
    }

    private static ShellConnect kvrocksConnect(String host, String name) {
        String user = System.getProperty("kvrocks.user", "");
        String password = System.getProperty("kvrocks.password", "123456");
        ShellConnect connect = new ShellConnect();
        connect.setName(name);
        connect.setType(ShellPrototype.KVROCKS);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        return connect;
    }

    private static ShellConnect tendisConnect(String host, String name) {
        String user = System.getProperty("tendis.user", "");
        String password = System.getProperty("tendis.password", "123456");
        ShellConnect connect = new ShellConnect();
        connect.setName(name);
        connect.setType(ShellPrototype.TENDIS);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        return connect;
    }
}
