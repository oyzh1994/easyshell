package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveDatabase;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.hive.object.HiveRecordFilter;
import cn.oyzh.easyshell.hive.object.HiveRecordPrimaryKey;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Hive 专用协议客户端真库集成测试。
 * <p>
 * 直连 Docker 中的 HiveServer2（默认 127.0.0.1:10000/default），覆盖连接元数据、
 * database、表设计（分区/外部表/存储格式/默认值/修改表）、视图、记录读取与追加、
 * 分区写入与 SQL 执行；UPDATE/DELETE 等 append-only 限制按 Hive 非 ACID 表语义显式断言。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveClientIntegrationTest {

    private static final String HOST = property("hive.host", "HIVE_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("hive.port", "HIVE_PORT", "10000"));

    private static final String USER = property("hive.user", "HIVE_USER", "hive");

    private static final String PASSWORD = property("hive.password", "HIVE_PASSWORD", "");

    private static final String DATABASE = property("hive.database", "HIVE_DATABASE", "default");

    private static final String TABLE = "hn_it_table";

    private static final String PARTITIONED = "hn_it_part";

    private static final String VIEW = "hn_it_view";

    private static final String SOURCE = "hn_it_src";

    private static ShellHiveClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Hive endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellHiveColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.HIVE);
        connect.setName("hive-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellHiveClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        cleanup();
    }

    @AfterClass
    public static void tearDown() {
        try {
            cleanup();
        } catch (Exception ignored) {
        }
        if (client != null) {
            client.close();
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static DBTableSelectParam tableParam(String dbName, String name) {
        DBTableSelectParam param = new DBTableSelectParam(dbName, null);
        param.setTableName(name);
        return param;
    }

    private static void execute(String sql) {
        client.executeSqlSimple(DATABASE, null, sql);
    }

    private static void cleanup() {
        for (String view : List.of(VIEW)) {
            try {
                execute("DROP VIEW IF EXISTS " + view);
            } catch (Exception ignored) {
            }
        }
        for (String table : List.of(TABLE, PARTITIONED, SOURCE)) {
            try {
                execute("DROP TABLE IF EXISTS " + table);
            } catch (Exception ignored) {
            }
        }
    }

    private static Object scalar(String sql) {
        DBQueryResults<?> results = client.executeSql(DATABASE, null, sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertNotNull(result.getRecords());
        assertFalse("expected rows for: " + sql, result.getRecords().isEmpty());
        return result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
    }

    private static long count(String sql) {
        return ((Number) scalar(sql)).longValue();
    }

    private static HiveColumn copyColumn(List<HiveColumn> columns, String name) {
        HiveColumn source = columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        HiveColumn copy = new HiveColumn(source.getName());
        copy.copy(source);
        copy.initStatus();
        copy.setPosition(source.getPosition());
        return copy;
    }

    @Test
    public void connectionAndDatabaseLifecycle() {
        assertTrue(client.selectVersion().startsWith("4.0.1"));
        assertTrue(client.selectProduct().toLowerCase(Locale.ROOT).contains("hive"));
        assertEquals(DATABASE, client.databaseName(null));
        assertTrue(client.databaseNames().contains("default"));
        assertTrue(client.selectDatabases().stream().anyMatch(d -> "default".equalsIgnoreCase(d.getName())));
        assertTrue(client.supportDatabaseComment());
        assertFalse(client.supportDatabaseCommentUpdate());

        String dbName = "hn_it_db";
        try {
            execute("DROP DATABASE IF EXISTS " + dbName + " CASCADE");
        } catch (Exception ignored) {
        }
        HiveDatabase database = (HiveDatabase) client.newDatabase();
        database.setName(dbName);
        database.setComment("hive integration db");
        client.createDatabase(database);
        assertTrue(client.existDatabase(dbName));
        HiveDatabase loaded = client.database(dbName);
        assertNotNull(loaded);
        assertEquals("hive integration db", loaded.getComment());
        assertFalse(loaded.getLocation() == null || loaded.getLocation().isBlank());
        Exception alter = assertThrows(Exception.class, () -> client.alterDatabase(loaded));
        assertTrue(alter.getMessage().toLowerCase(Locale.ROOT).contains("alter"));
        client.dropDatabase(dbName);
        assertFalse(client.existDatabase(dbName));
        Exception dropDefault = assertThrows(Exception.class, () -> client.dropDatabase("default"));
        assertNotNull(dropDefault.getMessage());
    }

    @Test
    public void tableDesignAndAlertLifecycle() {
        cleanup();
        HiveTable table = new HiveTable(TABLE);
        table.setDbName(DATABASE);
        table.setComment("hive qa table");

        table.setStoredAs("PARQUET");

        HiveColumn id = new HiveColumn("id");
        id.setType("INT");
        HiveColumn name = new HiveColumn("name");
        name.setType("STRING");
        HiveColumn amount = new HiveColumn("amount");
        amount.setType("DECIMAL");
        amount.setSize(10);
        amount.setDigits(2);
        HiveColumn flag = new HiveColumn("flag");
        flag.setType("BOOLEAN");
        HiveColumn age = new HiveColumn("age");
        age.setType("INT");
        age.setDefaultValue("7");
        DBTableCreateParam<HiveTable> create = new DBTableCreateParam<>(table);
        create.setDbName(DATABASE);
        create.setColumns(DBColumns.of(List.of(id, name, amount, flag, age)));
        client.createTable(create);

        DBTableSelectParam full = tableParam(DATABASE, TABLE);
        full.setFull(true);
        HiveTable loaded = client.selectTable(full);
        assertNotNull(loaded);
        assertEquals("hive qa table", loaded.getComment());

        assertEquals("PARQUET", loaded.getStoredAs());
        assertTrue(loaded.getLocation() != null && !loaded.getLocation().isBlank());

        List<HiveColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, TABLE));
        assertEquals(5, columns.size());
        HiveColumn loadedDecimal = columns.stream().filter(c -> "amount".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertTrue(loadedDecimal.getType().toUpperCase(Locale.ROOT).startsWith("DECIMAL"));
        HiveColumn loadedAge = columns.stream().filter(c -> "age".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertEquals("7", loadedAge.getDefaultValueString());

        String showCreate = client.showCreateTable(loaded);
        assertNotNull(showCreate);
        assertTrue(showCreate.toUpperCase(Locale.ROOT).contains("CREATE"));
        assertTrue(showCreate.toUpperCase(Locale.ROOT).contains("PARQUET"));

        // 修改表：加列、改名、改类型、改表注释
        HiveColumn idEdit = copyColumn(columns, "id");
        idEdit.setType("BIGINT");
        idEdit.setChanged(true);
        HiveColumn nameEdit = copyColumn(columns, "name");
        nameEdit.setName("title");
        nameEdit.setChanged(true);
        HiveColumn amountEdit = copyColumn(columns, "amount");
        HiveColumn flagEdit = copyColumn(columns, "flag");
        HiveColumn ageEdit = copyColumn(columns, "age");
        HiveColumn extra = new HiveColumn("extra");
        extra.setType("INT");
        extra.setCreated(true);
        HiveTable alertTable = new HiveTable(TABLE);
        alertTable.setDbName(DATABASE);
        alertTable.originalData().putAll(loaded.originalData());
        alertTable.currentData().putAll(loaded.currentData());
        alertTable.setName(TABLE);
        alertTable.setOriginalName(TABLE);
        alertTable.setComment("hive qa table updated");
        DBTableAlertParam<HiveTable> alert = new DBTableAlertParam<>(alertTable);
        alert.setDbName(DATABASE);
        alert.setColumns(DBColumns.of(List.of(idEdit, nameEdit, amountEdit, flagEdit, ageEdit, extra)));
        client.alertTable(alert);

        List<HiveColumn> afterAlert = client.selectColumns(new DBColumnSelectParam(DATABASE, null, TABLE));
        assertEquals(6, afterAlert.size());
        assertTrue(afterAlert.stream().anyMatch(c -> "extra".equalsIgnoreCase(c.getName())));
        assertTrue(afterAlert.stream().anyMatch(c -> "title".equalsIgnoreCase(c.getName())));
        assertTrue(afterAlert.stream().noneMatch(c -> "name".equalsIgnoreCase(c.getName())));
        HiveColumn widened = afterAlert.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertEquals("BIGINT", widened.getType().toUpperCase(Locale.ROOT));
        HiveTable afterLoad = client.selectTable(full);
        assertEquals("hive qa table updated", afterLoad.getComment());

        // 克隆、重命名、截断、删除
        client.cloneTable(new DBCloneParam(DATABASE, null, TABLE, "hn_it_clone", true));
        assertNotNull(client.selectTable(tableParam(DATABASE, "hn_it_clone")));
        client.renameTable(new DBRenameParam(DATABASE, null, "hn_it_clone", "hn_it_renamed"));
        assertNotNull(client.selectTable(tableParam(DATABASE, "hn_it_renamed")));
        assertNull(client.selectTable(tableParam(DATABASE, "hn_it_clone")));
        Exception clear = assertThrows(Exception.class, () -> client.clearTable(alertTable));
        assertTrue(clear.getMessage().toLowerCase(Locale.ROOT).contains("truncate"));
        client.truncateTable(alertTable);
        assertEquals(0L, count("SELECT COUNT(*) FROM " + TABLE));
        client.dropTable(alertTable);
        execute("DROP TABLE IF EXISTS hn_it_renamed");
        assertNull(client.selectTable(tableParam(DATABASE, TABLE)));
    }

    @Test
    public void partitionedTableRecordsAndAppendOnly() {
        cleanup();
        execute("CREATE TABLE " + PARTITIONED + " (id INT, name STRING) PARTITIONED BY (p STRING, q INT)");
        List<HiveColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, PARTITIONED));
        assertEquals(4, columns.size());
        assertTrue(columns.stream().filter(c -> "p".equalsIgnoreCase(c.getName())).findFirst().orElseThrow().isPartition());
        assertTrue(columns.stream().filter(c -> "q".equalsIgnoreCase(c.getName())).findFirst().orElseThrow().isPartition());
        assertFalse(columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow().isPartition());

        // 静态分区写入（所有分区列均非空）
        DBRecordInsertParam<HiveRecordPrimaryKey> staticInsert =
                new DBRecordInsertParam<>(DATABASE, null);
        staticInsert.setDbName(DATABASE);
        staticInsert.setTableName(PARTITIONED);
        DBRecordData staticData = new DBRecordData();
        staticData.put(column(columns, "id"), 1);
        staticData.put(column(columns, "name"), "one");
        staticData.put(column(columns, "p"), "x");
        staticData.put(column(columns, "q"), 1);
        staticInsert.setRecord(staticData);
        assertEquals(1L, client.insertRecord(staticInsert));

        // 动态分区写入（分区列未提供）
        DBRecordInsertParam<HiveRecordPrimaryKey> dynamicInsert =
                new DBRecordInsertParam<>(DATABASE, null);
        dynamicInsert.setDbName(DATABASE);
        dynamicInsert.setTableName(PARTITIONED);
        DBRecordData dynamicData = new DBRecordData();
        dynamicData.put(column(columns, "id"), 2);
        dynamicData.put(column(columns, "name"), "two");
        dynamicData.put(column(columns, "p"), "y");
        dynamicData.put(column(columns, "q"), 2);
        dynamicInsert.setRecord(dynamicData);
        assertEquals(1L, client.insertRecord(dynamicInsert));
        assertEquals(2L, count("SELECT COUNT(*) FROM " + PARTITIONED));

        // 记录读取、条件过滤、分页与计数
        DBRecordSelectParam<HiveColumn, HiveRecordPrimaryKey> select =
                new DBRecordSelectParam<>(DATABASE, null, PARTITIONED);
        select.setColumns(columns);
        select.setStart(1L);
        select.setLimit(10L);
        List<HiveRecord> records = client.selectRecords(select);
        assertEquals(1, records.size());
        assertEquals("two", records.getFirst().getValue("name"));

        DBRecordSelectParam<HiveColumn, HiveRecordPrimaryKey> filterParam =
                new DBRecordSelectParam<>(DATABASE, null, PARTITIONED);
        filterParam.setColumns(columns);
        HiveRecordFilter filter = new HiveRecordFilter();
        filter.setColumns(columns);
        filter.setColumn(column(columns, "p"));
        filter.setCondition(DBEqCondition.of(DBDialect.HIVE));
        filter.setValue("x");
        filter.setEnabled(true);
        filterParam.setFilters(List.of(filter));
        List<HiveRecord> filtered = client.selectRecords(filterParam);
        assertEquals(1, filtered.size());
        assertEquals(1, ((Number) filtered.getFirst().getValue("id")).intValue());
        assertEquals(1L, client.selectRecordCount(filterParam));

        // 非 ACID 默认表仅支持追加，UPDATE/DELETE 显式拒绝
        assertThrows(Exception.class, () -> client.updateRecord(null));
        assertThrows(Exception.class, () -> client.deleteRecord(null));

        // 执行结果与分页 SQL
        DBQueryResults<?> results = client.executeSql(DATABASE, null,
                "SELECT id, name FROM " + PARTITIONED + " ORDER BY id LIMIT 2 OFFSET 1");
        assertTrue(results.getErrMsg(), results.isSuccess());
        assertEquals(1, results.getResults().size());
        assertEquals(1, results.getResults().getFirst().getRecords().size());
        assertTrue(client.explainSql(DATABASE, null, "SELECT * FROM " + PARTITIONED).isSuccess());
        String showPartitions = String.valueOf(client.executeSingleSql(DATABASE, null, "SHOW PARTITIONS " + PARTITIONED)
                .getRecords().get(0).getValue("partition"));
        assertNotNull(showPartitions);
    }

    private static HiveColumn column(List<HiveColumn> columns, String name) {
        return columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
    }

    @Test
    public void viewLifecycleAndReadOnly() {
        cleanup();
        execute("CREATE TABLE " + SOURCE + " (id INT, name STRING) STORED AS ORC");
        execute("INSERT INTO " + SOURCE + " VALUES (1, 'a'), (2, 'b')");

        HiveView view = new HiveView(VIEW);
        view.setDbName(DATABASE);
        view.setDefinition("SELECT id, name FROM " + SOURCE + " WHERE id > 0");
        client.createView(new DBViewCreateParam<>(view));
        HiveView loaded = client.selectView(new DBViewSelectParam(DATABASE, null, VIEW));
        assertNotNull(loaded);
        assertTrue(loaded.getDefinition() != null && loaded.getDefinition().contains(SOURCE));
        assertEquals(2, loaded.getColumns() == null ? client.viewColumns(new DBColumnSelectParam(DATABASE, null, VIEW)).size() : loaded.getColumns().size());
        assertFalse(loaded.isUpdatable());
        String create = client.showCreateView(loaded);
        assertNotNull(create);
        assertTrue(create.toUpperCase(Locale.ROOT).contains("CREATE VIEW"));
        DBQueryResult viewResult = client.executeSql(DATABASE, null, "SELECT * FROM " + VIEW + " ORDER BY id")
                .getResults().getFirst();
        assertTrue(viewResult.isSuccess());
        assertEquals(2, viewResult.getRecords().size());
        assertFalse(viewResult.isUpdatable());
        assertThrows(Exception.class, () -> client.updateRecord(null));

        loaded.setDefinition("SELECT id, name FROM " + SOURCE);
        client.alertView(new DBViewAlertParam<>(loaded));
        HiveView alerted = client.selectView(new DBViewSelectParam(DATABASE, null, VIEW));
        assertNotNull(alerted);
        assertTrue(alerted.getDefinition().contains(SOURCE));

        client.cloneView(new DBCloneParam(DATABASE, null, VIEW, "hn_it_view_clone", false));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, "hn_it_view_clone")));
        client.renameView(new DBRenameParam(DATABASE, null, "hn_it_view_clone", "hn_it_view_renamed"));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, "hn_it_view_renamed")));
        assertNull(client.selectView(new DBViewSelectParam(DATABASE, null, "hn_it_view_clone")));
        client.dropView(alerted);
        assertNull(client.selectView(new DBViewSelectParam(DATABASE, null, VIEW)));
        execute("DROP VIEW IF EXISTS hn_it_view_renamed");
    }
}
