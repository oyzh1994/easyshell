package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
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
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * PostgreSQL 生成列设计、DDL 执行与元数据回读集成测试。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class PostgresqlGeneratedColumnIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));
    private static final String USER = property("pg.user", "PG_USER", "postgres");
    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");
    private static final String SCHEMA = "easyshell_pg_generated_it";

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
     * 建表 → 回读生成列元数据 → 生成列参与查询
     */
    @Test
    public void createsGeneratedColumnsAndRoundTripsExpressionThroughClient() {
        String tableName = "create_generated";
        PostgresqlColumn id = column("id", "INTEGER");
        id.setNullable(false);
        id.setPrimaryKey(true);
        PostgresqlColumn source = column("c_text", "TEXT");
        PostgresqlColumn stored = column("c_upper", "TEXT");
        stored.setGeneratedExpression("upper(\"c_text\")");
        stored.setGeneratedStorage(PostgresqlColumn.STORAGE_STORED);
        stored.normalizeGeneratedAttributes();
        PostgresqlColumn virtual = column("c_short", "TEXT");
        virtual.setGeneratedExpression("left(\"c_text\", 3)");
        virtual.setGeneratedStorage(PostgresqlColumn.STORAGE_VIRTUAL);
        virtual.normalizeGeneratedAttributes();

        PostgresqlTable table = table(tableName);
        DBTableCreateParam<PostgresqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id, source, stored, virtual)));
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, PostgresqlTableCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("GENERATED ALWAYS AS"));
        client.createTable(param);

        PostgresqlColumn selectedStored = selectedColumn(tableName, "c_upper");
        PostgresqlColumn selectedVirtual = selectedColumn(tableName, "c_short");
        assertTrue(selectedStored.isGenerated());
        assertEquals(PostgresqlColumn.STORAGE_STORED, selectedStored.getGeneratedStorage());
        assertFalse(selectedStored.isVirtual());
        assertNull(selectedStored.getDefaultValue());
        assertTrue(selectedStored.getGeneratedExpression(), selectedStored.getGeneratedExpression()
                .toLowerCase().contains("upper"));

        assertTrue(selectedVirtual.isGenerated());
        assertEquals(PostgresqlColumn.STORAGE_VIRTUAL, selectedVirtual.getGeneratedStorage());
        assertTrue(selectedVirtual.isVirtual());

        // 生成列不参与写入，读出来由数据库计算
        insertAndAssertGeneratedValues(tableName, "ALPHA", "alp");
    }

    /**
     * 表达式变更、存储方式变更、退回普通列
     */
    @Test
    public void altersGeneratedColumnDefinition() {
        String tableName = "alter_generated";
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName + "\" ("
                + "\"id\" INTEGER NOT NULL PRIMARY KEY,"
                + "\"c_text\" TEXT,"
                + "\"c_upper\" TEXT GENERATED ALWAYS AS (upper(\"c_text\")) STORED)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                + "\"(\"id\", \"c_text\") VALUES(1, 'alpha')");

        // 表达式变更：原位 SET EXPRESSION，索引与注释都不丢
        PostgresqlColumn upper = selectedColumn(tableName, "c_upper");
        assertEquals(PostgresqlColumn.STORAGE_STORED, upper.getGeneratedStorage());
        upper.setGeneratedExpression("lower(\"c_text\")");
        upper.setChanged(true);
        assertFalse(upper.requiresGeneratedColumnRebuild());
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam(tableName,
                DBColumns.of(List.of(upper))), PostgresqlTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains("SET EXPRESSION AS (lower(\"c_text\"))"));
        alterColumn(tableName, upper);
        PostgresqlColumn lowered = selectedColumn(tableName, "c_upper");
        assertTrue(lowered.getGeneratedExpression(), lowered.getGeneratedExpression()
                .toLowerCase().contains("lower"));
        assertEquals("alpha", recordValue(tableName, "c_upper"));

        // 存储方式变更：PostgreSQL 不能原地改，删除后按新定义重建
        lowered.setGeneratedStorage(PostgresqlColumn.STORAGE_VIRTUAL);
        lowered.setChanged(true);
        assertTrue(lowered.requiresGeneratedColumnRebuild());
        alterColumn(tableName, lowered);
        PostgresqlColumn virtualColumn = selectedColumn(tableName, "c_upper");
        assertTrue(virtualColumn.isGenerated());
        assertTrue(virtualColumn.isVirtual());
        assertEquals("alpha", recordValue(tableName, "c_upper"));

        // 退回普通列
        virtualColumn.setGenerated(false);
        virtualColumn.normalizeGeneratedAttributes();
        virtualColumn.setChanged(true);
        alterColumn(tableName, virtualColumn);
        PostgresqlColumn normal = selectedColumn(tableName, "c_upper");
        assertFalse(normal.isGenerated());
        assertNull(normal.getGeneratedExpression());
        assertNull(normal.getGeneratedStorage());
    }

    /**
     * 真实示例表的生成列（demo.dt_demo_text.c_upper）回读后必须通过校验
     */
    @Test
    public void readsRealGeneratedColumnAsValid() {
        Assume.assumeTrue("demo.dt_demo_text does not exist",
                client.selectTable(client.tableParam(null, "demo", "dt_demo_text")) != null);
        List<PostgresqlColumn> columns = client.selectColumns(
                new DBColumnSelectParam(null, "demo", "dt_demo_text"));
        PostgresqlColumn upper = columns.stream()
                .filter(column -> "c_upper".equals(column.getName()))
                .findFirst()
                .orElseThrow();
        assertTrue(upper.isGenerated());
        assertFalse("生成列表达式缺失会被判为无效列", upper.isInvalid());
        assertTrue(upper.getGeneratedExpression(), upper.getGeneratedExpression()
                .toLowerCase().contains("upper"));
        assertEquals(PostgresqlColumn.STORAGE_STORED, upper.getGeneratedStorage());
        assertNull(upper.getDefaultValue());
    }

    /**
     * 插入数据并断言生成列取值
     *
     * @param tableName 表名称
     * @param expectedUpper 期望的大写值
     * @param expectedShort 期望的截断值
     */
    private static void insertAndAssertGeneratedValues(String tableName, String expectedUpper,
                                                       String expectedShort) {
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + tableName
                + "\"(\"id\", \"c_text\") VALUES(1, 'alpha')");
        assertEquals(expectedUpper, recordValue(tableName, "c_upper"));
        assertEquals(expectedShort, recordValue(tableName, "c_short"));
    }

    /**
     * 查询单列取值
     *
     * @param tableName  表名称
     * @param columnName 列名称
     * @return 处理结果
     */
    private static String recordValue(String tableName, String columnName) {
        DBRecordSelectParam<PostgresqlColumn, ?> param = new DBRecordSelectParam<>(null, SCHEMA);
        param.setSchema(SCHEMA);
        param.setTableName(tableName);
        param.setStart(0L);
        param.setLimit(10L);
        List<PostgresqlRecord> records = client.selectRecords(param);
        assertFalse(records.isEmpty());
        Object value = records.getFirst().getValue(columnName);
        return value == null ? null : value.toString();
    }

    /**
     * 修改单列
     *
     * @param tableName 表名称
     * @param column    列
     */
    private static void alterColumn(String tableName, PostgresqlColumn column) {
        List<PostgresqlColumn> columns = selectColumns(tableName);
        columns.replaceAll(candidate -> column.getName().equals(candidate.getName())
                ? column : candidate);
        PostgresqlTable table = table(tableName);
        DBTableAlertParam<PostgresqlTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        client.alertTable(param);
    }

    /**
     * 获取改表参数
     *
     * @param tableName 表名称
     * @param columns   字段
     * @return 处理结果
     */
    private static DBTableAlertParam<PostgresqlTable> alertParam(String tableName,
                                                                 DBColumns<PostgresqlColumn> columns) {
        PostgresqlTable table = table(tableName);
        DBTableAlertParam<PostgresqlTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(columns);
        return param;
    }

    /**
     * 获取单列
     *
     * @param tableName  表名称
     * @param columnName 列名称
     * @return 处理结果
     */
    private static PostgresqlColumn selectedColumn(String tableName, String columnName) {
        return selectColumns(tableName).stream()
                .filter(column -> columnName.equals(column.getName()))
                .findFirst()
                .orElseThrow();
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
     * 获取表
     *
     * @param tableName 表名称
     * @return 处理结果
     */
    private static PostgresqlTable table(String tableName) {
        PostgresqlTable table = new PostgresqlTable();
        table.setSchema(SCHEMA);
        table.setName(tableName);
        return table;
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @return 处理结果
     */
    private static PostgresqlColumn column(String name, String type) {
        PostgresqlColumn column = new PostgresqlColumn();
        column.setName(name);
        column.setType(type);
        column.setSchema(SCHEMA);
        column.setNullable(true);
        return column;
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
