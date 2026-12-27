package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerExecuteResult;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTypeDefinition;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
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
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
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
 * SQL Server 客户端契约集成测试。
 *
 * <p>SQL Server 是库 + 模式分层方言，连接按库划分：契约入口以
 * {@code (database, schema, ...)} 三级参数调用，模式级对象全部落在测试模式内。
 * 覆盖表/视图/索引/触发器/序列/类型/例程生命周期、外键父表模板与批量插入四参。</p>
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class SqlServerClientContractIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_CONTRACT";

    private static ShellSqlServerClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQL Server endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ensureDatabase();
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
                dropSchemaObjects();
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
     * 视图创建/查询/列/可更新性/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        client.createTable(table(tableName, "id", "name"));

        SqlServerView view = new SqlServerView();
        view.setDbName(DATABASE);
        view.setSchema(SCHEMA);
        view.setName("contract_view");
        view.setDefinition("SELECT [id], [name] FROM [" + SCHEMA + "].[" + tableName + "]");
        DBViewCreateParam<SqlServerView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, "contract_view")));
        assertTrue(client.existView(client.view(DATABASE, SCHEMA, "contract_view")));
        assertFalse(client.viewColumns(new DBColumnSelectParam(DATABASE, SCHEMA, "contract_view")).isEmpty());
        // 导出页统一走 selectColumns：视图列必须和表一样能查出来
        List<SqlServerColumn> exportColumns = client.selectColumns(
                new DBColumnSelectParam(DATABASE, SCHEMA, "contract_view"));
        assertEquals(List.of("id", "name"), exportColumns.stream().map(SqlServerColumn::getName).toList());
        assertTrue(client.isViewUpdatable(DATABASE, SCHEMA, "contract_view"));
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
     * 视图列表加载必须带上可更新标记：单表投影视图可更新（记录页应显示新增/保存按钮），
     * 聚合视图不可更新；列表结果需与 {@code selectView} / {@code isViewUpdatable} 口径一致。
     */
    @Test
    public void listedViewsCarryUpdatableState() {
        String tableName = "contract_list_base";
        client.createTable(table(tableName, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "INSERT INTO [" + SCHEMA + "].[" + tableName
                + "] ([id], [name]) VALUES (1, N'a')");

        SqlServerView simpleView = new SqlServerView();
        simpleView.setDbName(DATABASE);
        simpleView.setSchema(SCHEMA);
        simpleView.setName("contract_list_view");
        simpleView.setDefinition("SELECT [id], [name] FROM [" + SCHEMA + "].[" + tableName + "]");
        client.createView(new DBViewCreateParam<>(simpleView));

        SqlServerView aggregateView = new SqlServerView();
        aggregateView.setDbName(DATABASE);
        aggregateView.setSchema(SCHEMA);
        aggregateView.setName("contract_list_agg");
        aggregateView.setDefinition("SELECT COUNT(*) AS [cnt] FROM [" + SCHEMA + "].[" + tableName + "]");
        client.createView(new DBViewCreateParam<>(aggregateView));

        List<SqlServerView> views = client.selectViewsSimple(DATABASE, SCHEMA);
        SqlServerView listedSimple = views.stream()
                .filter(item -> "contract_list_view".equalsIgnoreCase(item.getName()))
                .findFirst().orElseThrow();
        SqlServerView listedAggregate = views.stream()
                .filter(item -> "contract_list_agg".equalsIgnoreCase(item.getName()))
                .findFirst().orElseThrow();
        assertTrue("单表投影视图列表回读应可更新", listedSimple.isUpdatable());
        assertFalse("聚合视图列表回读应不可更新", listedAggregate.isUpdatable());
        assertTrue(listedSimple.isUpdatable() == client.selectView(
                new DBViewSelectParam(DATABASE, SCHEMA, "contract_list_view")).isUpdatable());
        assertTrue(listedAggregate.isUpdatable() == client.selectView(
                new DBViewSelectParam(DATABASE, SCHEMA, "contract_list_agg")).isUpdatable());

        client.dropView(listedSimple);
        client.dropView(listedAggregate);
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 索引与触发器：验证 {@code dropIndex} 走「索引名 + ON 表」语法、
     * {@code existTrigger} 走共享模板（applyScope + 名称匹配）。
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "contract_index_base";
        client.createTable(table(tableName, "id", "name"));

        client.executeIndexSql(DATABASE, SCHEMA, List.of(
                "CREATE INDEX [idx_contract_name] ON [" + SCHEMA + "].[" + tableName + "] ([name])"));
        assertTrue(client.existIndex(client.index(DATABASE, SCHEMA, "idx_contract_name")));
        assertFalse(client.selectIndexes(new DBIndexSelectParam(DATABASE, SCHEMA, "idx_contract_name")).isEmpty());
        assertNotNull(client.selectIndexDefinition(client.index(DATABASE, SCHEMA, "idx_contract_name")));

        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TRIGGER [" + SCHEMA + "].[trg_contract] ON ["
                + SCHEMA + "].[" + tableName + "] AFTER INSERT AS BEGIN SET NOCOUNT ON; END");
        assertTrue(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_contract")));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, SCHEMA, tableName)).isEmpty());
        String triggerDdl = client.showCreateTrigger(client.trigger(DATABASE, SCHEMA, "trg_contract"));
        assertTrue(triggerDdl, triggerDdl.toUpperCase(Locale.ROOT).contains("TRIGGER"));

        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(SCHEMA); t.setName("trg_contract"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_contract")));

        // SQL Server 与 MySQL 同属「索引名不带模式前缀 + ON 表名」语法
        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(SCHEMA); t.setName("idx_contract_name"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(client.index(DATABASE, SCHEMA, "idx_contract_name")));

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
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE [" + SCHEMA + "].[" + child + "] ("
                + "[id] BIGINT NOT NULL PRIMARY KEY,"
                + "[parent_id] BIGINT NULL,"
                + "CONSTRAINT [chk_contract_parent] CHECK ([parent_id] > 0),"
                + "CONSTRAINT [fk_contract_parent] FOREIGN KEY ([parent_id]) REFERENCES ["
                + SCHEMA + "].[" + parent + "] ([id]))");

        List<String> parents = client.selectParentTables(client.table(DATABASE, SCHEMA, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, SCHEMA, child)).isEmpty());
        assertFalse(client.selectChecks(new DBCheckSelectParam(DATABASE, SCHEMA, child)).isEmpty());

        client.dropTable(client.table(DATABASE, SCHEMA, child));
        client.dropTable(client.table(DATABASE, SCHEMA, parent));
    }

    /**
     * 序列与别名类型生命周期（含 {@code showCreateType} 的 DDL 组装）。
     */
    @Test
    public void sequenceAndTypeLifecycle() throws Exception {
        SqlServerSequence sequence = new SqlServerSequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("seq_contract");
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<SqlServerSequence> createParam = new DBSequenceCreateParam<>(DATABASE, SCHEMA);
        createParam.setSequence(sequence);
        client.createSequence(createParam);

        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract")));
        assertTrue(client.sequenceSize(DATABASE, SCHEMA) >= 1);

        client.renameSequence(new DBRenameParam(DATABASE, SCHEMA, "seq_contract", "seq_contract_renamed"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract_renamed")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract_renamed")));

        // 别名类型：selectTypes 必须带回可直接执行的 CREATE TYPE 定义
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TYPE [" + SCHEMA + "].[phone] FROM NVARCHAR(20) NOT NULL");
        List<SqlServerTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA));
        SqlServerTypeDefinition phone = types.stream()
                .filter(item -> "phone".equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseThrow();
        assertEquals(SCHEMA, phone.getSchema());
        // 基类型名沿用 sys.types 的大小写，比较时统一转大写
        assertTrue(phone.getCreateDefinition(), phone.getCreateDefinition().toUpperCase(Locale.ROOT)
                .contains(("CREATE TYPE [" + SCHEMA + "].[phone] FROM NVARCHAR(20) NOT NULL").toUpperCase(Locale.ROOT)));
        assertTrue(client.existType(client.type(DATABASE, SCHEMA, "phone")));
        String typeDdl = client.showCreateType(client.type(DATABASE, SCHEMA, "phone"));
        assertTrue(typeDdl, typeDdl.contains("CREATE TYPE"));

        client.dropType(phone);
        assertFalse(client.existType(client.type(DATABASE, SCHEMA, "phone")));
    }

    /**
     * 查询页提交未限定的 DDL/DML 时，对象与数据都必须落到目标模式。
     * <p>
     * SQL Server 会话无法切换默认模式，未限定语句若不补模式会落到登录默认模式（dbo）。
     */
    @Test
    public void unqualifiedSqlUsesTargetSchema() {
        String tableName = "contract_unqualified_table";
        client.executeSql(DATABASE, SCHEMA, "CREATE TABLE " + tableName + " ([id] int)");
        try {
            assertNotNull("未限定的建表语句没有落到目标模式",
                    client.selectTable(client.tableParam(DATABASE, SCHEMA, tableName)));
            client.executeSql(DATABASE, SCHEMA, "INSERT INTO " + tableName + " ([id]) VALUES (1)");
            // SELECT 的表引用不在语句层改写范围内（查询语句由用户自行限定），这里显式限定后校验数据落点
            DBQueryResults<ShellSqlServerExecuteResult> query = client.executeSql(DATABASE, SCHEMA,
                    "SELECT * FROM [" + SCHEMA + "].[" + tableName + "]");
            ShellSqlServerExecuteResult result = query.getResults().get(0);
            assertTrue("查询失败: " + result.getMsg(), result.isSuccess());
            assertEquals("未限定的插入语句没有落到目标模式", 1, result.getRecords().size());
        } finally {
            client.executeSql(DATABASE, SCHEMA, "DROP TABLE IF EXISTS " + tableName);
        }
        assertNull("未限定的删表语句没有落到目标模式",
                client.selectTable(client.tableParam(DATABASE, SCHEMA, tableName)));
    }

    /**
     * 只带模式上下文（库名为空）时，连接使用连接自身的库
     * <p>
     * 终端 {@code use <模式>} 曾把模式名同时写进库名，随后的 {@code show tables}
     * 会去打开一个以模式命名的数据库并报 «Cannot open database»。库名为空是终端的正常状态，
     * 必须落到配置库而不是报错。
     */
    @Test
    public void selectTablesWithSchemaOnlyUsesOwnDatabase() {
        String tableName = "contract_schema_only";
        client.executeSql(DATABASE, SCHEMA, "CREATE TABLE " + tableName + " ([id] int)");
        try {
            assertNotNull("库名为空时未落到连接自身的库",
                    client.selectTable(client.tableParam(null, SCHEMA, tableName)));
            assertTrue(client.selectTablesSimple(null, SCHEMA).stream()
                    .anyMatch(table -> tableName.equalsIgnoreCase(table.getName())));
        } finally {
            client.executeSql(DATABASE, SCHEMA, "DROP TABLE IF EXISTS " + tableName);
        }
    }

    /**
     * 查询页提交未限定的 CREATE TYPE 时，类型必须落到目标模式而不是登录默认模式。
     */
    @Test
    public void unqualifiedTypeSqlUsesDesignSchema() {
        String typeName = "contract_unqualified_type";
        client.executeTypeSql(DATABASE, SCHEMA,
                List.of("CREATE TYPE " + typeName + " FROM VARCHAR(10) NOT NULL"));
        try {
            List<SqlServerTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA));
            assertTrue(types.stream().anyMatch(item -> typeName.equalsIgnoreCase(item.getName())));
            assertTrue(client.existType(client.type(DATABASE, SCHEMA, typeName)));
        } finally {
            client.executeTypeSql(DATABASE, SCHEMA, List.of("DROP TYPE " + typeName));
        }
    }

    /**
     * 例程创建/查询/参数（库+模式+名称）/删除。
     */
    @Test
    public void routineLifecycle() throws Exception {
        SqlServerFunction function = new SqlServerFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_function");
        function.setDefinition("RETURN 42;");
        SqlServerRoutineParam returnParam = new SqlServerRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<SqlServerFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_function")));
        assertFalse(client.selectFunctions(DATABASE, SCHEMA).isEmpty());
        assertTrue(client.functionSize(DATABASE, SCHEMA) >= 1);
        String ddl = client.showCreateFunction(client.function(DATABASE, SCHEMA, "contract_function"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(DATABASE, SCHEMA, "contract_function", "FUNCTION")));

        SqlServerProcedure procedure = new SqlServerProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_procedure");
        procedure.setDefinition("SELECT 1 AS [answer];");
        DBProcedureCreateParam<SqlServerProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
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
                "INSERT INTO [" + SCHEMA + "].[" + tableName + "] ([id], [name]) VALUES (1, 'a')",
                "INSERT INTO [" + SCHEMA + "].[" + tableName + "] ([id], [name]) VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = client.queryString(DATABASE, SCHEMA,
                "SELECT COUNT(*) FROM [" + SCHEMA + "].[" + tableName + "]");
        assertTrue(count, "2".equals(count));
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 查不到对象时必须返回 null。
     *
     * <p>{@code existXxx} 与删除/克隆流程依赖 {@code selectXxx} 的 null 语义，
     * 返回空对象会让已删除的对象继续显示为存在。</p>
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
                "INSERT INTO [" + SCHEMA + "].[" + tableName + "] ([id], [name]) VALUES (1, 'a')",
                "INSERT INTO [" + SCHEMA + "].[" + tableName + "] ([id], [name]) VALUES (2, 'b')"), false);

        String cloneName = client.cloneTable(new DBCloneParam(DATABASE, SCHEMA, tableName, "contract_clone_dst", true));
        assertEquals("contract_clone_dst", cloneName);
        assertNotNull(client.selectTable(client.tableParam(DATABASE, SCHEMA, cloneName)));
        assertEquals("2", client.queryString(DATABASE, SCHEMA,
                "SELECT COUNT(*) FROM [" + SCHEMA + "].[" + cloneName + "]"));

        client.dropTable(client.table(DATABASE, SCHEMA, cloneName));
        client.dropTable(client.table(DATABASE, SCHEMA, tableName));
    }

    /**
     * 模式改名：SQL Server 无原生重命名，{@code alterSchema} 必须显式返回 false，
     * 不能静默成功（否则界面提示改名成功、实际模式名不变）。
     */
    @Test
    public void schemaRenameIsExplicitlyUnsupported() {
        SqlServerSchema schema = new SqlServerSchema();
        schema.setDbName(DATABASE);
        schema.setName(SCHEMA + "_RENAMED");
        schema.setOriginalName(SCHEMA);
        assertFalse(client.alterSchema(schema));
        assertTrue(client.existSchema(DATABASE, SCHEMA));
        assertFalse(client.existSchema(DATABASE, SCHEMA + "_RENAMED"));
    }

    /**
     * 例程克隆：函数/过程定义头改名后可查询，且函数可调用。
     */
    @Test
    public void routineClone() throws Exception {
        SqlServerFunction function = new SqlServerFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_fn_src");
        function.setDefinition("RETURN 7;");
        SqlServerRoutineParam returnParam = new SqlServerRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<SqlServerFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        client.cloneFunction(new DBRenameParam(DATABASE, SCHEMA, "contract_fn_src", "contract_fn_dst"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_fn_dst")));
        assertEquals("7", client.queryString(DATABASE, SCHEMA, "SELECT [" + SCHEMA + "].[contract_fn_dst]()"));

        SqlServerProcedure procedure = new SqlServerProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_proc_src");
        procedure.setDefinition("SELECT 1 AS [answer];");
        DBProcedureCreateParam<SqlServerProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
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
                "CREATE INDEX [idx_contract_two_level] ON [" + SCHEMA + "].[" + tableName + "] ([name])"));

        List<SqlServerIndex> byTable = client.selectIndexes(client.indexesParam(DATABASE, SCHEMA, tableName));
        List<SqlServerIndex> byParam = client.selectIndexes(new DBIndexSelectParam(DATABASE, SCHEMA, "idx_contract_two_level"));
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
    private static DBTableCreateParam<SqlServerTable> table(String tableName, String... columnNames) {
        SqlServerTable table = new SqlServerTable();
        table.setDbName(DATABASE);
        table.setSchema(SCHEMA);
        table.setName(tableName);
        List<SqlServerColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            SqlServerColumn column = new SqlServerColumn();
            column.setName(columnName);
            column.setSchema(SCHEMA);
            column.setTableName(tableName);
            if ("id".equals(columnName)) {
                column.setType("BIGINT");
                column.setNullable(false);
                column.setPrimaryKey(true);
            } else {
                column.setType("NVARCHAR");
                column.setSize(100);
            }
            columns.add(column);
        }
        DBTableCreateParam<SqlServerTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 执行recreateSchema处理
     */
    private static void recreateSchema() {
        if (client.existSchema(DATABASE, SCHEMA)) {
            dropSchemaObjects();
            client.dropSchema(DATABASE, SCHEMA);
        }
        SqlServerSchema schema = new SqlServerSchema();
        schema.setDbName(DATABASE);
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    /**
     * 清空测试模式内的对象。
     * <p>
     * SQL Server 的 {@code DROP SCHEMA} 不支持 CASCADE，模式内还有对象时会直接报错，
     * 因此重跑前必须按类型逐个清理。
     */
    private static void dropSchemaObjects() {
        client.executeSqlSimple(DATABASE, SCHEMA, """
                DECLARE @schema SYSNAME = N'%s';
                DECLARE @sql NVARCHAR(MAX) = N'';
                SELECT @sql += N'DROP VIEW [' + @schema + '].[' + name + '];'
                    FROM sys.views WHERE schema_id = SCHEMA_ID(@schema);
                SELECT @sql += N'DROP PROCEDURE [' + @schema + '].[' + name + '];'
                    FROM sys.procedures WHERE schema_id = SCHEMA_ID(@schema);
                SELECT @sql += N'DROP FUNCTION [' + @schema + '].[' + name + '];'
                    FROM sys.objects WHERE schema_id = SCHEMA_ID(@schema)
                        AND type IN ('FN','IF','TF','FS','FT');
                SELECT @sql += N'DROP TABLE [' + @schema + '].[' + name + '];'
                    FROM sys.tables WHERE schema_id = SCHEMA_ID(@schema);
                SELECT @sql += N'DROP SEQUENCE [' + @schema + '].[' + name + '];'
                    FROM sys.sequences WHERE schema_id = SCHEMA_ID(@schema);
                SELECT @sql += N'DROP TYPE [' + @schema + '].[' + name + '];'
                    FROM sys.types WHERE schema_id = SCHEMA_ID(@schema)
                        AND is_user_defined = 1 AND is_table_type = 0;
                EXEC sp_executesql @sql;
                """.formatted(SCHEMA));
    }

    /**
     * 确保数据库
     *
     * @throws Exception 异常
     */
    private static void ensureDatabase() throws Exception {
        Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        String masterUrl = "jdbc:sqlserver://" + HOST + ":" + PORT
                + ";databaseName=master;encrypt=false;trustServerCertificate=true";
        try (Connection connection = DriverManager.getConnection(masterUrl, USER, PASSWORD);
             Statement statement = connection.createStatement()) {
            statement.execute("IF DB_ID(N'" + DATABASE + "') IS NULL CREATE DATABASE [" + DATABASE + "]");
        }
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient shellClient = new ShellSqlServerClient(connect);
        shellClient.start(10000);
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
