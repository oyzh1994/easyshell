package cn.oyzh.easyshell.opengauss;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.opengauss.object.OpenGaussFunction;
import cn.oyzh.easyshell.opengauss.object.OpenGaussIndex;
import cn.oyzh.easyshell.opengauss.object.OpenGaussProcedure;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRoutineParam;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSchema;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSequence;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTypeDefinition;
import cn.oyzh.easyshell.opengauss.object.OpenGaussView;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;

/**
 * OpenGauss 客户端契约集成测试。
 *
 * <p>OpenGauss 是库 + 模式分层方言，连接按库划分：契约入口以
 * {@code (database, schema, ...)} 三级参数调用，模式级对象全部落在测试模式内。
 * 覆盖表/视图/索引/触发器/序列/类型/例程生命周期、外键父表模板与批量插入四参。</p>
 */
public class OpenGaussClientContractIntegrationTest {

    private static final String HOST = property("og.host", "OG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("og.port", "OG_PORT", "15434"));
    private static final String USER = property("og.user", "OG_USER", "gaussdb");
    private static final String PASSWORD = property("og.password", "OG_PASSWORD", "OpenGauss@2026");
    private static final String DATABASE = property("og.database", "OG_DATABASE", "gaussdb");
    private static final String SCHEMA = "easyshell_og_contract";

    private static ShellOpenGaussClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("OpenGauss endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellOpenGaussColumnUtil.init();
        client = openClient();
        recreateSchema();
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(DATABASE, SCHEMA)) {
                client.dropSchema(DATABASE, SCHEMA);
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

        assertNotNull(client.selectTable(client.tableParam(DATABASE, SCHEMA, tableName)));
        assertTrue(client.selectTablesSimple(DATABASE, SCHEMA).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName)).isEmpty());

