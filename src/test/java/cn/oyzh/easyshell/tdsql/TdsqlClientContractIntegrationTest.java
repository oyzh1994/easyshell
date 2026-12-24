package cn.oyzh.easyshell.tdsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.tdsql.object.TdsqlCheck;
import cn.oyzh.easyshell.tdsql.object.TdsqlColumn;
import cn.oyzh.easyshell.tdsql.object.TdsqlIndex;
import cn.oyzh.easyshell.tdsql.object.TdsqlDatabase;
import cn.oyzh.easyshell.tdsql.object.TdsqlEvent;
import cn.oyzh.easyshell.tdsql.object.TdsqlFunction;
import cn.oyzh.easyshell.tdsql.object.TdsqlProcedure;
import cn.oyzh.easyshell.tdsql.object.TdsqlRoutineParam;
import cn.oyzh.easyshell.tdsql.object.TdsqlTable;
import cn.oyzh.easyshell.tdsql.object.TdsqlTrigger;
import cn.oyzh.easyshell.tdsql.object.TdsqlView;
import cn.oyzh.easyshell.util.tdsql.ShellTdsqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.easyshell.tdsql.generator.event.TdsqlEventAlertSqlGenerator;
import cn.oyzh.easyshell.tdsql.generator.event.TdsqlEventCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.generator.DBEventAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBEventCreateSqlGenerator;

/**
 * TDSQL 客户端契约集成测试。
 *
 * <p>覆盖本轮 DBClient 契约收敛涉及的真实入口：表/视图生命周期、索引、触发器、
 * 例程参数（库+模式+名称）、外键父表、批量插入四参、事件参数入口、各类数量统计。</p>
 */
public class TdsqlClientContractIntegrationTest {

    private static final String HOST = property("tdsql.host", "TDSQL_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("tdsql.port", "TDSQL_PORT", "13307"));
    private static final String USER = property("tdsql.user", "TDSQL_USER", "root");
    private static final String PASSWORD = property("tdsql.password", "TDSQL_PASSWORD", "123456");
    private static final String DATABASE = "easyshell_tdsql_contract_it";

    private static ShellTdsqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("TDSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTdsqlColumnUtil.init();
        ensureDriver();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        TdsqlDatabase database = new TdsqlDatabase();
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
     * 表创建/查询/重命名/克隆/删除，及数量统计。
     */
    @Test
    public void tableLifecycle() {
        String tableName = "contract_table";
        client.createTable(table(tableName, "id", "name"));

        TdsqlTable table = client.selectTable(client.tableParam(DATABASE, null, tableName));
        assertNotNull(table);
        assertEquals(DBDialect.TDSQL, client.getDialect());
        assertEquals(ShellTdsqlConnManager.class, client.getConnManager().getClass());
        assertTrue("TDSQL 版本探测应返回非空版本", client.selectVersion() != null
                && !client.selectVersion().isBlank());
        assertTrue(client.selectTables(DATABASE, null).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).isEmpty());

        String ddl = client.showCreateTable(client.table(DATABASE, null, tableName));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));

