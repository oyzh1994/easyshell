package cn.oyzh.easyshell.trino;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.trino.ShellTrinoExecuteResult;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecordFilter;
import cn.oyzh.easyshell.trino.object.TrinoRecordPrimaryKey;
import cn.oyzh.easyshell.trino.object.TrinoSchema;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.trino.object.TrinoViewUpdateMapping;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Trino 专用协议客户端真库集成测试。
 * <p>
 * 连接 Docker 中的 Trino 435（{@code 127.0.0.1:18081}，memory catalog），
 * 通过 {@link ShellTrinoClient} 覆盖 catalog/schema 作用域、表设计、视图、
 * append-only 记录、SQL 执行、只读保护和 memory connector 的显式能力边界。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoClientIntegrationTest {

    private static final String HOST = property("trino.host", "TRINO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("trino.port", "TRINO_PORT", "18081"));

    private static final String USER = property("trino.user", "TRINO_USER", "trino");

    private static final String PASSWORD = property("trino.password", "TRINO_PASSWORD", "");

    private static final String CATALOG = "memory";

    private static final String SCHEMA = "trino_it_schema";

    private static final String SCOPE = CATALOG + "/" + SCHEMA;

    private static final String TABLE = "t_item";

    private static ShellTrinoClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Trino endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTrinoColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TRINO);
        connect.setName("trino-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(SCOPE);
        connect.setConnectTimeOut(5);
        client = new ShellTrinoClient(connect);
        client.start(10000);
        assertTrue("Trino client did not connect", client.isConnected());
        cleanup();
        client.executeSqlSimple(CATALOG, null, "CREATE SCHEMA \"" + CATALOG + "\".\"" + SCHEMA + "\"");
    }

    @Before
    public void resetSchema() throws Throwable {
        cleanup();
        client.executeSqlSimple(CATALOG, null, "CREATE SCHEMA \"" + CATALOG + "\".\"" + SCHEMA + "\"");
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            try {
                cleanup();
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static void cleanup() {
        try {
            client.executeSqlSimple(CATALOG, null,
                    "DROP SCHEMA IF EXISTS \"" + CATALOG + "\".\"" + SCHEMA + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    private static void exec(String sql) {
        client.executeSqlSimple(CATALOG, SCHEMA, sql);
    }

    private static ShellTrinoExecuteResult query(String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(CATALOG, SCHEMA, sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertTrue("expected Trino result", result instanceof ShellTrinoExecuteResult);
        return (ShellTrinoExecuteResult) result;
    }

    private static Object scalar(String sql) {
        ShellTrinoExecuteResult result = query(sql);
        assertNotNull(result.getRecords());
        assertFalse("expected rows for: " + sql, result.getRecords().isEmpty());
        return result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
    }

    private static long count(String table) {
        return ((Number) scalar("SELECT COUNT(*) FROM \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + table + "\"")).longValue();
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(CATALOG, SCHEMA);
        param.setTableName(name);
        return param;
    }

    private static TrinoColumn findColumn(List<TrinoColumn> columns, String name) {
        return columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
    }

    private static DBRecordInsertParam<TrinoRecordPrimaryKey> insertParam(TrinoColumn id, TrinoColumn name,
                                                                         long idValue, String nameValue) {
        DBRecordInsertParam<TrinoRecordPrimaryKey> param = new DBRecordInsertParam<>(CATALOG, SCHEMA);
        param.setDbName(CATALOG);
        param.setSchema(SCHEMA);
        param.setTableName(TABLE);
        DBRecordData data = new DBRecordData();
        data.put(id, idValue);
        data.put(name, nameValue);
        param.setRecord(data);
        return param;
    }

    @Test
    public void connectionAndCatalogMetadata() {
        assertTrue(client.selectVersion().contains("435"));
        assertTrue(client.selectProduct().toLowerCase(Locale.ROOT).contains("trino"));
        assertEquals(CATALOG, client.databaseName(null));
        assertEquals(SCHEMA, client.schemaName(null, null));
        assertEquals("foo", client.schemaName("memory/foo", null));
        assertEquals(SCHEMA, client.schemaName(SCOPE, SCOPE));
        assertEquals(SCHEMA, client.schemaName(null, SCOPE));
        assertEquals(SCHEMA, client.schemaName(SCOPE, null));
        assertEquals("other", client.databaseName("other/foo"));
        assertEquals("default", client.defaultSchema("tpch"));
        assertFalse(client.supportDatabaseComment());
        assertFalse(client.supportDatabaseCommentUpdate());

        List<String> catalogs = client.databaseNames();
        assertTrue(catalogs.containsAll(List.of("memory", "system", "jmx", "tpch")));
        List<TrinoSchema> schemas = client.selectSchemas(CATALOG);
        assertTrue(schemas.stream().anyMatch(s -> SCHEMA.equals(s.getName())));
        assertTrue("information_schema 不应作为业务 schema 暴露",
                schemas.stream().noneMatch(s -> "information_schema".equalsIgnoreCase(s.getName())));
        assertNotNull(client.database(CATALOG));
        assertTrue(client.existDatabase("memory"));
        assertFalse(client.existDatabase("not_exists_catalog"));
        assertTrue(client.existSchema(CATALOG, SCHEMA));
        assertFalse(client.existSchema(CATALOG, "not_exists_schema"));

        assertThrows(ShellException.class, () -> client.createDatabase(client.newDatabase()));
        assertThrows(ShellException.class, () -> client.alterDatabase(client.database(CATALOG)));
        assertThrows(ShellException.class, () -> client.dropDatabase(CATALOG));
    }

    @Test
    public void schemaLifecycleWithConnectorLimits() {
        String schema = "trino_it_sch_life";
        try {
            client.createSchema(schemaObject(schema));
            assertTrue(client.existSchema(CATALOG, schema));
            exec("CREATE TABLE \"" + schema + "\".\"t_probe\" (id integer)");
            assertTrue(client.existSchema(CATALOG, schema));

            // memory connector 不支持 schema 重命名：客户端透传服务端明确失败，不静默成功
            TrinoSchema rename = schemaObject(schema);
            rename.setOriginalName(schema);
            rename.setName(schema + "_renamed");
            Exception ex = assertThrows(ShellException.class, () -> client.alterSchema(rename));
            assertTrue(ex.getMessage().toLowerCase(Locale.ROOT).contains("renaming"));
            assertTrue(client.existSchema(CATALOG, schema));
            assertFalse(client.existSchema(CATALOG, schema + "_renamed"));

            // dropSchema 使用 CASCADE，包含对象时仍可删除
            assertTrue(client.dropSchema(CATALOG, schema));
            assertFalse(client.existSchema(CATALOG, schema));
        } finally {
            try {
                exec("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            } catch (Exception ignored) {
            }
        }
    }

    private static TrinoSchema schemaObject(String name) {
        TrinoSchema schema = new TrinoSchema();
        schema.setName(name);
        schema.setDbName(CATALOG);
        return schema;
    }

    @Test
    public void tableDesignReadbackCloneAndUnsupportedAlter() {
        List<TrinoColumn> columns = new ArrayList<>();
        TrinoColumn id = new TrinoColumn("id");
        id.setType("BIGINT");
        TrinoColumn name = new TrinoColumn("name");
        name.setType("VARCHAR");
        name.setSize(100);
        name.setComment("名称");
        TrinoColumn amount = new TrinoColumn("amount");
        amount.setType("DECIMAL");
        amount.setSize(12);
        amount.setDigits(2);
        TrinoColumn flag = new TrinoColumn("flag");
        flag.setType("BOOLEAN");
        TrinoColumn created = new TrinoColumn("created_at");
        created.setType("TIMESTAMP");
        columns.add(id);
        columns.add(name);
        columns.add(amount);
        columns.add(flag);
        columns.add(created);

        TrinoTable table = new TrinoTable(TABLE);
        table.setDbName(CATALOG);
        table.setSchema(SCHEMA);
        table.setComment("Trino 集成表 'cmt'");
        DBTableCreateParam<TrinoTable> create = new DBTableCreateParam<>(table);
        create.setDbName(CATALOG);
        create.setSchema(SCHEMA);
        create.setColumns(DBColumns.of(columns));
        client.createTable(create);
        assertTrue(client.existTable(table));

        DBTableSelectParam full = tableParam(TABLE);
        full.setFull(true);
        TrinoTable loaded = client.selectTable(full);
        assertNotNull(loaded);
        assertEquals("Trino 集成表 'cmt'", loaded.getComment());
        assertEquals(CATALOG, loaded.getDbName());
        assertEquals(SCHEMA, loaded.getSchema());
        assertEquals(5, loaded.getColumns().size());
        assertEquals("varchar(100)", TrinoDdlUtil.columnType(findColumn(new ArrayList<>(loaded.getColumns()), "name")).toLowerCase(Locale.ROOT));
        assertEquals("名称", findColumn(new ArrayList<>(loaded.getColumns()), "name").getComment());

        // SHOW CREATE 输出完整可回放 DDL（含三段限定与表注释）
        String showCreate = client.showCreateTable(loaded);
        assertTrue(showCreate, showCreate.contains("CREATE TABLE " + CATALOG + "." + SCHEMA + "." + TABLE));
        assertTrue(showCreate, showCreate.contains("COMMENT 'Trino 集成表 ''cmt'''"));
        assertTrue(showCreate.endsWith(";"));

        // 插入并验证记录读取、过滤、分页
        DBRecordInsertParam<TrinoRecordPrimaryKey> insert = insertParam(id, name, 2L, "beta");
        assertEquals(1L, client.insertRecord(insert));
        DBRecordSelectParam<TrinoColumn, TrinoRecordPrimaryKey> select = new DBRecordSelectParam<>(CATALOG, SCHEMA, TABLE);
        select.setColumns(new ArrayList<>(loaded.getColumns()));
        select.setStart(0L);
        select.setLimit(10L);
        select.setReadonly(true);
        List<TrinoRecord> records = client.selectRecords(select);
        assertEquals(1, records.size());
        assertEquals("beta", records.getFirst().getValue("name"));
        assertEquals(1L, client.selectRecordCount(new DBRecordSelectParam<>(CATALOG, SCHEMA, TABLE)));

        List<TrinoColumn> columnList = new ArrayList<>(loaded.getColumns());
        TrinoRecordFilter filter = new TrinoRecordFilter();
        filter.setColumns(columnList);
        filter.setColumn(findColumn(columnList, "name"));
        filter.setCondition(DBEqCondition.of(DBDialect.TRINO));
        filter.setValue("beta");
        filter.setEnabled(true);
        DBRecordSelectParam<TrinoColumn, TrinoRecordPrimaryKey> filtered = new DBRecordSelectParam<>(CATALOG, SCHEMA, TABLE);
        filtered.setColumns(new ArrayList<>(loaded.getColumns()));
        filtered.setFilters(List.of(filter));
        filtered.setReadonly(true);
        assertEquals(1, client.selectRecords(filtered).size());

        // 仅改注释：COMMENT ON 可用
        TrinoTable commentEdit = new TrinoTable(TABLE);
        commentEdit.setDbName(CATALOG);
        commentEdit.setSchema(SCHEMA);
        commentEdit.setOriginalName(TABLE);
        commentEdit.setComment(loaded.getComment());
        commentEdit.setComment("新表注释");
        commentEdit.setColumns(loaded.getColumns());
        DBTableAlertParam<TrinoTable> alert = new DBTableAlertParam<>(commentEdit);
        alert.setDbName(CATALOG);
        alert.setSchema(SCHEMA);
        alert.setTableName(TABLE);
        alert.setColumns(loaded.getColumns());
        client.alertTable(alert);
        full.setFull(false);
        loaded = client.selectTable(full);
        assertEquals("新表注释", loaded.getComment());

        // memory connector 不支持列结构变更：客户端必须显式报错且原表保留
        TrinoTable alterColumns = new TrinoTable(TABLE);
        alterColumns.setDbName(CATALOG);
        alterColumns.setSchema(SCHEMA);
        alterColumns.setOriginalName(TABLE);
        alterColumns.setColumns(DBColumns.of(new ArrayList<>(loaded.getColumns())));
        TrinoColumn extra = new TrinoColumn("extra");
        extra.setType("INTEGER");
        extra.setCreated(true);
        List<DBColumn> widen = new ArrayList<>(loaded.getColumns());
        widen.add(extra);
        DBTableAlertParam<TrinoTable> columnAlert = new DBTableAlertParam<>(alterColumns);
        columnAlert.setDbName(CATALOG);
        columnAlert.setSchema(SCHEMA);
        columnAlert.setTableName(TABLE);
        columnAlert.setColumns(DBColumns.of(widen));
        Exception alterEx = assertThrows(ShellException.class, () -> client.alertTable(columnAlert));
        assertNotNull(alterEx.getMessage());
        assertTrue(client.existTable(table));

        // 克隆（含记录）
        DBCloneParam cloneParam = new DBCloneParam(CATALOG, SCHEMA, TABLE, "t_clone", true);
        cloneParam.setNewName("t_clone");
        cloneParam.setIncludeRecord(true);
        assertEquals("t_clone", client.cloneTable(cloneParam));
        assertEquals(1L, count("t_clone"));
        TrinoTable clone = client.selectTable(tableParam("t_clone"));

        // 改名
        DBRenameParam rename = new DBRenameParam(CATALOG, SCHEMA, TABLE, "t_renamed");
        client.renameTable(rename);
        assertFalse(client.existTable(table));
        assertTrue(client.existTable(clone));

        // 删除
        client.dropTableIfExists(clone);
        client.dropTableIfExists(table);
        assertFalse(client.existTable(clone));
        // 对不存在表执行 IF EXISTS 删除不报错
        client.dropTableIfExists(clone);
    }

    @Test
    public void recordsAreAppendOnlyAndMemoryLimitsAreExplicit() throws Throwable {
        TrinoTable table = new TrinoTable(TABLE);
        table.setDbName(CATALOG);
        table.setSchema(SCHEMA);
        table.setComment("append only");
        TrinoColumn id = new TrinoColumn("id");
        id.setType("BIGINT");
        TrinoColumn name = new TrinoColumn("name");
        name.setType("VARCHAR");
        name.setSize(50);
        DBTableCreateParam<TrinoTable> create = new DBTableCreateParam<>(table);
        create.setDbName(CATALOG);
        create.setSchema(SCHEMA);
        create.setColumns(DBColumns.of(List.of(id, name)));
        client.createTable(create);

        assertEquals(1L, client.insertRecord(insertParam(id, name, 1L, null)));
        List<TrinoColumn> columns = client.selectColumns(new DBColumnSelectParam(CATALOG, SCHEMA, TABLE));
        assertEquals(2, columns.size());
        assertEquals(1L, client.selectRecordCount(new DBRecordSelectParam<>(CATALOG, SCHEMA, TABLE)));

        ShellException update = assertThrows(ShellException.class, () -> client.updateRecord(null));
        assertTrue(update.getMessage().toLowerCase(Locale.ROOT).contains("update"));
        ShellException delete = assertThrows(ShellException.class, () -> client.deleteRecord(null));
        assertTrue(delete.getMessage().toLowerCase(Locale.ROOT).contains("delete"));
        assertThrows(ShellException.class, () -> client.clearTable(table));

        // memory connector 不支持 TRUNCATE TABLE：服务端报错，客户端封装为 ShellException，数据保留
        assertThrows(ShellException.class, () -> client.truncateTable(table));
        assertEquals(1L, count(TABLE));

        // READONLY 连接拒绝写操作但允许查询
        ShellConnect readonlyConnect = new ShellConnect();
        readonlyConnect.setType(ShellPrototype.TRINO);
        readonlyConnect.setName("trino-it-readonly");
        readonlyConnect.setHost(HOST + ":" + PORT);
        readonlyConnect.setUser(USER);
        readonlyConnect.setDatabase(SCOPE);
        readonlyConnect.setConnectTimeOut(5);
        readonlyConnect.setReadonly(true);
        ShellTrinoClient readonly = new ShellTrinoClient(readonlyConnect);
        try {
            readonly.start(10000);
            assertTrue(readonly.isConnected());
            long rows = ((Number) readonly.executeSql(CATALOG, SCHEMA, "SELECT COUNT(*) FROM \"" + CATALOG + "\".\""
                    + SCHEMA + "\".\"" + TABLE + "\"").getResults().getLast().getRecords().getFirst().getValue("_col0")).longValue();
            assertEquals(1L, rows);
            assertThrows(ShellException.class, () -> readonly.executeSqlSimple(CATALOG, SCHEMA,
                    "INSERT INTO \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\" VALUES (2, 'x')"));
        } finally {
            readonly.close();
        }
    }

    @Test
    public void viewLifecycleReplaceRenameAndRecordAppend() {
        TrinoTable table = new TrinoTable(TABLE);
        table.setDbName(CATALOG);
        table.setSchema(SCHEMA);
        TrinoColumn id = new TrinoColumn("id");
        id.setType("BIGINT");
        TrinoColumn name = new TrinoColumn("name");
        name.setType("VARCHAR");
        name.setSize(50);
        DBTableCreateParam<TrinoTable> create = new DBTableCreateParam<>(table);
        create.setDbName(CATALOG);
        create.setSchema(SCHEMA);
        create.setColumns(DBColumns.of(List.of(id, name)));
        client.createTable(create);
        assertEquals(1L, client.insertRecord(insertParam(id, name, 1L, "one")));

        String viewName = "v_item";
        TrinoView view = new TrinoView(viewName);
        view.setDbName(CATALOG);
        view.setSchema(SCHEMA);
        view.setDefinition("SELECT id, name FROM \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\"");
        DBViewCreateParam<TrinoView> viewCreate = new DBViewCreateParam<>(view);
        viewCreate.setDbName(CATALOG);
        viewCreate.setSchema(SCHEMA);
        viewCreate.setViewName(viewName);
        client.createView(viewCreate);

        DBViewSelectParam full = new DBViewSelectParam(CATALOG, SCHEMA, viewName);
        full.setFull(true);
        TrinoView loaded = client.selectView(full);
        assertNotNull(loaded);
        assertEquals(CATALOG, loaded.getDbName());
        assertEquals(SCHEMA, loaded.getSchema());
        assertTrue(loaded.getDefinition(), loaded.getDefinition().toLowerCase(Locale.ROOT).contains("select"));
        assertEquals(2, loaded.getColumns().size());
        TrinoViewUpdateMapping mapping = loaded.getUpdateMapping();
        assertNotNull("单表投影视图应映射回基表", mapping);
        assertEquals(TABLE, mapping.getTableName());
        assertEquals("id", mapping.sourceColumn("id"));
        assertEquals("name", mapping.sourceColumn("name"));
        String showCreate = client.showCreateView(loaded);
        assertTrue(showCreate, showCreate.toUpperCase(Locale.ROOT).contains("CREATE VIEW"));
        assertTrue("视图列表按名称收窄", client.<TrinoView>selectViews(new DBViewSelectParam(CATALOG, SCHEMA, viewName))
                .stream().anyMatch(v -> viewName.equals(v.getName())));

        // 通过查询目标追加记录（视图投影映射回基表）
        ShellTrinoExecuteResult result = query("SELECT * FROM \"" + CATALOG + "\".\"" + SCHEMA
                + "\".\"" + viewName + "\"");
        assertTrue(result.isUpdatable());
        assertEquals(TABLE, result.getUpdatableTable());
        DBRecordData append = new DBRecordData();
        append.put(result.getColumns().stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), 2L);
        append.put(result.getColumns().stream().filter(c -> "name".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), "two");
        assertEquals(1L, client.insertQueryRecord(result, append));
        assertEquals(2L, count(TABLE));

        // 替换视图定义（增加列别名）并改名
        TrinoView replaced = new TrinoView(viewName);
        replaced.setDbName(CATALOG);
        replaced.setSchema(SCHEMA);
        replaced.setOriginalName(viewName);
        replaced.setDefinition("SELECT id, name AS label FROM \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\"");
        DBViewAlertParam<TrinoView> alert = new DBViewAlertParam<>(replaced);
        alert.setDbName(CATALOG);
        alert.setSchema(SCHEMA);
        alert.setViewName(viewName);
        client.alertView(alert);
        TrinoView reloaded = client.selectView(full);
        assertTrue(reloaded.getDefinition(), reloaded.getDefinition().contains("label"));

        TrinoView renameView = new TrinoView("v_item_renamed");
        renameView.setDbName(CATALOG);
        renameView.setSchema(SCHEMA);
        renameView.setOriginalName(viewName);
        DBViewAlertParam<TrinoView> renameAlert = new DBViewAlertParam<>(renameView);
        renameAlert.setDbName(CATALOG);
        renameAlert.setSchema(SCHEMA);
        renameAlert.setViewName("v_item_renamed");
        // 改名 + 替换定义，一次保存完成
        renameView.setDefinition("SELECT id, name AS label FROM \"" + CATALOG + "\".\"" + SCHEMA + "\".\"" + TABLE + "\"");
        client.alertView(renameAlert);
        assertNull(client.selectView(full));
        TrinoView renamed = client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_item_renamed"));
        assertNotNull(renamed);
        assertTrue(renamed.getDefinition(), renamed.getDefinition().contains("label"));

        // 使用客户端重命名接口再改一次
        DBRenameParam rename = new DBRenameParam(CATALOG, SCHEMA, "v_item_renamed", "v_item_final");
        client.renameView(rename);
        assertNotNull(client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_item_final")));

        DBCloneParam cloneParam = new DBCloneParam(CATALOG, SCHEMA, "v_item_final", "v_item_clone", false);
        cloneParam.setNewName("v_item_clone");
        client.cloneView(cloneParam);
        assertNotNull(client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_item_clone")));

        client.dropViewIfExists(client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_item_clone")));
        client.dropViewIfExists(client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_item_final")));
        assertNull(client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_item_final")));
    }

    @Test
    public void sqlExecutionExplainAndResultClassification() {
        exec("CREATE TABLE t_sql (id integer, name varchar)");
        exec("INSERT INTO t_sql VALUES (1, 'a'), (2, 'b')");
        ShellTrinoExecuteResult select = query("SELECT id, name FROM t_sql ORDER BY id");
        assertNotNull(select.getColumns());
        assertEquals(2, select.getColumns().size());
        assertEquals(2, select.getRecords().size());
        assertEquals("a", select.getRecords().get(0).getValue("name"));
        assertFalse(select.isUpdatable());
        assertNull(select.getUpdatableTable());

        DBQueryResults<? extends DBQueryResult> ddl = client.executeSql(CATALOG, SCHEMA,
                "CREATE TABLE t_sql_ddl (id bigint)");
        assertTrue(String.valueOf(ddl.getErrMsg()), ddl.isSuccess());
        DBQueryResult ddlResult = ddl.getResults().getLast();
        assertTrue(ddlResult instanceof ShellTrinoExecuteResult);
        assertNull("DDL 不返回结果集", ddlResult.getRecords());

        // 单表完整字段查询支持追加；非完整字段/表达式查询不允许追加
        ShellTrinoExecuteResult full = query("SELECT * FROM t_sql");
        assertTrue(full.isUpdatable());
        assertEquals("t_sql", full.getUpdatableTable());
        ShellTrinoExecuteResult partial = query("SELECT id FROM t_sql");
        assertFalse(partial.isUpdatable());
        ShellTrinoExecuteResult expr = query("SELECT id + 1 AS id2, name FROM t_sql");
        assertFalse(expr.isUpdatable());

        // EXPLAIN
        DBQueryResults<ShellTrinoExecuteResult> explain = client.explainSql(CATALOG, SCHEMA, "SELECT * FROM t_sql");
        assertTrue(String.valueOf(explain.getErrMsg()), explain.isSuccess());
        assertNotNull(explain.getResults());
        assertFalse(explain.getResults().isEmpty());
        assertFalse(explain.getResults().getLast().getRecords().isEmpty());

        // 多语句执行
        DBQueryResults<? extends DBQueryResult> multi = client.executeSql(CATALOG, SCHEMA,
                "SELECT id FROM t_sql ORDER BY id; SELECT name FROM t_sql ORDER BY id");
        assertTrue(String.valueOf(multi.getErrMsg()), multi.isSuccess());
        assertTrue(multi.getResults().size() >= 2);

        // 错误 SQL 返回失败信息而不是静默成功
        DBQueryResults<? extends DBQueryResult> bad = client.executeSql(CATALOG, SCHEMA, "SELECT * FROM table_not_exists");
        assertFalse(bad.isSuccess());
        assertNotNull(bad.getErrMsg());
    }

    @Test
    public void terminalScopeShorthandExecution() {
        exec("CREATE TABLE t_scope_ctx (id integer)");
        exec("INSERT INTO t_scope_ctx VALUES (1)");
        // 终端执行时会把 catalog/schema 作用域同时作为 database 与 schema 传入
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(SCOPE, SCOPE, "SELECT id FROM t_scope_ctx");
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertEquals(1, result.getRecords().size());
        assertEquals(1, ((Number) result.getRecords().getFirst().getValue("id")).intValue());
    }

    @Test
    public void unsupportedObjectsAndFeatureFlags() {
        for (DBFeature feature : DBFeature.values()) {
            assertFalse(client.isSupportFeature(feature));
        }
        assertTrue(client.selectIndexes(null).isEmpty());
        assertTrue(client.selectChecks(new cn.oyzh.fx.db.param.DBCheckSelectParam(CATALOG, SCHEMA, TABLE)).isEmpty());
        assertTrue(client.selectForeignKeys(new cn.oyzh.fx.db.param.DBForeignKeySelectParam(CATALOG, SCHEMA, TABLE)).isEmpty());
        assertTrue(client.selectTriggers(new cn.oyzh.fx.db.param.DBTriggerSelectParam(CATALOG, SCHEMA, TABLE)).isEmpty());
        assertTrue(client.selectSequences(new cn.oyzh.fx.db.param.DBSequenceSelectParam(CATALOG, SCHEMA, null)).isEmpty());
        assertTrue(client.selectFunctions(new cn.oyzh.fx.db.param.DBFunctionSelectParam(CATALOG, SCHEMA, null)).isEmpty());
        assertTrue(client.selectProcedures(new cn.oyzh.fx.db.param.DBProcedureSelectParam(CATALOG, SCHEMA, null)).isEmpty());
        assertTrue(client.selectTypes(new cn.oyzh.fx.db.param.DBTypeSelectParam(CATALOG, SCHEMA)).isEmpty());
        assertTrue(client.selectEvents(new cn.oyzh.fx.db.param.DBEventSelectParam(CATALOG, SCHEMA, null)).isEmpty());
    }

    @Test
    public void selectParamsHonorNarrowing() {
        exec("CREATE TABLE t_p1 (id integer)");
        exec("CREATE TABLE t_p2 (id integer)");
        exec("CREATE VIEW v_p1 AS SELECT id FROM t_p1");
        DBTableSelectParam nameOnly = new DBTableSelectParam(CATALOG, SCHEMA);
        nameOnly.setTableName("t_p1");
        List<TrinoTable> tables = client.selectTables(nameOnly);
        assertEquals(1, tables.size());
        assertEquals("t_p1", tables.getFirst().getName());
        DBTableSelectParam all = new DBTableSelectParam(CATALOG, SCHEMA);
        List<TrinoTable> allTables = client.selectTables(all);
        assertTrue(allTables.stream().anyMatch(t -> "t_p1".equals(t.getName())));
        assertTrue(allTables.stream().anyMatch(t -> "t_p2".equals(t.getName())));
        DBTableSelectParam mismatch = new DBTableSelectParam(CATALOG, SCHEMA);
        mismatch.setTableName("not_exists");
        assertTrue(client.selectTables(mismatch).isEmpty());

        DBViewSelectParam viewName = new DBViewSelectParam(CATALOG, SCHEMA, "v_p1");
        List<TrinoView> views = client.selectViews(viewName);
        assertEquals(1, views.size());
        assertEquals("v_p1", views.getFirst().getName());
        List<TrinoView> allViews = client.selectViews(new DBViewSelectParam(CATALOG, SCHEMA, null));
        assertTrue(allViews.stream().anyMatch(v -> "v_p1".equals(v.getName())));
        List<TrinoColumn> columns = client.selectColumns(new DBColumnSelectParam(CATALOG, SCHEMA, "t_p1"));
        assertEquals(1, columns.size());
        assertTrue(client.selectColumns(new DBColumnSelectParam(CATALOG, SCHEMA, "v_p1")).size() == 1);
    }
}
