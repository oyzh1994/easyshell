package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * GreatSQL 字段类型变更的真实链路测试。
 *
 * <p>设计页把字段改成字符串类型但没填长度时，生成的 DDL 必须带推荐长度，
 * 否则 GreatSQL 报 syntax error near 'NULL COMMENT ...'。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlColumnAlterLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));

    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");

    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");

    private static final String DATABASE = "easyshell_greatsql_column_alter_it";

    private static final String TABLE = "t_log";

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
        client.createTable(GreatsqlColumnAlterLiveTest.table());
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
     * 改类型为字符串但没填长度时，DDL 要自动补推荐长度
     */
    @Test
    public void changingToVarcharWithoutSizeUsesSuggestSize() {
        GreatsqlColumn column = GreatsqlColumnAlterLiveTest.column("log");
        assertEquals("text", column.getType().toLowerCase());
        assertNull(column.getSize());
        // 模拟用户在设计页把类型改成 varchar，长度留空
        column.initStatus();
        column.setType("varchar");
        assertTrue(column.isChanged());

        client.alertTable(GreatsqlColumnAlterLiveTest.alertParam(column));

        GreatsqlColumn reloaded = GreatsqlColumnAlterLiveTest.column("log");
        assertEquals("varchar", reloaded.getType().toLowerCase());
        assertEquals(Integer.valueOf(255), reloaded.getSize());
    }

    /**
     * 查询指定字段
     *
     * @param name 字段名
     * @return 字段
     */
    private static GreatsqlColumn column(String name) {
        List<GreatsqlColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, TABLE));
        return columns.stream()
                .filter(column -> name.equalsIgnoreCase(column.getName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("column not found: " + name + " in " + columns));
    }

    /**
     * 构造修改表参数
     *
     * @param column 字段
     * @return 参数
     */
    private static DBTableAlertParam<GreatsqlTable> alertParam(GreatsqlColumn column) {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName(DATABASE);
        table.setName(TABLE);
        DBTableAlertParam<GreatsqlTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(column)));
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
        GreatsqlColumn log = new GreatsqlColumn("log");
        log.setType("TEXT");
        log.setNullable(true);
        columns.add(log);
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
