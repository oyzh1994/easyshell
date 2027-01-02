package cn.oyzh.easyshell.influxdb;

import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordPrimaryKey;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbExecuteResult;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryResult;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * InfluxDB 专用协议客户端真库集成测试。
 * <p>
 * 覆盖 InfluxDB JDBC 连接、数据库生命周期、measurement 元数据、InfluxQL 查询与多语句、
 * 行协议写入、记录增删改查、重命名/克隆/清空/删除以及不支持能力的明确异常。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbClientIntegrationTest {

    private static final String HOST = property("influxdb.host", "INFLUXDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("influxdb.port", "INFLUXDB_PORT", "18086"));
    private static final String USER = property("influxdb.user", "INFLUXDB_USER", "admin");
    private static final String PASSWORD = property("influxdb.password", "INFLUXDB_PASSWORD", "");
    private static final String DATABASE = property("influxdb.database", "INFLUXDB_DATABASE", "demo");

    private static final String TEST_DB = "infl_it_db";
    private static final String TEST_DB2 = "infl_it_db2";
    private static final String MEASUREMENT = "cpu_it";

    private static ShellInfluxdbClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("InfluxDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellInfluxdbColumnUtil.init();
        client = newClient(DATABASE);
        client.start(5000);
        assertTrue("InfluxDB client not connected", client.isConnected());
        cleanup();
        client.createDatabase(new InfluxdbDatabase(TEST_DB));
        seed(client);
    }

    @Before
    public void resetFixture() throws Exception {
        cleanup();
        client.createDatabase(new InfluxdbDatabase(TEST_DB));
        seed(client);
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

    private static ShellInfluxdbClient newClient(String database) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.INFLUXDB);
        connect.setName("influxdb-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(database);
        connect.setConnectTimeOut(5);
        return new ShellInfluxdbClient(connect);
    }

    private static void cleanup() {
        for (String db : List.of(TEST_DB2, TEST_DB)) {
            try {
                if (client != null && client.existDatabase(db)) {
                    client.dropDatabase(db);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static void seed(ShellInfluxdbClient target) throws Exception {
        String lines = "cpu_it,host=srv1,region=china usage=12.5,idle=87.5,cores=8i,alive=true 1700000000000000000\n"
                + "cpu_it,host=srv2,region=china usage=25.0,idle=75.0,cores=4i,alive=false 1700000001000000000\n"
                + "cpu_it,host=srv1,region=us usage=50.5,idle=49.5,cores=16i,alive=true 1700000002000000000";
        int count = target.insertBatch(TEST_DB, null, List.of(lines), false);
        assertEquals(3, count);
    }

    @Test
    public void connectionAndCapabilities() {
        assertTrue(client.isConnected());
        assertEquals("InfluxDB", client.selectProduct());
        assertFalse(client.selectVersion().isBlank());
        assertEquals("UTF-8", client.selectClientCharacter());
        assertEquals(DBDialect.INFLUXDB, client.getDialect());
        assertEquals(TEST_DB, client.currentDatabase());
        assertEquals(TEST_DB, client.scopeName());
        assertNull(client.currentSchema());
        assertFalse(client.supportCatalogs());
        assertFalse(client.supportSchemas());
        assertFalse(client.isSupportFeature(null));
        assertEquals("jdbc:influxdb:http://127.0.0.1:" + PORT, ShellInfluxdbHelper.baseUrl(
                ShellInfluxdbHelper.connConfig(client.getShellConnect())));
        Exception createDesign = assertThrows(Exception.class,
                () -> client.createTable(new DBTableCreateParam<>(new InfluxdbTable("x"))));
        assertTrue("表设计保存时应提示不支持建表: " + createDesign.getMessage(),
                createDesign.getMessage() != null && createDesign.getMessage().contains("CREATE TABLE"));
        Exception alterDesign = assertThrows(Exception.class,
                () -> client.alertTable(new DBTableAlertParam<>(new InfluxdbTable("x"))));
        assertTrue("表设计保存时应提示不支持改表: " + alterDesign.getMessage(),
                alterDesign.getMessage() != null && alterDesign.getMessage().contains("ALTER TABLE"));
        assertTrue(client.selectIndexes(null).isEmpty());
        assertTrue(client.selectViews(null).isEmpty());
        assertTrue(client.selectTriggers(null).isEmpty());
    }

    @Test
    public void databaseLifecycle() {
        List<String> names = new ArrayList<>();
        for (InfluxdbDatabase database : client.<InfluxdbDatabase>selectDatabases()) {
            names.add(database.getName());
        }
        assertTrue(names.contains(TEST_DB));
        assertFalse(names.contains("_internal"));
        assertNotNull(client.database(TEST_DB));
        assertTrue(client.existDatabase(TEST_DB));
        client.createDatabase(new InfluxdbDatabase(TEST_DB2));
        assertTrue(client.existDatabase(TEST_DB2));
        assertThrows(Exception.class, () -> client.createDatabase(new InfluxdbDatabase(TEST_DB2)));
        assertFalse(client.alterDatabase(new InfluxdbDatabase(TEST_DB2)));
        assertTrue(client.dropDatabase(TEST_DB2));
        assertFalse(client.existDatabase(TEST_DB2));
        assertFalse(client.dropDatabase("no_such_db_xyz"));
    }

    @Test
    public void measurementMetadata() {
        InfluxdbTable table = client.selectTable(tableParam(TEST_DB, MEASUREMENT, true));
        assertNotNull(table);
        assertEquals(MEASUREMENT, table.getName());
        assertEquals("measurement", table.getType());
        assertTrue(client.existTable(client.table(TEST_DB, null, MEASUREMENT)));
        assertFalse(client.existTable(client.table(TEST_DB, null, "not_exists")));
        List<InfluxdbColumn> columns = client.selectColumns(new DBColumnSelectParam(TEST_DB, null, MEASUREMENT));
        assertEquals(7, columns.size());
        assertEquals("time", columns.getFirst().getName());
        assertEquals("TIMESTAMP", columns.getFirst().getType());
        assertTrue(columns.getFirst().isPrimaryKey());
        InfluxdbColumn host = columns.stream().filter(c -> "host".equals(c.getName())).findFirst().orElseThrow();
        assertEquals("TAG", host.getType());
        assertTrue(host.isTag());
        InfluxdbColumn usage = columns.stream().filter(c -> "usage".equals(c.getName())).findFirst().orElseThrow();
        assertEquals("FLOAT", usage.getType());
        InfluxdbColumn cores = columns.stream().filter(c -> "cores".equals(c.getName())).findFirst().orElseThrow();
        assertEquals("INTEGER", cores.getType());
        InfluxdbColumn alive = columns.stream().filter(c -> "alive".equals(c.getName())).findFirst().orElseThrow();
        assertEquals("BOOLEAN", alive.getType());
        assertEquals(List.of("time"), client.selectPrimaryKeys(client.table(TEST_DB, null, MEASUREMENT)));
        assertNull(client.selectTable(tableParam(TEST_DB, "nope_xyz", false)));
        assertTrue(client.selectColumns(new DBColumnSelectParam(TEST_DB, null, "nope_xyz")).isEmpty());
    }

    @Test
    public void queryExecuteAndErrors() throws Exception {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(TEST_DB, null,
                "SELECT * FROM \"" + MEASUREMENT + "\" ORDER BY time ASC; SHOW TAG KEYS FROM \"" + MEASUREMENT + "\"");
        assertTrue(results.getErrMsg(), results.isSuccess());
        assertEquals(2, results.getResults().size());
        ShellInfluxdbQueryResult select = (ShellInfluxdbQueryResult) results.getResults().getFirst();
        assertTrue(select.isSuccess());
        assertEquals(3, select.getRecordList().size());
        assertTrue(select.isUpdatable());
        assertEquals(MEASUREMENT, select.getUpdatableTable());
        assertTrue(select.isFullColumn());
        assertEquals(MEASUREMENT, select.getSeriesName());
        assertEquals(DBDialect.INFLUXDB, select.dialect());
        assertTrue(select.getRecordList().getFirst().getValue("time") instanceof Timestamp);
        assertEquals("srv1", String.valueOf(select.getRecordList().getFirst().getValue("host")));
        assertFalse(((ShellInfluxdbQueryResult) results.getResults().getLast()).isUpdatable());

        ShellInfluxdbExecuteResult single = client.executeSingleSql(TEST_DB, null,
                "SELECT \"usage\" FROM \"" + MEASUREMENT + "\" ORDER BY time ASC LIMIT 1");
        assertTrue(single.isSuccess());
        assertEquals(1, single.getRecordList().size());
        assertFalse(single.isFullColumn());
        assertFalse(single.isUpdatable());
        assertEquals(2, single.getColumnList().size());
        assertEquals("time", single.getColumnList().getFirst().getName());
        assertEquals("usage", single.getColumnList().getLast().getName());

        DBQueryResults<ShellInfluxdbExecuteResult> explain = client.explainSql(TEST_DB, null,
                "SELECT * FROM \"" + MEASUREMENT + "\"");
        assertTrue(explain.isSuccess());
        assertFalse(explain.getResults().isEmpty());
        assertEquals("SELECT * FROM \"" + MEASUREMENT + "\"", explain.getResults().getFirst().getContent());

        DBQueryResults<?> empty = client.executeSql(TEST_DB, null, "SELECT * FROM \"nope_xyz\"");
        assertTrue(empty.isSuccess());
        assertTrue(((ShellInfluxdbQueryResult) empty.getResults().getFirst()).getRecordList().isEmpty());

        DBQueryResults<?> bad = client.executeSql(TEST_DB, null, "INSERT INTO \"" + MEASUREMENT + "\" VALUES (1)");
        assertFalse(bad.isSuccess());
        assertNotNull(bad.getErrMsg());
        assertThrows(Exception.class, () -> client.executeSqlSimple(TEST_DB, null, "SELECT FROM"));

        DBQueryResults<?> blocked = client.executeSql(TEST_DB, null, "DROP MEASUREMENT \"" + MEASUREMENT + "\"");
        assertTrue(blocked.getErrMsg(), blocked.isSuccess());
        seed(client);
    }

    @Test
    public void recordCrud() throws Exception {
        DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(TEST_DB, null, MEASUREMENT);
        param.setColumns(client.selectColumns(new DBColumnSelectParam(TEST_DB, null, MEASUREMENT)));
        param.setReadonly(true);
        assertEquals(3, client.selectRecordCount(param));
        List<InfluxdbRecord> records = client.selectRecords(param);
        assertEquals(3, records.size());
        InfluxdbRecord first = records.getFirst();
        assertEquals("host=srv1", "host=" + first.getValue("host"));
        assertTrue(first.getValue("time") instanceof Timestamp);

        // 按主键查询单条
        InfluxdbColumn timeColumn = param.getColumns().stream()
                .filter(c -> "time".equals(c.getName())).findFirst().orElseThrow();
        DBRecordSelectParam<DBColumn, InfluxdbRecordPrimaryKey> singleParam =
                new DBRecordSelectParam<>(TEST_DB, null, MEASUREMENT);
        InfluxdbRecordPrimaryKey key = new InfluxdbRecordPrimaryKey();
        key.setColumn(timeColumn);
        key.setColumnName("time");
        key.setData(first.getValue("time"));
        key.setOriginalData(first.getValue("time"));
        singleParam.setPrimaryKey(key);
        singleParam.setColumns(new ArrayList<>(param.getColumns()));
        singleParam.setReadonly(true);
        assertNotNull(client.selectRecord(singleParam));

        // 新增记录（自动字段类型）
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("host", "srv3");
        row.put("region", "eu");
        row.put("usage", 10.0);
        row.put("cores", 2L);
        row.put("alive", true);
        DBRecordInsertParam<InfluxdbRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(null, null);
        insertParam.setTableName(MEASUREMENT);
        insertParam.setRecord(recordData(param.getColumns(), row, true,
                Timestamp.from(Instant.ofEpochSecond(1700000003L))));
        assertEquals(1, client.insertRecord(insertParam));
        assertEquals(4, client.selectRecordCount(param));

        // 更新记录：改 usage 和 host（tag），保持 time/region/cores/alive
        InfluxdbRecord target = client.selectRecords(param).stream()
                .filter(r -> "srv3".equals(String.valueOf(r.getValue("host")))).findFirst().orElseThrow();
        DBRecordUpdateParam<InfluxdbRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(null, null);
        updateParam.setTableName(MEASUREMENT);
        updateParam.setRecord(target.getOriginalRecordData());
        DBRecordData updateData = new DBRecordData();
        DBColumn usageColumn = param.getColumns().stream().filter(c -> "usage".equals(c.getName())).findFirst().orElseThrow();
        DBColumn hostColumn = param.getColumns().stream().filter(c -> "host".equals(c.getName())).findFirst().orElseThrow();
        updateData.put(usageColumn, 99.5);
        updateData.put(hostColumn, "srv4");
        updateParam.setUpdateRecord(updateData);
        assertEquals(1, client.updateRecord(updateParam));
        assertEquals(4, client.selectRecordCount(param));
        InfluxdbRecord updated = client.selectRecords(param).stream()
                .filter(r -> "srv4".equals(String.valueOf(r.getValue("host")))).findFirst().orElseThrow();
        assertEquals(99.5, ((Number) updated.getValue("usage")).doubleValue(), 0.001);
        assertEquals("eu", String.valueOf(updated.getValue("region")));
        assertEquals(2L, ((Number) updated.getValue("cores")).longValue());
        assertEquals(Boolean.TRUE, updated.getValue("alive"));
        assertTrue(client.selectRecords(param).stream().noneMatch(r -> "srv3".equals(String.valueOf(r.getValue("host")))));

        // 删除记录
        DBRecordDeleteParam<InfluxdbRecordPrimaryKey> deleteParam = new DBRecordDeleteParam<>(null, null);
        deleteParam.setTableName(MEASUREMENT);
        deleteParam.setRecord(updated.getOriginalRecordData());
        assertEquals(1, client.deleteRecord(deleteParam));
        assertEquals(3, client.selectRecordCount(param));
    }

    @Test
    public void updateByPrimaryKeyPreservesColumns() throws Exception {
        DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(TEST_DB, null, MEASUREMENT);
        param.setColumns(client.selectColumns(new DBColumnSelectParam(TEST_DB, null, MEASUREMENT)));
        InfluxdbRecord target = client.selectRecords(param).stream()
                .filter(r -> "srv1".equals(String.valueOf(r.getValue("host")))).findFirst().orElseThrow();
        Timestamp targetTime = (Timestamp) target.getValue("time");
        DBColumn timeColumn = param.getColumns().stream()
                .filter(c -> "time".equals(c.getName())).findFirst().orElseThrow();
        DBColumn usageColumn = param.getColumns().stream()
                .filter(c -> "usage".equals(c.getName())).findFirst().orElseThrow();
        DBColumn regionColumn = param.getColumns().stream()
                .filter(c -> "region".equals(c.getName())).findFirst().orElseThrow();

        // 记录页只携带主键与变更列，客户端需补齐原记录其余字段
        InfluxdbRecordPrimaryKey key = (InfluxdbRecordPrimaryKey) ShellRecordTargets.createKey(timeColumn, target);
        DBRecordData changed = new DBRecordData();
        changed.put(usageColumn, 88.5);
        DBRecordUpdateParam<InfluxdbRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, null);
        update.setTableName(MEASUREMENT);
        update.setPrimaryKey(key);
        update.setUpdateRecord(changed);
        assertEquals(1, client.updateRecord(update));
        assertEquals(3, client.selectRecordCount(param));
        InfluxdbRecord fieldUpdated = client.selectRecords(param).stream()
                .filter(r -> targetTime.equals(r.getValue("time"))).findFirst().orElseThrow();
        assertEquals(88.5, ((Number) fieldUpdated.getValue("usage")).doubleValue(), 0.001);
        assertEquals(87.5, ((Number) fieldUpdated.getValue("idle")).doubleValue(), 0.001);
        assertEquals(8L, ((Number) fieldUpdated.getValue("cores")).longValue());
        assertEquals(Boolean.TRUE, fieldUpdated.getValue("alive"));
        assertEquals("srv1", String.valueOf(fieldUpdated.getValue("host")));
        assertEquals("china", String.valueOf(fieldUpdated.getValue("region")));

        // 仅修改标签列时也应保留全部字段并迁移到新序列
        InfluxdbRecordPrimaryKey tagKey = (InfluxdbRecordPrimaryKey) ShellRecordTargets.createKey(timeColumn, fieldUpdated);
        DBRecordData tagChanged = new DBRecordData();
        tagChanged.put(regionColumn, "us");
        DBRecordUpdateParam<InfluxdbRecordPrimaryKey> tagUpdate = new DBRecordUpdateParam<>(null, null);
        tagUpdate.setTableName(MEASUREMENT);
        tagUpdate.setPrimaryKey(tagKey);
        tagUpdate.setUpdateRecord(tagChanged);
        assertEquals(1, client.updateRecord(tagUpdate));
        assertEquals(3, client.selectRecordCount(param));
        InfluxdbRecord tagUpdated = client.selectRecords(param).stream()
                .filter(r -> targetTime.equals(r.getValue("time"))).findFirst().orElseThrow();
        assertEquals("us", String.valueOf(tagUpdated.getValue("region")));
        assertEquals(88.5, ((Number) tagUpdated.getValue("usage")).doubleValue(), 0.001);
        assertEquals(87.5, ((Number) tagUpdated.getValue("idle")).doubleValue(), 0.001);
        assertEquals(8L, ((Number) tagUpdated.getValue("cores")).longValue());
        assertEquals(Boolean.TRUE, tagUpdated.getValue("alive"));
    }

    @Test
    public void insertWithoutTimeCanBeSelectedByKey() throws Exception {
        List<InfluxdbColumn> columns = client.selectColumns(new DBColumnSelectParam(TEST_DB, null, MEASUREMENT));
        InfluxdbColumn timeColumn = columns.stream().filter(c -> "time".equals(c.getName())).findFirst().orElseThrow();
        InfluxdbRecordPrimaryKey key = new InfluxdbRecordPrimaryKey();
        key.setColumn(timeColumn);
        key.setColumnName("time");
        DBRecordInsertParam<InfluxdbRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, null);
        insert.setTableName(MEASUREMENT);
        insert.setPrimaryKey(key);
        DBRecordData data = new DBRecordData();
        for (InfluxdbColumn column : columns) {
            switch (column.getName()) {
                case "host" -> data.put(column, "srv9");
                case "region" -> data.put(column, "eu");
                case "usage" -> data.put(column, 3.5);
                case "idle" -> data.put(column, 1.5);
                case "cores" -> data.put(column, 2L);
                case "alive" -> data.put(column, true);
                default -> {
                }
            }
        }
        insert.setRecord(data);
        assertEquals(1, client.insertRecord(insert));
        assertNotNull(key.data());
        DBRecordSelectParam<DBColumn, InfluxdbRecordPrimaryKey> selectParam =
                new DBRecordSelectParam<>(TEST_DB, null, MEASUREMENT);
        selectParam.setPrimaryKey(key);
        selectParam.setColumns(new ArrayList<>(columns));
        InfluxdbRecord created = client.selectRecord(selectParam);
        assertNotNull(created);
        assertEquals("srv9", String.valueOf(created.getValue("host")));
        assertEquals(3.5, ((Number) created.getValue("usage")).doubleValue(), 0.001);
    }

    @Test
    public void renameCloneClearDrop() {
        String source = MEASUREMENT;
        String renamed = "cpu_it_renamed";
        String clone = "cpu_it_clone";
        try {
            client.renameTable(new DBRenameParam(TEST_DB, null, source, renamed));
            assertTrue(client.existTable(client.table(TEST_DB, null, renamed)));
            assertFalse(client.existTable(client.table(TEST_DB, null, source)));
            assertEquals(3, countRecords(renamed));
            client.renameTable(new DBRenameParam(TEST_DB, null, renamed, source));

            client.cloneTable(new DBCloneParam(TEST_DB, null, source, clone, true));
            assertTrue(client.existTable(client.table(TEST_DB, null, clone)));
            assertEquals(3, countRecords(clone));
            assertNull(client.showCreateTable(client.table(TEST_DB, null, source)));

            client.clearTable(client.table(TEST_DB, null, clone));
            assertEquals(0, countRecords(clone));
            assertEquals(3, countRecords(source));
            client.truncateTable(client.table(TEST_DB, null, clone));
            assertEquals(0, countRecords(clone));
            client.dropTable(client.table(TEST_DB, null, clone));
            assertFalse(client.existTable(client.table(TEST_DB, null, clone)));
        } finally {
            if (client.existTable(client.table(TEST_DB, null, clone))) {
                client.dropTable(client.table(TEST_DB, null, clone));
            }
            if (client.existTable(client.table(TEST_DB, null, renamed))) {
                if (!client.existTable(client.table(TEST_DB, null, source))) {
                    client.renameTable(new DBRenameParam(TEST_DB, null, renamed, source));
                }
            }
        }
    }

    @Test
    public void insertBatchPreservesOrderAndRejectsBadLine() {
        String measurement = "batch_it";
        try {
            List<String> batch = List.of(
                    "batch_it,host=a usage=1.0 1700000010000000000",
                    "batch_it,host=b usage=2.0 1700000011000000000");
            int count = client.insertBatch(TEST_DB, null, batch, false);
            assertEquals(2, count);
            assertEquals(2, countRecords(measurement));
            assertThrows(Exception.class, () -> client.insertBatch(TEST_DB, null,
                    List.of("batch_it,host=c usage=not-closed 1700000012000000000"), false));
        } finally {
            if (client.existTable(client.table(TEST_DB, null, measurement))) {
                client.dropTable(client.table(TEST_DB, null, measurement));
            }
        }
    }

    private static int countRecords(String measurement) {
        DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(TEST_DB, null, measurement);
        return (int) client.selectRecordCount(param);
    }

    private static DBRecordData recordData(List<InfluxdbColumn> columns, Map<String, Object> values,
                                           boolean withTime, Timestamp time) {
        DBRecordData data = new DBRecordData();
        for (InfluxdbColumn column : columns) {
            if ("time".equalsIgnoreCase(column.getName())) {
                if (withTime) {
                    data.put(column, time);
                }
            } else if (values.containsKey(column.getName())) {
                Object value = values.get(column.getName());
                if (column.isTag()) {
                    value = String.valueOf(value);
                }
                data.put(column, value);
            }
        }
        return data;
    }

    private static DBTableSelectParam tableParam(String db, String table, boolean full) {
        DBTableSelectParam param = new DBTableSelectParam(db, null);
        param.setTableName(table);
        param.setFull(full);
        return param;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
