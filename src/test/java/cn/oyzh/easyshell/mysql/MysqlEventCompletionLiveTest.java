package cn.oyzh.easyshell.mysql;

import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * 事件设计页表名补全的真实链路测试。
 *
 * <p>事件设计页的「定义」编辑器是查询编辑器，但页面没有绑定补全上下文，
 * {@code connectId} 与作用域为空，补全只能拿到关键字。这里验证绑定上下文后
 * 该连接该库的表确实进得了补全候选，而空上下文下（原表现）候选为空。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class MysqlEventCompletionLiveTest {

    private static final String HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "33306"));

    private static final String USER = property("mysql.user", "MYSQL_USER", "root");

    private static final String PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "mysql@2026");

    private static final String DATABASE = "easyshell_mysql_event_completion_it";

    private static final long TIMEOUT_MS = 15000L;

    private static ShellMysqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellMysqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        MysqlDatabase database = new MysqlDatabase();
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
                ShellMysqlQueryUtil.release(client);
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
     * 绑定连接与本库后，表名要进补全候选；空上下文下候选为空（原表现）
     *
     * @throws Exception 异常
     */
    @Test
    public void tableIsAvailableForBoundContext() throws Exception {
        // 事件设计页打开时补全索引的激活入口会做的事
        ShellMysqlQueryUtil.useScope(client, DATABASE);
        ShellQueryIndex<?, ?, ?, ?, ?, ?, ?> index = ShellMysqlQueryUtil.index(client.iid());
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        while (!index.scopeOf(DATABASE).isLoaded() && System.currentTimeMillis() < deadline) {
            Thread.sleep(100);
        }
        assertTrue("补全索引未在超时内加载完成", index.scopeOf(DATABASE).isLoaded());

        List<MysqlTable> tables = ShellMysqlQueryUtil.getTables(client.iid(), DATABASE);
        assertTrue("事件设计页应能补全出 t_log，实际候选: "
                        + tables.stream().map(MysqlTable::getName).toList(),
                tables.stream().anyMatch(table -> "t_log".equalsIgnoreCase(table.getName())));

        // 没有连接上下文时拿到的是另一份空索引，正是页面没接线时的表现
        assertTrue("未绑定上下文时不应有表名候选",
                ShellMysqlQueryUtil.getTables("unbound-connect", DATABASE).isEmpty());
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellMysqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MYSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellMysqlClient shellClient = new ShellMysqlClient(connect);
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
