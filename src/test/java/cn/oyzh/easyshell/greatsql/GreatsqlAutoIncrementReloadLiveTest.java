package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * GreatSQL 修改 AUTO_INCREMENT 后重新读取的真实链路测试。
 *
 * <p>GreatSQL 8 默认把 information_schema.TABLES 的统计缓存 86400 秒，
 * `ALTER TABLE ... AUTO_INCREMENT = n` 执行成功后立刻回读仍是旧值，
 * 表现为设计页保存后自增回显不变。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlAutoIncrementReloadLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));

    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");

    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");

    private static final String DATABASE = "easyshell_greatsql_auto_increment_it";

    private static final String TABLE = "t_auto";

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
        client.createTable(GreatsqlAutoIncrementReloadLiveTest.table());
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + TABLE + "` (`name`) VALUES ('a'), ('b'), ('c')");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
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
     * 改大自增值后，重新读取必须拿到新值
     */
    @Test
    public void changedAutoIncrementIsReadBack() {
        GreatsqlTable before = client.selectTable(GreatsqlAutoIncrementReloadLiveTest.param());
        assertNotNull(before);
        assertNotNull(before.getAutoIncrement());

        GreatsqlTable change = new GreatsqlTable();
        change.setDbName(DATABASE);
        change.setName(TABLE);
        // 先以当前库中读到的值建立原始快照，再改成新值，等价于设计页加载后用户手工改自增
        change.setAutoIncrement(before.getAutoIncrement());
        change.setAutoIncrement(12L);
        DBTableAlertParam<GreatsqlTable> alertParam = new DBTableAlertParam<>(change);
        client.alertTable(alertParam);

        GreatsqlTable after = client.selectTable(GreatsqlAutoIncrementReloadLiveTest.param());
        assertNotNull(after);
        assertEquals(Long.valueOf(12L), after.getAutoIncrement());

        List<GreatsqlTable> tables = client.selectTables(GreatsqlAutoIncrementReloadLiveTest.param());
        GreatsqlTable listed = tables.stream()
                .filter(table -> TABLE.equalsIgnoreCase(table.getName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("table not found: " + tables));
        assertEquals(Long.valueOf(12L), listed.getAutoIncrement());
    }

    /**
     * 构造表查询参数
     *
     * @return 参数
     */
    private static DBTableSelectParam param() {
        DBTableSelectParam param = new DBTableSelectParam(DATABASE, null);
        param.setTableName(TABLE);
        return param;
    }

    /**
     * 构造建表参数
     *
     * @return 参数
     */
    private static DBTableCreateParam<GreatsqlTable> table() {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName(DATABASE);
        table.setName(TABLE);
        List<GreatsqlColumn> columns = new ArrayList<>();
        GreatsqlColumn id = new GreatsqlColumn("id");
        id.setType("BIGINT");
        id.setNullable(false);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        columns.add(id);
        GreatsqlColumn name = new GreatsqlColumn("name");
        name.setType("varchar");
        name.setSize(32);
        name.setNullable(true);
        columns.add(name);
        DBTableCreateParam<GreatsqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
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
            socket.connect(new InetSocketAddress(host, port), 1500);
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
