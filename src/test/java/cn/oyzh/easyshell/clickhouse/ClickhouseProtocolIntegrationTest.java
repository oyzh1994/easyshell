package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseDatabase;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseIndex;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordPrimaryKey;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordProperty;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseExecuteResult;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * ClickHouse 专用协议真实库集成测试。
 *
 * <p>验证专用客户端连接、数据库/表/视图/数据跳过索引元数据、记录分页查询、
 * INSERT/ALTER UPDATE/ALTER DELETE 与 SQL 执行；端口不可达时跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseProtocolIntegrationTest {

    private static final String HOST = property("clickhouse.host", "CLICKHOUSE_HOST", QaDefaults.host("CLICKHOUSE"));
    private static final int PORT = Integer.parseInt(property("clickhouse.port", "CLICKHOUSE_PORT", QaDefaults.port("CLICKHOUSE")));
    private static final String USER = property("clickhouse.user", "CLICKHOUSE_USER", QaDefaults.user("CLICKHOUSE"));
    private static final String PASSWORD = property("clickhouse.password", "CLICKHOUSE_PASSWORD", QaDefaults.password("CLICKHOUSE"));
    private static final String DATABASE = "easyshell_clickhouse_it";

    private static ShellClickhouseClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("ClickHouse endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.CLICKHOUSE);
        connect.setName("clickhouse-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "clickhouse-jdbc", "0.11.3", "remote");
        client = new ShellClickhouseClient(connect);
        client.start(10000);
        assertTrue("ClickHouse client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "`");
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
     * 连接身份与产品信息。
     */
    @Test
    public void connectionAndServerIdentity() {
        String product = client.selectProduct();
        String version = client.selectVersion();
        assertNotNull(product);
        assertTrue("产品名应包含 ClickHouse: " + product,
                product.toLowerCase().contains("clickhouse"));
        assertNotNull(version);
        assertNotNull(client.currentDatabase());
        assertTrue(client.databaseNames().contains("demo"));
        List<ClickhouseDatabase> databases = client.selectDatabases();
        assertTrue("应能读取系统库与 demo 库",
                databases.stream().anyMatch(item -> "demo".equalsIgnoreCase(item.getName()))
                        && databases.stream().anyMatch(item -> "system".equalsIgnoreCase(item.getName())));
    }

    /**
     * 数据库、表与视图元数据。
     */
    @Test
    public void metadataAndDdlWorkflow() {
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`it_meta` (id UInt64, name String, score Int32) "
                        + "ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null,
                "ALTER TABLE `" + DATABASE + "`.`it_meta` ADD INDEX `idx_name` name TYPE minmax GRANULARITY 4");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW `" + DATABASE + "`.`v_meta` AS SELECT id, name FROM `" + DATABASE + "`.`it_meta`");

        assertTrue(client.existDatabase(DATABASE));
        assertNotNull(client.database(DATABASE));

        List<ClickhouseTable> tables = client.selectTables(new DBTableSelectParam(DATABASE, null));
        assertTrue("表列表应包含 it_meta", tables.stream().anyMatch(item -> "it_meta".equals(item.getName())));
        DBTableSelectParam tableParam = new DBTableSelectParam(DATABASE, null);
        tableParam.setTableName("it_meta");
        ClickhouseTable table = (ClickhouseTable) client.selectTable(tableParam);
        assertNotNull(table);

        List<ClickhouseColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, "it_meta"));
        assertEquals(3, columns.size());
        assertTrue(columns.stream().anyMatch(item -> "id".equalsIgnoreCase(item.getName())));
        assertTrue(columns.stream().anyMatch(item -> "name".equalsIgnoreCase(item.getName())));
        assertTrue(columns.stream().anyMatch(item -> "score".equalsIgnoreCase(item.getName())));

        String createTable = client.showCreateTable(table);
        assertNotNull(createTable);
        assertTrue(createTable, createTable.toUpperCase().contains("ENGINE"));

        DBIndexSelectParam indexParam = new DBIndexSelectParam(DATABASE, null, null);
        indexParam.setTableName("it_meta");
        List<ClickhouseIndex> indexes = client.selectIndexes(indexParam);
        assertTrue("应读取到数据跳过索引: " + indexes,
                indexes.stream().anyMatch(item -> "idx_name".equals(item.getName())));

        List<ClickhouseView> views = client.selectViews(new DBViewSelectParam(DATABASE, null, null));
        assertTrue("视图列表应包含 v_meta", views.stream().anyMatch(item -> "v_meta".equals(item.getName())));
        ClickhouseView view = client.selectView(new DBViewSelectParam(DATABASE, null, "v_meta"));
        assertNotNull(view);
        assertNotNull(client.showCreateView(view));

        client.dropViewIfExists(view);
        assertFalse(client.selectViews(new DBViewSelectParam(DATABASE, null, null))
                .stream().anyMatch(item -> "v_meta".equals(item.getName())));
        DBTable dropTable = client.selectTables(new DBTableSelectParam(DATABASE, null))
                .stream().filter(item -> "it_meta".equals(item.getName())).findFirst().orElse(null);
        assertNotNull(dropTable);
        client.dropTable(dropTable);
        assertFalse(client.selectTables(new DBTableSelectParam(DATABASE, null))
                .stream().anyMatch(item -> "it_meta".equals(item.getName())));
    }

    /**
     * 记录查询与 INSERT/ALTER UPDATE/ALTER DELETE。
     */
    @Test
    public void recordWorkflow() {
        String tableName = "it_records";
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + tableName + "` (id UInt64, name String, score Int32) "
                        + "ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + tableName + "` VALUES (1, 'a', 10), (2, 'b', 20), (3, 'c', 30)");

        List<ClickhouseColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName));
        List<DBColumn> recordColumns = new ArrayList<>();
        recordColumns.addAll(columns);
        DBRecordSelectParam<DBColumn, ClickhouseRecordPrimaryKey> countParam =
                new DBRecordSelectParam<>(DATABASE, null, tableName);
        assertEquals(3L, client.selectRecordCount(countParam));

        DBRecordSelectParam<DBColumn, ClickhouseRecordPrimaryKey> page =
                new DBRecordSelectParam<>(DATABASE, null, tableName);
        page.setStart(1L);
        page.setLimit(2L);
        List<ClickhouseRecord> records = client.selectRecords(page);
        assertEquals(2, records.size());

        ClickhouseRecord record = new ClickhouseRecord(recordColumns);
        record.putValue("id", 4L);
        record.putValue("name", "d");
        record.putValue("score", 40);
        ClickhouseColumn idColumn = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        ClickhouseRecordPrimaryKey pk = new ClickhouseRecordPrimaryKey();
        pk.init(idColumn, record);
        DBRecordInsertParam<ClickhouseRecordPrimaryKey> insert = new DBRecordInsertParam<>(DATABASE, null);
        insert.setTableName(tableName);
        insert.setRecord(record.getRecordData());
        insert.setPrimaryKey(pk);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals(4L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, tableName)));

        ClickhouseRecord change = new ClickhouseRecord(recordColumns);
        change.putValue("name", "d-updated");
        DBRecordUpdateParam<ClickhouseRecordPrimaryKey> update = new DBRecordUpdateParam<>(DATABASE, null);
        update.setTableName(tableName);
        update.setPrimaryKey(pk);
        update.setUpdateRecord(change.getRecordData());
        assertEquals(1L, client.updateRecord(update));

        DBRecordDeleteParam<ClickhouseRecordPrimaryKey> delete = new DBRecordDeleteParam<>(DATABASE, null);
        delete.setTableName(tableName);
        delete.setPrimaryKey(pk);
        assertEquals(1L, client.deleteRecord(delete));
        assertEquals(3L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, tableName)));

        ShellClickhouseExecuteResult result = client.executeSingleSql(DATABASE, null,
                "SELECT count(*) AS c FROM `" + DATABASE + "`.`" + tableName + "`");
        assertNotNull(result);
        assertTrue(result.isSuccess());
        assertNotNull(result.getRecords());
        assertEquals(1, result.getRecords().size());

        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                "SELECT id, name FROM `" + DATABASE + "`.`" + tableName + "` ORDER BY id");
        assertNotNull(results);
        client.dropTable(new ClickhouseTable(tableName));
    }

    /**
     * 查询结果保留 ClickHouse 字段类型与主键信息，并可通过查询结果更新记录。
     */
    @Test
    public void queryResultKeepsPrimaryKeyAndUpdatesRecord() {
        String tableName = "it_query_update";
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE `" + DATABASE + "`.`" + tableName + "` (id UInt64, name String, score Int32) "
                        + "ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + DATABASE + "`.`" + tableName + "` VALUES (1, 'a', 10), (2, 'b', 20)");

        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                "SELECT id, name, score FROM `" + DATABASE + "`.`" + tableName + "` ORDER BY id");
        assertTrue(results.isSuccess());
        ShellClickhouseExecuteResult result = (ShellClickhouseExecuteResult) results.getResults().getFirst();
        assertTrue("查询结果应可更新", result.isUpdatable());
        assertEquals(tableName, result.tableName());
        assertEquals(DATABASE, result.dbName());
        DBColumn primaryKey = result.getPrimaryKey();
        assertTrue("查询结果字段应为 ClickhouseColumn", primaryKey instanceof ClickhouseColumn);
        assertEquals("id", primaryKey.getName());
        assertTrue(primaryKey.isPrimaryKey());

        ClickhouseRecord row = result.getRecords().stream()
                .filter(r -> "1".equals(String.valueOf(r.getValue("id"))))
                .findFirst().orElseThrow();
        ClickhouseRecordProperty property = row.putValue("name", "query-updated");
        property.setChanged(true);
        DBRecordData changed = row.getChangedRecordData();
        assertFalse("查询结果应收集到变更字段", changed.isEmpty());

        ClickhouseRecordPrimaryKey key = (ClickhouseRecordPrimaryKey) ShellRecordTargets.createKey(primaryKey, row);
        assertNotNull("查询结果应能创建 ClickHouse 主键", key);
        DBRecordUpdateParam<ClickhouseRecordPrimaryKey> update = new DBRecordUpdateParam<>(result.dbName(), null);
        update.setTableName(result.tableName());
        update.setPrimaryKey(key);
        update.setUpdateRecord(changed);
        assertEquals(1L, client.updateRecord(update));
        assertEquals("query-updated", client.queryString(DATABASE, null,
                "SELECT name FROM `" + DATABASE + "`.`" + tableName + "` WHERE id = 1"));
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + tableName + "`");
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