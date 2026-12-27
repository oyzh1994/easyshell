package cn.oyzh.easyshell.kingbase;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.easyshell.kingbase.object.KingbaseFunction;
import cn.oyzh.easyshell.kingbase.object.KingbaseIndex;
import cn.oyzh.easyshell.kingbase.object.KingbaseProcedure;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecord;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecordPrimaryKey;
import cn.oyzh.easyshell.kingbase.object.KingbaseRoutineParam;
import cn.oyzh.easyshell.kingbase.object.KingbaseSchema;
import cn.oyzh.easyshell.kingbase.object.KingbaseSequence;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.kingbase.object.KingbaseTypeDefinition;
import cn.oyzh.easyshell.kingbase.object.KingbaseView;
import cn.oyzh.easyshell.data.kingbase.file.ShellKingbaseDataFormatter;
import cn.oyzh.easyshell.data.kingbase.file.ShellKingbaseDataImportHelper;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseColumnUtil;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseDataUtil;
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
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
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
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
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
 * Kingbase 客户端契约集成测试。
 *
 * <p>Kingbase 是库 + 模式分层方言，连接按库划分：契约入口以
 * {@code (database, schema, ...)} 三级参数调用，模式级对象全部落在测试模式内。
 * 覆盖表/视图/索引/触发器/序列/类型/例程生命周期、外键父表模板与批量插入四参。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class KingbaseClientContractIntegrationTest {

    private static final String HOST = property("kb.host", "KB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("kb.port", "KB_PORT", "15433"));
    private static final String USER = property("kb.user", "KB_USER", "system");
    private static final String PASSWORD = property("kb.password", "KB_PASSWORD", "Kingbase@2026");
    private static final String DATABASE = property("kb.database", "KB_DATABASE", "kingbase");
    private static final String SCHEMA = "easyshell_kb_contract";

    private static ShellKingbaseClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellKingbaseColumnUtil.init();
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
     * IDENTITY列仅修改注释时改表成功，且不会试图DROP DEFAULT。
     */
    @Test
    public void identityColumnCommentOnlyAlter() {
        String tableName = "contract_identity_comment";
        try {
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                    + " (id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, c_text TEXT)");
        } catch (Exception ex) {
            // sqlserver 兼容模式不支持 GENERATED ... AS IDENTITY，使用该模式的 IDENTITY(seed, increment)
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                    + " (id BIGINT IDENTITY(1,1) PRIMARY KEY, c_text TEXT)");
        }
        try {
            KingbaseTable table = new KingbaseTable();
            table.setDbName(DATABASE);
            table.setSchema(SCHEMA);
            table.setName(tableName);
            DBColumns<KingbaseColumn> columns = new DBColumns<>();
            for (KingbaseColumn column : client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))) {
                KingbaseColumn copy = ShellDBModelUtil.copyOf(column);
                if ("id".equals(copy.getName())) {
                    copy.setComment("主键注释");
                }
                columns.add(copy);
            }
            DBTableAlertParam<KingbaseTable> param = new DBTableAlertParam<>(table);
            param.setTable(table);
            param.setColumns(columns);
            param.setExistAutoIncrement(true);
            client.alertTable(param);

            KingbaseColumn id = client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))
                    .stream().filter(column -> "id".equals(column.getName())).findFirst().orElse(null);
            assertNotNull(id);
            assertEquals("主键注释", id.getComment());
            assertTrue(id.isAutoIncrement());
        } finally {
            client.dropTable(client.table(DATABASE, SCHEMA, tableName));
        }
    }

    /**
     * SQLServer 兼容模式新增字段使用 {@code ADD name type}，不能带 COLUMN 关键字。
     */
    @Test
    public void addColumnInSqlServerCompatibilityMode() {
        String tableName = "contract_add_column";
        client.createTable(table(tableName, "id", "name"));
        try {
            KingbaseColumn extra = new KingbaseColumn("extra");
            extra.setType("INT");
            extra.setNullable(true);
            extra.setCreated(true);

            KingbaseTable alertTable = new KingbaseTable();
            alertTable.setDbName(DATABASE);
            alertTable.setSchema(SCHEMA);
            alertTable.setName(tableName);

            DBColumns<KingbaseColumn> columns = new DBColumns<>();
            columns.add(extra);
            DBTableAlertParam<KingbaseTable> param = new DBTableAlertParam<>(alertTable);
            param.setTable(alertTable);
            param.setColumns(columns);
            client.alertTable(param);

            boolean exists = client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))
                    .stream()
                    .anyMatch(column -> "extra".equalsIgnoreCase(column.getName()));
            assertTrue(exists);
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

        KingbaseView view = new KingbaseView();
        view.setDbName(DATABASE);
        view.setSchema(SCHEMA);
        view.setName("contract_view");
        view.setDefinition("SELECT id, name FROM " + SCHEMA + "." + tableName);
        DBViewCreateParam<KingbaseView> param = new DBViewCreateParam<>(view);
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
     * 简单可更新视图应继承基表主键和序列默认值；新增未填写主键时不能显式插入 NULL。
     */
    @Test
    public void simpleViewInheritsSequencePrimaryKeyAndInsert() {
        String tableName = "contract_view_seq_base";
        String viewName = "contract_view_seq";
        String sequenceName = "contract_view_seq_id";
        try {
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE SEQUENCE " + SCHEMA + "." + sequenceName);
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName + " ("
                    + "id BIGINT NOT NULL PRIMARY KEY DEFAULT nextval('"
                    + SCHEMA + "." + sequenceName + "'::regclass), name VARCHAR(100))");

            KingbaseView view = new KingbaseView();
            view.setDbName(DATABASE);
            view.setSchema(SCHEMA);
            view.setName(viewName);
            view.setDefinition("SELECT id AS view_id, name FROM " + SCHEMA + "." + tableName);
            client.createView(new DBViewCreateParam<>(view));

            List<KingbaseColumn> columns =
                    client.viewColumns(new DBColumnSelectParam(DATABASE, SCHEMA, viewName));
            KingbaseColumn idColumn = columns.stream()
                    .filter(column -> "view_id".equalsIgnoreCase(column.getName()))
                    .findFirst().orElseThrow();
            KingbaseColumn nameColumn = columns.stream()
                    .filter(column -> "name".equalsIgnoreCase(column.getName()))
                    .findFirst().orElseThrow();

            assertTrue(idColumn.isPrimaryKey());
            assertTrue(idColumn.isAutoIncrement());
            assertTrue(idColumn.isDefaultValueSequence());

            KingbaseRecord record = new KingbaseRecord(columns);
            // 模拟新增行中主键单元格存在但未填写，修复前会被显式绑定为 NULL。
            record.putValue(idColumn, null);
            record.putValue(nameColumn, "alice");

            KingbaseRecordPrimaryKey primaryKey = new KingbaseRecordPrimaryKey();
            primaryKey.init(idColumn, record);

            DBRecordInsertParam<KingbaseRecordPrimaryKey> insertParam =
                    new DBRecordInsertParam<>(DATABASE, SCHEMA);
            insertParam.setTableName(viewName);
            insertParam.setRecord(record.getRecordData());
            insertParam.setPrimaryKey(primaryKey);

            assertEquals(1, client.insertRecord(insertParam));
            assertNotNull(primaryKey.getReturnData());
        } finally {
            try {
                client.dropView(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, viewName)));
            } catch (Exception ignored) {
            }
            try {
                client.dropTable(client.table(DATABASE, SCHEMA, tableName));
            } catch (Exception ignored) {
            }
            try {
                client.executeSqlSimple(DATABASE, SCHEMA,
                        "DROP SEQUENCE IF EXISTS " + SCHEMA + "." + sequenceName);
            } catch (Exception ignored) {
            }
        }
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

        // Kingbase 触发器必须绑定函数
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE FUNCTION " + SCHEMA + "." + functionName
                + "() RETURNS trigger AS $$ BEGIN RETURN NEW; END; $$ LANGUAGE plpgsql");
        client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TRIGGER trg_contract BEFORE INSERT ON "
                + SCHEMA + "." + tableName + " FOR EACH ROW EXECUTE FUNCTION " + SCHEMA + "." + functionName + "()");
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
        KingbaseSequence sequence = new KingbaseSequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("seq_contract");
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<KingbaseSequence> createParam = new DBSequenceCreateParam<>(DATABASE, SCHEMA);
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
        List<KingbaseTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA));
        assertTrue(types.toString(), types.stream().anyMatch(item -> "mood".equalsIgnoreCase(item.getName())));
        assertTrue(client.existType(client.type(DATABASE, SCHEMA, "mood")));
        client.dropType(client.<KingbaseTypeDefinition>selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA)).stream()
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
        KingbaseFunction function = new KingbaseFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_function");
        function.setDefinition("BEGIN RETURN 42; END;");
        KingbaseRoutineParam returnParam = new KingbaseRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<KingbaseFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_function")));
        assertFalse(client.selectFunctions(DATABASE, SCHEMA).isEmpty());
        assertTrue(client.functionSize(DATABASE, SCHEMA) >= 1);
        String ddl = client.showCreateFunction(client.function(DATABASE, SCHEMA, "contract_function"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(DATABASE, SCHEMA, "contract_function", "FUNCTION")));

        KingbaseProcedure procedure = new KingbaseProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_procedure");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<KingbaseProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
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
     * SQLServer 兼容模式的 binary/varbinary 列应识别为二进制类型，
     * 导出的 SQL 字面量使用 0x 形式并能被批量执行回放，记录页 byte[] 写入可原样读回。
     */
    @Test
    public void binaryTypesRoundTrip() {
        String tableName = "contract_binary";
        try {
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                    + " (id BIGINT PRIMARY KEY, c_binary VARBINARY(16), c_varbinary VARBINARY(64), c_blob VARBINARY(64))");
            DBColumns<KingbaseColumn> columns = new DBColumns<>(
                    client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName)));
            KingbaseColumn binaryColumn = columns.column("c_binary");
            KingbaseColumn varbinaryColumn = columns.column("c_varbinary");
            KingbaseColumn blobColumn = columns.column("c_blob");
            assertNotNull(binaryColumn);
            assertTrue(binaryColumn.supportBinary());
            assertTrue(varbinaryColumn.supportBinary());
            assertTrue(blobColumn.supportBinary());

            String binaryLiteral = ShellKingbaseDataImportHelper.toSqlLiteral(binaryColumn, new byte[]{1, 2, 3, 4});
            assertEquals("0x01020304", binaryLiteral);
            assertEquals("0x01020304", ShellKingbaseDataImportHelper.toSqlLiteral(binaryColumn, "\\x01020304"));
            assertEquals("0x01020304", ShellKingbaseDataImportHelper.toSqlLiteral(binaryColumn, "0x01020304"));
            assertEquals("0x01020304", ShellKingbaseDataUtil.parameterizedForSql(binaryColumn, new byte[]{1, 2, 3, 4}));
            assertEquals("0x01020304", new ShellKingbaseDataFormatter().parameterizedSql(
                    binaryColumn, new byte[]{1, 2, 3, 4}, null));
            assertEquals("0x01020304", ShellKingbaseDataUtil.binaryText(binaryColumn, new byte[]{1, 2, 3, 4}));

            // 模拟 SQL 转储文本被运行 SQL 文件批量执行
            String insertSql = "INSERT INTO " + SCHEMA + "." + tableName
                    + " (id, c_binary, c_varbinary, c_blob) VALUES (1, " + binaryLiteral
                    + ", 0x000102FF, 0x)";
            int inserted = client.insertBatch(DATABASE, SCHEMA, List.of(insertSql), false);
            assertTrue("insertBatch result=" + inserted, inserted >= 1);

            KingbaseRecord replay = client.selectRecords(
                    new DBRecordSelectParam<>(DATABASE, SCHEMA, tableName)).get(0);
            Map<String, Object> replayMap = replay.toMap();
            assertArrayEquals(new byte[]{1, 2, 3, 4}, (byte[]) replayMap.get("c_binary"));
            assertArrayEquals(new byte[]{0, 1, 2, (byte) 0xFF}, (byte[]) replayMap.get("c_varbinary"));
            assertArrayEquals(new byte[0], (byte[]) replayMap.get("c_blob"));

            // 记录页按字节数组写入：占位符需带 binary/varbinary 长度，避免默认长度截断
            KingbaseRecord draft = new KingbaseRecord(columns);
            draft.putValue(columns.column("id"), 2L);
            byte[] longBinary = new byte[]{5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};
            draft.putValue(binaryColumn, longBinary);
            draft.putValue(varbinaryColumn, new byte[]{0, (byte) 0xFF});
            draft.putValue(blobColumn, new byte[]{0x01, 0x02, 0x03});
            DBRecordInsertParam<KingbaseRecordPrimaryKey> insertParam =
                    new DBRecordInsertParam<>(DATABASE, SCHEMA);
            insertParam.setTableName(tableName);
            insertParam.setRecord(draft.getRecordData());
            assertEquals(1, client.insertRecord(insertParam));

            KingbaseRecord saved = client.selectRecords(new DBRecordSelectParam<>(DATABASE, SCHEMA, tableName))
                    .stream().filter(row -> Long.valueOf(2L).equals(row.toMap().get("id"))).findFirst().orElse(null);
            assertNotNull(saved);
            Map<String, Object> savedMap = saved.toMap();
            assertArrayEquals(longBinary, (byte[]) savedMap.get("c_binary"));
            assertArrayEquals(new byte[]{0, (byte) 0xFF}, (byte[]) savedMap.get("c_varbinary"));
            assertArrayEquals(new byte[]{0x01, 0x02, 0x03}, (byte[]) savedMap.get("c_blob"));
        } finally {
            try {
                client.dropTable(client.table(DATABASE, SCHEMA, tableName));
            } catch (Exception ignored) {
            }
        }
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
     * 含序列默认值的表克隆后，新序列按克隆表数据重置。
     *
     * <p>覆盖 Kingbase V9R4 SQLServer 兼容版 setval 数值参数为 int16 的方言差异，
     * 同时验证有数据（is_called=true）和空表（is_called=false）两个分支。</p>
     */
    @Test
    public void cloneTableWithSequenceDefaultResetsSequence() {
        String sequenceName = "contract_clone_seq";
        String tableName = "contract_clone_seq_src";
        String dataCloneName = "contract_clone_seq_data";
        String emptyCloneName = "contract_clone_seq_empty";
        try {
            client.executeSqlSimple(DATABASE, SCHEMA,
                    "CREATE SEQUENCE " + SCHEMA + "." + sequenceName);
            client.executeSqlSimple(DATABASE, SCHEMA,
                    "CREATE TABLE " + SCHEMA + "." + tableName + " ("
                            + "id BIGINT NOT NULL DEFAULT nextval('" + SCHEMA + "." + sequenceName + "') PRIMARY KEY,"
                            + "name VARCHAR(100))");
            client.insertBatch(DATABASE, SCHEMA, List.of(
                    "INSERT INTO " + SCHEMA + "." + tableName + " (id, name) VALUES (1, 'a')",
                    "INSERT INTO " + SCHEMA + "." + tableName + " (id, name) VALUES (3, 'c')"), false);

            assertEquals(dataCloneName, client.cloneTable(
                    new DBCloneParam(DATABASE, SCHEMA, tableName, dataCloneName, true)));
            assertEquals("2", client.queryString(DATABASE, SCHEMA,
                    "SELECT COUNT(*) FROM " + SCHEMA + "." + dataCloneName));
            assertEquals("4", client.queryString(DATABASE, SCHEMA,
                    "SELECT nextval(pg_get_serial_sequence('" + SCHEMA + "." + dataCloneName + "', 'id'))"));

            client.restartSequence(new DBSequenceRestartParam(
                    DATABASE, SCHEMA, dataCloneName + "_id_seq", BigInteger.valueOf(100)));
            assertEquals("100", client.queryString(DATABASE, SCHEMA,
                    "SELECT nextval(pg_get_serial_sequence('" + SCHEMA + "." + dataCloneName + "', 'id'))"));

            assertEquals(emptyCloneName, client.cloneTable(
                    new DBCloneParam(DATABASE, SCHEMA, tableName, emptyCloneName, false)));
            assertEquals("0", client.queryString(DATABASE, SCHEMA,
                    "SELECT COUNT(*) FROM " + SCHEMA + "." + emptyCloneName));
            assertEquals("1", client.queryString(DATABASE, SCHEMA,
                    "SELECT nextval(pg_get_serial_sequence('" + SCHEMA + "." + emptyCloneName + "', 'id'))"));
        } finally {
            for (String name : List.of(dataCloneName, emptyCloneName, tableName)) {
                try {
                    client.executeSqlSimple(DATABASE, SCHEMA,
                            "DROP TABLE IF EXISTS " + SCHEMA + "." + name + " CASCADE");
                } catch (Exception ignored) {
                }
            }
            try {
                client.executeSqlSimple(DATABASE, SCHEMA,
                        "DROP SEQUENCE IF EXISTS " + SCHEMA + "." + sequenceName);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 模式改名：Kingbase 支持 {@code ALTER SCHEMA ... RENAME TO}。
     */
    @Test
    public void schemaRename() {
        String renamed = SCHEMA + "_renamed";
        KingbaseSchema schema = new KingbaseSchema();
        schema.setDbName(DATABASE);
        schema.setName(renamed);
        schema.setOriginalName(SCHEMA);
        assertTrue(client.alterSchema(schema));
        assertTrue(client.existSchema(DATABASE, renamed));
        assertFalse(client.existSchema(DATABASE, SCHEMA));

        // 改回原名，保证其它用例与清理逻辑仍按 SCHEMA 执行
        KingbaseSchema restore = new KingbaseSchema();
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
        KingbaseFunction function = new KingbaseFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_fn_src");
        function.setDefinition("BEGIN RETURN 7; END;");
        KingbaseRoutineParam returnParam = new KingbaseRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<KingbaseFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        client.cloneFunction(new DBRenameParam(DATABASE, SCHEMA, "contract_fn_src", "contract_fn_dst"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_fn_dst")));
        assertEquals("7", client.queryString(DATABASE, SCHEMA, "SELECT " + SCHEMA + ".contract_fn_dst()"));

        KingbaseProcedure procedure = new KingbaseProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_proc_src");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<KingbaseProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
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

        List<KingbaseIndex> byTable = client.selectIndexes(client.indexesParam(DATABASE, SCHEMA, tableName));
        List<KingbaseIndex> byParam = client.selectIndexes(new DBIndexSelectParam(DATABASE, SCHEMA, "idx_contract_two_level"));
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
    private static DBTableCreateParam<KingbaseTable> table(String tableName, String... columnNames) {
        KingbaseTable table = new KingbaseTable();
        table.setDbName(DATABASE);
        table.setSchema(SCHEMA);
        table.setName(tableName);
        List<KingbaseColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            KingbaseColumn column = new KingbaseColumn();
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
        DBTableCreateParam<KingbaseTable> param = new DBTableCreateParam<>(table);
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
        KingbaseSchema schema = new KingbaseSchema();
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
    private static ShellKingbaseClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.KINGBASE);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        ShellKingbaseClient shellClient = new ShellKingbaseClient(connect);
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