        String ddl = client.showCreateTable(client.table(DATABASE, SCHEMA, tableName));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));

        client.renameTable(new DBRenameParam(DATABASE, SCHEMA, tableName, "contract_table_renamed"));
        assertNotNull(client.selectTable(client.tableParam(DATABASE, SCHEMA, "contract_table_renamed")));

        String cloneName = client.cloneTable(new DBCloneParam(DATABASE, SCHEMA, "contract_table_renamed", "contract_table_clone", false));
        assertNotNull(cloneName);
        assertNotNull(client.selectTable(client.tableParam(DATABASE, SCHEMA, cloneName)));

        assertTrue(client.tableSize(DATABASE, SCHEMA) >= 1);
        client.dropTable(client.table(DATABASE, SCHEMA, cloneName));
        client.dropTable(client.table(DATABASE, SCHEMA, "contract_table_renamed"));
    }

    /**
     * SERIAL自增列仅修改注释时改表成功，且不会试图DROP DEFAULT。
     */
    @Test
    public void identityColumnCommentOnlyAlter() {
        String tableName = "contract_identity_comment";
        // openGauss 5.x 的PG兼容模式不支持GENERATED ... AS IDENTITY，自增列使用BIGSERIAL
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                + " (id BIGSERIAL PRIMARY KEY, c_text TEXT)");
        try {
            OpenGaussTable table = new OpenGaussTable();
            table.setDbName(DATABASE);
            table.setSchema(SCHEMA);
            table.setName(tableName);
            DBColumns<OpenGaussColumn> columns = new DBColumns<>();
            for (OpenGaussColumn column : client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))) {
                OpenGaussColumn copy = ShellDBModelUtil.copyOf(column);
                if ("id".equals(copy.getName())) {
                    copy.setComment("主键注释");
                }
                columns.add(copy);
            }
            DBTableAlertParam<OpenGaussTable> param = new DBTableAlertParam<>(table);
            param.setTable(table);
            param.setColumns(columns);
            param.setExistAutoIncrement(true);
            client.alertTable(param);

            OpenGaussColumn id = client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))
                    .stream().filter(column -> "id".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(id);
            assertEquals("主键注释", id.getComment());
            assertTrue(id.isAutoIncrement());
        } finally {
            client.dropTable(client.table(DATABASE, SCHEMA, tableName));
        }
    }

    /**
     * 生成列表达式修改无法使用 SET EXPRESSION，应通过删除重建使新表达式生效。
     */
    @Test
    public void generatedColumnExpressionAlterRebuild() {
        String tableName = "contract_generated_alter";
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                + " (id INT PRIMARY KEY, qty INT, total INT GENERATED ALWAYS AS (qty * 2) STORED)");
        try {
            OpenGaussTable table = new OpenGaussTable();
            table.setDbName(DATABASE);
            table.setSchema(SCHEMA);
            table.setName(tableName);
            DBColumns<OpenGaussColumn> columns = new DBColumns<>();
            for (OpenGaussColumn column : client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))) {
                OpenGaussColumn copy = ShellDBModelUtil.copyOf(column);
                if ("total".equals(copy.getName())) {
                    copy.setGeneratedExpression("qty * 3");
                }
                columns.add(copy);
            }
            DBTableAlertParam<OpenGaussTable> param = new DBTableAlertParam<>(table);
            param.setTable(table);
            param.setColumns(columns);
            param.setExistAutoIncrement(false);
            client.alertTable(param);

            OpenGaussColumn total = client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))
                    .stream().filter(column -> "total".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(total);
            assertTrue(total.isGenerated());
            assertTrue(String.valueOf(total.getGeneratedExpression()).replace(" ", "").contains("qty*3"));
        } finally {
            client.dropTable(client.table(DATABASE, SCHEMA, tableName));
        }
    }

    /**
     * 视图创建/查询/列/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        client.createTable(table(tableName, "id", "name"));

        OpenGaussView view = new OpenGaussView();
        view.setDbName(DATABASE);
        view.setSchema(SCHEMA);
        view.setName("contract_view");
        view.setDefinition("SELECT id, name FROM " + SCHEMA + "." + tableName);
        DBViewCreateParam<OpenGaussView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "contract_view")));
        assertTrue(client.existView(client.view(DATABASE, SCHEMA, "contract_view")));
        assertFalse(client.viewColumns(new DBColumnSelectParam(DATABASE, SCHEMA, "contract_view")).isEmpty());
        assertTrue(client.viewSize(DATABASE, SCHEMA) >= 1);
        String ddl = client.showCreateView(client.view(DATABASE, SCHEMA, "contract_view"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("VIEW"));

        client.renameView(new DBRenameParam(DATABASE, SCHEMA, "contract_view", "contract_view_renamed"));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "contract_view_renamed")));

        client.cloneView(new DBCloneParam(DATABASE, SCHEMA, "contract_view_renamed", "contract_view_clone", false));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "contract_view_clone")));

        client.dropView(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "contract_view_clone")));
        client.dropView(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "contract_view_renamed")));
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 索引与触发器：验证 {@code dropIndex} / {@code existTrigger} 模板在模式级方言的表现。
     */
    @Test
    public void indexAndTrigger() throws Exception {
        String tableName = "contract_index_base";
        String functionName = "contract_trigger_fn";
        client.createTable(table(tableName, "id", "name"));

        client.executeIndexSql(DATABASE, SCHEMA, List.of(
                "CREATE INDEX idx_contract_name ON " + SCHEMA + "." + tableName + " (name)"));
        assertTrue(client.existIndex(client.index(DATABASE, SCHEMA, "idx_contract_name")));
        assertFalse(client.selectIndexes(new DBIndexSelectParam(DATABASE, SCHEMA, "idx_contract_name")).isEmpty());
        assertNotNull(client.selectIndexDefinition(client.index(DATABASE, SCHEMA, "idx_contract_name")));

        // OpenGauss 触发器必须绑定函数
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE FUNCTION " + SCHEMA + "." + functionName
                + "() RETURNS trigger AS $$ BEGIN RETURN NEW; END; $$ LANGUAGE plpgsql");
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TRIGGER trg_contract BEFORE INSERT ON "
                + SCHEMA + "." + tableName + " FOR EACH ROW EXECUTE PROCEDURE " + SCHEMA + "." + functionName + "()");
        assertTrue(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_contract")));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, SCHEMA, tableName)).isEmpty());
        String triggerDdl = client.showCreateTrigger(client.trigger(DATABASE, SCHEMA, "trg_contract"));
        assertTrue(triggerDdl, triggerDdl.toUpperCase(Locale.ROOT).contains("TRIGGER"));

        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(SCHEMA); t.setName("trg_contract"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_contract")));

        // 模式级方言：DROP INDEX 只接受模式限定的索引名，不带 ON 表名
        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(SCHEMA); t.setName("idx_contract_name"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(client.index(DATABASE, SCHEMA, "idx_contract_name")));

        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, functionName)));
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 外键父表（DBClient 模板）与检查约束。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "contract_parent";
        String child = "contract_child";
        client.createTable(table(parent, "id", "name"));
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + child + " ("
                + "id BIGINT PRIMARY KEY,"
                + "parent_id BIGINT,"
                + "CONSTRAINT chk_contract_parent CHECK (parent_id > 0),"
                + "CONSTRAINT fk_contract_parent FOREIGN KEY (parent_id) REFERENCES "
                + SCHEMA + "." + parent + " (id))");

        List<String> parents = client.selectParentTables(client.table(DATABASE, SCHEMA, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, SCHEMA, child)).isEmpty());
        assertFalse(client.selectChecks(new DBCheckSelectParam(DATABASE, SCHEMA, child)).isEmpty());

        client.dropTable(client.table(DATABASE, SCHEMA, child));
        client.dropTable(client.table(DATABASE, SCHEMA, parent));
    }

    /**
     * 序列与自定义类型生命周期。
     */
    @Test
    public void sequenceAndTypeLifecycle() throws Exception {
        OpenGaussSequence sequence = new OpenGaussSequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("seq_contract");
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<OpenGaussSequence> createParam = new DBSequenceCreateParam<>(DATABASE, SCHEMA);
        createParam.setSequence(sequence);
        client.createSequence(createParam);

        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract")));
        assertTrue(client.sequenceSize(DATABASE, SCHEMA) >= 1);

        client.renameSequence(new DBRenameParam(DATABASE, SCHEMA, "seq_contract", "seq_contract_renamed"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract_renamed")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract_renamed")));

        // 枚举类型：创建定义由方言拼装，查询走 DBTypeSelectParam
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TYPE " + SCHEMA + ".mood AS ENUM ('sad', 'ok', 'happy')");
        List<OpenGaussTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA));
        assertTrue(types.toString(), types.stream().anyMatch(item -> "mood".equalsIgnoreCase(item.getName())));
        assertTrue(client.existType(client.type(DATABASE, SCHEMA, "mood")));
        client.dropType(client.<OpenGaussTypeDefinition>selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA)).stream()
                .filter(item -> "mood".equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseThrow());
        assertFalse(client.existType(client.type(DATABASE, SCHEMA, "mood")));
    }

    /**
     * 例程创建/查询/参数（库+模式+名称）/删除。
     */
    @Test
    public void routineLifecycle() throws Exception {
        OpenGaussFunction function = new OpenGaussFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_function");
        function.setDefinition("BEGIN RETURN 42; END;");
        OpenGaussRoutineParam returnParam = new OpenGaussRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<OpenGaussFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_function")));
        assertFalse(client.selectFunctions(DATABASE, SCHEMA).isEmpty());
        assertTrue(client.functionSize(DATABASE, SCHEMA) >= 1);
        String ddl = client.showCreateFunction(client.function(DATABASE, SCHEMA, "contract_function"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(DATABASE, SCHEMA, "contract_function", "FUNCTION")));

        OpenGaussProcedure procedure = new OpenGaussProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_procedure");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<OpenGaussProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "contract_procedure")));
        assertFalse(client.selectProcedures(DATABASE, SCHEMA).isEmpty());
        assertTrue(client.procedureSize(DATABASE, SCHEMA) >= 1);
        assertNotNull(client.listProcedureParam(new DBRoutineParamSelectParam(DATABASE, SCHEMA, "contract_procedure", "PROCEDURE")));

        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "contract_procedure")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_function")));
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "contract_batch";
        client.createTable(table(tableName, "id", "name"));
        int result = client.insertBatch(DATABASE, SCHEMA, List.of(
                "INSERT INTO " + SCHEMA + "." + tableName + " (id, name) VALUES (1, 'a')",
                "INSERT INTO " + SCHEMA + "." + tableName + " (id, name) VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = client.queryString(DATABASE, SCHEMA, "SELECT COUNT(*) FROM " + SCHEMA + "." + tableName);
        assertTrue(count, "2".equals(count));
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 查不到对象时必须返回 null。
     *
     * <p>三级参数契约下 {@code existXxx} 模板依赖 {@code selectXxx} 的 null 语义：
     * 若查不到仍返回空对象，删除/克隆流程会误判对象存在，出现假成功。</p>
     */
    @Test
    public void missingObjectsReturnNull() {
        String absent = "contract_absent";
        assertNull(client.selectTable(client.tableParam(DATABASE, SCHEMA, absent)));
        assertNull(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, absent)));
        assertNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, absent)));
        assertNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, absent)));
        assertNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, absent)));

        assertFalse(client.existView(client.view(DATABASE, SCHEMA, absent)));
        assertFalse(client.existIndex(client.index(DATABASE, SCHEMA, absent)));
        assertFalse(client.existType(client.type(DATABASE, SCHEMA, absent)));
        assertFalse(client.existTrigger(client.trigger(DATABASE, SCHEMA, absent)));
    }

    /**
     * 含数据克隆：验证 {@code includeRecord=true} 复制结构与记录。
     */
    @Test
    public void cloneTableWithRecords() {
        String tableName = "contract_clone_src";
        client.createTable(table(tableName, "id", "name"));
        client.insertBatch(DATABASE, SCHEMA, List.of(
                "INSERT INTO " + SCHEMA + "." + tableName + " (id, name) VALUES (1, 'a')",
                "INSERT INTO " + SCHEMA + "." + tableName + " (id, name) VALUES (2, 'b')"), false);

        String cloneName = client.cloneTable(new DBCloneParam(DATABASE, SCHEMA, tableName, "contract_clone_dst", true));
        assertEquals("contract_clone_dst", cloneName);
        assertNotNull(client.selectTable(client.tableParam(DATABASE, SCHEMA, cloneName)));
        assertEquals("2", client.queryString(DATABASE, SCHEMA,
                "SELECT COUNT(*) FROM " + SCHEMA + "." + cloneName));

        client.dropTable(client.table(DATABASE, SCHEMA, cloneName));
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 模式改名：OpenGauss 支持 {@code ALTER SCHEMA ... RENAME TO}。
     */
    @Test
    public void schemaRename() {
        String renamed = SCHEMA + "_renamed";
        OpenGaussSchema schema = new OpenGaussSchema();
        schema.setDbName(DATABASE);
        schema.setName(renamed);
        schema.setOriginalName(SCHEMA);
        assertTrue(client.alterSchema(schema));
        assertTrue(client.existSchema(DATABASE, renamed));
        assertFalse(client.existSchema(DATABASE, SCHEMA));

        // 改回原名，保证其它用例与清理逻辑仍按 SCHEMA 执行
        OpenGaussSchema restore = new OpenGaussSchema();
        restore.setDbName(DATABASE);
        restore.setName(SCHEMA);
        restore.setOriginalName(renamed);
        assertTrue(client.alterSchema(restore));
        assertTrue(client.existSchema(DATABASE, SCHEMA));
    }

    /**
     * 例程克隆：函数/过程定义头改名后仍可查询到新对象。
     */
    @Test
    public void routineClone() throws Exception {
        OpenGaussFunction function = new OpenGaussFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_fn_src");
        function.setDefinition("BEGIN RETURN 7; END;");
        OpenGaussRoutineParam returnParam = new OpenGaussRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<OpenGaussFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        client.cloneFunction(new DBRenameParam(DATABASE, SCHEMA, "contract_fn_src", "contract_fn_dst"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_fn_dst")));
        assertEquals("7", client.queryString(DATABASE, SCHEMA, "SELECT " + SCHEMA + ".contract_fn_dst()"));

        OpenGaussProcedure procedure = new OpenGaussProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_proc_src");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<OpenGaussProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        client.cloneProcedure(new DBRenameParam(DATABASE, SCHEMA, "contract_proc_src", "contract_proc_dst"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "contract_proc_dst")));

        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "contract_proc_dst")));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, "contract_proc_src")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_fn_dst")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_fn_src")));
    }

    /**
     * 索引两级入口：{@code selectIndexes(database, schema, tableName)} 与参数入口结果一致。
     */
    @Test
    public void indexTwoLevelEntry() {
        String tableName = "contract_index_two_level";
        client.createTable(table(tableName, "id", "name"));
        client.executeIndexSql(DATABASE, SCHEMA, List.of(
                "CREATE INDEX idx_contract_two_level ON " + SCHEMA + "." + tableName + " (name)"));

        List<OpenGaussIndex> byTable = client.selectIndexes(client.indexesParam(DATABASE, SCHEMA, tableName));
        List<OpenGaussIndex> byParam = client.selectIndexes(new DBIndexSelectParam(DATABASE, SCHEMA, "idx_contract_two_level"));
        assertEquals(1, byTable.size());
        assertEquals(byTable.get(0).getName(), byParam.get(0).getName());
        assertEquals(tableName, byTable.get(0).getTableName());

        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(SCHEMA); t.setName("idx_contract_two_level"); t.setTableName(tableName); client.dropIndex(t); }
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 获取表
     *
     * @param tableName 表名称
     * @param columnNames 列Names
     * @return 处理结果
     */
    private static DBTableCreateParam<OpenGaussTable> table(String tableName, String... columnNames) {
        OpenGaussTable table = new OpenGaussTable();
        table.setDbName(DATABASE);
        table.setSchema(SCHEMA);
        table.setName(tableName);
        List<OpenGaussColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            OpenGaussColumn column = new OpenGaussColumn();
            column.setName(columnName);
            column.setSchema(SCHEMA);
            column.setTableName(tableName);
            if ("id".equals(columnName)) {
                column.setType("BIGINT");
                column.setNullable(false);
                column.setPrimaryKey(true);
            } else {
                column.setType("VARCHAR");
                column.setSize(100);
            }
            columns.add(column);
        }
        DBTableCreateParam<OpenGaussTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 执行recreateSchema处理
     */
    private static void recreateSchema() {
        if (client.existSchema(DATABASE, SCHEMA)) {
            client.dropSchema(DATABASE, SCHEMA);
        }
        OpenGaussSchema schema = new OpenGaussSchema();
        schema.setDbName(DATABASE);
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellOpenGaussClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.OPENGAUSS);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        ShellOpenGaussClient shellClient = new ShellOpenGaussClient(connect);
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
}
