package cn.oyzh.easyshell.dolt;

import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.DoltDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dolt.object.DoltCheck;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.dolt.object.DoltDatabase;
import cn.oyzh.easyshell.dolt.object.DoltEvent;
import cn.oyzh.easyshell.dolt.object.DoltFunction;
import cn.oyzh.easyshell.dolt.object.DoltIndex;
import cn.oyzh.easyshell.dolt.object.DoltProcedure;
import cn.oyzh.easyshell.dolt.object.DoltRecord;
import cn.oyzh.easyshell.dolt.object.DoltTable;
import cn.oyzh.easyshell.dolt.object.DoltTrigger;
import cn.oyzh.easyshell.dolt.object.DoltView;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltColumnUtil;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DoltSVGGlyph;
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
 * Dolt 专用协议客户端契约集成测试。
 *
 * <p>只通过 {@link ShellDoltClient} 真实入口连接 Docker 中的 Dolt，
 * 覆盖专用协议注册、表/视图/索引/外键/检查约束/例程/触发器/事件生命周期、
 * Dolt 不支持序列的边界与参数收窄语义。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class DoltClientContractIntegrationTest {

    private static final String HOST = property("dolt.host", "DOLT_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dolt.port", "DOLT_PORT", "13309"));
    private static final String USER = property("dolt.user", "DOLT_USER", "root");
    private static final String PASSWORD = property("dolt.password", "DOLT_PASSWORD", "Dolt@2026");
    private static final String DATABASE = "easyshell_dolt_contract_it";

    private static ShellDoltClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dolt endpoint is not reachable", isReachable(HOST, PORT));
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellDoltColumnUtil.init();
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
        connect.setType(ShellPrototype.DOLT);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        assertTrue(connect.isDoltType());
        Object created = ShellClientUtil.newClient(connect);
        assertTrue("Dolt 必须走专用客户端", created instanceof ShellDoltClient);
        assertFalse("Dolt 不能落入通用 JDBC 客户端", created instanceof ShellJdbcClient);

        assertTrue(client.isConnected());
        assertEquals(DBDialect.DOLT, client.getDialect());
        assertTrue(client.selectProduct(), client.selectProduct().contains("Dolt"));
        assertTrue(client.selectVersion(), client.selectVersion().contains("8.0.31"));
        assertTrue("Dolt 支持 CHECK 约束（真实强制执行）", client.isSupportFeature(DBFeature.CHECK));
        assertTrue("Dolt 支持事件调度", client.isSupportFeature(DBFeature.EVENT));
        assertNotNull("Dolt SVG 资源缺失", DoltSVGGlyph.class.getResource("/fx-svg/database/Dolt.svg"));

        Object adapter = ShellDataAdapters.of(client);
        assertTrue(adapter instanceof DoltDataAdapter);
        DoltDataAdapter doltAdapter = (DoltDataAdapter) adapter;
        assertEquals(DBDialect.DOLT, doltAdapter.getDialect());
        assertEquals(List.of(ShellDataObjectType.TABLE, ShellDataObjectType.VIEW, ShellDataObjectType.FUNCTION,
                        ShellDataObjectType.PROCEDURE, ShellDataObjectType.TRIGGER, ShellDataObjectType.EVENT),
                doltAdapter.capabilities().transportObjects());
        assertTrue(doltAdapter.scopes(client).contains(DATABASE));
    }

    /**
     * 表创建/查询/重命名/克隆/删除与索引生命周期。
     */
    @Test
    public void tableAndIndexLifecycle() {
        String tableName = "contract_table";
        client.createTable(table(tableName, "id", "name"));

        DoltTable table = client.selectTable(client.tableParam(DATABASE, null, tableName));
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
        List<DoltIndex> indexes = client.selectIndexes(indexParam);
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

        DoltView view = new DoltView();
        view.setDbName(DATABASE);
        view.setName(viewName);
        view.setDefinition("SELECT `id`, `name` FROM `" + tableName + "`");
        client.createView(new DBViewCreateParam<>(view));

        DoltView selected = client.selectView(new DBViewSelectParam(DATABASE, null, viewName));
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
     * 复制函数与存储过程时，SHOW CREATE 的无引号声明名必须替换为克隆名称。
     *
     * @throws Exception 异常
     */
    @Test
    public void cloneFunctionAndProcedureRenameDeclaration() throws Exception {
        String functionName = "fn_contract_clone_src";
        String functionClone = "fn_contract_clone_dst";
        String procedureName = "sp_contract_clone_src";
        String procedureClone = "sp_contract_clone_dst";
        client.executeSqlSimple(DATABASE, null,
                "CREATE FUNCTION `" + functionName + "`(a INT, b INT) RETURNS INT DETERMINISTIC RETURN a + b");
        client.executeSqlSimple(DATABASE, null,
                "CREATE PROCEDURE `" + procedureName + "`() SELECT 1");
        try {
            client.cloneFunction(new DBRenameParam(DATABASE, null, functionName, functionClone));
            client.cloneProcedure(new DBRenameParam(DATABASE, null, procedureName, procedureClone));

            DoltFunction sourceFunction = client.selectFunction(client.functionParam(DATABASE, null, functionName));
            DoltFunction clonedFunction = client.selectFunction(client.functionParam(DATABASE, null, functionClone));
            assertNotNull("source function should be kept", sourceFunction);
            assertNotNull("cloned function should exist", clonedFunction);
            assertEquals("3", client.queryString(DATABASE, null,
                    "SELECT `" + functionClone + "`(1, 2)"));

            DoltProcedure sourceProcedure = client.selectProcedure(client.procedureParam(DATABASE, null, procedureName));
            DoltProcedure clonedProcedure = client.selectProcedure(client.procedureParam(DATABASE, null, procedureClone));
            assertNotNull("source procedure should be kept", sourceProcedure);
            assertNotNull("cloned procedure should exist", clonedProcedure);
        } finally {
            client.executeSqlSimple(DATABASE, null, "DROP FUNCTION IF EXISTS `" + functionClone + "`");
            client.executeSqlSimple(DATABASE, null, "DROP FUNCTION IF EXISTS `" + functionName + "`");
            client.executeSqlSimple(DATABASE, null, "DROP PROCEDURE IF EXISTS `" + procedureClone + "`");
            client.executeSqlSimple(DATABASE, null, "DROP PROCEDURE IF EXISTS `" + procedureName + "`");
        }
    }

    /**
     * Dolt 不支持序列：CREATE SEQUENCE 语法必须被真实拒绝，能力中也不包含序列。
     */
    @Test
    public void sequenceSyntaxIsUnsupported() {
        String sql = "CREATE SEQUENCE `seq_contract` START WITH 1 INCREMENT BY 1";
        assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null, sql));
        assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null,
                "SELECT NEXT VALUE FOR `seq_contract`"));
    }

    /**
     * 检查约束、函数、存储过程、触发器、事件元数据与 DML 生效验证。
     *
     * @throws Exception 异常
     */
    @Test
    public void checksRoutinesTriggersAndEvents() throws Exception {
        String tableName = "contract_routine_base";
        client.createTable(table(tableName, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + tableName + "` ADD COLUMN `amount` INT NULL");
        client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + tableName
                + "` ADD CONSTRAINT `ck_contract_amount` CHECK (`amount` >= 0)");

        List<DoltCheck> checks = client.selectChecks(new DBCheckSelectParam(DATABASE, null, tableName));
        assertEquals(checks.toString(), 1, checks.size());
        assertEquals("ck_contract_amount", checks.get(0).getName());
        // CHECK 约束在 Dolt 中真实强制执行
        assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + tableName + "` (`id`, `name`, `amount`) VALUES (1, 'bad', -1)"));
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + tableName + "` (`id`, `name`, `amount`) VALUES (1, 'ok', 1)");

        client.executeSqlSimple(DATABASE, null,
                "CREATE FUNCTION `fn_contract_add`(a INT, b INT) RETURNS INT DETERMINISTIC COMMENT '加法函数' RETURN a + b");
        client.executeSqlSimple(DATABASE, null, "CREATE PROCEDURE `sp_contract_noop`() COMMENT '空过程' SELECT 1");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TRIGGER `trg_contract_insert` AFTER INSERT ON `" + tableName
                        + "` FOR EACH ROW SET @contract_last_id = NEW.id");
        client.executeSqlSimple(DATABASE, null,
                "CREATE EVENT `ev_contract_heartbeat` ON SCHEDULE EVERY 1 DAY ON COMPLETION PRESERVE "
                        + "DO UPDATE `" + tableName + "` SET `name` = `name` WHERE `id` = -1");

        List<DoltFunction> functions = client.selectFunctions(DATABASE, null);
        assertTrue(functions.toString(), functions.stream().anyMatch(item -> "fn_contract_add".equals(item.getName())));
        List<DoltProcedure> procedures = client.selectProcedures(DATABASE, null);
        assertTrue(procedures.toString(), procedures.stream().anyMatch(item -> "sp_contract_noop".equals(item.getName())));
        List<DoltTrigger> triggers = client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, null));
        assertTrue(triggers.toString(), triggers.stream().anyMatch(item -> "trg_contract_insert".equals(item.getName())));
        List<DoltEvent> events = client.selectEvents(DATABASE, null);
        assertTrue(events.toString(), events.stream().anyMatch(item -> "ev_contract_heartbeat".equals(item.getName())));

        DoltFunction function = client.selectFunction(client.functionParam(DATABASE, null, "fn_contract_add"));
        assertNotNull(function);
        assertEquals("2", client.queryString(DATABASE, null, "SELECT `fn_contract_add`(1, 1)"));
        DoltProcedure procedure = client.selectProcedure(client.procedureParam(DATABASE, null, "sp_contract_noop"));
        assertNotNull(procedure);
        DoltEvent event = client.selectEvent(client.eventParam(DATABASE, null, "ev_contract_heartbeat"));
        assertNotNull(event);
        assertTrue(client.existTrigger(client.trigger(DATABASE, null, "trg_contract_insert")));

        client.executeSqlSimple(DATABASE, null, "DROP EVENT `ev_contract_heartbeat`");
        client.executeSqlSimple(DATABASE, null, "DROP TRIGGER `trg_contract_insert`");
        client.executeSqlSimple(DATABASE, null, "DROP PROCEDURE `sp_contract_noop`");
        client.executeSqlSimple(DATABASE, null, "DROP FUNCTION `fn_contract_add`");
        client.dropTable(client.table(DATABASE, null, tableName));
        assertTrue(client.selectFunctions(DATABASE, null).isEmpty());
        assertTrue(client.selectProcedures(DATABASE, null).isEmpty());
        assertTrue(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, null)).isEmpty());
        assertTrue(client.selectEvents(DATABASE, null).isEmpty());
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
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                "SELECT `id`, `name` FROM `" + tableName + "`");
        assertTrue(results.isSuccess());
        DBQueryResult result = results.getResults().getFirst();
        assertTrue(result.isSuccess());
        assertEquals(1, result.getCount());
        assertEquals(2, result.getColumns().size());
        assertEquals("alpha", client.queryString(DATABASE, null,
                "SELECT `name` FROM `" + tableName + "` WHERE `id` = 1"));

        DBQueryResults<? extends DBQueryResult> update = client.executeSql(DATABASE, null,
                "UPDATE `" + tableName + "` SET `name` = 'beta' WHERE `id` = 1");
        assertTrue(update.isSuccess());
        assertEquals("beta", client.queryString(DATABASE, null,
                "SELECT `name` FROM `" + tableName + "` WHERE `id` = 1"));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 几何列读取：Dolt 返回的二进制几何值需剥离 SRID 并转换为 WKT，
     * 覆盖记录页 {@code selectRecords} 与查询结果 {@code executeSql} 两条路径。
     */
    @Test
    public void geometryValuesConvertToWkt() {
        String tableName = "contract_geometry";
        client.executeSqlSimple(DATABASE, null, """
                CREATE TABLE `%s` (
                    `id` BIGINT PRIMARY KEY,
                    `p` POINT,
                    `ls` LINESTRING,
                    `poly` POLYGON,
                    `mp` MULTIPOINT,
                    `mls` MULTILINESTRING,
                    `mpoly` MULTIPOLYGON,
                    `gc` GEOMETRYCOLLECTION,
                    `g` GEOMETRY
                )""".formatted(tableName));
        client.executeSqlSimple(DATABASE, null, """
                INSERT INTO `%s` VALUES (
                    1,
                    ST_GeomFromText('POINT(121.47 31.23)'),
                    ST_GeomFromText('LINESTRING(0 0,1 1,2 2)'),
                    ST_GeomFromText('POLYGON((0 0,0 1,1 1,0 0))'),
                    ST_GeomFromText('MULTIPOINT((0 0),(1 1))'),
                    ST_GeomFromText('MULTILINESTRING((0 0,1 1),(2 2,3 3))'),
                    ST_GeomFromText('MULTIPOLYGON(((0 0,0 1,1 1,0 0)))'),
                    ST_GeomFromText('GEOMETRYCOLLECTION(POINT(1 2))'),
                    ST_GeomFromText('GEOMETRYCOLLECTION(POINT(3 4),LINESTRING(0 0,1 1))')
                )""".formatted(tableName));

        List<DoltRecord> records = client.selectRecords(new DBRecordSelectParam<>(DATABASE, null, tableName));
        assertEquals(1, records.size());
        DoltRecord record = records.getFirst();
        assertEquals("POINT(121.47 31.23)", record.getValue("p"));
        assertEquals("LINESTRING(0 0,1 1,2 2)", record.getValue("ls"));
        assertEquals("POLYGON((0 0,0 1,1 1,0 0))", record.getValue("poly"));
        assertEquals("MULTIPOINT((0 0),(1 1))", record.getValue("mp"));
        assertEquals("MULTILINESTRING((0 0,1 1),(2 2,3 3))", record.getValue("mls"));
        assertEquals("MULTIPOLYGON(((0 0,0 1,1 1,0 0)))", record.getValue("mpoly"));
        assertEquals("GEOMETRYCOLLECTION(POINT(1 2))", record.getValue("gc"));
        assertEquals("GEOMETRYCOLLECTION(POINT(3 4),LINESTRING(0 0,1 1))", record.getValue("g"));

        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                "SELECT `p`, `gc` FROM `" + tableName + "` WHERE `id` = 1");
        assertTrue(results.isSuccess());
        DBQueryResult queryResult = results.getResults().getFirst();
        assertTrue(queryResult.isSuccess());
        assertEquals("POINT(121.47 31.23)", queryResult.getRecords().getFirst().getValue("p"));
        assertEquals("GEOMETRYCOLLECTION(POINT(1 2))", queryResult.getRecords().getFirst().getValue("gc"));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * dolt_schemas 触发器 DDL 片段解析。
     */
    @Test
    public void triggerFragmentParsing() {
        DoltTrigger trigger = ShellDoltClient.parseTriggerFragment("trg_parse", """
                CREATE TRIGGER `trg_parse`
                    AFTER UPDATE
                    ON `source_table`
                    FOR EACH ROW
                    BEGIN
                        INSERT INTO `target_table` VALUES (NEW.id);
                    END""");
        assertNotNull(trigger);
        assertEquals("trg_parse", trigger.getName());
        assertEquals("source_table", trigger.getTableName());
        assertEquals("AFTER UPDATE", trigger.getPolicy());
        assertTrue(trigger.getDefinition().startsWith("BEGIN"));
        assertTrue(trigger.getDefinition().contains("INSERT INTO `target_table`"));
        assertNull(ShellDoltClient.parseTriggerFragment("trg_bad", "not a trigger"));
        assertNull(ShellDoltClient.parseTriggerFragment("", "CREATE TRIGGER x AFTER INSERT ON t FOR EACH ROW SET @a = 1"));
    }

    /**
     * Dolt 删除表遗留的孤儿触发器（dolt_schemas 中有记录但宿主表不存在）不能导致其他表设计页加载失败。
     */
    @Test
    public void orphanTriggersDoNotBreakTriggerLoading() {
        DBObjects<DoltTrigger> objectTestTriggers = client.selectTriggers(
                DBTriggerSelectParam.of("demo", null, "object_test"));
        assertTrue(objectTestTriggers.stream().anyMatch(item -> "trg_object_test_insert".equals(item.getName())));
        assertTrue(objectTestTriggers.stream().anyMatch(item -> "trg_object_test_update".equals(item.getName())));
        assertTrue(objectTestTriggers.stream().allMatch(item -> "object_test".equals(item.getTableName())));

        List<String> tableNames = client.selectTables("demo", null).stream()
                .map(item -> item.getName().toLowerCase(Locale.ROOT))
                .toList();
        DBObjects<DoltTrigger> allTriggers = client.selectTriggers(DBTriggerSelectParam.of("demo", null, null));
        assertFalse(allTriggers.isEmpty());
        assertTrue("不能返回宿主表已不存在的孤儿触发器",
                allTriggers.stream().allMatch(item -> tableNames.contains(item.getTableName().toLowerCase(Locale.ROOT))));
    }

    /**
     * 删除表时应同步清理其触发器（包括克隆表带出的触发器），不能在 dolt_schemas 留下孤儿记录。
     */
    @Test
    public void dropTableCleansUpItsTriggers() {
        String sourceTable = "trg_drop_src";
        String cloneTable = "trg_drop_src_clone";
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + cloneTable + "`");
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + sourceTable + "`");
        client.createTable(table(sourceTable, "id", "name"));
        client.executeSqlSimple(DATABASE, null,
                "CREATE TRIGGER `trg_drop_src_ins` AFTER INSERT ON `" + sourceTable
                        + "` FOR EACH ROW SET @trg_drop_last = NEW.id");
        assertNotNull(client.cloneTable(new DBCloneParam(DATABASE, null, sourceTable, cloneTable, false)));
        DBObjects<DoltTrigger> cloneTriggers = client.selectTriggers(
                DBTriggerSelectParam.of(DATABASE, null, cloneTable));
        assertEquals("克隆表应带出触发器", 1, cloneTriggers.size());

        client.dropTable(client.table(DATABASE, null, cloneTable));
        client.dropTable(client.table(DATABASE, null, sourceTable));

        String leftover = client.queryString(DATABASE, null,
                "SELECT COUNT(*) FROM `dolt_schemas` WHERE `type` = 'trigger' AND `name` LIKE '%trg_drop_src%'");
        assertEquals("删除表后不应遗留孤儿触发器", "0", leftover);
        assertEquals("触发元数据查询不应因孤儿触发器报错", "0", client.queryString(DATABASE, null,
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TRIGGERS WHERE TRIGGER_SCHEMA = '" + DATABASE + "'"));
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

        DBTableSelectParam tableParam = new DBTableSelectParam(DATABASE, null);
        tableParam.setTableName("narrow_a");
        List<DoltTable> tables = client.selectTables(tableParam);
        assertTrue(tables.stream().anyMatch(item -> "narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(tables.stream().noneMatch(item -> "narrow_b".equalsIgnoreCase(item.getName())));

        DBIndexSelectParam indexByTable = new DBIndexSelectParam(DATABASE, null, null);
        indexByTable.setTableName("narrow_a");
        assertTrue(client.selectIndexes(indexByTable).stream()
                .anyMatch(item -> "idx_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(client.selectIndexes(indexByTable).stream()
                .noneMatch(item -> "idx_narrow_b".equalsIgnoreCase(item.getName())));
        List<DoltIndex> indexByName = client.selectIndexes(new DBIndexSelectParam(DATABASE, null, "idx_narrow_b"));
        assertEquals(1, indexByName.size());
        DBIndexSelectParam indexMismatch = new DBIndexSelectParam(DATABASE, null, "idx_narrow_a");
        indexMismatch.setTableName("narrow_b");
        assertTrue(client.selectIndexes(indexMismatch).isEmpty());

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

    private static DBTableCreateParam<DoltTable> table(String tableName, String... columnNames) {
        DoltTable table = new DoltTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<DoltColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            DoltColumn column = new DoltColumn(columnName);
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
        DBTableCreateParam<DoltTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    private static void recreateDatabase() throws Exception {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        DoltDatabase database = new DoltDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
    }

    private static ShellDoltClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("dolt-contract-it");
        connect.setType(ShellPrototype.DOLT);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDoltClient shellClient = new ShellDoltClient(connect);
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