        client.renameTable(new DBRenameParam(DATABASE, null, tableName, "contract_table_renamed"));
        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, "contract_table_renamed")));

        String cloneName = client.cloneTable(new DBCloneParam(DATABASE, null, "contract_table_renamed", "contract_table_clone", false));
        assertNotNull(cloneName);
        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, cloneName)));

        assertTrue(client.tableSize(DATABASE, null) >= 1);
        client.dropTable(client.table(DATABASE, null, cloneName));
        client.dropTable(client.table(DATABASE, null, "contract_table_renamed"));
    }

    /**
     * 视图创建/查询/列/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        client.createTable(table(tableName, "id", "name"));

        TdsqlView view = new TdsqlView();
        view.setDbName(DATABASE);
        view.setName("contract_view");
        view.setDefinition("SELECT `id`, `name` FROM `" + tableName + "`");
        DBViewCreateParam<TdsqlView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        TdsqlView selected = client.selectView(client.viewParam(DATABASE, null, "contract_view"));
        assertNotNull(selected);
        // TDSQL 视图不支持注释，TABLE_COMMENT 固定为 "VIEW"，不应被当作视图注释回填
        assertNull("TDSQL 视图不应回填伪注释", selected.getComment());
        List<TdsqlView> selectedViews = client.selectViews(client.viewParam(DATABASE, null, "contract_view"));
        assertFalse(selectedViews.isEmpty());
        assertNull("TDSQL 视图列表不应回填伪注释", selectedViews.get(0).getComment());
        assertTrue(client.existView(client.view(DATABASE, null, "contract_view")));
        assertFalse(client.viewColumns(new DBColumnSelectParam(DATABASE, null, "contract_view")).isEmpty());
        assertTrue(client.viewSize(DATABASE, null) >= 1);

        String ddl = client.showCreateView(client.view(DATABASE, null, "contract_view"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("VIEW"));

        client.renameView(new DBRenameParam(DATABASE, null, "contract_view", "contract_view_renamed"));
        assertNotNull(client.selectView(client.viewParam(DATABASE, null, "contract_view_renamed")));

        client.cloneView(new DBCloneParam(DATABASE, null, "contract_view_renamed", "contract_view_clone", false));
        assertNotNull(client.selectView(client.viewParam(DATABASE, null, "contract_view_clone")));

        client.dropView(client.selectView(client.viewParam(DATABASE, null, "contract_view_clone")));
        client.dropView(client.selectView(client.viewParam(DATABASE, null, "contract_view_renamed")));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 索引与触发器契约。
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "contract_index_base";
        client.createTable(table(tableName, "id", "name"));

        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX `idx_contract_name` ON `" + tableName + "` (`name`)"));
        assertTrue(client.existIndex(client.index(DATABASE, null, "idx_contract_name")));
        DBIndexSelectParam tableIndexParam = new DBIndexSelectParam(DATABASE, null, null);
        tableIndexParam.setTableName(tableName);
        assertFalse(client.selectIndexes(tableIndexParam).isEmpty());
        String indexDdl = client.selectIndexDefinition(client.index(DATABASE, null, "idx_contract_name"));
        assertNotNull(indexDdl);
        assertTrue(indexDdl.toUpperCase(Locale.ROOT).contains("CREATE"));

        client.executeSqlSimple(DATABASE, null,
                "CREATE TRIGGER `trg_contract` BEFORE INSERT ON `" + tableName
                        + "` FOR EACH ROW SET @contract_seen = NEW.id");
        assertTrue(client.existTrigger(client.trigger(DATABASE, null, "trg_contract")));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, null)).isEmpty());
        String triggerDdl = client.showCreateTrigger(client.trigger(DATABASE, null, "trg_contract"));
        assertTrue(triggerDdl, triggerDdl.toUpperCase(Locale.ROOT).contains("TRIGGER"));
        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(null); t.setName("trg_contract"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(client.trigger(DATABASE, null, "trg_contract")));

        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(null); t.setName("idx_contract_name"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(client.index(DATABASE, null, "idx_contract_name")));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 外键父表（DBClient 模板）与检查约束查询。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "contract_parent";
        String child = "contract_child";
        client.createTable(table(parent, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + child + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`parent_id` BIGINT NULL,"
                + "PRIMARY KEY (`id`),"
                + "CONSTRAINT `chk_contract_parent` CHECK (`parent_id` > 0),"
                + "CONSTRAINT `fk_contract_parent` FOREIGN KEY (`parent_id`) REFERENCES `"
                + parent + "` (`id`))");

        List<String> parents = client.selectParentTables(client.table(DATABASE, null, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, null, child)).isEmpty());
        assertFalse(client.selectChecks(new DBCheckSelectParam(DATABASE, null, child)).isEmpty());

        client.dropTable(client.table(DATABASE, null, child));
        client.dropTable(client.table(DATABASE, null, parent));
    }

    /**
     * 例程创建/查询/参数（库+模式+名称）/删除。
     */
    @Test
    public void routineLifecycle() throws Exception {
        TdsqlFunction function = new TdsqlFunction();
        function.setDbName(DATABASE);
        function.setName("contract_function");
        function.setCharacteristic("DETERMINISTIC");
        function.setComment("contract function comment");
        function.setDefinition("BEGIN RETURN 42; END");
        TdsqlRoutineParam returnParam = new TdsqlRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<TdsqlFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, null);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        // 信息页要展示 DDL：普通查询不带创建定义，full 参数才读取 SHOW CREATE FUNCTION
        TdsqlFunction plainFunction = client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function"));
        assertNotNull(plainFunction);
        assertNull(plainFunction.getCreateDefinition());
        // TDSQL 例程注释存于 ROUTINE_COMMENT，设计页依赖回读展示，缺失会导致「打开即空白、保存清空注释」
        assertEquals("contract function comment", plainFunction.getComment());
        DBFunction listedFunction = client.selectFunctions(DATABASE, null).stream()
                .filter(item -> "contract_function".equals(item.getName()))
                .findFirst().orElse(null);
        assertNotNull(listedFunction);
        assertEquals("contract function comment", listedFunction.getComment());
        DBFunctionAlertParam<TdsqlFunction> functionAlert = new DBFunctionAlertParam<>(DATABASE, null);
        function.setComment("contract function comment updated");
        functionAlert.setFunction(function);
        client.alertFunction(functionAlert);
        assertEquals("contract function comment updated",
                client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function")).getComment());
        TdsqlFunction fullFunction = client.selectFunction(client.functionParam(DATABASE, null, "contract_function"));
        assertNotNull(fullFunction);
        assertTrue(fullFunction.getCreateDefinition(), fullFunction.getCreateDefinition().toUpperCase(Locale.ROOT).contains("CREATE DEFINER"));
        assertTrue(fullFunction.getCreateDefinition().toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertFalse(client.selectFunctions(DATABASE, null).isEmpty());
        assertTrue(client.functionSize(DATABASE, null) >= 1);
        String ddl = client.showCreateFunction(client.function(DATABASE, null, "contract_function"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(DATABASE, null, "contract_function", "FUNCTION")));

        TdsqlProcedure procedure = new TdsqlProcedure();
        procedure.setDbName(DATABASE);
        procedure.setName("contract_procedure");
        procedure.setCharacteristic("DETERMINISTIC");
        procedure.setComment("contract procedure comment");
        procedure.setDefinition("BEGIN SELECT 1; END");
        DBProcedureCreateParam<TdsqlProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, null);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        // 信息页要展示 DDL：普通查询不带创建定义，full 参数才读取 SHOW CREATE PROCEDURE
        TdsqlProcedure plainProcedure = client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "contract_procedure"));
        assertNotNull(plainProcedure);
        assertNull(plainProcedure.getCreateDefinition());
        assertEquals("contract procedure comment", plainProcedure.getComment());
        DBProcedure listedProcedure = client.selectProcedures(DATABASE, null).stream()
                .filter(item -> "contract_procedure".equals(item.getName()))
                .findFirst().orElse(null);
        assertNotNull(listedProcedure);
        assertEquals("contract procedure comment", listedProcedure.getComment());
        DBProcedureAlertParam<TdsqlProcedure> procedureAlert = new DBProcedureAlertParam<>(DATABASE, null);
        procedure.setComment("contract procedure comment updated");
        procedureAlert.setProcedure(procedure);
        client.alertProcedure(procedureAlert);
        assertEquals("contract procedure comment updated",
                client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "contract_procedure")).getComment());
        TdsqlProcedure fullProcedure = client.selectProcedure(client.procedureParam(DATABASE, null, "contract_procedure"));
        assertNotNull(fullProcedure);
        assertTrue(fullProcedure.getCreateDefinition(), fullProcedure.getCreateDefinition().toUpperCase(Locale.ROOT).contains("CREATE DEFINER"));
        assertTrue(fullProcedure.getCreateDefinition().toUpperCase(Locale.ROOT).contains("PROCEDURE"));
        assertFalse(client.selectProcedures(DATABASE, null).isEmpty());
        assertTrue(client.procedureSize(DATABASE, null) >= 1);
        assertNotNull(client.listProcedureParam(new DBRoutineParamSelectParam(DATABASE, null, "contract_procedure", "PROCEDURE")));

        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "contract_procedure")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function")));
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "contract_batch";
        client.createTable(table(tableName, "id", "name"));
        int result = client.insertBatch(DATABASE, null, List.of(
                "INSERT INTO `" + tableName + "` (`id`, `name`) VALUES (1, 'a')",
                "INSERT INTO `" + tableName + "` (`id`, `name`) VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = client.queryString(DATABASE, null,
                "SELECT COUNT(*) FROM `" + tableName + "`");
        assertTrue(count, "2".equals(count));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 事件创建/修改/删除（参数入口）。
     */
    @Test
    public void eventLifecycle() {
        String tableName = "contract_event_base";
        String eventName = "contract_event";
        client.createTable(table(tableName, "id", "name"));

        TdsqlEvent event = new TdsqlEvent();
        event.setDbName(DATABASE);
        event.setName(eventName);
        event.setType("ONE TIME");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("NOT PRESERVE");
        event.setDefinition("UPDATE `" + tableName + "` SET `name` = 'scheduled'");
        DBEventCreateParam<TdsqlEvent> createParam = new DBEventCreateParam<>(DATABASE, null);
        createParam.setEvent(event);
        client.createEvent(createParam);

        DBEvent selected = client.selectEvent(client.eventParam(DATABASE, null, eventName));
        assertNotNull(selected);
        assertTrue(client.eventSize(DATABASE, null) >= 1);
        assertTrue(DBEventCreateSqlGenerator.generateSqlSingle(createParam, TdsqlEventCreateSqlGenerator.class).toUpperCase(Locale.ROOT).contains("CREATE"));
        assertTrue(client.showCreateEvent(client.event(DATABASE, null, eventName)).toUpperCase(Locale.ROOT).contains("EVENT"));

        selected.setDefinition("UPDATE `" + tableName + "` SET `name` = 'changed'");
        DBEventAlertParam<DBEvent> alertParam = new DBEventAlertParam<>(DATABASE, null);
        alertParam.setEvent(selected);
        System.out.println("DEBUG-EV type=" + selected.getType() + " at=" + selected.getExecuteAt()
                + " status=" + selected.getEventStatus() + " oncompl=" + selected.getOnCompletion()
                + " iv=" + selected.getIntervalValue() + " if=" + selected.getIntervalField());
        System.out.println("DEBUG-ALERT=" + DBEventAlertSqlGenerator.generateSqlSingle(alertParam, TdsqlEventAlertSqlGenerator.class).replace("\n", " | "));
        client.alertEvent(alertParam);
        assertNotNull(client.selectEvent(new DBEventSelectParam(DATABASE, null, eventName)));

        client.dropEvent(client.selectEvent(client.eventParam(DATABASE, null, eventName)));
        assertFalse(client.eventSize(DATABASE, null) > 0);
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 参数入口语义：非空字段必须参与收窄，空字段不得拼成固定谓词。
     * <p>
     * TDSQL 是参数入口的基准实现，本用例固化为其它方言对齐的参照：
     * 表/视图按名称收窄，索引/触发器/检查既可按所属表查询，也可按名称查询，
     * 两者同时给出时按 AND 组合。
     */
    @Test
    public void paramEntriesHonorNarrowing() throws Exception {
        String tableA = "contract_narrow_a";
        String tableB = "contract_narrow_b";
        client.createTable(table(tableA, "id", "name"));
        client.createTable(table(tableB, "id", "name"));
        // TDSQL 不允许 CHECK 引用自增列（ERROR 3813），这里用普通列做约束条件
        client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + tableA
                + "` ADD CONSTRAINT `chk_narrow_a` CHECK (`name` <> '')");
        client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + tableB
                + "` ADD CONSTRAINT `chk_narrow_b` CHECK (`name` <> '')");
        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX `idx_narrow_a` ON `" + tableA + "` (`name`)",
                "CREATE INDEX `idx_narrow_b` ON `" + tableB + "` (`name`)"));
        client.executeSqlSimple(DATABASE, null, "CREATE TRIGGER `trg_narrow_a` BEFORE INSERT ON `"
                + tableA + "` FOR EACH ROW SET @narrow_a = NEW.id");
        client.executeSqlSimple(DATABASE, null, "CREATE TRIGGER `trg_narrow_b` BEFORE INSERT ON `"
                + tableB + "` FOR EACH ROW SET @narrow_b = NEW.id");

        // 检查约束：只给表名 / 只给约束名 / 组合 / 不匹配
        List<TdsqlCheck> tableChecks = client.selectChecks(new DBCheckSelectParam(DATABASE, null, tableA));
        assertTrue(tableChecks.toString(), tableChecks.stream()
                .anyMatch(item -> "chk_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(tableChecks.toString(), tableChecks.stream()
                .noneMatch(item -> "chk_narrow_b".equalsIgnoreCase(item.getName())));
        DBCheckSelectParam checkByName = new DBCheckSelectParam(DATABASE, null, null);
        checkByName.setCheckName("chk_narrow_b");
        List<TdsqlCheck> namedChecks = client.selectChecks(checkByName);
        assertEquals(namedChecks.toString(), 1, namedChecks.size());
        assertEquals(tableB, namedChecks.get(0).getTableName());
        DBCheckSelectParam checkMismatch = new DBCheckSelectParam(DATABASE, null, tableA);
        checkMismatch.setCheckName("chk_narrow_b");
        assertTrue(client.selectChecks(checkMismatch).toString(), client.selectChecks(checkMismatch).isEmpty());

        // 索引：只给表名 / 只给名称 / 不匹配
        DBIndexSelectParam indexByTable = new DBIndexSelectParam(DATABASE, null, null);
        indexByTable.setTableName(tableA);
        assertTrue(client.selectIndexes(indexByTable).stream()
                .anyMatch(item -> "idx_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(client.selectIndexes(indexByTable).stream()
                .noneMatch(item -> "idx_narrow_b".equalsIgnoreCase(item.getName())));
        List<TdsqlIndex> indexByName = client.selectIndexes(new DBIndexSelectParam(DATABASE, null, "idx_narrow_b"));
        assertEquals(indexByName.toString(), 1, indexByName.size());
        assertNotNull(indexByName.get(0).getTableName());
        DBIndexSelectParam indexMismatch = new DBIndexSelectParam(DATABASE, null, "idx_narrow_a");
        indexMismatch.setTableName(tableB);
        assertTrue(client.selectIndexes(indexMismatch).toString(), client.selectIndexes(indexMismatch).isEmpty());

        // 触发器：只给表名 / 只给名称
        List<TdsqlTrigger> tableTriggers = client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, tableA));
        assertTrue(tableTriggers.toString(), tableTriggers.stream()
                .anyMatch(item -> "trg_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(tableTriggers.toString(), tableTriggers.stream()
                .noneMatch(item -> "trg_narrow_b".equalsIgnoreCase(item.getName())));
        List<TdsqlTrigger> triggerByName = client.selectTriggers(new DBTriggerSelectParam(DATABASE, null, "trg_narrow_b"));
        assertTrue(triggerByName.toString(), triggerByName.stream()
                .anyMatch(item -> "trg_narrow_b".equalsIgnoreCase(item.getName())));

        // 表：只给名称 → 只查该表
        DBTableSelectParam tableByName = new DBTableSelectParam(DATABASE, null);
        tableByName.setTableName(tableA);
        assertTrue(client.selectTables(tableByName).stream()
                .anyMatch(item -> tableA.equalsIgnoreCase(item.getName())));
        assertTrue(client.selectTables(tableByName).stream()
                .noneMatch(item -> tableB.equalsIgnoreCase(item.getName())));

        // 不存在则跳过：任何类型都不应抛异常
        client.dropTableIfExists(client.table(DATABASE, null, "contract_narrow_missing"));
        client.dropViewIfExists(client.view(DATABASE, null, "contract_narrow_missing"));
        client.dropFunctionIfExists(client.function(DATABASE, null, "contract_narrow_missing"));
        client.dropProcedureIfExists(client.procedure(DATABASE, null, "contract_narrow_missing"));
        client.dropEventIfExists(client.event(DATABASE, null, "contract_narrow_missing"));
        client.dropObjectIfExists(new DBObjectParam(DATABASE, null, "contract_narrow_missing", "TRIGGER", false));

        client.dropObjectIfExists(new DBObjectParam(DATABASE, null, "idx_narrow_a", "INDEX", false));
        assertFalse(client.existIndex(client.index(DATABASE, null, "idx_narrow_a")));
        client.dropObjectIfExists(new DBObjectParam(DATABASE, null, "trg_narrow_b", "TRIGGER", false));
        assertFalse(client.existTrigger(client.trigger(DATABASE, null, "trg_narrow_b")));
        client.dropTable(client.table(DATABASE, null, tableB));
        client.dropTable(client.table(DATABASE, null, tableA));
    }

    /**
     * 获取表
     *
     * @param tableName 表名称
     * @param columnNames 列Names
     * @return 处理结果
     */
    private static DBTableCreateParam<TdsqlTable> table(String tableName, String... columnNames) {
        TdsqlTable table = new TdsqlTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<TdsqlColumn> columns = new java.util.ArrayList<>();
        for (String columnName : columnNames) {
            TdsqlColumn column = new TdsqlColumn(columnName);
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
        DBTableCreateParam<TdsqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellTdsqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TDSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellTdsqlClient shellClient = new ShellTdsqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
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
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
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

    private static void ensureDriver() throws Exception {
        JdbcDriver driver = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(item -> "TDSQL".equalsIgnoreCase(item.getType()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("TDSQL driver manifest is missing"));
        if (!driver.isInstalled()) {
            ShellJdbcDriverContext.MANAGER.install(driver, progress -> {
            });
        }
        assertTrue("TDSQL JDBC driver should be installed",
                ShellJdbcDriverContext.MANAGER.list().stream()
                        .anyMatch(item -> "TDSQL".equalsIgnoreCase(item.getType()) && item.isInstalled()));
    }
}
