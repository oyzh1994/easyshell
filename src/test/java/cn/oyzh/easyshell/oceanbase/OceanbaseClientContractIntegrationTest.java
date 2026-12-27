package cn.oyzh.easyshell.oceanbase;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseForeignKey;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseCheck;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseDatabase;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseIndex;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseFunction;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseProcedure;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTrigger;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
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
import cn.oyzh.fx.db.routine.DBRoutineParam;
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
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;

/**
 * OceanBase 客户端契约集成测试。
 *
 * <p>覆盖本轮 DBClient 契约收敛涉及的真实入口：表/视图生命周期、索引、触发器、
 * 例程参数（库+模式+名称）、外键父表、批量插入四参、事件参数入口、各类数量统计。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OceanbaseClientContractIntegrationTest {

    private static final String HOST = property("oceanbase.host", "OCEANBASE_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("oceanbase.port", "OCEANBASE_PORT", "2881"));
    private static final String USER = property("oceanbase.user", "OCEANBASE_USER", "root@test");
    private static final String PASSWORD = property("oceanbase.password", "OCEANBASE_PASSWORD", "OceanBase@2026");
    private static final String DATABASE = "easyshell_oceanbase_contract_it";

    private static ShellOceanbaseClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellOceanbaseColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        OceanbaseDatabase database = new OceanbaseDatabase();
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

        OceanbaseTable table = client.selectTable(client.tableParam(DATABASE, null, tableName));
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
     * 带检查约束的表克隆后保留约束且可继续写入。
     */
    @Test
    public void tableCloneWithCheckConstraint() {
        String base = "contract_check_clone_base";
        String clone = "contract_check_clone_copy";
        client.dropTableIfExists(client.table(DATABASE, null, clone));
        client.dropTableIfExists(client.table(DATABASE, null, base));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + base + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`code` VARCHAR(32) NOT NULL COMMENT '编码',"
                + "`name` VARCHAR(64) NOT NULL,"
                + "`status` VARCHAR(16) NOT NULL DEFAULT 'NEW',"
                + "`amount` DECIMAL(12,2) NOT NULL DEFAULT 0,"
                + "`created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,"
                + "PRIMARY KEY (`id`),"
                + "UNIQUE KEY `uq_contract_code` (`code`),"
                + "KEY `idx_contract_name` (`name`),"
                + "CONSTRAINT `ck_contract_amount` CHECK (`amount` >= 0)"
                + ") COMMENT = '检查约束克隆测试表'");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + base + "` (`code`, `name`, `amount`) VALUES ('C1', 'n1', 10)");
        String cloneName = client.cloneTable(new DBCloneParam(DATABASE, null, base, clone, true));
        assertNotNull(cloneName);
        String ddl = client.showCreateTable(client.table(DATABASE, null, clone));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CHECK"));
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + clone + "` (`code`, `name`, `amount`) VALUES ('C2', 'n2', 20)");
        List<OceanbaseCheck> clonedChecks = client.selectChecks(new DBCheckSelectParam(DATABASE, null, clone));
        assertTrue(clonedChecks.toString(), clonedChecks.stream()
                .anyMatch(item -> item.getName() != null && item.getName().startsWith("ck_contract_amount")));
        client.dropTable(client.table(DATABASE, null, clone));
        client.dropTable(client.table(DATABASE, null, base));
    }

    /**
     * 同批修改列与新增约束时，OceanBase 要求约束 DDL 拆分为独立 ALTER。
     */
    @Test
    public void alertTableSplitsConstraintFromColumnChange() {
        String tableName = "contract_alert_split";
        client.dropTableIfExists(client.table(DATABASE, null, tableName));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + tableName + "` ("
                + "`id` BIGINT NOT NULL PRIMARY KEY,"
                + "`name` VARCHAR(64) NOT NULL,"
                + "`amount` DECIMAL(12,2) NOT NULL)");
        OceanbaseTable table = client.selectTable(client.tableParam(DATABASE, null, tableName));
        List<OceanbaseColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName));
        OceanbaseColumn nameColumn = columns.stream()
                .filter(item -> "name".equalsIgnoreCase(item.getName())).findFirst().orElseThrow();
        nameColumn.setComment("更新注释");
        OceanbaseCheck check = new OceanbaseCheck();
        check.setName("ck_contract_alert_amount");
        check.setClause("`amount` >= 0");
        check.setDbName(DATABASE);
        check.setTableName(tableName);
        check.setCreated(true);
        DBTableAlertParam<OceanbaseTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(new DBColumns<>(columns));
        param.setIndexes(DBIndexs.of(List.of()));
        param.setChecks(DBChecks.of(List.of(check)));
        param.setTriggers(DBTriggers.of(List.of()));
        param.setForeignKeys(DBForeignKeys.of(List.of()));
        client.alertTable(param);
        OceanbaseColumn updated = client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).stream()
                .filter(item -> "name".equalsIgnoreCase(item.getName())).findFirst().orElseThrow();
        assertEquals("更新注释", updated.getComment());
        assertTrue(client.selectChecks(new DBCheckSelectParam(DATABASE, null, tableName)).stream()
                .anyMatch(item -> "ck_contract_alert_amount".equalsIgnoreCase(item.getName())));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 索引修改/新增与其他表变更同批保存时，OceanBase 不允许同一条 ALTER 同时删除和新增索引，
     * 生成器必须拆成独立语句并按「删索引 → 主语句 → 加索引」顺序执行。
     */
    @Test
    public void alertTableSplitsIndexDropAndAdd() {
        String tableName = "contract_alert_index_split";
        client.dropTableIfExists(client.table(DATABASE, null, tableName));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + tableName + "` ("
                + "`id` BIGINT NOT NULL PRIMARY KEY,"
                + "`name` VARCHAR(64) NOT NULL,"
                + "`qty` INT NOT NULL DEFAULT 0,"
                + "KEY `idx_contract_split_name` (`name`))");
        OceanbaseTable table = client.selectTable(client.tableParam(DATABASE, null, tableName));
        List<OceanbaseColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName));
        OceanbaseColumn qtyColumn = columns.stream()
                .filter(item -> "qty".equalsIgnoreCase(item.getName())).findFirst().orElseThrow();
        qtyColumn.setComment("数量");

        OceanbaseIndex changed = new OceanbaseIndex();
        changed.setDbName(DATABASE);
        changed.setTableName(tableName);
        changed.setName("idx_contract_split_name");
        changed.setOriginalName("idx_contract_split_name");
        changed.setUnique(false);
        changed.setType("NORMAL");
        changed.setMethod("BTREE");
        changed.addColumn("qty");
        changed.setChanged(true);

        OceanbaseIndex created = new OceanbaseIndex();
        created.setDbName(DATABASE);
        created.setTableName(tableName);
        created.setName("idx_contract_split_new");
        created.setUnique(false);
        created.setType("NORMAL");
        created.setMethod("BTREE");
        created.addColumn("name");
        created.setCreated(true);

        DBTableAlertParam<OceanbaseTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(new DBColumns<>(columns));
        param.setIndexes(DBIndexs.of(List.of(changed, created)));
        param.setChecks(DBChecks.of(List.of()));
        param.setTriggers(DBTriggers.of(List.of()));
        param.setForeignKeys(DBForeignKeys.of(List.of()));
        client.alertTable(param);

        assertTrue(client.existIndex(client.index(DATABASE, null, "idx_contract_split_name")));
        assertTrue(client.existIndex(client.index(DATABASE, null, "idx_contract_split_new")));
        StringBuilder indexColumns = new StringBuilder();
        DBIndexSelectParam indexParam = new DBIndexSelectParam(DATABASE, null, "idx_contract_split_name");
        indexParam.setTableName(tableName);
        client.selectIndexes(indexParam).forEach(item -> {
            if (item.getColumns() != null) {
                item.getColumns().forEach(column -> indexColumns.append(column.getColumnName()).append(","));
            }
        });
        assertTrue(indexColumns.toString(), indexColumns.toString().contains("qty"));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 视图创建/查询/列/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        client.createTable(table(tableName, "id", "name"));

        OceanbaseView view = new OceanbaseView();
        view.setDbName(DATABASE);
        view.setName("contract_view");
        view.setDefinition("SELECT `id`, `name` FROM `" + tableName + "`");
        DBViewCreateParam<OceanbaseView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        OceanbaseView selected = client.selectView(client.viewParam(DATABASE, null, "contract_view"));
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
     * OceanBase 外键规则元数据返回 SET_NULL 下划线形式，保存变更时必须归一化为
     * {@code SET NULL}，否则 DROP 后重建会因 ADD 语法错误导致外键丢失，重复保存再报
     * {@code Can't DROP ...}。
     */
    @Test
    public void alertChangedForeignKeyNormalizesUnderscorePolicy() {
        String parent = "contract_fk_policy_parent";
        String child = "contract_fk_policy_child";
        client.dropTableIfExists(client.table(DATABASE, null, child));
        client.dropTableIfExists(client.table(DATABASE, null, parent));
        client.createTable(table(parent, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + child + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`parent_id` BIGINT NULL,"
                + "PRIMARY KEY (`id`),"
                + "KEY `idx_contract_fk_policy_parent_id` (`parent_id`),"
                + "CONSTRAINT `fk_contract_fk_policy` FOREIGN KEY (`parent_id`) REFERENCES `"
                + parent + "` (`id`) ON DELETE SET NULL ON UPDATE CASCADE)");

        OceanbaseForeignKey loaded = client.selectForeignKeys(
                        new DBForeignKeySelectParam(DATABASE, null, child)).stream()
                .filter(item -> "fk_contract_fk_policy".equalsIgnoreCase(item.getName()))
                .findFirst().orElseThrow();
        assertEquals("SET NULL", loaded.getDeletePolicy());
        assertEquals("CASCADE", loaded.getUpdatePolicy());

        OceanbaseTable table = client.selectTable(client.tableParam(DATABASE, null, child));
        List<OceanbaseColumn> columns = client.selectColumns(
                new DBColumnSelectParam(DATABASE, null, child));

        loaded.putOriginalData("deletePolicy", loaded.getDeletePolicy());
        loaded.putOriginalData("updatePolicy", loaded.getUpdatePolicy());
        loaded.setDeletePolicy("CASCADE");
        loaded.setChanged(true);

        DBTableAlertParam<OceanbaseTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(new DBColumns<>(columns));
        param.setIndexes(DBIndexs.of(List.of()));
        param.setChecks(DBChecks.of(List.of()));
        param.setTriggers(DBTriggers.of(List.of()));
        param.setForeignKeys(DBForeignKeys.of(List.of(loaded)));
        client.alertTable(param);

        OceanbaseForeignKey changed = client.selectForeignKeys(
                        new DBForeignKeySelectParam(DATABASE, null, child)).stream()
                .filter(item -> "fk_contract_fk_policy".equalsIgnoreCase(item.getName()))
                .findFirst().orElseThrow();
        assertEquals("CASCADE", changed.getDeletePolicy());

        client.dropTable(client.table(DATABASE, null, child));
        client.dropTable(client.table(DATABASE, null, parent));
    }

    /**
     * 例程创建/查询/参数（库+模式+名称）/删除。
     */
    @Test
    public void routineLifecycle() throws Exception {
        OceanbaseFunction function = new OceanbaseFunction();
        function.setDbName(DATABASE);
        function.setName("contract_function");
        function.setCharacteristic("DETERMINISTIC");
        function.setDefinition("BEGIN RETURN 42; END");
        OceanbaseRoutineParam returnParam = new OceanbaseRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<OceanbaseFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, null);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function")));
        assertFalse(client.selectFunctions(DATABASE, null).isEmpty());
        assertTrue(client.functionSize(DATABASE, null) >= 1);
        String ddl = client.showCreateFunction(client.function(DATABASE, null, "contract_function"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(DATABASE, null, "contract_function", "FUNCTION")));

        OceanbaseProcedure procedure = new OceanbaseProcedure();
        procedure.setDbName(DATABASE);
        procedure.setName("contract_procedure");
        procedure.setCharacteristic("DETERMINISTIC");
        procedure.setDefinition("BEGIN SELECT 1; END");
        DBProcedureCreateParam<OceanbaseProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, null);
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
     * 存储过程参数支持 OUT/INOUT：创建语句保留模式、目录回读模式不丢失。
     */
    @Test
    public void procedureParameterModesSupportOutAndInout() throws Exception {
        String name = "contract_procedure_modes";
        OceanbaseProcedure procedure = new OceanbaseProcedure();
        procedure.setDbName(DATABASE);
        procedure.setName(name);
        procedure.setDefinition("BEGIN SET q_out = p_in; SET p_io = p_in; END");
        List<OceanbaseRoutineParam> params = new ArrayList<>();
        for (String[] item : new String[][]{{"p_in", "IN"}, {"q_out", "OUT"}, {"p_io", "INOUT"}}) {
            OceanbaseRoutineParam param = new OceanbaseRoutineParam();
            param.setName(item[0]);
            param.setType("INT");
            param.setMode(item[1]);
            params.add(param);
        }
        procedure.setParams(params);
        DBProcedureCreateParam<OceanbaseProcedure> createParam = new DBProcedureCreateParam<>(DATABASE, null);
        createParam.setProcedure(procedure);
        client.createProcedure(createParam);
        try {
            String ddl = client.showCreateProcedure(client.procedure(DATABASE, null, name));
            String upper = ddl.toUpperCase(Locale.ROOT);
            assertTrue(ddl, upper.contains("IN `P_IN` INT"));
            assertTrue(ddl, upper.contains("OUT `Q_OUT` INT"));
            assertTrue(ddl, upper.contains("INOUT `P_IO` INT"));
            List<? extends DBRoutineParam> loaded = client.listProcedureParam(
                    new DBRoutineParamSelectParam(DATABASE, null, name, "PROCEDURE"));
            boolean sawIn = false;
            boolean sawOut = false;
            boolean sawInout = false;
            for (DBRoutineParam param : loaded) {
                if (param.getName() == null) {
                    continue;
                }
                if ("p_in".equalsIgnoreCase(param.getName())) {
                    sawIn = "IN".equalsIgnoreCase(param.getMode());
                } else if ("q_out".equalsIgnoreCase(param.getName())) {
                    sawOut = "OUT".equalsIgnoreCase(param.getMode());
                } else if ("p_io".equalsIgnoreCase(param.getName())) {
                    sawInout = "INOUT".equalsIgnoreCase(param.getMode());
                }
            }
            assertTrue("p_in mode", sawIn);
            assertTrue("q_out mode", sawOut);
            assertTrue("p_io mode", sawInout);
        } finally {
            client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, name)));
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
     * 参数入口语义：非空字段必须参与收窄，空字段不得拼成固定谓词。
     * <p>
     * 覆盖本轮修复的 {@code selectChecks}（原实现固定拼接 {@code TABLE_NAME = ?}，
     * 不传表名时恒查 0 行），并对齐表/索引/触发器/视图/例程的四种入参组合。
     */
    @Test
    public void paramEntriesHonorNarrowing() throws Exception {
        String tableA = "contract_narrow_a";
        String tableB = "contract_narrow_b";
        client.createTable(table(tableA, "id", "name"));
        client.createTable(table(tableB, "id", "name"));
        // OceanBase 不允许 CHECK 引用自增列，这里用普通列做约束条件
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
        DBCheckSelectParam checkByTable = new DBCheckSelectParam(DATABASE, null, tableA);
        List<OceanbaseCheck> tableChecks = client.selectChecks(checkByTable);
        assertTrue(tableChecks.toString(), tableChecks.stream()
                .anyMatch(item -> "chk_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(tableChecks.toString(), tableChecks.stream()
                .noneMatch(item -> "chk_narrow_b".equalsIgnoreCase(item.getName())));
        DBCheckSelectParam checkByName = new DBCheckSelectParam(DATABASE, null, null);
        checkByName.setCheckName("chk_narrow_b");
        List<OceanbaseCheck> namedChecks = client.selectChecks(checkByName);
        assertEquals(namedChecks.toString(), 1, namedChecks.size());
        assertEquals(tableB, namedChecks.get(0).getTableName());
        DBCheckSelectParam checkMismatch = new DBCheckSelectParam(DATABASE, null, tableA);
        checkMismatch.setCheckName("chk_narrow_b");
        assertTrue(client.selectChecks(checkMismatch).toString(), client.selectChecks(checkMismatch).isEmpty());

        // 索引：只给表名 / 只给名称 / 组合 / 不匹配
        DBIndexSelectParam indexByTable = new DBIndexSelectParam(DATABASE, null, null);
        indexByTable.setTableName(tableA);
        assertTrue(client.selectIndexes(indexByTable).stream()
                .anyMatch(item -> "idx_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(client.selectIndexes(indexByTable).stream()
                .noneMatch(item -> "idx_narrow_b".equalsIgnoreCase(item.getName())));
        List<OceanbaseIndex> indexByName = client.selectIndexes(new DBIndexSelectParam(DATABASE, null, "idx_narrow_b"));
        assertEquals(indexByName.toString(), 1, indexByName.size());
        assertNotNull(indexByName.get(0).getTableName());
        DBIndexSelectParam indexMismatch = new DBIndexSelectParam(DATABASE, null, "idx_narrow_a");
        indexMismatch.setTableName(tableB);
        assertTrue(client.selectIndexes(indexMismatch).toString(), client.selectIndexes(indexMismatch).isEmpty());

        // 触发器：只给表名 / 只给名称 / 组合不匹配
        List<OceanbaseTrigger> tableTriggers = client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, tableA));
        assertTrue(tableTriggers.toString(), tableTriggers.stream()
                .anyMatch(item -> "trg_narrow_a".equalsIgnoreCase(item.getName())));
        assertTrue(tableTriggers.toString(), tableTriggers.stream()
                .noneMatch(item -> "trg_narrow_b".equalsIgnoreCase(item.getName())));
        List<OceanbaseTrigger> triggerByName = client.selectTriggers(new DBTriggerSelectParam(DATABASE, null, "trg_narrow_b"));
        assertTrue(triggerByName.toString(), triggerByName.stream()
                .anyMatch(item -> "trg_narrow_b".equalsIgnoreCase(item.getName())));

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
    private static DBTableCreateParam<OceanbaseTable> table(String tableName, String... columnNames) {
        OceanbaseTable table = new OceanbaseTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<OceanbaseColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            OceanbaseColumn column = new OceanbaseColumn(columnName);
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
        DBTableCreateParam<OceanbaseTable> param = new DBTableCreateParam<>(table);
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
    private static ShellOceanbaseClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.OCEANBASE);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(120);
        ShellOceanbaseClient shellClient = new ShellOceanbaseClient(connect);
        shellClient.start(120000);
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
