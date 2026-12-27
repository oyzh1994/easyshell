package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTypeDefinition;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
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
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.column.DBColumns;

/**
 * 达梦客户端契约集成测试。
 *
 * <p>达梦是模式级方言：连接按模式划分，契约入口统一用
 * {@code (database, schema, ...)} 三级参数调用（库名传 {@code null}）。
 * 覆盖表/视图/索引/触发器/序列/类型/例程生命周期、外键父表模板、
 * 批量插入四参与模式级「不支持改名」的显式行为。</p>
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class DamengClientContractIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "ESDM_CONTRACT";

    private static ShellDamengClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        recreateSchema();
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(SCHEMA)) {
                client.dropSchema(null, SCHEMA);
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 表创建/查询/改名/克隆/清空/删除，及数量统计。
     */
    @Test
    public void tableLifecycle() {
        String tableName = "CONTRACT_TABLE";
        client.createTable(table(tableName, "ID", "NAME"));

        assertNotNull(client.selectTable(client.tableParam(null, SCHEMA, tableName)));
        assertTrue(client.selectTablesSimple(null, SCHEMA).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).isEmpty());
        String ddl = client.showCreateTable(client.table(null, SCHEMA, tableName));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));
        assertTrue(client.tableSize(null, SCHEMA) >= 1);

        client.renameTable(new DBRenameParam(null, SCHEMA, tableName, "CONTRACT_TABLE_RENAMED"));
        assertNotNull(client.selectTable(client.tableParam(null, SCHEMA, "CONTRACT_TABLE_RENAMED")));

        String cloneName = client.cloneTable(new DBCloneParam(null, SCHEMA, "CONTRACT_TABLE_RENAMED", "CONTRACT_TABLE_CLONE", true));
        assertEquals("CONTRACT_TABLE_CLONE", cloneName);
        assertNotNull(client.selectTable(client.tableParam(null, SCHEMA, cloneName)));

        client.clearTable(client.table(null, SCHEMA, cloneName));
        client.truncateTable(client.table(null, SCHEMA, cloneName));
        client.dropTable(client.table(null, SCHEMA, cloneName));
        assertNull(client.selectTable(client.tableParam(null, SCHEMA, cloneName)));
        client.dropTable(client.table(null, SCHEMA, "CONTRACT_TABLE_RENAMED"));
    }

    /**
     * 视图创建/查询/列/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "CONTRACT_VIEW_BASE";
        client.createTable(table(tableName, "ID", "NAME"));

        DamengView view = new DamengView();
        view.setSchema(SCHEMA);
        view.setName("CONTRACT_VIEW");
        view.setDefinition("SELECT " + quoted("ID") + ", " + quoted("NAME")
                + " FROM " + quoted(SCHEMA) + "." + quoted(tableName));
        DBViewCreateParam<DamengView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        assertNotNull(client.selectView(new DBViewSelectParam(null, SCHEMA, "CONTRACT_VIEW")));
        assertTrue(client.existView(client.view(null, SCHEMA, "CONTRACT_VIEW")));
        assertFalse(client.viewColumns(new DBColumnSelectParam(null, SCHEMA, "CONTRACT_VIEW")).isEmpty());
        assertTrue(client.viewSize(null, SCHEMA) >= 1);
        String ddl = client.showCreateView(client.view(null, SCHEMA, "CONTRACT_VIEW"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("VIEW"));

        client.renameView(new DBRenameParam(null, SCHEMA, "CONTRACT_VIEW", "CONTRACT_VIEW_RENAMED"));
        assertNotNull(client.selectView(new DBViewSelectParam(null, SCHEMA, "CONTRACT_VIEW_RENAMED")));

        client.cloneView(new DBCloneParam(null, SCHEMA, "CONTRACT_VIEW_RENAMED", "CONTRACT_VIEW_CLONE", false));
        DamengView clone = client.selectView(new DBViewSelectParam(null, SCHEMA, "CONTRACT_VIEW_CLONE"));
        assertNotNull(clone);
        assertTrue(clone.getCreateDefinition(), clone.getCreateDefinition()
                .toUpperCase(Locale.ROOT).contains("CONTRACT_VIEW_CLONE"));

        client.dropView(clone);
        client.dropView(client.selectView(new DBViewSelectParam(null, SCHEMA, "CONTRACT_VIEW_RENAMED")));
        client.dropTable(client.table(null, SCHEMA, tableName));
    }

    /**
     * 索引与触发器：索引名不带模式前缀，触发器走共享存在性模板。
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "CONTRACT_INDEX_BASE";
        String logTable = "CONTRACT_TRIGGER_LOG";
        client.createTable(table(tableName, "ID", "NAME"));
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + quoted(logTable) + " ("
                + quoted("ID") + " BIGINT)");

        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE INDEX " + quoted("IDX_CONTRACT_NAME") + " ON "
                        + quoted(SCHEMA) + "." + quoted(tableName) + " (" + quoted("NAME") + ")"));
        assertTrue(client.existIndex(client.index(null, SCHEMA, "IDX_CONTRACT_NAME")));
        assertFalse(client.selectIndexes(new DBIndexSelectParam(null, SCHEMA, "IDX_CONTRACT_NAME")).isEmpty());
        assertNotNull(client.selectIndexDefinition(client.index(null, SCHEMA, "IDX_CONTRACT_NAME")));

        client.executeSqlSimple(null, SCHEMA, """
                CREATE OR REPLACE TRIGGER "CONTRACT_TRIGGER"
                AFTER INSERT ON "ESDM_CONTRACT"."CONTRACT_INDEX_BASE"
                FOR EACH ROW
                BEGIN
                    INSERT INTO "CONTRACT_TRIGGER_LOG"("ID") VALUES (1);
                END;""");
        assertTrue(client.existTrigger(client.trigger(null, SCHEMA, "CONTRACT_TRIGGER")));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, tableName)).isEmpty());
        String triggerDdl = client.showCreateTrigger(client.trigger(null, SCHEMA, "CONTRACT_TRIGGER"));
        assertTrue(triggerDdl, triggerDdl.toUpperCase(Locale.ROOT).contains("TRIGGER"));

        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName("CONTRACT_TRIGGER"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(client.trigger(null, SCHEMA, "CONTRACT_TRIGGER")));

        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName("IDX_CONTRACT_NAME"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(client.index(null, SCHEMA, "IDX_CONTRACT_NAME")));

        client.dropTable(client.table(null, SCHEMA, logTable));
        client.dropTable(client.table(null, SCHEMA, tableName));
    }

    /**
     * 外键父表（DBClient 模板）与检查约束。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "CONTRACT_PARENT";
        String child = "CONTRACT_CHILD";
        client.createTable(table(parent, "ID", "NAME"));
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + quoted(child) + " ("
                + quoted("ID") + " BIGINT NOT NULL PRIMARY KEY,"
                + quoted("PARENT_ID") + " BIGINT,"
                + "CONSTRAINT " + quoted("CHK_CONTRACT_PARENT") + " CHECK (" + quoted("PARENT_ID") + " > 0),"
                + "CONSTRAINT " + quoted("FK_CONTRACT_PARENT") + " FOREIGN KEY (" + quoted("PARENT_ID") + ")"
                + " REFERENCES " + quoted(parent) + " (" + quoted("ID") + "))");

        List<String> parents = client.selectParentTables(client.table(null, SCHEMA, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, child)).isEmpty());
        assertFalse(client.selectChecks(new DBCheckSelectParam(null, SCHEMA, child)).isEmpty());

        client.dropTable(client.table(null, SCHEMA, child));
        client.dropTable(client.table(null, SCHEMA, parent));
    }

    /**
     * 序列与类型：序列改名走「克隆 + 删除」，类型必须带回可直接执行的建类型语句。
     */
    @Test
    public void sequenceAndTypeLifecycle() throws Exception {
        DamengSequence sequence = new DamengSequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("SEQ_CONTRACT");
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<DamengSequence> createParam = new DBSequenceCreateParam<>(null, SCHEMA);
        createParam.setSequence(sequence);
        client.createSequence(createParam);

        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT")));
        assertTrue(client.sequenceSize(null, SCHEMA) >= 1);

        client.renameSequence(new DBRenameParam(null, SCHEMA, "SEQ_CONTRACT", "SEQ_CONTRACT_RENAMED"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT_RENAMED")));
        assertNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT_RENAMED")));

        client.executeSqlSimple(null, SCHEMA, "CREATE TYPE " + quoted("CONTRACT_ADDRESS") + " AS OBJECT ("
                + quoted("STREET") + " VARCHAR(100), " + quoted("ZIP") + " INT)");
        List<DamengTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(null, SCHEMA));
        DamengTypeDefinition address = types.stream()
                .filter(item -> "CONTRACT_ADDRESS".equalsIgnoreCase(item.getName()))
                .findFirst()
                .orElseThrow();
        assertEquals(SCHEMA, address.getSchema());
        assertNotNull(address.getCreateDefinition());
        assertTrue(address.getCreateDefinition(), address.getCreateDefinition().toUpperCase(Locale.ROOT)
                .contains("CONTRACT_ADDRESS"));
        assertTrue(client.existType(client.type(null, SCHEMA, "CONTRACT_ADDRESS")));
        String typeDdl = client.showCreateType(client.type(null, SCHEMA, "CONTRACT_ADDRESS"));
        assertTrue(typeDdl, typeDdl.toUpperCase(Locale.ROOT).contains("CONTRACT_ADDRESS"));

        client.dropType(address);
        assertFalse(client.existType(client.type(null, SCHEMA, "CONTRACT_ADDRESS")));
    }

    /**
     * 例程创建/查询/参数（库+模式+名称+类型）/删除。
     */
    @Test
    public void routineLifecycle() throws Exception {
        DamengFunction function = new DamengFunction();
        function.setSchema(SCHEMA);
        function.setName("CONTRACT_FUNCTION");
        function.setDefinition("BEGIN\n  RETURN 42;\nEND;");
        DamengRoutineParam returnParam = new DamengRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<DamengFunction> functionParam = new DBFunctionCreateParam<>(null, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "CONTRACT_FUNCTION")));
        assertFalse(client.selectFunctions(null, SCHEMA).isEmpty());
        assertTrue(client.functionSize(null, SCHEMA) >= 1);
        String ddl = client.showCreateFunction(client.function(null, SCHEMA, "CONTRACT_FUNCTION"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        List<DamengRoutineParam> params =
                client.listRoutineParam(new DBRoutineParamSelectParam(null, SCHEMA, "CONTRACT_FUNCTION", "FUNCTION"));
        assertNotNull(params);
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(null, SCHEMA, "CONTRACT_FUNCTION", "FUNCTION")));

        DamengProcedure procedure = new DamengProcedure();
        procedure.setSchema(SCHEMA);
        procedure.setName("CONTRACT_PROCEDURE");
        procedure.setDefinition("BEGIN\n  NULL;\nEND;");
        DBProcedureCreateParam<DamengProcedure> procedureParam = new DBProcedureCreateParam<>(null, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "CONTRACT_PROCEDURE")));
        assertFalse(client.selectProcedures(null, SCHEMA).isEmpty());
        assertTrue(client.procedureSize(null, SCHEMA) >= 1);
        assertNotNull(client.listProcedureParam(new DBRoutineParamSelectParam(null, SCHEMA, "CONTRACT_PROCEDURE", "PROCEDURE")));

        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "CONTRACT_PROCEDURE")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "CONTRACT_FUNCTION")));
        // 删除后单条查询必须返回 null，不能返回空对象
        assertNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "CONTRACT_PROCEDURE")));
        assertNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "CONTRACT_FUNCTION")));
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "CONTRACT_BATCH";
        client.createTable(table(tableName, "ID", "NAME"));
        int result = client.insertBatch(null, SCHEMA, List.of(
                "INSERT INTO " + quoted(SCHEMA) + "." + quoted(tableName)
                        + " (" + quoted("ID") + ", " + quoted("NAME") + ") VALUES (1, 'a')",
                "INSERT INTO " + quoted(SCHEMA) + "." + quoted(tableName)
                        + " (" + quoted("ID") + ", " + quoted("NAME") + ") VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        assertEquals("2", client.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM " + quoted(SCHEMA) + "." + quoted(tableName)));
        client.dropTable(client.table(null, SCHEMA, tableName));
    }

    /**
     * 模式改名：达梦不支持，必须显式拒绝而不是假装成功。
     */
    @Test
    public void alterSchemaIsExplicitlyUnsupported() {
        DamengSchema schema = new DamengSchema();
        schema.setName(SCHEMA);
        try {
            client.alterSchema(schema);
            throw new AssertionError("alterSchema should reject on Dameng");
        } catch (ShellException ex) {
            assertNotNull(ex.getMessage());
            String message = ex.getMessage().toLowerCase(java.util.Locale.ROOT);
            assertTrue(ex.getMessage(), message.contains("不支持")
                    || message.contains("not support") || message.contains("unsupported"));
        }
    }

    /**
     * 获取表
     *
     * @param tableName 表名称
     * @param columnNames 列Names
     * @return 处理结果
     */
    private static DBTableCreateParam<DamengTable> table(String tableName, String... columnNames) {
        DamengTable table = new DamengTable();
        table.setSchema(SCHEMA);
        table.setName(tableName);
        List<DamengColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            DamengColumn column = new DamengColumn();
            column.setName(columnName);
            column.setSchema(SCHEMA);
            column.setTableName(tableName);
            if ("ID".equals(columnName)) {
                column.setType("BIGINT");
                column.setNullable(false);
                column.setPrimaryKey(true);
            } else {
                column.setType("VARCHAR");
                column.setSize(100);
            }
            columns.add(column);
        }
        DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(new DBColumns<>(columns));
        return param;
    }

    /**
     * 获取quoted
     *
     * @param name 名称
     * @return 结果字符串
     */
    private static String quoted(String name) {
        return "\"" + name + "\"";
    }

    /**
     * 执行recreateSchema处理
     */
    private static void recreateSchema() {
        if (client.existSchema(SCHEMA)) {
            client.dropSchema(null, SCHEMA);
        }
        DamengSchema schema = new DamengSchema();
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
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
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 获取属性
     *
     * @param key 键
     * @param envKey env键
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
