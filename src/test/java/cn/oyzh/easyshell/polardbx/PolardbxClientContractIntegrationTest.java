package cn.oyzh.easyshell.polardbx;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxCheck;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxIndex;
import cn.oyzh.easyshell.polardbx.object.PolardbxEvent;
import cn.oyzh.easyshell.polardbx.object.PolardbxFunction;
import cn.oyzh.easyshell.polardbx.object.PolardbxProcedure;
import cn.oyzh.easyshell.polardbx.object.PolardbxRoutineParam;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxTrigger;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxColumnUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.easyshell.polardbx.generator.event.PolardbxEventCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.generator.DBEventCreateSqlGenerator;

/**
 * PolarDB-X 客户端契约集成测试。
 *
 * <p>覆盖本轮 DBClient 契约收敛涉及的真实入口：表/视图生命周期、索引、触发器、
 * 例程参数（库+模式+名称）、外键父表、批量插入四参、事件参数入口、各类数量统计。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class PolardbxClientContractIntegrationTest {

    private static final String HOST = property("polardbx.host", "POLARDBX_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("polardbx.port", "POLARDBX_PORT", "33308"));
    private static final String USER = property("polardbx.user", "POLARDBX_USER", "polardbx_root");
    private static final String PASSWORD = property("polardbx.password", "POLARDBX_PASSWORD", "123456");
    private static final String DATABASE = "easyshell_polardbx_contract_it";

    private static ShellPolardbxClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("PolarDB-X endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellPolardbxColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        PolardbxDatabase database = new PolardbxDatabase();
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

        PolardbxTable table = client.selectTable(client.tableParam(DATABASE, null, tableName));
        assertNotNull(table);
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

        PolardbxView view = new PolardbxView();
        view.setDbName(DATABASE);
        view.setName("contract_view");
        view.setDefinition("SELECT `id`, `name` FROM `" + tableName + "`");
        DBViewCreateParam<PolardbxView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        PolardbxView selected = client.selectView(client.viewParam(DATABASE, null, "contract_view"));
        assertNotNull(selected);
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
        // PolarDB-X 不支持触发器（CREATE TRIGGER 返回 PXC-4998 ERR_NOT_SUPPORT），显式 SKIP
        Assume.assumeFalse("PolarDB-X 不支持触发器", client.isPolardbxServer());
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
        // PolarDB-X 不支持外键（PXC-4500 Do not support foreign key）与检查约束，显式 SKIP
        Assume.assumeFalse("PolarDB-X 不支持外键与检查约束", client.isPolardbxServer());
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
        // PolarDB-X 不支持函数/存储过程（PXC-4998 ERR_NOT_SUPPORT），显式 SKIP
        Assume.assumeFalse("PolarDB-X 不支持例程", client.isPolardbxServer());
        PolardbxFunction function = new PolardbxFunction();
        function.setDbName(DATABASE);
        function.setName("contract_function");
        function.setCharacteristic("DETERMINISTIC");
        function.setDefinition("BEGIN RETURN 42; END");
        PolardbxRoutineParam returnParam = new PolardbxRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<PolardbxFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, null);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function")));
        assertFalse(client.selectFunctions(DATABASE, null).isEmpty());
        assertTrue(client.functionSize(DATABASE, null) >= 1);
        String ddl = client.showCreateFunction(client.function(DATABASE, null, "contract_function"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(DATABASE, null, "contract_function", "FUNCTION")));

        PolardbxProcedure procedure = new PolardbxProcedure();
        procedure.setDbName(DATABASE);
        procedure.setName("contract_procedure");
        procedure.setCharacteristic("DETERMINISTIC");
        procedure.setDefinition("BEGIN SELECT 1; END");
        DBProcedureCreateParam<PolardbxProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, null);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "contract_procedure")));
        assertFalse(client.selectProcedures(DATABASE, null).isEmpty());
        assertTrue(client.procedureSize(DATABASE, null) >= 1);
        assertNotNull(client.listProcedureParam(new DBRoutineParamSelectParam(DATABASE, null, "contract_procedure", "PROCEDURE")));

        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "contract_procedure")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function")));
    }

    /**
     * 函数参数支持 OUT/INOUT：创建语句保留模式、目录回读模式不丢失。
     */
    @Test
    public void functionParameterModesSupportOutAndInout() throws Exception {
        // PolarDB-X 不支持函数（PXC-4998 ERR_NOT_SUPPORT），显式 SKIP
        Assume.assumeFalse("PolarDB-X 不支持例程", client.isPolardbxServer());
        String name = "contract_function_modes";
        PolardbxFunction function = new PolardbxFunction();
        function.setDbName(DATABASE);
        function.setName(name);
        function.setCharacteristic("DETERMINISTIC");
        function.setDefinition("BEGIN SET p_out = p_in + p_io; SET p_io = p_io + 1; RETURN p_out; END");
        List<PolardbxRoutineParam> params = new ArrayList<>();
        for (String[] item : new String[][]{{"p_in", "IN"}, {"p_out", "OUT"}, {"p_io", "INOUT"}}) {
            PolardbxRoutineParam param = new PolardbxRoutineParam();
            param.setName(item[0]);
            param.setType("INT");
            param.setMode(item[1]);
            param.setFunctionParam(true);
            params.add(param);
        }
        function.setParams(params);
        PolardbxRoutineParam returnParam = new PolardbxRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<PolardbxFunction> createParam = new DBFunctionCreateParam<>(DATABASE, null);
        createParam.setFunction(function);
        client.createFunction(createParam);
        try {
            String ddl = client.showCreateFunction(client.function(DATABASE, null, name));
            String upper = ddl.toUpperCase(Locale.ROOT);
            assertTrue(ddl, upper.contains("`P_OUT` INT"));
            assertTrue(ddl, upper.contains("OUT `P_OUT` INT"));
            assertTrue(ddl, upper.contains("INOUT `P_IO` INT"));
            List<? extends cn.oyzh.fx.db.routine.DBRoutineParam> loaded = client.listFunctionParam(
                    new DBRoutineParamSelectParam(DATABASE, null, name, "FUNCTION"));
            boolean sawIn = false;
            boolean sawOut = false;
            boolean sawInout = false;
            for (cn.oyzh.fx.db.routine.DBRoutineParam param : loaded) {
                if (param.getName() == null) {
                    continue;
                }
                if ("p_in".equalsIgnoreCase(param.getName())) {
                    sawIn = "IN".equalsIgnoreCase(param.getMode());
                } else if ("p_out".equalsIgnoreCase(param.getName())) {
                    sawOut = "OUT".equalsIgnoreCase(param.getMode());
                } else if ("p_io".equalsIgnoreCase(param.getName())) {
                    sawInout = "INOUT".equalsIgnoreCase(param.getMode());
                }
            }
            assertTrue("p_in mode", sawIn);
            assertTrue("p_out mode", sawOut);
            assertTrue("p_io mode", sawInout);
        } finally {
            client.dropFunctionIfExists(client.function(DATABASE, null, name));
        }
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
        // PolarDB-X 不支持事件（PXC-4998 ERR_NOT_SUPPORT），显式 SKIP
        Assume.assumeFalse("PolarDB-X 不支持事件", client.isPolardbxServer());
        String tableName = "contract_event_base";
        String eventName = "contract_event";
        client.createTable(table(tableName, "id", "name"));

        PolardbxEvent event = new PolardbxEvent();
        event.setDbName(DATABASE);
        event.setName(eventName);
        event.setType("ONE TIME");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("NOT PRESERVE");
        event.setDefinition("UPDATE `" + tableName + "` SET `name` = 'scheduled'");
        DBEventCreateParam<PolardbxEvent> createParam = new DBEventCreateParam<>(DATABASE, null);
        createParam.setEvent(event);
        client.createEvent(createParam);

        DBEvent selected = client.selectEvent(client.eventParam(DATABASE, null, eventName));
        assertNotNull(selected);
        assertTrue(client.eventSize(DATABASE, null) >= 1);
        assertTrue(DBEventCreateSqlGenerator.generateSqlSingle(createParam, PolardbxEventCreateSqlGenerator.class).toUpperCase(Locale.ROOT).contains("CREATE"));
        assertTrue(client.showCreateEvent(client.event(DATABASE, null, eventName)).toUpperCase(Locale.ROOT).contains("EVENT"));

        selected.setDefinition("UPDATE `" + tableName + "` SET `name` = 'changed'");
        DBEventAlertParam<DBEvent> alertParam = new DBEventAlertParam<>(DATABASE, null);
        alertParam.setEvent(selected);
        client.alertEvent(alertParam);
        assertNotNull(client.selectEvent(new DBEventSelectParam(DATABASE, null, eventName)));

        client.dropEvent(client.selectEvent(client.eventParam(DATABASE, null, eventName)));
        assertFalse(client.eventSize(DATABASE, null) > 0);
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 参数入口语义：非空字段必须参与收窄，空字段不得拼成固定谓词。
     * <p>
     * 覆盖本轮修复的 {@code selectChecks}（原实现固定拼接 {@code TABLE_NAME = ?}，
     * 不传表名时恒查 0 行），并对齐表/索引/触发器/视图/例程的四种入参组合。
     */
    @Test
    public void paramEntriesHonorNarrowing() throws Exception {
        String tableA = "contract_narrow_a";
        String tableB = "contract_narrow_b";
        boolean polardbx = client.isPolardbxServer();
        client.createTable(table(tableA, "id", "name"));
        client.createTable(table(tableB, "id", "name"));
        if (!polardbx) {
            // PolarDB-X 不允许 CHECK 引用自增列，这里用普通列做约束条件
            client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + tableA
                    + "` ADD CONSTRAINT `chk_narrow_a` CHECK (`name` <> '')");
            client.executeSqlSimple(DATABASE, null, "ALTER TABLE `" + tableB
                    + "` ADD CONSTRAINT `chk_narrow_b` CHECK (`name` <> '')");
        }
        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX `idx_narrow_a` ON `" + tableA + "` (`name`)",
                "CREATE INDEX `idx_narrow_b` ON `" + tableB + "` (`name`)"));
        if (!polardbx) {
            client.executeSqlSimple(DATABASE, null, "CREATE TRIGGER `trg_narrow_a` BEFORE INSERT ON `"
                    + tableA + "` FOR EACH ROW SET @narrow_a = NEW.id");
            client.executeSqlSimple(DATABASE, null, "CREATE TRIGGER `trg_narrow_b` BEFORE INSERT ON `"
                    + tableB + "` FOR EACH ROW SET @narrow_b = NEW.id");
        }

        // 检查约束：只给表名 / 只给约束名 / 组合 / 不匹配（PolarDB-X 不支持检查约束，显式跳过该段）
        if (!polardbx) {
            DBCheckSelectParam checkByTable = new DBCheckSelectParam(DATABASE, null, tableA);
            List<PolardbxCheck> tableChecks = client.selectChecks(checkByTable);
            assertTrue(tableChecks.toString(), tableChecks.stream()
                    .anyMatch(item -> "chk_narrow_a".equalsIgnoreCase(item.getName())));
            assertTrue(tableChecks.toString(), tableChecks.stream()
                    .noneMatch(item -> "chk_narrow_b".equalsIgnoreCase(item.getName())));
            DBCheckSelectParam checkByName = new DBCheckSelectParam(DATABASE, null, null);
            checkByName.setCheckName("chk_narrow_b");
            List<PolardbxCheck> namedChecks = client.selectChecks(checkByName);
            assertEquals(namedChecks.toString(), 1, namedChecks.size());
            assertEquals(tableB, namedChecks.get(0).getTableName());
            DBCheckSelectParam checkMismatch = new DBCheckSelectParam(DATABASE, null, tableA);
            checkMismatch.setCheckName("chk_narrow_b");
            assertTrue(client.selectChecks(checkMismatch).toString(), client.selectChecks(checkMismatch).isEmpty());
        } else {
            assertEquals(List.of(), client.selectChecks(new DBCheckSelectParam(DATABASE, null, tableA)));
        }

        // 索引：只给表名 / 只给名称 / 组合 / 不匹配
        DBIndexSelectParam indexByTable = new DBIndexSelectParam(DATABASE, null, null);
        indexByTable.setTableName(tableA);
        assertTrue(client.selectIndexes(indexByTable).stream()
                .anyMatch(item -> "idx_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(client.selectIndexes(indexByTable).stream()
                .noneMatch(item -> "idx_narrow_b".equalsIgnoreCase(item.getName())));
        List<PolardbxIndex> indexByName = client.selectIndexes(new DBIndexSelectParam(DATABASE, null, "idx_narrow_b"));
        assertEquals(indexByName.toString(), 1, indexByName.size());
        assertNotNull(indexByName.get(0).getTableName());
        DBIndexSelectParam indexMismatch = new DBIndexSelectParam(DATABASE, null, "idx_narrow_a");
        indexMismatch.setTableName(tableB);
        assertTrue(client.selectIndexes(indexMismatch).toString(), client.selectIndexes(indexMismatch).isEmpty());

        // 触发器：只给表名 / 只给名称 / 组合不匹配（PolarDB-X 不支持触发器，显式跳过该段）
        if (!polardbx) {
            List<PolardbxTrigger> tableTriggers = client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, tableA));
            assertTrue(tableTriggers.toString(), tableTriggers.stream()
                    .anyMatch(item -> "trg_narrow_a".equalsIgnoreCase(item.getName())));
            assertTrue(tableTriggers.toString(), tableTriggers.stream()
                    .noneMatch(item -> "trg_narrow_b".equalsIgnoreCase(item.getName())));
            List<PolardbxTrigger> triggerByName = client.selectTriggers(new DBTriggerSelectParam(DATABASE, null, "trg_narrow_b"));
            assertTrue(triggerByName.toString(), triggerByName.stream()
                    .anyMatch(item -> "trg_narrow_b".equalsIgnoreCase(item.getName())));
        } else {
            assertTrue(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, tableA)).isEmpty());
        }

        // 表 / 视图：只给名称收窄，不给名称查全部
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
        client.dropObjectIfExists(new DBObjectParam(DATABASE, null, "contract_narrow_missing", "TRIGGER", false));

        client.dropObjectIfExists(new DBObjectParam(DATABASE, null, "idx_narrow_a", "INDEX", false));
        assertFalse(client.existIndex(client.index(DATABASE, null, "idx_narrow_a")));
        client.dropObjectIfExists(new DBObjectParam(DATABASE, null, "trg_narrow_b", "TRIGGER", false));
        if (!polardbx) {
            assertFalse(client.existTrigger(client.trigger(DATABASE, null, "trg_narrow_b")));
        }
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
    private static DBTableCreateParam<PolardbxTable> table(String tableName, String... columnNames) {
        PolardbxTable table = new PolardbxTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<PolardbxColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            PolardbxColumn column = new PolardbxColumn(columnName);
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
        DBTableCreateParam<PolardbxTable> param = new DBTableCreateParam<>(table);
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
    private static ShellPolardbxClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POLARDBX);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(Integer.getInteger("polardbx.timeout", 300));
        ShellPolardbxClient shellClient = new ShellPolardbxClient(connect);
        shellClient.start(Integer.getInteger("polardbx.timeout", 300) * 1000);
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
}
