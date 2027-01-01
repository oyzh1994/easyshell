package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBFunction;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBIndex;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBProcedure;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecord;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordPrimaryKey;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRoutineParam;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSchema;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSequence;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTypeDefinition;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBView;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBViewUpdateMapping;
import cn.oyzh.easyshell.data.cockroachdb.file.ShellCockroachDBDataFormatter;
import cn.oyzh.easyshell.data.cockroachdb.file.ShellCockroachDBDataImportHelper;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBDataUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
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
 * CockroachDB 客户端契约集成测试。
 *
 * <p>CockroachDB 是库 + 模式分层方言，连接按库划分：契约入口以
 * {@code (database, schema, ...)} 三级参数调用，模式级对象全部落在测试模式内。
 * 覆盖表/视图/索引/序列/类型/例程生命周期、外键父表模板与批量插入四参；CockroachDB 不支持触发器，
 * 视图本身只读不可更新，简单单表投影视图通过更新映射回写基表，相关断言按此语义收敛。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBClientContractIntegrationTest {

    private static final String HOST = property("cockroachdb.host", "COCKROACHDB_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("cockroachdb.port", "COCKROACHDB_PORT", "26257"));

    private static final String USER = property("cockroachdb.user", "COCKROACHDB_USER", "root");

    private static final String PASSWORD = property("cockroachdb.password", "COCKROACHDB_PASSWORD", "");

    private static final String DATABASE = property("cockroachdb.database", "COCKROACHDB_DATABASE", "defaultdb");

    private static final String SCHEMA = "easyshell_crdb_contract";

    private static ShellCockroachDBClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("CockroachDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellCockroachDBColumnUtil.init();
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
            CockroachDBTable table = new CockroachDBTable();
            table.setDbName(DATABASE);
            table.setSchema(SCHEMA);
            table.setName(tableName);
            DBColumns<CockroachDBColumn> columns = new DBColumns<>();
            for (CockroachDBColumn column : client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))) {
                CockroachDBColumn copy = ShellDBModelUtil.copyOf(column);
                if ("id".equals(copy.getName())) {
                    copy.setComment("主键注释");
                }
                columns.add(copy);
            }
            DBTableAlertParam<CockroachDBTable> param = new DBTableAlertParam<>(table);
            param.setTable(table);
            param.setColumns(columns);
            param.setExistAutoIncrement(true);
            client.alertTable(param);

            CockroachDBColumn id = client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName))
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
            CockroachDBColumn extra = new CockroachDBColumn("extra");
            extra.setType("INT");
            extra.setNullable(true);
            extra.setCreated(true);

            CockroachDBTable alertTable = new CockroachDBTable();
            alertTable.setDbName(DATABASE);
            alertTable.setSchema(SCHEMA);
            alertTable.setName(tableName);

            DBColumns<CockroachDBColumn> columns = new DBColumns<>();
            columns.add(extra);
            DBTableAlertParam<CockroachDBTable> param = new DBTableAlertParam<>(alertTable);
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

        CockroachDBView view = new CockroachDBView();
        view.setDbName(DATABASE);
        view.setSchema(SCHEMA);
        view.setName("contract_view");
        view.setDefinition("SELECT id, name FROM " + SCHEMA + "." + tableName);
        DBViewCreateParam<CockroachDBView> param = new DBViewCreateParam<>(view);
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
     * 视图字段语义：原始视图字段不继承基表主键与序列默认值，简单视图主键由更新映射补回。
     */
    @Test
    public void simpleViewColumnsAndReadonly() {
        String tableName = "contract_view_seq_base";
        String viewName = "contract_view_seq";
        try {
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE SEQUENCE " + SCHEMA + ".contract_view_seq_id");
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName + " ("
                    + "id BIGINT NOT NULL PRIMARY KEY DEFAULT nextval('"
                    + SCHEMA + ".contract_view_seq_id'::regclass), name VARCHAR(100))");

            CockroachDBView view = new CockroachDBView();
            view.setDbName(DATABASE);
            view.setSchema(SCHEMA);
            view.setName(viewName);
            view.setDefinition("SELECT id AS view_id, name FROM " + SCHEMA + "." + tableName);
            client.createView(new DBViewCreateParam<>(view));

            List<CockroachDBColumn> columns =
                    client.viewColumns(new DBColumnSelectParam(DATABASE, SCHEMA, viewName));
            CockroachDBColumn idColumn = columns.stream()
                    .filter(column -> "view_id".equalsIgnoreCase(column.getName()))
                    .findFirst().orElseThrow();
            CockroachDBColumn nameColumn = columns.stream()
                    .filter(column -> "name".equalsIgnoreCase(column.getName()))
                    .findFirst().orElseThrow();

            assertEquals(2, columns.size());
            assertFalse(idColumn.isPrimaryKey());
            assertFalse(idColumn.isAutoIncrement());
            assertEquals("character varying", nameColumn.getType());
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
                        "DROP SEQUENCE IF EXISTS " + SCHEMA + ".contract_view_seq_id");
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 简单视图更新映射：单表字段投影可映射回基表，表达式/生成列只读，聚合视图保持不可映射。
     */
    @Test
    public void simpleViewUpdateMapping() {
        String tableName = "contract_view_upd_base";
        String viewName = "contract_view_upd";
        String complexView = "contract_view_upd_complex";
        try {
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName + " ("
                    + "id INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                    + "name VARCHAR(100), amount NUMERIC(18,4), "
                    + "doubled NUMERIC(18,4) AS (amount * 2) STORED)");
            client.executeSqlSimple(DATABASE, SCHEMA, "INSERT INTO " + SCHEMA + "." + tableName
                    + " (id, name, amount) VALUES (1, 'one', 10.0000)");

            CockroachDBView view = new CockroachDBView();
            view.setDbName(DATABASE);
            view.setSchema(SCHEMA);
            view.setName(viewName);
            view.setDefinition("SELECT id AS view_id, name AS view_name, amount, doubled FROM "
                    + SCHEMA + "." + tableName + " WHERE amount >= 0");
            client.createView(new DBViewCreateParam<>(view));

            List<CockroachDBColumn> columns =
                    client.viewColumns(new DBColumnSelectParam(DATABASE, SCHEMA, viewName));
            CockroachDBViewUpdateMapping mapping = client.viewUpdateMapping(
                    DATABASE, SCHEMA, viewName, new DBColumns<>(columns));
            assertNotNull("简单单表投影视图应可解析更新映射", mapping);
            assertEquals(tableName, mapping.getTableName());
            assertEquals("id", mapping.sourceColumn("view_id"));
            assertEquals("name", mapping.sourceColumn("view_name"));
            assertEquals("amount", mapping.sourceColumn("amount"));
            assertTrue("基表生成列在视图中应标记为只读", mapping.isVirtualColumn("doubled"));
            assertEquals("id", mapping.getPrimaryKeyColumn());

            DBColumns<CockroachDBColumn> mapped = new DBColumns<>(columns);
            mapping.applyTo(mapped);
            CockroachDBColumn viewId = mapped.column("view_id");
            CockroachDBColumn doubled = mapped.column("doubled");
            assertNotNull(viewId);
            assertTrue("映射后视图主键字段应补回主键标记", viewId.isPrimaryKey());
            assertNotNull(doubled);
            assertTrue("映射后生成列应标记为生成列", doubled.isGenerated());
            assertTrue(doubled.getGeneratedExpression() != null
                    && doubled.getGeneratedExpression().toLowerCase(Locale.ROOT).contains("amount"));

            CockroachDBView complex = new CockroachDBView();
            complex.setDbName(DATABASE);
            complex.setSchema(SCHEMA);
            complex.setName(complexView);
            complex.setDefinition("SELECT name, count(*) AS cnt FROM " + SCHEMA + "." + tableName + " GROUP BY name");
            client.createView(new DBViewCreateParam<>(complex));
            List<CockroachDBColumn> complexColumns =
                    client.viewColumns(new DBColumnSelectParam(DATABASE, SCHEMA, complexView));
            assertNull("聚合视图不应映射为可编辑",
                    client.viewUpdateMapping(DATABASE, SCHEMA, complexView, new DBColumns<>(complexColumns)));
        } finally {
            try {
                client.dropView(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, complexView)));
            } catch (Exception ignored) {
            }
            try {
                client.dropView(client.selectView(new DBViewSelectParam(DATABASE, SCHEMA, viewName)));
            } catch (Exception ignored) {
            }
            try {
                client.dropTable(client.table(DATABASE, SCHEMA, tableName));
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 索引生命周期与触发器不支持语义：验证 {@code dropIndex} 模板，以及触发器查询安全返回空结果。
     */
    @Test
    public void indexLifecycle() throws Exception {
        String tableName = "contract_index_base";
        client.createTable(table(tableName, "id", "name"));

        client.executeIndexSql(DATABASE, SCHEMA, List.of(
                "CREATE INDEX idx_contract_name ON " + SCHEMA + "." + tableName + " (name)"));
        assertTrue(client.existIndex(client.index(DATABASE, SCHEMA, "idx_contract_name")));
        assertFalse(client.selectIndexes(new DBIndexSelectParam(DATABASE, SCHEMA, "idx_contract_name")).isEmpty());
        assertNotNull(client.selectIndexDefinition(client.index(DATABASE, SCHEMA, "idx_contract_name")));

        // CockroachDB 不支持触发器：查询返回空集合、不访问 pg_get_triggerdef，存在性判断为 false
        assertTrue(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, SCHEMA, tableName)).isEmpty());
        assertFalse(client.existTrigger(client.trigger(DATABASE, SCHEMA, "trg_contract")));

        // 模式级方言：DROP INDEX 只接受模式限定的索引名，不带 ON 表名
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
        CockroachDBSequence sequence = new CockroachDBSequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("seq_contract");
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setIncrementBy(BigInteger.ONE);
        // CockroachDB does not support CYCLE; the generator must ignore a stale cycle flag.
        sequence.setCycle(true);
        DBSequenceCreateParam<CockroachDBSequence> createParam = new DBSequenceCreateParam<>(DATABASE, SCHEMA);
        createParam.setSequence(sequence);
        client.createSequence(createParam);

        CockroachDBSequence created = client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract"));
        assertNotNull(created);
        assertFalse("CockroachDB 序列不应回读为循环", created.isCycle());
        String createSql = client.showCreateSequence(created);
        assertFalse("CockroachDB 序列定义不应包含 CYCLE: " + createSql,
                createSql.toUpperCase().contains("CYCLE"));
        assertTrue(client.sequenceSize(DATABASE, SCHEMA) >= 1);

        client.renameSequence(new DBRenameParam(DATABASE, SCHEMA, "seq_contract", "seq_contract_renamed"));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract_renamed")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_contract_renamed")));

        // 枚举类型：创建定义由方言拼装，查询走 DBTypeSelectParam
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TYPE " + SCHEMA + ".mood AS ENUM ('sad', 'ok', 'happy')");
        List<CockroachDBTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA));
        assertTrue(types.toString(), types.stream().anyMatch(item -> "mood".equalsIgnoreCase(item.getName())));
        assertTrue(client.existType(client.type(DATABASE, SCHEMA, "mood")));
        client.dropType(client.<CockroachDBTypeDefinition>selectTypes(new DBTypeSelectParam(DATABASE, SCHEMA)).stream()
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
        CockroachDBFunction function = new CockroachDBFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_function");
        function.setDefinition("BEGIN RETURN 42; END;");
        CockroachDBRoutineParam returnParam = new CockroachDBRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<CockroachDBFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_function")));
        assertFalse(client.selectFunctions(DATABASE, SCHEMA).isEmpty());
        assertTrue(client.functionSize(DATABASE, SCHEMA) >= 1);
        String ddl = client.showCreateFunction(client.function(DATABASE, SCHEMA, "contract_function"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(new DBRoutineParamSelectParam(DATABASE, SCHEMA, "contract_function", "FUNCTION")));

        CockroachDBProcedure procedure = new CockroachDBProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_procedure");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<CockroachDBProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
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
     * 函数/过程安全类型与特征回读：CockroachDB 的 pg_proc.prosecdef 恒为 false，
     * SECURITY DEFINER 需从创建定义解析，修改后回读应保持一致。
     */
    @Test
    public void routineSecurityTypeAndCharacteristicsRoundTrip() throws Exception {
        String name = "contract_fn_definer";
        CockroachDBFunction function = new CockroachDBFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName(name);
        function.setDefinition("BEGIN RETURN 1; END;");
        function.setSecurityType("DEFINER");
        function.setCharacteristic("IMMUTABLE,STRICT");
        CockroachDBRoutineParam returnParam = new CockroachDBRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<CockroachDBFunction> createParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        createParam.setFunction(function);
        client.createFunction(createParam);

        CockroachDBFunction loaded = client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, name));
        assertNotNull(loaded);
        assertEquals("DEFINER", loaded.getSecurityType());
        assertNotNull(loaded.getCharacteristic());
        assertTrue(loaded.getCharacteristic(), loaded.getCharacteristic().contains("IMMUTABLE"));
        assertTrue(loaded.getCharacteristic(), loaded.getCharacteristic().contains("STRICT"));

        loaded.setSecurityType("INVOKER");
        loaded.setCharacteristic("STABLE");
        CockroachDBRoutineParam alertReturnParam = new CockroachDBRoutineParam();
        alertReturnParam.setType("integer");
        loaded.setReturnParam(alertReturnParam);
        DBFunctionAlertParam<CockroachDBFunction> alertParam = new DBFunctionAlertParam<>(DATABASE, SCHEMA);
        alertParam.setFunction(loaded);
        client.alertFunction(alertParam);

        CockroachDBFunction altered = client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, name));
        assertNotNull(altered);
        assertEquals("INVOKER", altered.getSecurityType());
        assertNotNull(altered.getCharacteristic());
        assertTrue(altered.getCharacteristic(), altered.getCharacteristic().contains("STABLE"));
        assertFalse(altered.getCharacteristic(), altered.getCharacteristic().contains("IMMUTABLE"));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, name)));

        String procedureName = "contract_proc_definer";
        CockroachDBProcedure procedure = new CockroachDBProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName(procedureName);
        procedure.setDefinition("BEGIN\nEND;");
        procedure.setSecurityType("DEFINER");
        DBProcedureCreateParam<CockroachDBProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        CockroachDBProcedure loadedProcedure = client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, procedureName));
        assertNotNull(loadedProcedure);
        assertEquals("DEFINER", loadedProcedure.getSecurityType());
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, SCHEMA, procedureName)));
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
     * 二进制列（BYTEA/BYTES/BLOB）应识别为二进制类型，导出的 SQL 字面量使用
     * {@code '\x...'::BYTEA} 形式并能被批量执行回放，记录页 byte[] 写入可原样读回。
     */
    @Test
    public void binaryTypesRoundTrip() {
        String tableName = "contract_binary";
        try {
            client.executeSqlSimple(DATABASE, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                    + " (id BIGINT PRIMARY KEY, c_binary BYTEA, c_varbinary BYTES, c_blob BLOB)");
            DBColumns<CockroachDBColumn> columns = new DBColumns<>(
                    client.selectColumns(new DBColumnSelectParam(DATABASE, SCHEMA, tableName)));
            CockroachDBColumn binaryColumn = columns.column("c_binary");
            CockroachDBColumn varbinaryColumn = columns.column("c_varbinary");
            CockroachDBColumn blobColumn = columns.column("c_blob");
            assertNotNull(binaryColumn);
            assertTrue(binaryColumn.supportBinary());
            assertTrue(varbinaryColumn.supportBinary());
            assertTrue(blobColumn.supportBinary());
            assertEquals("bytea", binaryColumn.getType());

            String binaryLiteral = ShellCockroachDBDataImportHelper.toSqlLiteral(binaryColumn, new byte[]{1, 2, 3, 4});
            assertEquals("'\\x01020304'::BYTEA", binaryLiteral);
            assertEquals("'\\x01020304'::BYTEA", ShellCockroachDBDataImportHelper.toSqlLiteral(binaryColumn, "\\x01020304"));
            assertEquals("'\\x01020304'::BYTEA", ShellCockroachDBDataImportHelper.toSqlLiteral(binaryColumn, "0x01020304"));
            assertEquals("'\\x01020304'::BYTEA", ShellCockroachDBDataUtil.parameterizedForSql(binaryColumn, new byte[]{1, 2, 3, 4}));
            assertEquals("'\\x01020304'::BYTEA", new ShellCockroachDBDataFormatter().parameterizedSql(
                    binaryColumn, new byte[]{1, 2, 3, 4}, null));
            assertEquals("\\x01020304", ShellCockroachDBDataUtil.binaryText(binaryColumn, new byte[]{1, 2, 3, 4}));

            // 模拟 SQL 转储文本被运行 SQL 文件批量执行
            String insertSql = "INSERT INTO " + SCHEMA + "." + tableName
                    + " (id, c_binary, c_varbinary, c_blob) VALUES (1, " + binaryLiteral
                    + ", '\\x000102FF'::BYTEA, '\\x'::BYTEA)";
            int inserted = client.insertBatch(DATABASE, SCHEMA, List.of(insertSql), false);
            assertTrue("insertBatch result=" + inserted, inserted >= 1);

            CockroachDBRecord replay = client.selectRecords(
                    new DBRecordSelectParam<>(DATABASE, SCHEMA, tableName)).get(0);
            Map<String, Object> replayMap = replay.toMap();
            assertArrayEquals(new byte[]{1, 2, 3, 4}, (byte[]) replayMap.get("c_binary"));
            assertArrayEquals(new byte[]{0, 1, 2, (byte) 0xFF}, (byte[]) replayMap.get("c_varbinary"));
            assertArrayEquals(new byte[0], (byte[]) replayMap.get("c_blob"));

            // 记录页按字节数组写入
            CockroachDBRecord draft = new CockroachDBRecord(columns);
            draft.putValue(columns.column("id"), 2L);
            byte[] longBinary = new byte[]{5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16};
            draft.putValue(binaryColumn, longBinary);
            draft.putValue(varbinaryColumn, new byte[]{0, (byte) 0xFF});
            draft.putValue(blobColumn, new byte[]{0x01, 0x02, 0x03});
            DBRecordInsertParam<CockroachDBRecordPrimaryKey> insertParam =
                    new DBRecordInsertParam<>(DATABASE, SCHEMA);
            insertParam.setTableName(tableName);
            insertParam.setRecord(draft.getRecordData());
            assertEquals(1, client.insertRecord(insertParam));

            CockroachDBRecord saved = client.selectRecords(new DBRecordSelectParam<>(DATABASE, SCHEMA, tableName))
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
     * <p>覆盖 CockroachDB setval(regclass, int8, boolean) 语义，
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
     * 模式改名：CockroachDB 支持 {@code ALTER SCHEMA ... RENAME TO}。
     */
    @Test
    public void schemaRename() {
        String renamed = SCHEMA + "_renamed";
        CockroachDBSchema schema = new CockroachDBSchema();
        schema.setDbName(DATABASE);
        schema.setName(renamed);
        schema.setOriginalName(SCHEMA);
        assertTrue(client.alterSchema(schema));
        assertTrue(client.existSchema(DATABASE, renamed));
        assertFalse(client.existSchema(DATABASE, SCHEMA));

        // 改回原名，保证其它用例与清理逻辑仍按 SCHEMA 执行
        CockroachDBSchema restore = new CockroachDBSchema();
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
        CockroachDBFunction function = new CockroachDBFunction();
        function.setDbName(DATABASE);
        function.setSchema(SCHEMA);
        function.setName("contract_fn_src");
        function.setDefinition("BEGIN RETURN 7; END;");
        CockroachDBRoutineParam returnParam = new CockroachDBRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<CockroachDBFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, SCHEMA);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        client.cloneFunction(new DBRenameParam(DATABASE, SCHEMA, "contract_fn_src", "contract_fn_dst"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, SCHEMA, "contract_fn_dst")));
        assertEquals("7", client.queryString(DATABASE, SCHEMA, "SELECT " + SCHEMA + ".contract_fn_dst()"));

        CockroachDBProcedure procedure = new CockroachDBProcedure();
        procedure.setDbName(DATABASE);
        procedure.setSchema(SCHEMA);
        procedure.setName("contract_proc_src");
        procedure.setDefinition("BEGIN\nEND;");
        DBProcedureCreateParam<CockroachDBProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, SCHEMA);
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

        List<CockroachDBIndex> byTable = client.selectIndexes(client.indexesParam(DATABASE, SCHEMA, tableName));
        List<CockroachDBIndex> byParam = client.selectIndexes(new DBIndexSelectParam(DATABASE, SCHEMA, "idx_contract_two_level"));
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
    private static DBTableCreateParam<CockroachDBTable> table(String tableName, String... columnNames) {
        CockroachDBTable table = new CockroachDBTable();
        table.setDbName(DATABASE);
        table.setSchema(SCHEMA);
        table.setName(tableName);
        List<CockroachDBColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            CockroachDBColumn column = new CockroachDBColumn();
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
        DBTableCreateParam<CockroachDBTable> param = new DBTableCreateParam<>(table);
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
        CockroachDBSchema schema = new CockroachDBSchema();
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
    private static ShellCockroachDBClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.COCKROACHDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        ShellCockroachDBClient shellClient = new ShellCockroachDBClient(connect);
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
