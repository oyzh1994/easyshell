package cn.oyzh.easyshell.tidb;

import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.adapter.TidbDataAdapter;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.tidb.object.TidbDatabase;
import cn.oyzh.easyshell.tidb.object.TidbIndex;
import cn.oyzh.easyshell.tidb.object.TidbSequence;
import cn.oyzh.easyshell.tidb.object.TidbTable;
import cn.oyzh.easyshell.tidb.object.TidbView;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.tidb.ShellTidbColumnUtil;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TidbSVGGlyph;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * TiDB 专用协议客户端契约集成测试。
 *
 * <p>只通过 {@link ShellTidbClient} 真实入口连接 Docker 中的 TiDB，
 * 覆盖专用协议注册、表/视图/索引/外键生命周期、TiDB 序列生命周期、
 * 不支持能力边界与参数收窄语义。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbClientContractIntegrationTest {

    private static final String HOST = property("tidb.host", "TIDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("tidb.port", "TIDB_PORT", "14000"));
    private static final String USER = property("tidb.user", "TIDB_USER", "root");
    private static final String PASSWORD = property("tidb.password", "TIDB_PASSWORD", "TiDB@2026");
    private static final String DATABASE = "easyshell_tidb_contract_it";

    private static ShellTidbClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("TiDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTidbColumnUtil.init();
        client = openClient();
        recreateDatabase();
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
     * 专用协议注册、图标与能力边界。
     */
    @Test
    public void dedicatedProtocolWiringAndCapabilities() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TIDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        assertTrue(connect.isTidbType());
        Object created = ShellClientUtil.newClient(connect);
        assertTrue("TiDB 必须走专用客户端", created instanceof ShellTidbClient);
        assertFalse("TiDB 不能落入通用 JDBC 客户端", created instanceof ShellJdbcClient);

        assertTrue(client.isConnected());
        assertEquals(DBDialect.TIDB, client.getDialect());
        assertTrue(client.selectProduct(), client.selectProduct().contains("TiDB"));
        assertTrue(client.selectVersion(), client.selectVersion().contains("TiDB-v7.5.1"));
        assertEquals("TiDB 7.5 不支持 CHECK", false, client.isSupportFeature(DBFeature.CHECK));
        assertEquals("TiDB 7.5 不支持 EVENT", false, client.isSupportFeature(DBFeature.EVENT));
        assertNotNull("TiDB SVG 资源缺失", TidbSVGGlyph.class.getResource("/fx-svg/database/TIDB.svg"));

        Object adapter = ShellDataAdapters.of(client);
        assertTrue(adapter instanceof TidbDataAdapter);
        TidbDataAdapter tidbAdapter = (TidbDataAdapter) adapter;
        assertEquals(DBDialect.TIDB, tidbAdapter.getDialect());
        assertEquals(List.of(ShellDataObjectType.TABLE, ShellDataObjectType.VIEW, ShellDataObjectType.SEQUENCE),
                tidbAdapter.capabilities().transportObjects());
        assertTrue(tidbAdapter.scopes(client).contains(DATABASE));
    }

    /**
     * 表创建/查询/重命名/克隆/删除与索引生命周期。
     */
    @Test
    public void tableAndIndexLifecycle() {
        String tableName = "contract_table";
        client.createTable(table(tableName, "id", "name"));

        TidbTable table = client.selectTable(client.tableParam(DATABASE, null, tableName));
        assertNotNull(table);
        assertTrue(client.selectTables(DATABASE, null).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).isEmpty());

        String ddl = client.showCreateTable(client.table(DATABASE, null, tableName));
        assertTrue(ddl, ddl.toUpperCase().contains("CREATE TABLE"));

        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX `idx_contract_name` ON `" + tableName + "` (`name`)"));
        assertTrue(client.existIndex(client.index(DATABASE, null, "idx_contract_name")));
        DBIndexSelectParam indexParam = new DBIndexSelectParam(DATABASE, null, null);
        indexParam.setTableName(tableName);
        List<TidbIndex> indexes = client.selectIndexes(indexParam);
        assertEquals(indexes.toString(), 1, indexes.size());
        assertEquals("idx_contract_name", indexes.get(0).getName());
        String indexDdl = client.selectIndexDefinition(client.index(DATABASE, null, "idx_contract_name"));
        assertNotNull(indexDdl);
        assertTrue(indexDdl.toUpperCase().contains("CREATE"));

        client.renameTable(new DBRenameParam(DATABASE, null, tableName, "contract_table_renamed"));
        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, "contract_table_renamed")));
        assertNull(client.selectTable(client.tableParam(DATABASE, null, tableName)));
        DBIndex renamedIndex = client.index(DATABASE, null, "idx_contract_name");
        ((DBIndexBase) renamedIndex).setTableName("contract_table_renamed");
        client.dropIndex(renamedIndex);
        assertFalse(client.existIndex(client.index(DATABASE, null, "idx_contract_name")));

        String cloneName = client.cloneTable(new DBCloneParam(
                DATABASE, null, "contract_table_renamed", "contract_table_clone", false));
        assertNotNull(cloneName);
        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, cloneName)));
        assertTrue(client.tableSize(DATABASE, null) >= 1);

        client.dropTable(client.table(DATABASE, null, cloneName));
        client.dropTable(client.table(DATABASE, null, "contract_table_renamed"));
        assertNull(client.selectTable(client.tableParam(DATABASE, null, "contract_table_renamed")));
    }

    /**
     * 视图创建/列查询/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        String viewName = "contract_view";
        client.createTable(table(tableName, "id", "name"));
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + tableName + "` (`id`, `name`) VALUES (1, 'view-row')");

        TidbView view = new TidbView();
        view.setDbName(DATABASE);
        view.setName(viewName);
        view.setDefinition("SELECT `id`, `name` FROM `" + tableName + "`");
        client.createView(new DBViewCreateParam<>(view));

        TidbView selected = client.selectView(new DBViewSelectParam(DATABASE, null, viewName));
        assertNotNull(selected);
        assertTrue(client.existView(client.view(DATABASE, null, viewName)));
        assertFalse(client.viewColumns(new DBColumnSelectParam(DATABASE, null, viewName)).isEmpty());
        assertTrue(client.viewSize(DATABASE, null) >= 1);
        assertEquals("1", client.queryString(DATABASE, null,
                "SELECT COUNT(*) FROM `" + viewName + "`"));

        String ddl = client.showCreateView(client.view(DATABASE, null, viewName));
        assertTrue(ddl, ddl.toUpperCase().contains("VIEW"));

        client.renameView(new DBRenameParam(DATABASE, null, viewName, "contract_view_renamed"));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view_renamed")));
        assertNull(client.selectView(new DBViewSelectParam(DATABASE, null, viewName)));

        client.cloneView(new DBCloneParam(DATABASE, null, "contract_view_renamed", "contract_view_clone", false));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view_clone")));
        assertEquals("1", client.queryString(DATABASE, null, "SELECT COUNT(*) FROM `contract_view_clone`"));

        client.dropView(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view_clone")));
        client.dropView(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view_renamed")));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 外键父表查询与级联约束元数据。
     */
    @Test
    public void foreignKeyMetadata() {
        String parent = "contract_parent";
        String child = "contract_child";
        client.createTable(table(parent, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + child + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`parent_id` BIGINT NULL,"
                + "`name` VARCHAR(100),"
                + "PRIMARY KEY (`id`),"
                + "CONSTRAINT `fk_contract_parent` FOREIGN KEY (`parent_id`) REFERENCES `"
                + parent + "` (`id`))");

        List<String> parents = client.selectParentTables(client.table(DATABASE, null, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, null, child)).isEmpty());

        client.dropTable(client.table(DATABASE, null, child));
        client.dropTable(client.table(DATABASE, null, parent));
    }

    /**
     * TiDB 序列创建/读取/修改/重启/重命名/克隆/删除全过程。
     */
    @Test
    public void sequenceLifecycle() throws Exception {
        String sequenceName = "seq_contract";
        TidbSequence sequence = new TidbSequence(sequenceName);
        sequence.setDbName(DATABASE);
        sequence.setIncrementBy(BigInteger.valueOf(5));
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(100));
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setCacheSize(BigInteger.ZERO);
        sequence.setCycle(false);
        sequence.setOrder(false);
        DBSequenceCreateParam<TidbSequence> createParam = new DBSequenceCreateParam<>(DATABASE, null);
        createParam.setSequence(sequence);
        client.createSequence(createParam);

        TidbSequence selected = client.selectSequence(new DBSequenceSelectParam(DATABASE, null, sequenceName));
        assertNotNull(selected);
        assertEquals(BigInteger.valueOf(5), selected.getIncrementBy());
        assertEquals(BigInteger.ONE, selected.getMinVal());
        assertEquals(BigInteger.valueOf(100), selected.getMaxVal());
        assertEquals(BigInteger.TEN, selected.getCurrentVal());
        assertEquals(BigInteger.ZERO, selected.getCacheSize());
        assertFalse(selected.isCycle());
        assertFalse(selected.isOrder());
        assertNotNull(selected.getCreateDefinition());
        assertTrue(selected.getCreateDefinition().toUpperCase().contains("CREATE SEQUENCE"));
        assertEquals(1, client.sequenceSize(DATABASE, null));
        assertEquals("10", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + sequenceName + "`"));
        assertEquals("15", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + sequenceName + "`"));

        TidbSequence changed = new TidbSequence(sequenceName);
        changed.setDbName(DATABASE);
        changed.setIncrementBy(BigInteger.valueOf(2));
        changed.setMinVal(selected.getMinVal());
        changed.setMaxVal(selected.getMaxVal());
        changed.setCurrentVal(BigInteger.valueOf(20));
        changed.setCacheSize(BigInteger.valueOf(100));
        changed.setCycle(false);
        DBSequenceAlertParam<TidbSequence> alertParam = new DBSequenceAlertParam<>(DATABASE, null);
        alertParam.setSequence(changed);
        alertParam.setOriginalSequence(selected);
        client.alertSequence(alertParam);
        assertEquals("20", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + sequenceName + "`"));
        assertEquals("22", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + sequenceName + "`"));
        TidbSequence alerted = client.selectSequence(new DBSequenceSelectParam(DATABASE, null, sequenceName));
        assertEquals(BigInteger.valueOf(2), alerted.getIncrementBy());
        assertEquals(BigInteger.valueOf(100), alerted.getCacheSize());

        client.restartSequence(new DBSequenceRestartParam(DATABASE, null, sequenceName, BigInteger.valueOf(50)));
        assertEquals("50", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + sequenceName + "`"));
        assertEquals("52", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + sequenceName + "`"));
        assertThrows(Exception.class, () -> client.restartSequence(
                new DBSequenceRestartParam(DATABASE, null, "seq_missing_tidb", BigInteger.ONE)));

        client.renameSequence(new DBRenameParam(DATABASE, null, sequenceName, "seq_contract_renamed"));
        assertNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, null, sequenceName)));
        TidbSequence renamed = client.selectSequence(new DBSequenceSelectParam(DATABASE, null, "seq_contract_renamed"));
        assertNotNull(renamed);
        assertEquals(BigInteger.valueOf(2), renamed.getIncrementBy());
        assertEquals(BigInteger.valueOf(100), renamed.getMaxVal());

        client.cloneSequence(new DBCloneParam(DATABASE, null, "seq_contract_renamed", "seq_contract_clone", false));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, null, "seq_contract_clone")));
        assertEquals(2, client.sequenceSize(DATABASE, null));

        client.dropSequence(renamed);
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, null, "seq_contract_clone")));
        assertNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, null, "seq_contract_renamed")));
        assertNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, null, "seq_contract_clone")));
        assertEquals(0, client.sequenceSize(DATABASE, null));
    }

    /**
     * 修改序列范围/当前值时必须同步 START 元数据，避免 TiDB 报 values are conflicting。
     */
    @Test
    public void sequenceAlertRangeAndStartMetadata() {
        String rangeName = "seq_range_alert";
        client.executeSqlSimple(DATABASE, null, "CREATE SEQUENCE `" + rangeName + "`");
        TidbSequence original = client.selectSequence(new DBSequenceSelectParam(DATABASE, null, rangeName));
        assertNotNull(original);

        // 复现界面来源：范围、步长、缓存变化，当前值低于新最小值时应被夹到新边界后正常保存。
        TidbSequence changed = new TidbSequence(rangeName);
        changed.setDbName(DATABASE);
        changed.setIncrementBy(BigInteger.valueOf(11));
        changed.setMinVal(BigInteger.valueOf(112));
        changed.setMaxVal(BigInteger.valueOf(999991));
        changed.setCacheSize(BigInteger.valueOf(11));
        changed.setCurrentVal(BigInteger.valueOf(111));
        changed.setCycle(false);
        DBSequenceAlertParam<TidbSequence> rangeParam = new DBSequenceAlertParam<>(DATABASE, null);
        rangeParam.setSequence(changed);
        rangeParam.setOriginalSequence(original);
        client.alertSequence(rangeParam);

        TidbSequence ranged = client.selectSequence(new DBSequenceSelectParam(DATABASE, null, rangeName));
        assertNotNull(ranged);
        assertEquals(BigInteger.valueOf(112), ranged.getMinVal());
        assertEquals(BigInteger.valueOf(999991), ranged.getMaxVal());
        assertEquals(BigInteger.valueOf(11), ranged.getIncrementBy());
        assertEquals(BigInteger.valueOf(11), ranged.getCacheSize());
        assertEquals(BigInteger.valueOf(112), ranged.getCurrentVal());
        assertEquals("112", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + rangeName + "`"));
        client.executeSqlSimple(DATABASE, null, "DROP SEQUENCE `" + rangeName + "`");

        // 仅修改当前值时，START 元数据也必须同步更新，否则页面回读仍是旧值。
        String currentName = "seq_current_alert";
        client.executeSqlSimple(DATABASE, null,
                "CREATE SEQUENCE `" + currentName + "` START WITH 10 INCREMENT BY 5 MINVALUE 1 MAXVALUE 100 CACHE 1");
        TidbSequence currentOriginal = client.selectSequence(new DBSequenceSelectParam(DATABASE, null, currentName));
        assertNotNull(currentOriginal);
        TidbSequence currentChanged = new TidbSequence(currentName);
        currentChanged.setDbName(DATABASE);
        currentChanged.setIncrementBy(BigInteger.valueOf(5));
        currentChanged.setMinVal(BigInteger.ONE);
        currentChanged.setMaxVal(BigInteger.valueOf(100));
        currentChanged.setCacheSize(BigInteger.ONE);
        currentChanged.setCurrentVal(BigInteger.valueOf(20));
        currentChanged.setCycle(false);
        DBSequenceAlertParam<TidbSequence> currentParam = new DBSequenceAlertParam<>(DATABASE, null);
        currentParam.setSequence(currentChanged);
        currentParam.setOriginalSequence(currentOriginal);
        client.alertSequence(currentParam);

        TidbSequence currentAlerted = client.selectSequence(new DBSequenceSelectParam(DATABASE, null, currentName));
        assertNotNull(currentAlerted);
        assertEquals(BigInteger.valueOf(20), currentAlerted.getCurrentVal());
        assertEquals("20", client.queryString(DATABASE, null, "SELECT NEXT VALUE FOR `" + currentName + "`"));
        client.executeSqlSimple(DATABASE, null, "DROP SEQUENCE `" + currentName + "`");
    }

    /**
     * 开启查询结果分类：SELECT 返回结果集，DDL/DML 返回更新计数。
     */
    @Test
    public void queryResultClassification() {
        String tableName = "contract_query";
        client.createTable(table(tableName, "id", "name"));
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + tableName + "` (`id`, `name`) VALUES (1, 'alpha')");
        var results = client.executeSql(DATABASE, null, "SELECT `id`, `name` FROM `" + tableName + "`");
        assertTrue(results.isSuccess());
        DBQueryResult result = results.getResults().getFirst();
        assertTrue(result.isSuccess());
        assertEquals(1, result.getCount());
        assertEquals(2, result.getColumns().size());
        assertEquals("alpha", client.queryString(DATABASE, null,
                "SELECT `name` FROM `" + tableName + "` WHERE `id` = 1"));

        var update = client.executeSql(DATABASE, null,
                "UPDATE `" + tableName + "` SET `name` = 'beta' WHERE `id` = 1");
        assertTrue(update.isSuccess());
        assertEquals("beta", client.queryString(DATABASE, null,
                "SELECT `name` FROM `" + tableName + "` WHERE `id` = 1"));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 参数入口语义：非空字段收窄，失配返回空集合。
     */
    @Test
    public void selectParamsHonorNarrowing() {
        client.createTable(table("narrow_a", "id", "name"));
        client.createTable(table("narrow_b", "id", "name"));
        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX `idx_narrow_a` ON `narrow_a` (`name`)",
                "CREATE INDEX `idx_narrow_b` ON `narrow_b` (`name`)"));
        client.executeSqlSimple(DATABASE, null, "CREATE SEQUENCE `seq_narrow_a`");
        client.executeSqlSimple(DATABASE, null, "CREATE SEQUENCE `seq_narrow_b`");

        DBTableSelectParam tableParam = new DBTableSelectParam(DATABASE, null);
        tableParam.setTableName("narrow_a");
        List<TidbTable> tables = client.selectTables(tableParam);
        assertTrue(tables.stream().anyMatch(item -> "narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(tables.stream().noneMatch(item -> "narrow_b".equalsIgnoreCase(item.getName())));

        DBIndexSelectParam indexByTable = new DBIndexSelectParam(DATABASE, null, null);
        indexByTable.setTableName("narrow_a");
        assertTrue(client.selectIndexes(indexByTable).stream()
                .anyMatch(item -> "idx_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(client.selectIndexes(indexByTable).stream()
                .noneMatch(item -> "idx_narrow_b".equalsIgnoreCase(item.getName())));
        List<TidbIndex> indexByName = client.selectIndexes(new DBIndexSelectParam(DATABASE, null, "idx_narrow_b"));
        assertEquals(1, indexByName.size());
        DBIndexSelectParam indexMismatch = new DBIndexSelectParam(DATABASE, null, "idx_narrow_a");
        indexMismatch.setTableName("narrow_b");
        assertTrue(client.selectIndexes(indexMismatch).isEmpty());

        List<TidbSequence> sequences = client.selectSequences(
                new DBSequenceSelectParam(DATABASE, null, "seq_narrow_a"));
        assertEquals(sequences.toString(), 1, sequences.size());
        assertEquals("seq_narrow_a", sequences.get(0).getName());
        List<TidbSequence> mismatch = client.selectSequences(
                new DBSequenceSelectParam(DATABASE, null, "seq_missing_tidb"));
        assertTrue(mismatch.isEmpty());

        client.executeSqlSimple(DATABASE, null, "DROP SEQUENCE `seq_narrow_a`");
        client.executeSqlSimple(DATABASE, null, "DROP SEQUENCE `seq_narrow_b`");
        DBIndex indexA = new DBIndexBase(client.getDialect());
        indexA.setDbName(DATABASE);
        indexA.setName("idx_narrow_a");
        indexA.setTableName("narrow_a");
        client.dropIndex(indexA);
        DBIndex indexB = new DBIndexBase(client.getDialect());
        indexB.setDbName(DATABASE);
        indexB.setName("idx_narrow_b");
        indexB.setTableName("narrow_b");
        client.dropIndex(indexB);
        client.dropTable(client.table(DATABASE, null, "narrow_b"));
        client.dropTable(client.table(DATABASE, null, "narrow_a"));
    }

    /**
     * TiDB 7.5 不支持的存储过程/函数/触发器/事件/检查约束暴露为空且不报错。
     */
    @Test
    public void unsupportedMetadataQueriesReturnEmpty() {
        assertTrue(client.selectFunctions(DATABASE, null).isEmpty());
        assertTrue(client.selectProcedures(DATABASE, null).isEmpty());
        assertTrue(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, null)).isEmpty());
        assertTrue(client.selectEvents(DATABASE, null).isEmpty());
        assertTrue(client.selectChecks(new DBCheckSelectParam(DATABASE, null, null)).isEmpty());
        assertNull(client.selectFunction(client.functionParam(DATABASE, null, "missing_fn")));
        assertNull(client.selectProcedure(client.procedureParam(DATABASE, null, "missing_proc")));
        assertFalse(client.existTrigger(client.trigger(DATABASE, null, "missing_trg")));
        assertNull(client.selectEvent(client.eventParam(DATABASE, null, "missing_ev")));
    }

    private static DBTableCreateParam<TidbTable> table(String tableName, String... columnNames) {
        TidbTable table = new TidbTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<TidbColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            TidbColumn column = new TidbColumn(columnName);
            if ("id".equals(columnName)) {
                column.setType("BIGINT");
                column.setNullable(false);
                column.setPrimaryKey(true);
                column.setAutoIncrement(true);
            } else {
                column.setType("VARCHAR");
                column.setSize(100);
            }
            columns.add(column);
        }
        DBTableCreateParam<TidbTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    private static void recreateDatabase() throws Exception {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        TidbDatabase database = new TidbDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
    }

    private static ShellTidbClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("tidb-contract-it");
        connect.setType(ShellPrototype.TIDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellTidbClient shellClient = new ShellTidbClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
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