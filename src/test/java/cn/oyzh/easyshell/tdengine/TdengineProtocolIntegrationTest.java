package cn.oyzh.easyshell.tdengine;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineExecuteResult;
import cn.oyzh.easyshell.tdengine.generator.table.TdengineTableAlertSqlGenerator;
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
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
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
import static org.junit.Assert.assertNull;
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
    public void databaseListingSurvivesDroppedCurrentDatabase() {
        String stale = DATABASE + "_stale";
        TdengineDatabase database = new TdengineDatabase();
        database.setName(stale);
        client.createDatabase(database);
        assertNotNull(client.selectTables(new DBTableSelectParam(stale, null)));
        assertTrue(client.dropDatabase(stale));
        assertFalse(client.databaseNames().contains(stale));
        assertFalse(client.existDatabase(stale));
        assertNotNull(client.selectProduct());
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

        Timestamp newTsValue = Timestamp.valueOf("2026-01-04 09:00:00");
        java.util.Date newTs = new java.util.Date(newTsValue.getTime());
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
    public void cloneTableWorkflow() {
        String table = "it_clone_src";
        String structureClone = "it_clone_struct";
        String dataClone = "it_clone_data";
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + table
                        + "` (`ts` TIMESTAMP, `id` INT, `name` VARCHAR(64)) COMMENT 'clone source'");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + table + "` VALUES "
                        + "('2026-03-01 09:00:00', 1, 'a'), ('2026-03-02 09:00:00', 2, 'b')");

        assertEquals(structureClone,
                client.cloneTable(new DBCloneParam(DATABASE, null, table, structureClone, false)));
        TdengineTable structured = (TdengineTable) client.selectTable(
                client.tableParam(DATABASE, null, structureClone));
        assertNotNull(structured);
        assertEquals("clone source", structured.getComment());
        assertEquals(0L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, structureClone)));

        assertEquals(dataClone, client.cloneTable(new DBCloneParam(DATABASE, null, table, dataClone, true)));
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, dataClone)));
        assertEquals("b", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + dataClone + "` WHERE id = 2"));

        String stable = "it_clone_stable";
        String child = "it_clone_child";
        String childClone = "it_clone_child_copy";
        client.executeSqlSimple(DATABASE, null,
                "CREATE STABLE `" + DATABASE + "`.`" + stable
                        + "` (`ts` TIMESTAMP, `val` INT) TAGS (`grp` VARCHAR(16), `loc` VARCHAR(16)) COMMENT 'clone stable'");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + child + "` USING `" + DATABASE + "`.`" + stable
                        + "` TAGS ('g1', 'fz')");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + child + "` VALUES "
                        + "('2026-04-01 10:00:00', 10), ('2026-04-02 10:00:00', 20)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE INDEX `idx_it_clone_loc` ON `" + DATABASE + "`.`" + stable + "` (`loc`)");

        String stableClone = "it_clone_stable_copy";
        assertEquals(stableClone,
                client.cloneTable(new DBCloneParam(DATABASE, null, stable, stableClone, true)));
        TdengineTable clonedStable = (TdengineTable) client.selectTable(
                client.tableParam(DATABASE, null, stableClone));
        assertNotNull(clonedStable);
        assertTrue(clonedStable.isStable());
        assertEquals("clone stable", clonedStable.getComment());
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, stableClone)));
        List<TdengineTable> clonedChildren = client.<TdengineTable>selectTables(new DBTableSelectParam(DATABASE, null))
                .stream().filter(item -> stableClone.equals(item.getStableName())).toList();
        assertEquals(1, clonedChildren.size());
        assertEquals(2L, client.selectRecordCount(
                new DBRecordSelectParam<>(DATABASE, null, clonedChildren.getFirst().getName())));
        assertEquals("g1", queryString(DATABASE,
                "SELECT grp FROM `" + DATABASE + "`.`" + clonedChildren.getFirst().getName() + "` WHERE val = 20"));
        DBIndexSelectParam clonedIndexParam = new DBIndexSelectParam(DATABASE, null, null);
        clonedIndexParam.setTableName(stableClone);
        assertTrue("克隆超级表应复制标签索引", client.selectIndexes(clonedIndexParam).stream()
                .anyMatch(item -> !item.getColumns().isEmpty()
                        && "loc".equals(item.getColumns().getFirst().getColumnName())));

        String stableStructureClone = "it_clone_stable_struct";
        client.cloneTable(new DBCloneParam(DATABASE, null, stable, stableStructureClone, false));
        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, stableStructureClone)));
        assertEquals(0L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, stableStructureClone)));
        assertFalse(client.<TdengineTable>selectTables(new DBTableSelectParam(DATABASE, null)).stream()
                .anyMatch(item -> stableStructureClone.equals(item.getStableName())));

        assertEquals(childClone, client.cloneTable(new DBCloneParam(DATABASE, null, child, childClone, true)));
        TdengineTable clonedChild = (TdengineTable) client.selectTable(
                client.tableParam(DATABASE, null, childClone));
        assertNotNull(clonedChild);
        assertEquals(stable, clonedChild.getStableName());
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, childClone)));
        assertEquals("g1", queryString(DATABASE,
                "SELECT grp FROM `" + DATABASE + "`.`" + childClone + "` WHERE val = 20"));
        assertEquals("fz", queryString(DATABASE,
                "SELECT loc FROM `" + DATABASE + "`.`" + childClone + "` WHERE val = 20"));
    }

    @Test
    public void renameTableWorkflow() {
        String table = "it_rename_src";
        String renamedTable = "it_rename_dst";
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + table
                        + "` (`ts` TIMESTAMP, `id` INT, `name` VARCHAR(64)) COMMENT 'rename source'");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + table + "` VALUES "
                        + "('2026-05-01 09:00:00', 1, 'a'), ('2026-05-02 09:00:00', 2, 'b')");
        client.renameTable(new DBRenameParam(DATABASE, null, table, renamedTable));
        assertNull(client.selectTable(client.tableParam(DATABASE, null, table)));
        TdengineTable renamed = (TdengineTable) client.selectTable(
                client.tableParam(DATABASE, null, renamedTable));
        assertNotNull(renamed);
        assertEquals("rename source", renamed.getComment());
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, renamedTable)));
        assertEquals("b", queryString(DATABASE,
                "SELECT name FROM `" + DATABASE + "`.`" + renamedTable + "` WHERE id = 2"));

        String stable = "it_rename_stable";
        String child = "it_rename_child";
        String renamedStable = "it_rename_stable_new";
        client.executeSqlSimple(DATABASE, null,
                "CREATE STABLE `" + DATABASE + "`.`" + stable
                        + "` (`ts` TIMESTAMP, `val` INT) TAGS (`grp` VARCHAR(16), `loc` VARCHAR(16)) COMMENT 'rename stable'");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + child + "` USING `" + DATABASE + "`.`" + stable
                        + "` TAGS ('g1', 'fz')");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + child + "` VALUES "
                        + "('2026-06-01 10:00:00', 10), ('2026-06-02 10:00:00', 20)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE INDEX `idx_it_rename_loc` ON `" + DATABASE + "`.`" + stable + "` (`loc`)");

        client.renameTable(new DBRenameParam(DATABASE, null, stable, renamedStable));
        assertNull(client.selectTable(client.tableParam(DATABASE, null, stable)));
        assertNull(client.selectTable(client.tableParam(DATABASE, null, child)));
        TdengineTable newStable = (TdengineTable) client.selectTable(
                client.tableParam(DATABASE, null, renamedStable));
        assertNotNull(newStable);
        assertTrue(newStable.isStable());
        assertEquals("rename stable", newStable.getComment());
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, renamedStable)));
        List<TdengineTable> renamedChildren = client.<TdengineTable>selectTables(
                        new DBTableSelectParam(DATABASE, null))
                .stream().filter(item -> renamedStable.equals(item.getStableName())).toList();
        assertEquals(1, renamedChildren.size());
        String renamedChild = renamedChildren.getFirst().getName();
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, renamedChild)));
        assertEquals("g1", queryString(DATABASE,
                "SELECT grp FROM `" + DATABASE + "`.`" + renamedChild + "` WHERE val = 20"));
        DBIndexSelectParam indexParam = new DBIndexSelectParam(DATABASE, null, null);
        indexParam.setTableName(renamedStable);
        assertTrue("重命名超级表应保留标签索引", client.selectIndexes(indexParam).stream()
                .anyMatch(item -> !item.getColumns().isEmpty()
                        && "loc".equals(item.getColumns().getFirst().getColumnName())));

        String childFinal = "it_rename_child_final";
        client.renameTable(new DBRenameParam(DATABASE, null, renamedChild, childFinal));
        assertNull(client.selectTable(client.tableParam(DATABASE, null, renamedChild)));
        TdengineTable finalChild = (TdengineTable) client.selectTable(
                client.tableParam(DATABASE, null, childFinal));
        assertNotNull(finalChild);
        assertEquals(renamedStable, finalChild.getStableName());
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, childFinal)));
        assertEquals("fz", queryString(DATABASE,
                "SELECT loc FROM `" + DATABASE + "`.`" + childFinal + "` WHERE val = 20"));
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

    @Test
    public void designCreateIndexRequiresStableTagColumn() {
        String normalName = "it_idx_normal";
        String stableName = "it_idx_stable";
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + normalName + "`");
        client.executeSqlSimple(DATABASE, null, "DROP STABLE IF EXISTS `" + DATABASE + "`.`" + stableName + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + normalName
                + "` (`ts` TIMESTAMP, `a` INT)");
        client.executeSqlSimple(DATABASE, null, "CREATE STABLE `" + DATABASE + "`.`" + stableName
                + "` (`ts` TIMESTAMP, `a` INT) TAGS (`c` VARCHAR(100), `d` VARCHAR(100))");
        try {
            TdengineTable normal = client.selectTable(client.tableParam(DATABASE, null, normalName));
            assertNotNull(normal);
            TdengineColumn a = new TdengineColumn("a");
            a.setType("INT");
            TdengineColumn tsIndex = new TdengineColumn("ts");
            tsIndex.setType("TIMESTAMP");
            tsIndex.setPrimaryKey(true);
            TdengineIndex normalIndex = new TdengineIndex("idx_normal_a");
            normalIndex.setCreated(true);
            normalIndex.setColumns(List.of(new DBIndexColumn("a")));
            DBTableAlertParam<TdengineTable> normalParam = new DBTableAlertParam<>(normal);
            normalParam.setColumns(TdengineColumn.toColumns(List.of(tsIndex, a)));
            normalParam.setIndexes(new DBIndexs<>(List.of(normalIndex)));
            boolean normalRejected = false;
            try {
                client.alertTable(normalParam);
            } catch (IllegalArgumentException ex) {
                normalRejected = ex.getMessage().contains("only supported by stable");
            }
            assertTrue("普通表创建索引应被拒绝", normalRejected);
            TdengineTable normalTable = new TdengineTable("it_idx_new_normal");
            normalTable.setDbName(DATABASE);
            normalTable.setType(TdengineTable.TYPE_NORMAL);
            TdengineIndex createIndex = new TdengineIndex("idx_create_normal");
            createIndex.setCreated(true);
            createIndex.setColumns(List.of(new DBIndexColumn("a")));
            DBTableCreateParam<TdengineTable> createParam = new DBTableCreateParam<>(normalTable);
            createParam.setColumns(TdengineColumn.toColumns(List.of(tsIndex, a)));
            createParam.setIndexes(new DBIndexs<>(List.of(createIndex)));
            boolean createRejected = false;
            try {
                client.createTable(createParam);
            } catch (IllegalArgumentException ex) {
                createRejected = ex.getMessage().contains("only supported by stable");
            }
            assertTrue("普通表建表时带索引应被拒绝", createRejected);
            assertNull("校验失败不应创建表", client.selectTable(client.tableParam(DATABASE, null, "it_idx_new_normal")));
            TdengineTable stable = client.selectTable(client.tableParam(DATABASE, null, stableName));
            assertNotNull(stable);
            List<TdengineColumn> columns = ShellDBModelUtil.copyList(
                    client.selectColumns(new DBColumnSelectParam(DATABASE, null, stableName)));
            TdengineColumn ts = new TdengineColumn("ts");
            ts.setType("TIMESTAMP");
            ts.setPrimaryKey(true);
            TdengineColumn dataColumn = new TdengineColumn("a");
            dataColumn.setType("INT");
            TdengineColumn cColumn = columns.stream().filter(column -> "c".equals(column.getName())).findFirst().orElseThrow();
            TdengineColumn dColumn = columns.stream().filter(column -> "d".equals(column.getName())).findFirst().orElseThrow();
            TdengineIndex dataIndex = new TdengineIndex("idx_data_a");
            dataIndex.setCreated(true);
            dataIndex.setColumns(List.of(new DBIndexColumn("a")));
            DBTableAlertParam<TdengineTable> dataParam = new DBTableAlertParam<>(stable);
            dataParam.setColumns(TdengineColumn.toColumns(List.of(ts, dataColumn, cColumn, dColumn)));
            dataParam.setIndexes(new DBIndexs<>(List.of(dataIndex)));
            boolean dataRejected = false;
            try {
                client.alertTable(dataParam);
            } catch (IllegalArgumentException ex) {
                dataRejected = ex.getMessage().contains("must be a tag column");
            }
            assertTrue("数据列创建索引应被拒绝", dataRejected);
            List<TdengineIndex> existingIndexes = client.selectIndexes(client.indexesParam(DATABASE, null, stableName));
            assertTrue("超级表首个标签列应存在自动索引", existingIndexes.stream()
                    .anyMatch(index -> index.getColumns() != null && !index.getColumns().isEmpty()
                            && "c".equals(index.getColumns().getFirst().getColumnName())));
            TdengineIndex autoIndex = existingIndexes.stream()
                    .filter(index -> index.getColumns() != null && !index.getColumns().isEmpty()
                            && "c".equals(index.getColumns().getFirst().getColumnName()))
                    .findFirst().orElseThrow();
            TdengineIndex duplicateIndex = new TdengineIndex("idx_tag_c");
            duplicateIndex.setCreated(true);
            duplicateIndex.setColumns(List.of(new DBIndexColumn("c")));
            DBTableAlertParam<TdengineTable> duplicateParam = new DBTableAlertParam<>(stable);
            duplicateParam.setColumns(dataParam.getColumns());
            duplicateParam.setIndexes(new DBIndexs<>(List.of(autoIndex, duplicateIndex)));
            boolean duplicateRejected = false;
            try {
                client.alertTable(duplicateParam);
            } catch (IllegalArgumentException ex) {
                duplicateRejected = ex.getMessage().contains("already has an index");
            }
            assertTrue("同一标签列重复创建索引应被拒绝", duplicateRejected);
            TdengineIndex tagIndex = new TdengineIndex("idx_tag_d");
            tagIndex.setCreated(true);
            tagIndex.setColumns(List.of(new DBIndexColumn("d")));
            DBTableAlertParam<TdengineTable> tagParam = new DBTableAlertParam<>(stable);
            tagParam.setColumns(dataParam.getColumns());
            tagParam.setIndexes(new DBIndexs<>(List.of(autoIndex, tagIndex)));
            client.alertTable(tagParam);
            List<? extends DBIndex> indexes = client.selectIndexes(client.indexesParam(DATABASE, null, stableName));
            assertTrue(indexes.stream().anyMatch(index -> "idx_tag_d".equals(index.getName())
                    && index.getColumns() != null && !index.getColumns().isEmpty()
                    && "d".equals(index.getColumns().getFirst().getColumnName())));
        } finally {
            client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + normalName + "`");
            client.executeSqlSimple(DATABASE, null, "DROP STABLE IF EXISTS `" + DATABASE + "`.`" + stableName + "`");
            client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`it_idx_new_normal`");
        }
    }

    @Test
    public void designTagToggleAltersStableAndPersists() {
        String stableName = "it_design_tag_toggle";
        client.executeSqlSimple(DATABASE, null, "DROP STABLE IF EXISTS `" + DATABASE + "`.`" + stableName + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE STABLE `" + DATABASE + "`.`" + stableName
                + "` (`ts` TIMESTAMP, `a` VARCHAR(100), `v` VARCHAR(100)) TAGS (`c` VARCHAR(100))");
        try {
            TdengineTable table = client.selectTable(client.tableParam(DATABASE, null, stableName));
            assertNotNull(table);
            List<TdengineColumn> columns = ShellDBModelUtil.copyList(
                    client.selectColumns(new DBColumnSelectParam(DATABASE, null, stableName)));
            TdengineColumn a = columns.stream().filter(column -> "a".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(a);
            a.setTag(true);
            DBTableAlertParam<TdengineTable> param = new DBTableAlertParam<>(table);
            param.setColumns(TdengineColumn.toColumns(columns));
            String preview = new TdengineTableAlertSqlGenerator().generateSingle(param);
            assertTrue(preview, preview.contains("ADD TAG `a`"));
            client.alertTable(param);
            List<TdengineColumn> after = client.selectColumns(new DBColumnSelectParam(DATABASE, null, stableName));
            TdengineColumn afterA = after.stream().filter(column -> "a".equals(column.getName())).findFirst().orElse(null);
            TdengineColumn afterV = after.stream().filter(column -> "v".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(afterA);
            assertTrue("数据列 a 应转换为标签列", afterA.isTag());
            assertNotNull(afterV);
            assertFalse("数据列 v 应保持数据列", afterV.isTag());
            List<TdengineColumn> secondCopies = ShellDBModelUtil.copyList(after);
            TdengineColumn c = secondCopies.stream().filter(column -> "c".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(c);
            c.setTag(false);
            DBTableAlertParam<TdengineTable> param2 = new DBTableAlertParam<>(table);
            param2.setColumns(TdengineColumn.toColumns(secondCopies));
            client.alertTable(param2);
            List<TdengineColumn> after2 = client.selectColumns(new DBColumnSelectParam(DATABASE, null, stableName));
            TdengineColumn afterC = after2.stream().filter(column -> "c".equals(column.getName())).findFirst().orElse(null);
            TdengineColumn afterA2 = after2.stream().filter(column -> "a".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(afterC);
            assertFalse("标签列 c 应转换为数据列", afterC.isTag());
            assertNotNull(afterA2);
            assertTrue("标签列 a 应保持标签列", afterA2.isTag());
            List<TdengineColumn> thirdCopies = ShellDBModelUtil.copyList(after2);
            TdengineColumn lastTag = thirdCopies.stream().filter(column -> "a".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(lastTag);
            lastTag.setTag(false);
            DBTableAlertParam<TdengineTable> param3 = new DBTableAlertParam<>(table);
            param3.setColumns(TdengineColumn.toColumns(thirdCopies));
            boolean rejected = false;
            try {
                client.alertTable(param3);
            } catch (IllegalArgumentException ex) {
                rejected = ex.getMessage().contains("tag column");
            }
            assertTrue("超级表最后一个标签列不能转换为数据列", rejected);
        } finally {
            client.executeSqlSimple(DATABASE, null, "DROP STABLE IF EXISTS `" + DATABASE + "`.`" + stableName + "`");
        }
    }

    @Test
    public void designCreateStableDefaultsVarcharSizeAndRequiresDataColumn() {
        String stableName = "it_design_stable";
        TdengineTable stable = new TdengineTable(stableName);
        stable.setDbName(DATABASE);
        stable.setType(TdengineTable.TYPE_STABLE);
        TdengineColumn ts = new TdengineColumn("ts");
        ts.setType("TIMESTAMP");
        ts.setPrimaryKey(true);
        TdengineColumn value = new TdengineColumn("name");
        value.setType("VARCHAR");
        TdengineColumn c = new TdengineColumn("c");
        c.setType("VARCHAR");
        c.setTag(true);
        TdengineColumn d = new TdengineColumn("d");
        d.setType("VARCHAR");
        d.setTag(true);
        DBTableCreateParam<TdengineTable> param = new DBTableCreateParam<>(stable);
        param.setColumns(TdengineColumn.toColumns(List.of(ts, value, c, d)));
        client.createTable(param);
        try {
            List<TdengineColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, stableName));
            TdengineColumn tagC = columns.stream().filter(column -> "c".equals(column.getName())).findFirst().orElse(null);
            assertNotNull("超级表应包含标签列 c", tagC);
            assertTrue(tagC.isTag());
            assertEquals(Integer.valueOf(100), tagC.getSize());
            TdengineColumn valueColumn = columns.stream().filter(column -> "name".equals(column.getName())).findFirst().orElse(null);
            assertNotNull("超级表应包含数据列 name", valueColumn);
            assertEquals(Integer.valueOf(100), valueColumn.getSize());
        } finally {
            client.executeSqlSimple(DATABASE, null, "DROP STABLE IF EXISTS `" + DATABASE + "`.`" + stableName + "`");
        }
        TdengineTable invalid = new TdengineTable("it_design_invalid");
        invalid.setDbName(DATABASE);
        invalid.setType(TdengineTable.TYPE_STABLE);
        DBTableCreateParam<TdengineTable> invalidParam = new DBTableCreateParam<>(invalid);
        invalidParam.setColumns(TdengineColumn.toColumns(List.of(ts, c, d)));
        boolean rejected = false;
        try {
            client.createTable(invalidParam);
        } catch (IllegalArgumentException ex) {
            rejected = ex.getMessage().contains("data column");
        }
        assertTrue("只有时间戳列时应拒绝创建 TDengine 表", rejected);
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
