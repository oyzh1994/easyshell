package cn.oyzh.easyshell.oracle;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleProcedure;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.oracle.object.OracleTypeDefinition;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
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
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.math.BigInteger;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;

/**
 * Oracle 客户端契约集成测试。
 *
 * <p>Oracle 只有模式层级（{@code DBDialect.ORACLE.supportDatabase() == false}），
 * 契约入口统一以 {@code (null, schema, ...)} 三级参数调用，模式即连接用户。
 * 覆盖表/视图/索引触发器/外键父表/序列与类型/例程生命周期、批量插入四参，
 * 并在 11g 与 23c 两个真实实例上各跑一遍。</p>
 *
 * @since 2026-12-05
 *
 * @author oyzh
 */
@RunWith(Parameterized.class)
public class OracleClientContractIntegrationTest {

    private static final String SYSTEM_USER = "SYSTEM";

    private static final String SYSTEM_PASSWORD = "easyshell@2026";

    private static final String SCHEMA_PASSWORD = "Easyshell2026";

    private final String mode;

    private final int port;

    private final String service;

    private String schema;

    private ShellOracleClient client;

    /**
     * 构造OracleClientContractIntegrationTest实例
     *
     * @param mode 模式
     * @param port 端口
     * @param service 参数
     */
    public OracleClientContractIntegrationTest(String mode, int port, String service) {
        this.mode = mode;
        this.port = port;
        this.service = service;
    }

    /**
     * 获取endpoints
     *
     * @return 结果集合
     */
    @Parameterized.Parameters(name = "{0}:{1}/{2}")
    public static Collection<Object[]> endpoints() {
        return List.of(
                new Object[]{"11g", 21521, "XE"},
                new Object[]{"23c", 31521, "FREEPDB1"}
        );
    }

    /**
     * 初始化Driver
     */
    @BeforeClass
    public static void initDriver() {
        JavaFxToolkitSupport.ensureStarted();
        // 连接建立依赖 JDBC provider manager，必须先完成驱动上下文初始化
        ShellJdbcDriverContext.initialize();
        ShellOracleColumnUtil.init();
    }

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @Before
    public void setUp() throws Throwable {
        String selectedMode = System.getProperty("oracle.test.mode");
        Assume.assumeTrue("Oracle test mode filtered out: " + this.mode,
                selectedMode == null || selectedMode.isBlank()
                        || List.of(selectedMode.split(",")).contains(this.mode));
        String suffix = Long.toUnsignedString(System.nanoTime(), 36).toUpperCase(Locale.ROOT);
        this.schema = ("11g".equals(this.mode) ? "E11C" : "E23C") + suffix;
        this.createSchema(this.schema);
        this.client = this.openClient(this.schema);
    }

    /**
     * 清理测试环境
     */
    @After
    public void tearDown() {
        try {
            if (this.client != null) {
                this.client.close();
            }
        } finally {
            this.dropSchema(this.schema);
        }
    }

    /**
     * 表创建/查询/列/建表语句/重命名/克隆/计数/删除。
     */
    @Test
    public void tableLifecycle() {
        String tableName = "CONTRACT_TABLE";
        this.client.createTable(this.table(tableName, "ID", "NAME"));

        assertNotNull(this.client.selectTable(this.client.tableParam(null, this.schema, tableName)));
        assertTrue(this.client.selectTablesSimple(null, this.schema).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(this.client.selectColumns(new DBColumnSelectParam(null, this.schema, tableName)).isEmpty());

        String ddl = this.client.showCreateTable(this.client.table(null, this.schema, tableName));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));

        this.client.renameTable(new DBRenameParam(null, this.schema, tableName, "CONTRACT_TABLE_RENAMED"));
        assertNotNull(this.client.selectTable(this.client.tableParam(null, this.schema, "CONTRACT_TABLE_RENAMED")));

