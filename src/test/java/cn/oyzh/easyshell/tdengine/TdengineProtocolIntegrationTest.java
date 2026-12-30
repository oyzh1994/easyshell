package cn.oyzh.easyshell.tdengine;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineExecuteResult;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineDatabase;
import cn.oyzh.easyshell.tdengine.object.TdengineIndex;
import cn.oyzh.easyshell.tdengine.object.TdengineRecord;
import cn.oyzh.easyshell.tdengine.object.TdengineRecordPrimaryKey;
import cn.oyzh.easyshell.tdengine.object.TdengineRecordProperty;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.table.DBTable;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * TDengine 专用协议真实库集成测试。
 *
 * <p>覆盖专用客户端连接、数据库/普通表/超级表/子表元数据、标签字段与索引、
 * 记录分页查询、INSERT/覆盖更新/删除、SQL 执行与查询结果更新；端口不可达时跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineProtocolIntegrationTest {

    private static final String HOST = property("tdengine.host", "TDENGINE_HOST", QaDefaults.host("TDENGINE"));
    private static final int PORT = Integer.parseInt(property("tdengine.port", "TDENGINE_PORT", QaDefaults.port("TDENGINE")));
    private static final String USER = property("tdengine.user", "TDENGINE_USER", QaDefaults.user("TDENGINE"));
    private static final String PASSWORD = property("tdengine.password", "TDENGINE_PASSWORD", QaDefaults.password("TDENGINE"));
    private static final String DATABASE = "easyshell_tdengine_it";

    private static ShellTdengineClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("TDengine endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TDENGINE);
        connect.setName("tdengine-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "taos-jdbcdriver", "3.10.1", "remote");
        client = new ShellTdengineClient(connect);
        client.start(10000);
        assertTrue("TDengine client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "`");
    }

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

    @Test
    public void connectionAndServerIdentity() {
        assertNotNull(client.selectProduct());
        String version = client.selectVersion();
        assertNotNull(version);
        assertTrue(client.databaseNames().contains("demo"));
        List<TdengineDatabase> databases = client.selectDatabases();
        assertTrue("应能读取 demo 库",
                databases.stream().anyMatch(item -> "demo".equalsIgnoreCase(item.getName())));
        assertTrue(client.existDatabase(DATABASE));
        assertNotNull(client.database(DATABASE));
        assertTrue(client.isSupportFeature(null) == false);
    }

    @Test
    public void metadataAndDdlWorkflow() {
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`it_meta` (`ts` TIMESTAMP, `id` INT, `name` VARCHAR(64))");
        client.executeSqlSimple(DATABASE, null,
                "CREATE STABLE `" + DATABASE + "`.`st_meta` (`ts` TIMESTAMP, `val` INT, `rate` DOUBLE)"
                        + " TAGS (`grp` VARCHAR(16), `loc` NCHAR(16))");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`ch_meta` USING `" + DATABASE + "`.`st_meta` TAGS ('g1', 'fz')");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`ch_meta` VALUES ('2026-01-01 09:00:00', 10, 1.5)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE INDEX `idx_loc` ON `" + DATABASE + "`.`st_meta` (`loc`)");

        List<TdengineTable> tables = client.selectTables(new DBTableSelectParam(DATABASE, null));
        assertTrue("表列表应包含普通表 it_meta", tables.stream().anyMatch(item -> "it_meta".equals(item.getName())));
        assertTrue("表列表应包含子表 ch_meta", tables.stream().anyMatch(item -> "ch_meta".equals(item.getName())));
        assertFalse("表列表不应包含超级表 st_meta", tables.stream().anyMatch(item -> "st_meta".equals(item.getName())));

        List<TdengineTable> stables = client.selectStables(new DBTableSelectParam(DATABASE, null));
        TdengineTable stable = stables.stream().filter(item -> "st_meta".equals(item.getName())).findFirst().orElse(null);
        assertNotNull("超级表列表应包含 st_meta", stable);
        assertTrue(stable.isStable());
        assertNotNull("超级表列表应带出 DDL", stable.getDefinition());

        DBTableSelectParam tableParam = new DBTableSelectParam(DATABASE, null);
        tableParam.setTableName("it_meta");
        TdengineTable table = (TdengineTable) client.selectTable(tableParam);
        assertNotNull(table);
        assertTrue(table.isNormal());

        DBTableSelectParam stableParam = new DBTableSelectParam(DATABASE, null);
        stableParam.setTableName("st_meta");
        TdengineTable selectedStable = (TdengineTable) client.selectTable(stableParam);
        assertNotNull("按表名查询应回退到超级表", selectedStable);
        assertTrue(selectedStable.isStable());

        DBTableSelectParam childParam = new DBTableSelectParam(DATABASE, null);
        childParam.setTableName("ch_meta");
        TdengineTable child = (TdengineTable) client.selectTable(childParam);
        assertNotNull(child);
        assertEquals("st_meta", child.getStableName());

        List<TdengineColumn> normalColumns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, "it_meta"));
        assertEquals(3, normalColumns.size());
        assertEquals("ts", normalColumns.getFirst().getName());
        assertTrue("首列 TIMESTAMP 应隐式标记为主键", normalColumns.getFirst().isPrimaryKey());
        assertFalse(normalColumns.getFirst().isTag());

        List<TdengineColumn> childColumns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, "ch_meta"));
        assertTrue(childColumns.stream().anyMatch(c -> "ts".equals(c.getName()) && c.isPrimaryKey()));
        assertTrue(childColumns.stream().anyMatch(c -> "grp".equals(c.getName()) && c.isTag()));
        assertTrue(childColumns.stream().anyMatch(c -> "loc".equals(c.getName()) && c.isTag()));
        assertTrue(childColumns.stream().anyMatch(c -> "val".equals(c.getName()) && !c.isTag()));

        String createNormal = client.showCreateTable(table);
        assertNotNull(createNormal);
        assertTrue(createNormal, createNormal.toUpperCase().contains("CREATE TABLE"));
        String createStable = client.showCreateTable(selectedStable);
        assertNotNull(createStable);
        assertTrue(createStable, createStable.toUpperCase().contains("STABLE"));
        assertTrue(createStable, createStable.toUpperCase().contains("TAGS"));
        String createChild = client.showCreateTable(child);
        assertNotNull(createChild);
        assertTrue(createChild.toUpperCase().contains("CREATE TABLE"));

        DBIndexSelectParam indexParam = new DBIndexSelectParam(DATABASE, null, null);
        indexParam.setTableName("st_meta");
        List<TdengineIndex> indexes = client.selectIndexes(indexParam);
        TdengineIndex index = indexes.stream().filter(item -> "idx_loc".equals(item.getName())).findFirst().orElse(null);
        assertNotNull("应读取到稳定表标签索引: " + indexes, index);
        assertNotNull(client.selectIndexDefinition(index));
        assertNotNull(client.showCreateIndex(index));
        assertTrue(client.existIndex(index));

        DBIndexSelectParam dropIndexParam = new DBIndexSelectParam(DATABASE, null, null);
        dropIndexParam.setTableName("st_meta");
        client.dropIndexIfExists(index);
        assertFalse("索引删除后不应存在",
                client.selectIndexes(dropIndexParam).stream().anyMatch(item -> "idx_loc".equals(item.getName())));

        client.dropTable(child);
        assertFalse(client.selectTables(new DBTableSelectParam(DATABASE, null))
                .stream().anyMatch(item -> "ch_meta".equals(item.getName())));
        client.dropTable(selectedStable);
        assertFalse(client.selectStables(new DBTableSelectParam(DATABASE, null))
                .stream().anyMatch(item -> "st_meta".equals(item.getName())));
        client.dropTable(table);
        assertFalse(client.selectTables(new DBTableSelectParam(DATABASE, null))
                .stream().anyMatch(item -> "it_meta".equals(item.getName())));
    }

    @Test
    public void recordWorkflow() {
        String tableName = "it_records";
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + tableName + "` (`ts` TIMESTAMP, `id` INT, `name` VARCHAR(64))");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + tableName + "` VALUES "
                        + "('2026-01-01 09:00:00', 1, 'a'), ('2026-01-02 09:00:00', 2, 'b'), ('2026-01-03 09:00:00', 3, 'c')");

        List<TdengineColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName));
        List<DBColumn> recordColumns = new ArrayList<>(columns);
        DBRecordSelectParam<DBColumn, TdengineRecordPrimaryKey> countParam =
                new DBRecordSelectParam<>(DATABASE, null, tableName);
        assertEquals(3L, client.selectRecordCount(countParam));

        DBRecordSelectParam<DBColumn, TdengineRecordPrimaryKey> page =
                new DBRecordSelectParam<>(DATABASE, null, tableName);
        page.setStart(1L);
        page.setLimit(2L);
        List<TdengineRecord> records = client.selectRecords(page);
        assertEquals(2, records.size());
        assertEquals(2, ((Number) records.getFirst().getValue("id")).intValue());

        Timestamp newTs = Timestamp.valueOf("2026-01-04 09:00:00");
        TdengineRecord record = new TdengineRecord(recordColumns(columns), false);
        record.putValue("ts", newTs);
        record.putValue("id", 4);
        record.putValue("name", "d");
        TdengineRecordPrimaryKey pk = new TdengineRecordPrimaryKey();
        pk.init(columns.getFirst(), record);
        DBRecordInsertParam<TdengineRecordPrimaryKey> insert = new DBRecordInsertParam<>(DATABASE, null);
        insert.setTableName(tableName);
        insert.setRecord(record.getRecordData());
        insert.setPrimaryKey(pk);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals(4L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, tableName)));

        // TDengine 无 UPDATE，同时间戳 INSERT 覆盖
        TdengineRecord change = new TdengineRecord(recordColumns(columns), false);
        change.putValue("name", "d-updated");
        DBRecordUpdateParam<TdengineRecordPrimaryKey> update = new DBRecordUpdateParam<>(DATABASE, null);
        update.setTableName(tableName);
        update.setPrimaryKey(pk);
        update.setUpdateRecord(change.getRecordData());
        assertEquals(1L, client.updateRecord(update));
        assertEquals("d-updated", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + tableName + "` WHERE id = 4"));

        // 更新时间戳：先删除旧时间戳再插入新时间戳
        Timestamp movedTs = Timestamp.valueOf("2026-01-05 09:00:00");
        TdengineRecord move = new TdengineRecord(recordColumns(columns), false);
        move.putValue("ts", movedTs);
        move.putValue("id", 4);
        move.putValue("name", "d-moved");
        DBRecordUpdateParam<TdengineRecordPrimaryKey> moveUpdate = new DBRecordUpdateParam<>(DATABASE, null);
        moveUpdate.setTableName(tableName);
        moveUpdate.setPrimaryKey(pk);
        moveUpdate.setRecord(move.getRecordData());
        assertEquals(1L, client.updateRecord(moveUpdate));
        assertEquals("d-moved", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + tableName + "` WHERE id = 4"));
        assertEquals("0", queryString(DATABASE,
                "SELECT count(*) FROM `" + DATABASE + "`.`" + tableName
                        + "` WHERE ts = '2026-01-04 09:00:00'"));

        // 删除刚才移动的记录（新旧主键都应绑定旧时间戳）
        TdengineRecord moved = new TdengineRecord(recordColumns(columns), false);
        moved.putValue("ts", movedTs);
        moved.putValue("id", 4);
        moved.putValue("name", "d-moved");
        TdengineRecordPrimaryKey movedPk = new TdengineRecordPrimaryKey();
        movedPk.init(columns.getFirst(), moved);
        DBRecordDeleteParam<TdengineRecordPrimaryKey> delete = new DBRecordDeleteParam<>(DATABASE, null);
        delete.setTableName(tableName);
        delete.setPrimaryKey(movedPk);
        assertEquals(1L, client.deleteRecord(delete));
        assertEquals(3L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, tableName)));

        ShellTdengineExecuteResult result = client.executeSingleSql(DATABASE, null,
                "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + tableName + "`");
        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertNotNull(result.getRecords());
        assertEquals(1, result.getRecords().size());

        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                "SELECT ts, id, name FROM `" + DATABASE + "`.`" + tableName + "` ORDER BY ts");
        assertNotNull(results);
        assertTrue(results.isSuccess());
        client.dropTable(new TdengineTable(tableName));
    }

    @Test
    public void stableAndChildRecordWorkflow() {
        String stable = "it_stable_rec";
        String child = "it_child_rec";
        client.executeSqlSimple(DATABASE, null,
                "CREATE STABLE `" + DATABASE + "`.`" + stable + "` (`ts` TIMESTAMP, `val` INT)"
                        + " TAGS (`grp` VARCHAR(16))");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + child + "` USING `" + DATABASE + "`.`" + stable
                        + "` TAGS ('g1')");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + child + "` VALUES "
                        + "('2026-02-01 10:00:00', 1), ('2026-02-02 10:00:00', 2)");

        // 超级表可查询全部子表记录，子表包含标签列但插入时跳过标签列
        DBRecordSelectParam<DBColumn, TdengineRecordPrimaryKey> stableParam =
                new DBRecordSelectParam<>(DATABASE, null, stable);
        assertEquals(2L, client.selectRecordCount(stableParam));
        List<TdengineRecord> stableRecords = client.selectRecords(stableParam);
        assertEquals(2, stableRecords.size());
        assertEquals(1, ((Number) stableRecords.getFirst().getValue("val")).intValue());

        List<TdengineColumn> childColumns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, child));
        TdengineRecord inserted = new TdengineRecord(recordColumns(childColumns), false);
        inserted.putValue("ts", Timestamp.valueOf("2026-02-03 10:00:00"));
        inserted.putValue("val", 3);
        inserted.putValue("grp", "ignored-tag");
        DBRecordInsertParam<TdengineRecordPrimaryKey> insert = new DBRecordInsertParam<>(DATABASE, null);
        insert.setTableName(child);
        insert.setRecord(inserted.getRecordData());
        assertEquals(1L, client.insertRecord(insert));
        assertEquals(3L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, child)));
        assertEquals("g1", queryString(DATABASE,
                "SELECT grp FROM `" + DATABASE + "`.`" + child + "` WHERE val = 3"));

        TdengineTable stableTable = new TdengineTable(stable);
        stableTable.setDbName(DATABASE);
        stableTable.setType(TdengineTable.TYPE_STABLE);
        client.dropTable(stableTable);
        assertFalse(client.selectStables(new DBTableSelectParam(DATABASE, null))
                .stream().anyMatch(item -> stable.equals(item.getName())));
    }

    @Test
    public void queryResultKeepsPrimaryKeyAndUpdatesRecord() {
        String tableName = "it_query_update";
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + tableName + "` (`ts` TIMESTAMP, `id` INT, `name` VARCHAR(64))");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + tableName + "` VALUES "
                        + "('2026-01-01 09:00:00', 1, 'a'), ('2026-01-02 09:00:00', 2, 'b')");

        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                "SELECT ts, id, name FROM `" + DATABASE + "`.`" + tableName + "` ORDER BY ts");
        assertTrue(results.isSuccess());
        ShellTdengineExecuteResult result = (ShellTdengineExecuteResult) results.getResults().getFirst();
        assertTrue("查询结果应可更新", result.isUpdatable());
        assertEquals(DATABASE, result.dbName());
        DBColumn primaryKey = result.getPrimaryKey();
        assertNotNull("查询结果应识别主键字段", primaryKey);
        assertEquals("ts", primaryKey.getName());
        assertTrue(primaryKey.isPrimaryKey());

        TdengineRecord row = result.getRecords().stream()
                .filter(r -> "1".equals(String.valueOf(r.getValue("id"))))
                .findFirst().orElseThrow();
        TdengineRecordProperty property = row.putValue("name", "query-updated");
        property.setChanged(true);
        DBRecordData changed = row.getChangedRecordData();
        assertFalse("查询结果应收集到变更字段", changed.isEmpty());

        TdengineRecordPrimaryKey key = (TdengineRecordPrimaryKey) ShellRecordTargets.createKey(primaryKey, row);
        assertNotNull("查询结果应能创建 TDengine 主键", key);
        DBRecordUpdateParam<TdengineRecordPrimaryKey> update = new DBRecordUpdateParam<>(result.dbName(), null);
        update.setTableName(result.tableName());
        update.setPrimaryKey(key);
        update.setUpdateRecord(changed);
        assertEquals(1L, client.updateRecord(update));
        assertEquals("query-updated", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + tableName + "` WHERE id = 1"));
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + tableName + "`");
    }

    private static String queryString(String database, String sql) {
        ShellTdengineExecuteResult result = client.executeSingleSql(database, null, sql);
        assertNotNull("query result missing: " + sql, result);
        assertTrue("query failed: " + sql, result.isSuccess());
        assertNotNull(result.getRecords());
        assertFalse("query returned no rows: " + sql, result.getRecords().isEmpty());
        return ShellTdengineDataUtil.formatValue(result.getRecords().getFirst().getValue(result.getColumns().getFirst().getName()),
                result.getColumns().getFirst());
    }

    private static DBColumns<DBColumn> recordColumns(List<? extends DBColumn> columns) {
        DBColumns<DBColumn> result = new DBColumns<>();
        result.addAll(columns);
        return result;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}