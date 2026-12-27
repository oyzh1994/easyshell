package cn.oyzh.easyshell.mysql;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.object.MysqlRecord;
import cn.oyzh.easyshell.mysql.object.MysqlRecordPrimaryKey;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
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
 * MySQL 生成列设计、DDL 执行和元数据回读集成测试。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class MysqlGeneratedColumnIntegrationTest {

    private static final String HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "33306"));
    private static final String USER = property("mysql.user", "MYSQL_USER", "root");
    private static final String PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "mysql@2026");
    private static final String DATABASE = "easyshell_mysql_generated_it";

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
        dropDatabase();
        MysqlDatabase database = new MysqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropDatabase();
            }
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 执行createsGeneratedColumnsRoundTripsExpressionThrough客户端处理
     */
    @Test
    public void createsGeneratedColumnsAndRoundTripsExpressionThroughClient() {
        String tableName = "create_generated";
        MysqlColumn id = column("id", "BIGINT");
        id.setNullable(false);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        MysqlColumn source = column("source", "VARCHAR");
        source.setSize(200);
        MysqlColumn virtual = column("virtual_value", "VARCHAR");
        virtual.setSize(500);
        virtual.setGeneratedExpression(
                "CONCAT(`source`, ' quoted''value ', 'C:\\\\tmp')");
        virtual.setGeneratedStorage("VIRTUAL");
        virtual.normalizeGeneratedAttributes();
        MysqlColumn stored = column("stored_value", "INT");
        stored.setGeneratedExpression("CHAR_LENGTH(`source`)");
        stored.setGeneratedStorage("STORED");
        stored.normalizeGeneratedAttributes();

        MysqlTable table = table(tableName);
        DBTableCreateParam<MysqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id, source, virtual, stored)));
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, MysqlTableCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("GENERATED ALWAYS AS"));
        client.createTable(param);

        MysqlColumn selectedVirtual = selectedColumn(tableName, "virtual_value");
        MysqlColumn selectedStored = selectedColumn(tableName, "stored_value");
        assertTrue(selectedVirtual.isGenerated());
        assertTrue(selectedVirtual.isVirtual());
        assertTrue(selectedVirtual.getGeneratedExpression(), selectedVirtual.getGeneratedExpression()
                .contains("quoted"));
        assertTrue(selectedStored.isGenerated());
        assertFalse(selectedStored.isVirtual());

        insertAndAssertGeneratedValues(tableName);

        // 使用从 INFORMATION_SCHEMA 还原出的表达式切换存储方式，验证表达式不是仅用于显示。
        selectedVirtual.setGeneratedStorage("STORED");
        selectedVirtual.setChanged(true);
        alterColumn(tableName, selectedVirtual);
        MysqlColumn rebuilt = selectedColumn(tableName, "virtual_value");
        assertTrue(rebuilt.isGenerated());
        assertFalse(rebuilt.isVirtual());
        assertGeneratedValues(tableName);
    }

    /**
     * 执行视图UsesBaseGenerated列Metadata处理
     */
    @Test
    public void viewUsesBaseGeneratedColumnMetadata() {
        String tableName = "view_generated_source";
        String viewName = "view_generated_result";
        client.executeSqlSimple(DATABASE, null, "DROP VIEW IF EXISTS `" + viewName + "`");
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + tableName + "`");
        client.executeSqlSimple(DATABASE, null, """
                CREATE TABLE `view_generated_source` (
                  `id` INT PRIMARY KEY,
                  `source` VARCHAR(100),
                  `calculated` INT GENERATED ALWAYS AS (CHAR_LENGTH(`source`)) VIRTUAL
                )
                """);
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW `" + viewName
                + "` AS SELECT * FROM `" + tableName + "`");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + tableName
                + "`(`id`, `source`) VALUES(1, 'view-value')");

        List<MysqlColumn> viewColumns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, viewName));
        MysqlColumn calculated = viewColumns.stream()
                .filter(column -> "calculated".equals(column.getName()))
                .findFirst().orElseThrow();
        assertTrue(calculated.isGenerated());

        DBRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> selectParam =
                new DBRecordSelectParam<>(DATABASE, null);
        selectParam.setTableName(viewName);
        selectParam.setStart(0L);
        selectParam.setLimit(10L);
        selectParam.setColumns(viewColumns);
        MysqlRecord record = client.viewRecords(selectParam).getFirst();
        assertTrue(record.getColumns().column("calculated").isGenerated());
        assertTrue(record.getProperty("calculated").isReadonly());
    }

    /**
     * 执行rebuilds列ForGeneratedKindStorageChanges处理
     */
    @Test
    public void rebuildsColumnForGeneratedKindAndStorageChanges() {
        String tableName = "alter_generated";
        client.executeSqlSimple(DATABASE, null, """
                CREATE TABLE `alter_generated` (
                  `id` BIGINT NOT NULL,
                  `source` VARCHAR(200),
                  `calculated` INT DEFAULT NULL,
                  PRIMARY KEY (`id`)
                )
                """);

        MysqlColumn calculated = selectedColumn(tableName, "calculated");
        calculated.setGenerated(true);
        calculated.normalizeGeneratedAttributes();
        calculated.setGeneratedExpression("CHAR_LENGTH(`source`)");
        calculated.setGeneratedStorage("VIRTUAL");
        calculated.setChanged(true);
        alterColumn(tableName, calculated);

        MysqlColumn virtual = selectedColumn(tableName, "calculated");
        assertTrue(virtual.isGenerated());
        assertTrue(virtual.isVirtual());
        assertTrue(virtual.getGeneratedExpression().contains("char_length"));

        virtual.setGeneratedStorage("STORED");
        virtual.setChanged(true);
        alterColumn(tableName, virtual);

        MysqlColumn stored = selectedColumn(tableName, "calculated");
        assertTrue(stored.isGenerated());
        assertFalse(stored.isVirtual());

        stored.setGenerated(false);
        stored.normalizeGeneratedAttributes();
        stored.setChanged(true);
        alterColumn(tableName, stored);

        MysqlColumn normal = selectedColumn(tableName, "calculated");
        assertFalse(normal.isGenerated());
        assertNull(normal.getGeneratedExpression());
        assertNull(normal.getGeneratedStorage());
        assertEquals("calculated", selectColumns(tableName).getLast().getName());
    }

    /**
     * 插入AssertGenerated值列表
     *
     * @param tableName 表名称
     */
    private static void insertAndAssertGeneratedValues(String tableName) {
        List<MysqlColumn> columns = selectColumns(tableName);
        MysqlRecord record = new MysqlRecord(columns);
        record.putValue("source", "alpha");
        MysqlRecordPrimaryKey primaryKey = new MysqlRecordPrimaryKey();
        primaryKey.init(new DBColumns<>(columns).column("id"), record);
        DBRecordInsertParam<MysqlRecordPrimaryKey> param = new DBRecordInsertParam<>(DATABASE, null);
        param.setDbName(DATABASE);
        param.setTableName(tableName);
        param.setRecord(record.getRecordData());
        param.setPrimaryKey(primaryKey);
        assertEquals(1, client.insertRecord(param));
        assertNotNull(primaryKey.getReturnData());
        assertGeneratedValues(tableName);
    }

    /**
     * 断言Generated值列表
     *
     * @param tableName 表名称
     */
    private static void assertGeneratedValues(String tableName) {
        DBRecordSelectParam<MysqlColumn, MysqlRecordPrimaryKey> param = new DBRecordSelectParam<>(DATABASE, null);
        param.setDbName(DATABASE);
        param.setTableName(tableName);
        param.setStart(0L);
        param.setLimit(10L);
        List<MysqlRecord> records = client.selectRecords(param);
        assertEquals(1, records.size());
        String virtual = String.valueOf(records.getFirst().getValue("virtual_value"));
        assertTrue(virtual, virtual.contains("alpha"));
        assertTrue(virtual, virtual.contains("quoted'value"));
        Number stored = (Number) records.getFirst().getValue("stored_value");
        assertEquals("alpha".length(), stored.intValue());
    }

    /**
     * 执行alter列处理
     *
     * @param tableName 表名称
     * @param column 列
     */
    private static void alterColumn(String tableName, MysqlColumn column) {
        List<MysqlColumn> columns = selectColumns(tableName);
        columns.replaceAll(candidate -> column.getName().equals(candidate.getName())
                ? column : candidate);
        DBTableAlertParam<MysqlTable> param = new DBTableAlertParam<>(table(tableName));
        param.setTable(table(tableName));
        param.setColumns(DBColumns.of(columns));
        client.alertTable(param);
    }

    /**
     * 获取selected列
     *
     * @param tableName 表名称
     * @param columnName 列名称
     * @return 处理结果
     */
    private static MysqlColumn selectedColumn(String tableName, String columnName) {
        return selectColumns(tableName).stream()
                .filter(column -> columnName.equals(column.getName()))
                .findFirst()
                .orElseThrow();
    }

    /**
     * 查询Columns
     *
     * @param tableName 表名称
     * @return 结果集合
     */
    private static List<MysqlColumn> selectColumns(String tableName) {
        return client.selectColumns(new DBColumnSelectParam(DATABASE, DATABASE, tableName));
    }

    /**
     * 获取表
     *
     * @param tableName 表名称
     * @return 处理结果
     */
    private static MysqlTable table(String tableName) {
        MysqlTable table = new MysqlTable();
        table.setDbName(DATABASE);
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
    private static MysqlColumn column(String name, String type) {
        MysqlColumn column = new MysqlColumn(name);
        column.setType(type);
        column.setNullable(true);
        return column;
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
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
        ShellMysqlClient client = new ShellMysqlClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    /**
     * 执行drop数据库处理
     */
    private static void dropDatabase() {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
    }

    /**
     * 获取属性
     *
     * @param property 属性
     * @param environment 参数
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    /**
     * 判断是否为Reachable
     *
     * @param host 主机
     * @param port 端口
     * @return 是否满足条件
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
