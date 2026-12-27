package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;

/**
 * SQLite 客户端契约集成测试。
 *
 * <p>SQLite 无模式层级，库为 {@code main}（或附加库），因此三参契约的库参数承载作用域。
 * 覆盖表/视图/索引/触发器生命周期、外键父表模板、批量插入四参，以及本轮上提到
 * {@code DBClient} 的通用实现。</p>
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class SqliteClientContractIntegrationTest {

    private static final String DATABASE = "main";

    private static Path workDirectory;
    private static ShellSqliteClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        initializeDriver();
        workDirectory = Files.createTempDirectory("easyshell-sqlite-contract-");
        try {
            client = openClient(workDirectory.resolve("contract.db"));
        } catch (Throwable ex) {
            // 缺少 SQLite 驱动包或 JavaFX 运行环境时跳过，避免把环境缺失算作断言失败
            Assume.assumeNoException("SQLite client is not available", ex);
        }
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.close();
            }
        } finally {
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 表创建/查询/重命名/删除，及数量统计。
     */
    @Test
    public void tableLifecycle() {
        String tableName = "contract_table";
        client.createTable(table(tableName, "id", "name"));

        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, tableName)));
        assertTrue(client.selectTablesSimple(DATABASE, null).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).isEmpty());

        String ddl = client.showCreateTable(client.table(DATABASE, null, tableName));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));

        client.renameTable(new DBRenameParam(DATABASE, null, tableName, "contract_table_renamed"));
        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, "contract_table_renamed")));
        assertTrue(client.tableSize(DATABASE, null) >= 1);

        client.dropTable(client.table(DATABASE, null, "contract_table_renamed"));
        assertTrue(client.selectTable(client.tableParam(DATABASE, null, "contract_table_renamed")) == null);
    }

    /**
     * 视图创建/查询/列/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        client.createTable(table(tableName, "id", "name"));

        SQLiteView view = new SQLiteView("contract_view");
        view.setDbName(DATABASE);
        view.setDefinition("SELECT id, name FROM " + tableName);
        DBViewCreateParam<SQLiteView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view")));
        assertTrue(client.existView(client.view(DATABASE, null, "contract_view")));
        assertFalse(client.viewColumns(new DBColumnSelectParam(DATABASE, null, "contract_view")).isEmpty());
        assertTrue(client.viewSize(DATABASE, null) >= 1);

        client.dropView(client.selectView(new DBViewSelectParam(DATABASE, null, "contract_view")));
        assertFalse(client.existView(client.view(DATABASE, null, "contract_view")));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 索引与触发器：验证 DBClient 的 {@code dropIndex} / {@code existTrigger} 模板。
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "contract_index_base";
        client.createTable(table(tableName, "id", "name"));

        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX main.idx_contract_name ON " + tableName + " (name)"));
        assertTrue(client.existIndex(client.index(DATABASE, null, "idx_contract_name")));
        DBIndexSelectParam indexParam = new DBIndexSelectParam(DATABASE, null, "idx_contract_name");
        assertFalse(client.selectIndexes(indexParam).isEmpty());

        client.executeSqlSimple(DATABASE, null,
                "CREATE TRIGGER trg_contract AFTER INSERT ON " + tableName
                        + " BEGIN UPDATE " + tableName + " SET name = name WHERE id = NEW.id; END");
        assertTrue(client.existTrigger(client.trigger(DATABASE, null, "trg_contract")));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, tableName)).isEmpty());
        String triggerDdl = client.showCreateTrigger(client.trigger(DATABASE, null, "trg_contract"));
        assertTrue(triggerDdl, triggerDdl.toUpperCase(Locale.ROOT).contains("TRIGGER"));
        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(null); t.setName("trg_contract"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(client.trigger(DATABASE, null, "trg_contract")));

        // SQLite 的 DROP INDEX 只接受库限定的索引名，不能带 ON 表名
        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(DATABASE); t.setSchema(null); t.setName("idx_contract_name"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(client.index(DATABASE, null, "idx_contract_name")));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 外键父表（DBClient 模板）。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "contract_parent";
        String child = "contract_child";
        client.createTable(table(parent, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE " + child + " ("
                + "id INTEGER PRIMARY KEY,"
                + "parent_id INTEGER,"
                + "FOREIGN KEY (parent_id) REFERENCES " + parent + " (id))");

        List<String> parents = client.selectParentTables(client.table(DATABASE, null, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, null, child)).isEmpty());

        client.dropTable(client.table(DATABASE, null, child));
        client.dropTable(client.table(DATABASE, null, parent));
    }

    /**
     * 查询不存在的对象时必须返回 {@code null}，不能返回预建空对象，
     * 否则 {@code existXxx}、删除与克隆流程会把不存在的对象当成已存在。
     */
    @Test
    public void missingObjectsReturnNull() {
        assertTrue(client.selectTable(client.tableParam(DATABASE, null, "no_such_table")) == null);
        assertTrue(client.selectView(new DBViewSelectParam(DATABASE, null, "no_such_view")) == null);
        assertTrue(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "no_such_fn")) == null);

        assertFalse(client.existView(client.view(DATABASE, null, "no_such_view")));
        assertFalse(client.existIndex(client.index(DATABASE, null, "no_such_index")));
        assertFalse(client.existTrigger(client.trigger(DATABASE, null, "no_such_trigger")));
        assertFalse(client.selectIndexes(new DBIndexSelectParam(DATABASE, null, "no_such_index"))
                .stream().anyMatch(item -> "no_such_index".equalsIgnoreCase(item.getName())));
    }

    /**
     * 克隆表：结构、数据与索引都要跟随，且保留源表。
     */
    @Test
    public void cloneTableWithRecordsAndIndex() {
        String tableName = "contract_clone_src";
        String cloneName = "contract_clone_dst";
        client.createTable(table(tableName, "id", "name"));
        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX main.idx_contract_clone ON " + tableName + " (name)"));
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO " + tableName + " (id, name) VALUES (1, 'a'), (2, 'b')");

        String result = client.cloneTable(new DBCloneParam(DATABASE, null, tableName, cloneName, true));
        assertTrue("cloneTable returned " + result, cloneName.equalsIgnoreCase(result));
        assertNotNull(client.selectTable(client.tableParam(DATABASE, null, cloneName)));
        assertNotNull("source table must be kept", client.selectTable(client.tableParam(DATABASE, null, tableName)));

        String count = client.queryString(DATABASE, null, "SELECT COUNT(*) FROM " + cloneName);
        assertTrue(count, "2".equals(count));
        assertTrue("index should be cloned on the new table",
                client.selectIndexes(client.indexesParam(DATABASE, null, cloneName)).stream()
                        .anyMatch(item -> item.getName().toLowerCase(Locale.ROOT).startsWith("idx_contract_clone")));

        client.dropTable(client.table(DATABASE, null, cloneName));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 重命名被其他视图引用的视图后，依赖视图仍可查询。
     */
    @Test
    public void renameViewKeepsDependentViews() {
        String baseTable = "contract_rename_base";
        client.createTable(table(baseTable, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW v_contract_inner AS SELECT id, name FROM " + baseTable);
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW v_contract_outer AS SELECT id FROM v_contract_inner");

        client.renameView(new DBRenameParam(DATABASE, null, "v_contract_inner", "v_contract_inner_new"));
        assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, "v_contract_inner_new")));
        assertTrue(client.selectView(new DBViewSelectParam(DATABASE, null, "v_contract_inner")) == null);

        // 依赖视图被重建后仍应能查询
        assertNotNull(client.queryString(DATABASE, null, "SELECT COUNT(*) FROM v_contract_outer"));

        client.executeSqlSimple(DATABASE, null, "DROP VIEW v_contract_outer");
        client.executeSqlSimple(DATABASE, null, "DROP VIEW v_contract_inner_new");
        client.dropTable(client.table(DATABASE, null, baseTable));
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "contract_batch";
        client.createTable(table(tableName, "id", "name"));
        int result = client.insertBatch(DATABASE, null, List.of(
                "INSERT INTO " + tableName + " (id, name) VALUES (1, 'a')",
                "INSERT INTO " + tableName + " (id, name) VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = client.queryString(DATABASE, null, "SELECT COUNT(*) FROM " + tableName);
        assertTrue(count, "2".equals(count));
        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 函数（表函数视图 / 生成列）创建后必须能通过 dropFunction 删除。
     * <p>
     * SQLite 无服务端持久化函数：创建函数实际落成视图或生成列，
     * 因此删除入口要按种类分派，不能直接下发 {@code DROP FUNCTION}。
     */
    @Test
    public void functionLifecycleDropsKindSpecificObject() throws Exception {
        // 表函数视图 → 实际是视图
        SQLiteFunction function = new SQLiteFunction();
        function.setDbName(DATABASE);
        function.setKind(SQLiteFunction.KIND_TABLE_VIEW);
        function.setName("contract_fn_view");
        function.setDefinition("SELECT 1 AS n");
        DBFunctionCreateParam<SQLiteFunction> createParam = new DBFunctionCreateParam<>(DATABASE, null);
        createParam.setFunction(function);
        client.createFunction(createParam);
        assertNotNull(client.selectView(client.viewParam(DATABASE, null, "contract_fn_view")));

        client.dropFunction(function);
        assertTrue(client.selectView(client.viewParam(DATABASE, null, "contract_fn_view")) == null);

        // 生成列 → 实际是表字段
        String tableName = "contract_fn_table";
        client.createTable(table(tableName, "id", "name"));
        SQLiteFunction column = new SQLiteFunction();
        column.setDbName(DATABASE);
        column.setKind(SQLiteFunction.KIND_GENERATED_COLUMN);
        column.setName("gen_col");
        column.setTargetTable(tableName);
        column.setReturnType("INTEGER");
        column.setExpression("id * 2");
        DBFunctionCreateParam<SQLiteFunction> columnParam = new DBFunctionCreateParam<>(DATABASE, null);
        columnParam.setFunction(column);
        client.createFunction(columnParam);
        assertTrue(client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).stream()
                .anyMatch(item -> "gen_col".equalsIgnoreCase(item.getName())));

        client.dropFunction(column);
        assertTrue(client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).stream()
                .noneMatch(item -> "gen_col".equalsIgnoreCase(item.getName())));

        // 内置函数不可删除，必须明确拒绝而不是下发非法 SQL
        SQLiteFunction builtin = new SQLiteFunction();
        builtin.setName("abs");
        builtin.setKind(SQLiteFunction.KIND_BUILTIN);
        assertThrows(UnsupportedOperationException.class, () -> client.dropFunction(builtin));

        client.dropTable(client.table(DATABASE, null, tableName));
    }

    /**
     * 外键开关：与 MySQL/MariaDB 同名的会话级入口，SQLite 映射到 PRAGMA。
     */
    @Test
    public void foreignKeyChecksToggle() {
        client.setForeignKeyChecks(DATABASE, true);
        assertEquals("1", client.queryString(DATABASE, null, "PRAGMA foreign_keys"));
        client.setForeignKeyChecks(DATABASE, false);
        assertEquals("0", client.queryString(DATABASE, null, "PRAGMA foreign_keys"));
        // 恢复默认开启，避免影响后续用例
        client.setForeignKeyChecks(DATABASE, true);
    }

    /**
     * 获取表
     *
     * @param tableName 表名称
     * @param columnNames 列Names
     * @return 处理结果
     */
    private static DBTableCreateParam<SQLiteTable> table(String tableName, String... columnNames) {
        SQLiteTable table = new SQLiteTable(tableName);
        table.setDbName(DATABASE);
        List<SQLiteColumn> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            SQLiteColumn column = new SQLiteColumn(columnName);
            if ("id".equals(columnName)) {
                column.setType("INTEGER");
                column.setNullable(false);
                column.setPrimaryKey(true);
            } else {
                column.setType("TEXT");
            }
            columns.add(column);
        }
        DBTableCreateParam<SQLiteTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    /**
     * 打开客户端
     *
     * @param file 文件
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellSqliteClient openClient(Path file) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
        ShellSqliteClient shellClient = new ShellSqliteClient(connect);
        shellClient.start();
        return shellClient;
    }

    /**
     * 初始化Driver
     */
    private static void initializeDriver() {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
    }
}
