package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.terminal.ShellDBTerminalCompletion;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryUtil;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 数据库终端补全的真实索引链路测试。
 * <p>
 * 终端与查询页共用同一份补全索引；这里验证当前连接当前库的表名能被拉取，
 * 并按终端的评分规则被 Tab 补全选中。
 *
 * @since 2026-12-09
 *
 * @author oyzh
 */
public class GreatsqlTerminalCompletionLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));

    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");

    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");

    private static final String DATABASE = "easyshell_greatsql_terminal_completion_it";

    private static final long TIMEOUT_MS = 15000L;

    private static ShellGreatsqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellGreatsqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        GreatsqlDatabase database = new GreatsqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE t_log (id INT PRIMARY KEY AUTO_INCREMENT, content VARCHAR(50))");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                ShellGreatsqlQueryUtil.release(client);
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 当前库的表名能被 Tab 补全选中
     *
     * @throws Exception 异常
     */
    @Test
    public void tableFromQueryIndexIsClosestMatch() throws Exception {
        ShellGreatsqlQueryUtil.useScope(client, DATABASE);
        ShellQueryIndex<?, ?, ?, ?, ?, ?, ?> index = ShellGreatsqlQueryUtil.index(client.iid());
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        while (!index.scopeOf(DATABASE).isLoaded() && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
        }
        assertTrue("补全索引未在超时内加载完成", index.scopeOf(DATABASE).isLoaded());

        List<ShellDBTerminalCompletion.Candidate> candidates = new ArrayList<>();
        ShellGreatsqlQueryUtil.getTables(client.iid(), DATABASE).stream()
                .map(GreatsqlTable::getName)
                .filter(name -> name != null && !name.isBlank())
                .forEach(name -> candidates.add(new ShellDBTerminalCompletion.Candidate(
                        name, DBSqlQueryPromptCategory.TABLE)));
        for (String keyword : DBUtil.SQL_KEYWORDS) {
            candidates.add(new ShellDBTerminalCompletion.Candidate(keyword, DBSqlQueryPromptCategory.KEYWORD));
        }
        assertEquals("t_log", ShellDBTerminalCompletion.best("t_l", "FROM", candidates));
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellGreatsqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellGreatsqlClient shellClient = new ShellGreatsqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    /**
     * 测试数据库端口是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 结果
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取配置
     *
     * @param key          系统属性名
     * @param env          环境变量名
     * @param defaultValue 默认值
     * @return 配置值
     */
    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
