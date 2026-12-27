package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * PostgreSQL 内部类型 "char" 的元数据回读集成测试。
 * <p>
 * {@code pg_type.typname=char}（单字节内部类型）与 {@code bpchar}（char(n)）是两种类型，
 * FORMAT_TYPE 对前者输出带引号的 {@code "char"}。约定：类型名保持数据库原始写法，界面显示 {@code "char"}，
 * 不能再被大写归一成不存在的 {@code "CHAR"}。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class PostgresqlInternalCharTypeIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));
    private static final String USER = property("pg.user", "PG_USER", "postgres");
    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");
    private static final String SCHEMA = "easyshell_pg_char_it";

    private static ShellPostgresqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        Assume.assumeFalse("PostgreSQL password was not provided", PASSWORD.isBlank());
        ShellJdbcDriverContext.initialize();
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
        client = openClient();
        dropSchema();
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropSchema();
            }
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 内部类型 "char" 按数据库原始名字回读，char(n) 保持 character(n)
     */
    @Test
    public void readsInternalCharAsIs() {
        String tableName = "dt_internal_char";
        client.executeSqlSimple(null, null, "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName + "\"("
                + "\"id\" INTEGER, "
                + "\"c_internal\" \"char\", "
                + "\"c_char\" char(4))");

        PostgresqlColumn internal = selectedColumn(tableName, "c_internal");
        // FORMAT_TYPE 对内部单字节类型的输出就是带引号的小写 "char"，不做任何改写
        assertEquals("\"char\"", internal.getType());
        assertNull(internal.getSize());

        PostgresqlColumn char4 = selectedColumn(tableName, "c_char");
        assertEquals("character", char4.getType());
        assertEquals(Integer.valueOf(4), char4.getSize());
    }

    /**
     * 回读后的类型可以直接用于重建表，类型名保持原始写法
     */
    @Test
    public void regeneratesCreateSqlForInternalChar() {
        String tableName = "dt_internal_char_ddl";
        client.executeSqlSimple(null, null, "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName + "\"("
                + "\"id\" INTEGER, "
                + "\"c_internal\" \"char\")");

        List<PostgresqlColumn> columns = selectColumns(tableName);
        PostgresqlTable table = new PostgresqlTable();
        table.setName(tableName);
        table.setSchema(SCHEMA);
        DBTableCreateParam<PostgresqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, PostgresqlTableCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("\"c_internal\" \"char\""));
        assertFalse(sql, sql.contains("\"CHAR\""));
    }

    /**
     * 查询字段
     *
     * @param tableName 表名称
     * @return 处理结果
     */
    private static List<PostgresqlColumn> selectColumns(String tableName) {
        return client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName));
    }

    /**
     * 查询单个字段
     *
     * @param tableName  表名称
     * @param columnName 字段名称
     * @return 处理结果
     */
    private static PostgresqlColumn selectedColumn(String tableName, String columnName) {
        return selectColumns(tableName).stream()
                .filter(column -> columnName.equals(column.getName()))
                .findFirst()
                .orElseThrow();
    }

    /**
     * 删除测试模式
     */
    private static void dropSchema() {
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient client = new ShellPostgresqlClient(connect);
        client.start(5000);
        assertNotNull(client);
        return client;
    }

    /**
     * 判断端点是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 结果
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 800);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取配置
     *
     * @param key          属性键
     * @param envKey       环境变量键
     * @param defaultValue 默认值
     * @return 处理结果
     */
    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
