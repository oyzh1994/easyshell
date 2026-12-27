package cn.oyzh.easyshell.mysql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.object.MysqlCheck;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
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
import cn.oyzh.fx.db.param.DBCheckSelectParam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * MySQL 表注释变更的真实链路测试。
 *
 * <p>同时新增字段和检查约束时，表注释必须与前面的子句用逗号分隔，
 * 否则 MySQL 报 syntax error near 'COMMENT = ...'。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class MysqlTableCommentAlterLiveTest {

    private static final String HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "33306"));

    private static final String USER = property("mysql.user", "MYSQL_USER", "root");

    private static final String PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "mysql@2026");

    private static final String DATABASE = "easyshell_mysql_table_comment_it";

    private static final String TABLE = "t_comment";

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
        client.createTable(MysqlTableCommentAlterLiveTest.table());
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
     * 新增字段、检查约束并修改表注释：整条 ALTER 要能执行成功
     */
    @Test
    public void commentWithColumnAndCheckAltersSuccessfully() {
        MysqlColumn age = new MysqlColumn("age");
        age.setType("int");
        age.setNullable(true);
        age.setCreated(true);

        MysqlCheck check = new MysqlCheck("check_age_over_1");
        check.setClause("age > 1");
        check.setCreated(true);

        MysqlTable table = new MysqlTable();
        table.setDbName(DATABASE);
        table.setName(TABLE);
        // 建表时无注释，先建立原始快照再写入新注释，ALTER 才会生成 COMMENT 子句
        table.setComment(null);
        table.commitCurrentData();
        table.setComment("111");
        DBTableAlertParam<MysqlTable> param = new DBTableAlertParam<>(table);
        param.setColumns(DBColumns.of(List.of(age)));
        param.setChecks(DBChecks.of(List.of(check)));

        client.alertTable(param);

        MysqlTable reloaded = client.selectTable(MysqlTableCommentAlterLiveTest.tableParam());
        assertEquals("111", reloaded.getComment());
        assertTrue(MysqlTableCommentAlterLiveTest.columnExists("age"));
        assertFalse(client.selectChecks(checkParam()).isEmpty());
    }

    /**
     * 构造表查询参数
     *
     * @return 参数
     */
    private static DBTableSelectParam tableParam() {
        DBTableSelectParam param = new DBTableSelectParam(DATABASE, null);
        param.setTableName(TABLE);
        return param;
    }

    /**
     * 判断字段是否存在
     *
     * @param name 字段名
     * @return 结果
     */
    private static boolean columnExists(String name) {
        List<MysqlColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, TABLE));
        return columns.stream().anyMatch(column -> name.equalsIgnoreCase(column.getName()));
    }

    /**
     * 构造检查约束查询参数
     *
     * @return 参数
     */
    private static DBCheckSelectParam checkParam() {
        return new DBCheckSelectParam(DATABASE, null, TABLE);
    }

    /**
     * 构造建表参数
     *
     * @return 参数
     */
    private static DBTableCreateParam<MysqlTable> table() {
        MysqlTable table = new MysqlTable();
        table.setDbName(DATABASE);
        table.setName(TABLE);
        List<MysqlColumn> columns = new ArrayList<>();
        MysqlColumn id = new MysqlColumn("id");
        id.setType("BIGINT");
        id.setNullable(false);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        columns.add(id);
        DBTableCreateParam<MysqlTable> param = new DBTableCreateParam<>(table);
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
