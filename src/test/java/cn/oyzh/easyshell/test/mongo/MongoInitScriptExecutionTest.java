package cn.oyzh.easyshell.test.mongo;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.script.MongoScriptParser;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.query.mongo.ShellMongoQueryUtil;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 验证 docker/mongo 下的初始化脚本内容可直接粘贴到查询窗口执行：
 * 脚本使用 mongosh 的 db.getSiblingDB 别名写法，解析器需要正确拆分，
 * 执行引擎需要支持别名、NumberInt/BinData/Timestamp 等 mongosh 构造。
 * <p>
 * 端点通过 -Dmongo.host / -Dmongo.port / -Dmongo.user / -Dmongo.password / -Dmongo.authDatabase 覆盖。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class MongoInitScriptExecutionTest {

    private static final String HOST = System.getProperty("mongo.host", "127.0.0.1");

    private static final int PORT = Integer.parseInt(System.getProperty("mongo.port", "27017"));

    private static final String USER = System.getProperty("mongo.user", "admin");

    private static final String PASSWORD = System.getProperty("mongo.password", "mongo@2026");

    private static final String AUTH_DB = System.getProperty("mongo.authDatabase", "admin");

    private static final Path SCRIPT_DIR = Path.of("docker", "mongo");

    private static ShellMongoClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MongoDB endpoint is not reachable", reachable(HOST, PORT));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MONGO);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setMongoAuthDatabase(AUTH_DB);
        connect.setConnectTimeOut(5);
        client = new ShellMongoClient(connect);
        client.start(5000);
        assertTrue("client should connect", client.isConnected());
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    /**
     * init.js 全文可执行，且每条语句都成功
     */
    @Test
    public void executesInitScript() {
        runScript("init.js", "demo");
    }

    /**
     * complex-init.js 全文可执行，且每条语句都成功
     */
    @Test
    public void executesComplexInitScript() {
        runScript("complex-init.js", "demo_complex");
    }

    private void runScript(String fileName, String dbName) {
        String script = readScript(fileName);
        List<String> statements = MongoScriptParser.getParser(script).parseScript();
        assertFalse(fileName + " should produce statements", statements.isEmpty());

        DBQueryResults<ShellMongoExecuteResult> results = client.executeScript(dbName, script);
        assertTrue("script level error: " + results.getErrMsg(), results.isSuccess());
        assertTrue("no statement results", results.getResults() != null);

        int index = 0;
        for (ShellMongoExecuteResult result : results.getResults()) {
            index++;
            String stmt = statements.get(index - 1);
            assertTrue(fileName + " statement #" + index + " failed: " + stmt + " -> " + result.getMsg(),
                    result.isSuccess());
            // 初始化脚本全是 DDL / 写入语句，不应产生结果集列。
            // 否则查询页 hasQueryResult() 会误判为查询，弹出"结果 N / 数据总数: 1"的 tab。
            assertFalse(fileName + " statement #" + index + " should NOT open a query tab: " + stmt,
                    ShellMongoQueryUtil.hasQueryResult(result));
        }
        assertEquals("statement count", statements.size(), results.getResults().size());
    }

    private static String readScript(String fileName) {
        try {
            return Files.readString(SCRIPT_DIR.resolve(fileName), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("read script failed: " + fileName, e);
        }
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