        String cloneName = this.client.cloneTable(new DBCloneParam(null, this.schema, "CONTRACT_TABLE_RENAMED", "CONTRACT_TABLE_CLONE", false));
        assertNotNull(cloneName);
        assertNotNull(this.client.selectTable(this.client.tableParam(null, this.schema, cloneName)));

        assertTrue(this.client.tableSize(null, this.schema) >= 1);
        this.client.dropTable(this.client.table(null, this.schema, cloneName));
        this.client.dropTable(this.client.table(null, this.schema, "CONTRACT_TABLE_RENAMED"));
    }

    /**
     * 视图创建/查询/列/建视图语句/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "CONTRACT_VIEW_BASE";
        this.client.createTable(this.table(tableName, "ID", "NAME"));

        OracleView view = new OracleView();
        view.setSchema(this.schema);
        view.setName("CONTRACT_VIEW");
        view.setDefinition("SELECT \"ID\", \"NAME\" FROM \"" + this.schema + "\".\"" + tableName + "\"");
        this.client.createView(new DBViewCreateParam<>(view));

        assertNotNull(this.client.selectView(new DBViewSelectParam(null, this.schema, "CONTRACT_VIEW")));
        assertTrue(this.client.existView(this.client.view(null, this.schema, "CONTRACT_VIEW")));
        assertFalse(this.client.viewColumns(new DBColumnSelectParam(null, this.schema, "CONTRACT_VIEW")).isEmpty());
        assertTrue(this.client.viewSize(null, this.schema) >= 1);
        String ddl = this.client.showCreateView(this.client.view(null, this.schema, "CONTRACT_VIEW"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("VIEW"));

        this.client.renameView(new DBRenameParam(null, this.schema, "CONTRACT_VIEW", "CONTRACT_VIEW_RENAMED"));
        assertNotNull(this.client.selectView(new DBViewSelectParam(null, this.schema, "CONTRACT_VIEW_RENAMED")));

        this.client.cloneView(new DBCloneParam(null, this.schema, "CONTRACT_VIEW_RENAMED", "CONTRACT_VIEW_CLONE", false));
        assertNotNull(this.client.selectView(new DBViewSelectParam(null, this.schema, "CONTRACT_VIEW_CLONE")));

        this.client.dropView(this.client.selectView(new DBViewSelectParam(null, this.schema, "CONTRACT_VIEW_CLONE")));
        this.client.dropView(this.client.selectView(new DBViewSelectParam(null, this.schema, "CONTRACT_VIEW_RENAMED")));
        this.client.dropTable(this.client.table(null, this.schema, tableName));
    }

    /**
     * WITH READ ONLY 视图只读回显：含 XMLTYPE 列时 ALL_UPDATABLE_COLUMNS 会误报可更新，
     * 只读选项必须以视图级只读标志为准。
     */
    @Test
    public void readOnlyViewWithXmlColumn() {
        String tableName = "CONTRACT_VIEW_XML_BASE";
        String readOnlyView = "CONTRACT_VIEW_XML_RO";
        String updatableView = "CONTRACT_VIEW_XML_UPD";
        this.client.executeSqlSimple(null, this.schema,
                "CREATE TABLE \"" + this.schema + "\".\"" + tableName
                        + "\" (\"ID\" NUMBER(10), \"XML_COL\" XMLTYPE)");
        this.client.executeSqlSimple(null, this.schema,
                "CREATE VIEW \"" + this.schema + "\".\"" + readOnlyView + "\" AS SELECT \"ID\", \"XML_COL\" FROM \""
                        + this.schema + "\".\"" + tableName + "\" WITH READ ONLY");
        this.client.executeSqlSimple(null, this.schema,
                "CREATE VIEW \"" + this.schema + "\".\"" + updatableView + "\" AS SELECT \"ID\", \"XML_COL\" FROM \""
                        + this.schema + "\".\"" + tableName + "\"");
        try {
            OracleView readOnly = this.client.selectView(this.client.viewParam(null, this.schema, readOnlyView));
            assertNotNull(readOnly);
            assertFalse("WITH READ ONLY 视图回显应保持只读", readOnly.isUpdatable());
            assertFalse(readOnly.getDefinition().toUpperCase(Locale.ROOT).contains("WITH READ ONLY"));
            OracleView updatable = this.client.selectView(this.client.viewParam(null, this.schema, updatableView));
            assertNotNull(updatable);
            assertTrue("普通视图应可更新", updatable.isUpdatable());
        } finally {
            this.client.dropView(this.client.selectView(this.client.viewParam(null, this.schema, readOnlyView)));
            this.client.dropView(this.client.selectView(this.client.viewParam(null, this.schema, updatableView)));
            this.client.dropTable(this.client.table(null, this.schema, tableName));
        }
    }

    /**
     * 索引与触发器。
     *
     * <p>Oracle 的索引不带模式前缀的 ON 表语法（{@code indexDropOnTable() == false}），
     * {@code dropIndex(database, schema, indexName)} 走共享模板拼 {@code DROP INDEX "S"."NAME"}。</p>
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "CONTRACT_INDEX_BASE";
        String indexName = "IDX_CONTRACT_NAME";
        String triggerName = "TRG_CONTRACT";
        this.client.createTable(this.table(tableName, "ID", "NAME"));

        this.client.executeIndexSql(null, this.schema, List.of(
                "CREATE INDEX \"" + this.schema + "\".\"" + indexName + "\" ON \""
                        + this.schema + "\".\"" + tableName + "\" (\"NAME\")"));
        assertTrue(this.client.existIndex(this.client.index(null, this.schema, indexName)));
        assertFalse(this.client.selectIndexes(new DBIndexSelectParam(null, this.schema, indexName)).isEmpty());
        assertNotNull(this.client.selectIndexDefinition(this.client.index(null, this.schema, indexName)));
        assertFalse(this.client.indexes(null, this.schema, tableName).isEmpty());

        this.client.executeSqlSimple(null, this.schema,
                "CREATE OR REPLACE TRIGGER \"" + this.schema + "\".\"" + triggerName + "\""
                        + " BEFORE INSERT ON \"" + this.schema + "\".\"" + tableName + "\""
                        + " FOR EACH ROW BEGIN NULL; END;");
        assertTrue(this.client.existTrigger(this.client.trigger(null, this.schema, triggerName)));
        assertFalse(this.client.selectTriggers(DBTriggerSelectParam.of(null, this.schema, tableName)).isEmpty());
        String triggerDdl = this.client.showCreateTrigger(this.client.trigger(null, this.schema, triggerName));
        assertTrue(triggerDdl, triggerDdl.toUpperCase(Locale.ROOT).contains("TRIGGER"));

        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(this.schema); t.setName(triggerName); t.setTableName(tableName); this.client.dropTrigger(t); }
        assertFalse(this.client.existTrigger(this.client.trigger(null, this.schema, triggerName)));

        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(null); t.setSchema(this.schema); t.setName(indexName); this.client.dropIndex(t); }
        assertFalse(this.client.existIndex(this.client.index(null, this.schema, indexName)));

        this.client.dropTable(this.client.table(null, this.schema, tableName));
    }

    /**
     * 并发语句下触发器列表的 LONG 列读取不应出现 ORA-17027。
     *
     * <p>同模式连接被多个后台任务共用时，主查询的 TRIGGER_BODY（LONG）流会被另一条语句关闭；
     * 连接开启 oracle.jdbc.useFetchSizeWithLongColumn 后应稳定返回完整定义。</p>
     */
    @Test
    public void triggerListSurvivesConcurrentLongReads() throws Exception {
        String tableName = "CONTRACT_TRIGGER_LONG";
        String triggerName = "TRG_CONTRACT_LONG";
        this.client.createTable(this.table(tableName, "ID", "NAME"));
        this.client.executeSqlSimple(null, this.schema,
                "CREATE OR REPLACE TRIGGER \"" + this.schema + "\".\"" + triggerName + "\""
                        + " BEFORE INSERT ON \"" + this.schema + "\".\"" + tableName + "\""
                        + " FOR EACH ROW BEGIN NULL; END;");
        Connection connection = this.client.connection(null, this.schema);
        connection.setAutoCommit(true);
        AtomicBoolean running = new AtomicBoolean(true);
        Thread noise = new Thread(() -> {
            while (running.get()) {
                try (Statement statement = connection.createStatement();
                     ResultSet resultSet = statement.executeQuery("SELECT 1 FROM DUAL")) {
                    resultSet.next();
                } catch (Exception ignored) {
                }
            }
        }, "oracle-long-read-concurrency");
        noise.start();
        try {
            for (int i = 0; i < 80; i++) {
                List<OracleTrigger> triggers = this.client.selectTriggers(
                        DBTriggerSelectParam.of(null, this.schema, tableName));
                OracleTrigger trigger = triggers.stream()
                        .filter(item -> triggerName.equalsIgnoreCase(item.getName()))
                        .findFirst().orElse(null);
                assertNotNull(triggers.toString(), trigger);
                assertNotNull(trigger.getDefinition());
                assertFalse(trigger.getDefinition().isBlank());
            }
        } finally {
            running.set(false);
            noise.interrupt();
            noise.join(3000);
            this.client.dropTable(this.client.table(null, this.schema, tableName));
        }
    }

    /**
     * 外键父表（DBClient 模板）与检查约束。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "CONTRACT_PARENT";
        String child = "CONTRACT_CHILD";
        this.client.createTable(this.table(parent, "ID", "NAME"));
        this.client.executeSqlSimple(null, this.schema, "CREATE TABLE \"" + this.schema + "\".\"" + child + "\" ("
                + "\"ID\" NUMBER NOT NULL PRIMARY KEY,"
                + "\"PARENT_ID\" NUMBER NULL,"
                + "CONSTRAINT \"CHK_CONTRACT_PARENT\" CHECK (\"PARENT_ID\" > 0),"
                + "CONSTRAINT \"FK_CONTRACT_PARENT\" FOREIGN KEY (\"PARENT_ID\") REFERENCES \""
                + this.schema + "\".\"" + parent + "\" (\"ID\"))");

        List<String> parents = this.client.selectParentTables(this.client.table(null, this.schema, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(this.client.selectForeignKeys(new DBForeignKeySelectParam(null, this.schema, child)).isEmpty());
        assertFalse(this.client.selectChecks(new DBCheckSelectParam(null, this.schema, child)).isEmpty());

        this.client.dropTable(this.client.table(null, this.schema, child));
        this.client.dropTable(this.client.table(null, this.schema, parent));
    }

    /**
     * 序列生命周期与用户自定义类型的创建语句补齐。
     *
     * <p>{@code selectTypes} 必须带回可直接执行的建类型语句，
     * 否则 {@code showCreateType} 与跨模式传输都会拿到空定义。</p>
     */
    @Test
    public void sequenceAndTypeLifecycle() throws Exception {
        OracleSequence sequence = new OracleSequence("SEQ_CONTRACT");
        sequence.setSchema(this.schema);
        sequence.setMinVal(BigInteger.ONE);
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<OracleSequence> createParam = new DBSequenceCreateParam<>(null, this.schema);
        createParam.setSchema(this.schema);
        createParam.setSequence(sequence);
        this.client.createSequence(createParam);

        assertNotNull(this.client.selectSequence(new DBSequenceSelectParam(null, this.schema, "SEQ_CONTRACT")));
        assertTrue(this.client.sequenceSize(null, this.schema) >= 1);

        this.client.renameSequence(new DBRenameParam(null, this.schema, "SEQ_CONTRACT", "SEQ_CONTRACT_RENAMED"));
        assertNotNull(this.client.selectSequence(new DBSequenceSelectParam(null, this.schema, "SEQ_CONTRACT_RENAMED")));
        this.client.dropSequence(this.client.selectSequence(
                new DBSequenceSelectParam(null, this.schema, "SEQ_CONTRACT_RENAMED")));

        this.client.executeSqlSimple(null, this.schema,
                "CREATE TYPE \"" + this.schema + "\".\"T_CONTRACT_ADDR\" AS OBJECT"
                        + " (\"STREET\" VARCHAR2(100), \"CITY\" VARCHAR2(100))");
        OracleTypeDefinition type = this.client.selectTypes(new DBTypeSelectParam(null, this.schema)).stream()
                .filter(item -> "T_CONTRACT_ADDR".equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseThrow();
        assertEquals("OBJECT", type.getObjectType());
        assertEquals(this.schema, type.getSchema());
        assertNotNull("createDefinition must be filled by selectTypes", type.getCreateDefinition());
        assertTrue(type.getCreateDefinition(), type.getCreateDefinition().toUpperCase(Locale.ROOT).contains("AS OBJECT"));
        assertTrue(this.client.existType(this.client.type(null, this.schema, "T_CONTRACT_ADDR")));

        String typeDdl = this.client.showCreateType(this.client.type(null, this.schema, "T_CONTRACT_ADDR"));
        assertTrue(String.valueOf(typeDdl), typeDdl.toUpperCase(Locale.ROOT).contains("TYPE"));

        this.client.dropType(type);
        assertFalse(this.client.existType(this.client.type(null, this.schema, "T_CONTRACT_ADDR")));
    }

    /**
     * 例程创建/查询/参数（库+模式+名称）/删除。
     */
    @Test
    public void routineLifecycle() throws Exception {
        OracleFunction function = new OracleFunction();
        function.setSchema(this.schema);
        function.setName("CONTRACT_FUNCTION");
        function.setDefinition("BEGIN RETURN 42; END;");
        OracleRoutineParam returnParam = new OracleRoutineParam();
        returnParam.setType("NUMBER");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<OracleFunction> functionParam = new DBFunctionCreateParam<>(null, this.schema);
        functionParam.setSchema(this.schema);
        functionParam.setFunction(function);
        this.client.createFunction(functionParam);

        assertNotNull(this.client.selectFunction(new DBFunctionSelectParam(null, this.schema, "CONTRACT_FUNCTION")));
        assertFalse(this.client.selectFunctions(new DBFunctionSelectParam(null, this.schema, null)).isEmpty());
        assertTrue(this.client.functionSize(null, this.schema) >= 1);
        String functionDdl = this.client.showCreateFunction(this.client.function(null, this.schema, "CONTRACT_FUNCTION"));
        assertTrue(functionDdl, functionDdl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(this.client.listFunctionParam(new DBRoutineParamSelectParam(null, this.schema, "CONTRACT_FUNCTION", "FUNCTION")));

        OracleProcedure procedure = new OracleProcedure();
        procedure.setSchema(this.schema);
        procedure.setName("CONTRACT_PROCEDURE");
        procedure.setDefinition("BEGIN NULL; END;");
        DBProcedureCreateParam<OracleProcedure> procedureParam = new DBProcedureCreateParam<>(null, this.schema);
        procedureParam.setSchema(this.schema);
        procedureParam.setProcedure(procedure);
        this.client.createProcedure(procedureParam);

        assertNotNull(this.client.selectProcedure(new DBProcedureSelectParam(null, this.schema, "CONTRACT_PROCEDURE")));
        assertFalse(this.client.selectProcedures(new DBProcedureSelectParam(null, this.schema, null)).isEmpty());
        assertTrue(this.client.procedureSize(null, this.schema) >= 1);
        assertNotNull(this.client.listProcedureParam(new DBRoutineParamSelectParam(null, this.schema, "CONTRACT_PROCEDURE", "PROCEDURE")));

        this.client.dropProcedure(this.client.selectProcedure(
                new DBProcedureSelectParam(null, this.schema, "CONTRACT_PROCEDURE")));
        this.client.dropFunction(this.client.selectFunction(
                new DBFunctionSelectParam(null, this.schema, "CONTRACT_FUNCTION")));
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "CONTRACT_BATCH";
        this.client.createTable(this.table(tableName, "ID", "NAME"));
        int result = this.client.insertBatch(null, this.schema, List.of(
                "INSERT INTO \"" + this.schema + "\".\"" + tableName + "\" (\"ID\", \"NAME\") VALUES (1, 'a')",
                "INSERT INTO \"" + this.schema + "\".\"" + tableName + "\" (\"ID\", \"NAME\") VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = this.client.queryString(null, this.schema,
                "SELECT COUNT(*) FROM \"" + this.schema + "\".\"" + tableName + "\"");
        assertTrue(count, "2".equals(count));
        this.client.dropTable(this.client.table(null, this.schema, tableName));
    }

    /**
     * 构造建表参数：ID 为 NUMBER 主键，其余为 VARCHAR2(100)。
     *
     * @param tableName 表名称
     * @param columnNames 列Names
     */
    private DBTableCreateParam<OracleTable> table(String tableName, String... columnNames) {
        OracleTable table = new OracleTable();
        table.setSchema(this.schema);
        table.setName(tableName);
        List<OracleColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            OracleColumn column = new OracleColumn(columnName);
            column.setSchema(this.schema);
            column.setTableName(tableName);
            if ("ID".equals(columnName)) {
                column.setType("NUMBER");
                column.setSize(19);
                column.setNullable(false);
                column.setPrimaryKey(true);
            } else {
                column.setType("VARCHAR2");
                column.setSize(100);
                column.setNullable(true);
            }
            columns.add(column);
        }
        DBTableCreateParam<OracleTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 创建Schema
     *
     * @param schemaName schema名称
     * @throws Exception 异常
     */
    private void createSchema(String schemaName) throws Exception {
        try (Connection connection = this.systemConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE USER \"" + schemaName + "\" IDENTIFIED BY \""
                    + SCHEMA_PASSWORD + "\" DEFAULT TABLESPACE USERS"
                    + " TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            statement.execute("GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,"
                    + " CREATE PROCEDURE, CREATE TRIGGER, CREATE TYPE TO \"" + schemaName + "\"");
        }
    }

    /**
     * 执行dropSchema处理
     *
     * @param schemaName schema名称
     */
    private void dropSchema(String schemaName) {
        if (schemaName == null) {
            return;
        }
        try (Connection connection = this.systemConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("DROP USER \"" + schemaName + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    /**
     * 获取system连接
     *
     * @return 处理结果
     * @throws Exception 异常
     */
    private Connection systemConnection() throws Exception {
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("ORACLE");
        Properties properties = new Properties();
        properties.setProperty("user", SYSTEM_USER);
        properties.setProperty("password", SYSTEM_PASSWORD);
        return DriverManager.getConnection("jdbc:oracle:thin:@//127.0.0.1:" + this.port + "/"
                + this.service, properties);
    }

    /**
     * 打开客户端
     *
     * @param schemaName schema名称
     * @return 处理结果
     * @throws Throwable 异常
     */
    private ShellOracleClient openClient(String schemaName) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ORACLE);
        connect.setHost("127.0.0.1:" + this.port);
        connect.setDatabase(this.service);
        connect.setUser(schemaName);
        connect.setPassword(SCHEMA_PASSWORD);
        connect.setConnectTimeOut(10);
        ShellOracleClient shellClient = new ShellOracleClient(connect);
        shellClient.start(10000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }
}
