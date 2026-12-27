package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.data.sqlite.handler.ShellSqliteDataDumpHandler;
import cn.oyzh.easyshell.data.sqlite.handler.ShellSqliteDataExportHandler;
import cn.oyzh.easyshell.data.sqlite.handler.ShellSqliteDataImportHandler;
import cn.oyzh.easyshell.data.sqlite.handler.ShellSqliteDataRunSqlFileHandler;
import cn.oyzh.easyshell.data.sqlite.handler.ShellSqliteDataTransportHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryPromptItem;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryToken;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteCheck;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumnDefinitionParser;
import cn.oyzh.easyshell.sqlite.object.SQLiteForeignKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordFilter;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteColumnUtil;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBBetweenCondition;
import cn.oyzh.fx.db.condition.DBContainsCondition;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBEmptyCondition;
import cn.oyzh.fx.db.condition.DBGtEqCondition;
import cn.oyzh.fx.db.condition.DBInListCondition;
import cn.oyzh.fx.db.condition.DBNotContainsCondition;
import cn.oyzh.fx.db.condition.DBNotEmptyCondition;
import cn.oyzh.fx.db.condition.DBNotNullCondition;
import cn.oyzh.fx.db.condition.DBNullCondition;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;

/**
 * SQLite 设计器与数据管理核心测试。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class SQLiteDesignAndDataTest {

    static {
        // 单个测试类运行时不会经过应用启动流程，需手动初始化 JDBC Provider
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
    }

    private static final DBCondition CONTAINS = DBContainsCondition.of(DBDialect.SQLITE);
    private static final DBCondition NOT_CONTAINS = DBNotContainsCondition.of(DBDialect.SQLITE);
    private static final DBCondition NULL = DBNullCondition.of(DBDialect.SQLITE);
    private static final DBCondition NOT_NULL = DBNotNullCondition.of(DBDialect.SQLITE);
    private static final DBCondition EMPTY = DBEmptyCondition.of(DBDialect.SQLITE);
    private static final DBCondition NOT_EMPTY = DBNotEmptyCondition.of(DBDialect.SQLITE);
    private static final DBCondition IN = DBInListCondition.of(DBDialect.SQLITE);
    private static final DBCondition BETWEEN = DBBetweenCondition.of(DBDialect.SQLITE);
    private static final DBCondition GT_EQ = DBGtEqCondition.of(DBDialect.SQLITE);

    /**
     * 初始化列Fields
     */
    @BeforeClass
    public static void initColumnFields() {
        ShellSqliteColumnUtil.init();
    }

    /**
     * 测试Sqlite记录FilterConditions
     */
    @Test
    public void testSqliteRecordFilterConditions() {
        assertEquals("LIKE '%ab%'", CONTAINS.wrapCondition("name", "ab"));
        assertEquals("NOT LIKE '%ab%'", NOT_CONTAINS.wrapCondition("name", "ab"));
        assertEquals("IS NULL", NULL.wrapCondition("name", null));
        assertEquals("IS NOT NULL", NOT_NULL.wrapCondition("name", null));
        assertEquals("=''", EMPTY.wrapCondition("name", null));
        assertEquals("!=''", NOT_EMPTY.wrapCondition("name", null));
        assertEquals("IN ('a', 'b')", IN.wrapCondition("name", "a, b"));
        assertEquals("BETWEEN 1 AND 9", BETWEEN.wrapCondition("age", List.of(1, 9)));
    }

    /**
     * 测试查询索引SkipsInvalid视图
     *
     * @throws Throwable 异常
     */
    @Test
    public void testQueryIndexSkipsInvalidView() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-invalid-view-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE index_item (id INTEGER PRIMARY KEY, name TEXT)");
            client.executeSqlSimple(null, null, "CREATE TABLE T_COLLECT (id INTEGER PRIMARY KEY)");
            client.executeSqlSimple(null, null, "CREATE VIEW broken_view AS SELECT * FROM T_COLLECT");
            client.executeSqlSimple(null, null, "PRAGMA legacy_alter_table=ON");
            client.executeSqlSimple(null, null, "ALTER TABLE T_COLLECT RENAME TO renamed_collect");

            ShellSqliteQueryUtil.refreshIndex(client);
            this.awaitQueryIndex(() -> ShellSqliteQueryUtil.getTables(client.iid()).contains("index_item")
                    && ShellSqliteQueryUtil.getTables(client.iid()).contains("renamed_collect")
                    && ShellSqliteQueryUtil.getViews(client.iid()).contains("broken_view"));

            assertTrue(ShellSqliteQueryUtil.getTables(client.iid()).contains("index_item"));
            assertTrue(ShellSqliteQueryUtil.getTables(client.iid()).contains("renamed_collect"));
            assertTrue(ShellSqliteQueryUtil.getViews(client.iid()).contains("broken_view"));
        } finally {
            client.close();
        }
    }

    /**
     * 首次补全激活索引时表应进入补全索引
     *
     * @throws Throwable 异常
     */
    @Test
    public void testQueryIndexActivatesOnFirstPrompt() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-activate-index-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE activation_item (id INTEGER PRIMARY KEY, name TEXT)");

            ShellSqliteQueryUtil.activateIndex(client);
            this.awaitQueryIndex(() -> ShellSqliteQueryUtil.getTables(client.iid()).contains("activation_item"));

            assertTrue(ShellSqliteQueryUtil.getTables(client.iid()).contains("activation_item"));
        } finally {
            client.close();
        }
    }

    /**
     * 测试Sqlite查询PromptAnalysis
     *
     * @throws Throwable 异常
     */
    @Test
    public void testSqliteQueryPromptAnalysis() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-query-prompt-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE prompt_item (id INTEGER PRIMARY KEY, name TEXT)");
            client.executeSqlSimple(null, null, "CREATE VIEW prompt_view AS SELECT id, name FROM prompt_item");

            ShellSqliteQueryUtil.refreshIndex(client);
            this.awaitQueryIndex(() -> ShellSqliteQueryUtil.getDatabases(client.iid()).contains("main")
                    && ShellSqliteQueryUtil.getTables(client.iid()).contains("prompt_item")
                    && ShellSqliteQueryUtil.getViews(client.iid()).contains("prompt_view"));

            assertTrue(ShellSqliteQueryUtil.getDatabases(client.iid()).contains("main"));

            String sql = "SELECT * FROM prompt_";
            ShellSqliteQueryToken token = this.analyzer(client)
                    .currentToken(sql, sql.length());
            assertNotNull(token);
            assertEquals(Character.valueOf(' '), token.getToken());
            assertEquals("prompt_", token.getContent());

            List<ShellSqliteQueryPromptItem> prompts = this.analyzer(client)
                    .initPrompts(token, 0.5f);
            ShellSqliteQueryPromptItem tablePrompt = prompts.stream()
                    .filter(item -> item.isTableType() && "prompt_item".equals(item.getContent()))
                    .findFirst().orElse(null);
            ShellSqliteQueryPromptItem viewPrompt = prompts.stream()
                    .filter(item -> item.isViewType() && "prompt_view".equals(item.getContent()))
                    .findFirst().orElse(null);
            assertNotNull(tablePrompt);
            assertNotNull(viewPrompt);
            assertEquals("main", tablePrompt.getExtContent());
            assertEquals("main", viewPrompt.getExtContent());

            String databaseSql = "SELECT * FROM ma";
            ShellSqliteQueryToken databaseToken = this.analyzer(client)
                    .currentToken(databaseSql, databaseSql.length());
            List<ShellSqliteQueryPromptItem> databasePrompts = this.analyzer(client)
                    .initPrompts(databaseToken, 0.5f);
            assertTrue(databasePrompts.stream()
                    .anyMatch(item -> item.isDatabaseType() && "main".equals(item.getContent())));

            String columnSql = "name";
            ShellSqliteQueryToken columnToken = this.analyzer(client)
                    .currentToken(columnSql, columnSql.length());
            List<ShellSqliteQueryPromptItem> columnPrompts = this.analyzer(client)
                    .initPrompts(columnToken, 0.5f);
            assertTrue(columnPrompts.stream().noneMatch(item -> "name".equals(item.getContent())));

            String keywordSql = "SEL";
            ShellSqliteQueryToken keywordToken = this.analyzer(client)
                    .currentToken(keywordSql, keywordSql.length());
            List<ShellSqliteQueryPromptItem> keywordPrompts = this.analyzer(client)
                    .initPrompts(keywordToken, 0.5f);
            assertTrue(keywordPrompts.stream()
                    .anyMatch(item -> item.isKeywordType() && "SELECT".equals(item.getContent())));
            assertTrue(keywordPrompts.stream().noneMatch(item -> item.isTableType()
                    || item.isViewType() || item.isDatabaseType()));
        } finally {
            client.close();
        }
    }

    /**
     * 测试重命名表Broken视图
     *
     * @throws Throwable 异常
     */
    @Test
    public void testRenameTableWithBrokenView() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-rename-broken-view-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE T_COLLECT (id INTEGER PRIMARY KEY, name TEXT)");
            client.executeSqlSimple(null, null, "CREATE VIEW func5 AS SELECT * FROM T_COLLECT");
            client.executeSqlSimple(null, null, "CREATE TRIGGER trg_func5 INSTEAD OF INSERT ON func5 BEGIN SELECT 1; END");
            client.executeSqlSimple(null, null, "PRAGMA legacy_alter_table=ON");
            client.executeSqlSimple(null, null, "ALTER TABLE T_COLLECT RENAME TO T_COLLECT_OLD");
            client.executeSqlSimple(null, null, "PRAGMA legacy_alter_table=OFF");
            client.executeSqlSimple(null, null, "CREATE TABLE T_FILE_COLLECT (id INTEGER PRIMARY KEY)");

            client.renameTable(new DBRenameParam(null, null, "T_FILE_COLLECT", "T_FILE_COLLECT1"));

            assertNotNull(client.selectTable(client.tableParam(null, null, "T_FILE_COLLECT1")));
            assertNull(client.selectTable(client.tableParam(null, null, "T_FILE_COLLECT")));
            assertNotNull(client.showCreate("func5"));
            assertTrue(client.selectTriggers(DBTriggerSelectParam.of("main", null, null)).stream()
                    .anyMatch(item -> "trg_func5".equals(item.getName())));
        } finally {
            client.close();
        }
    }

    /**
     * 测试重命名表时库中存在失效触发器（NEW 引用了不存在的字段）。
     */
    @Test
    public void testRenameTableWithBrokenTrigger() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-rename-broken-trigger-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE source_table (name TEXT)");
            client.executeSqlSimple(null, null, "CREATE TABLE trigger_log (value INTEGER)");
            client.executeSqlSimple(null, null, "CREATE TRIGGER trg_broken AFTER UPDATE ON source_table "
                    + "BEGIN INSERT INTO trigger_log(value) VALUES(NEW.id); END");
            client.executeSqlSimple(null, null, "CREATE TABLE table_to_rename (id INTEGER PRIMARY KEY)");

            client.renameTable(new DBRenameParam(null, null, "table_to_rename", "table_renamed"));

            assertNotNull(client.selectTable(client.tableParam(null, null, "table_renamed")));
            assertNull(client.selectTable(client.tableParam(null, null, "table_to_rename")));
            List<SQLiteTrigger> triggers = client.selectTriggers(DBTriggerSelectParam.of("main", null, null));
            assertTrue(triggers.stream().anyMatch(item -> "trg_broken".equals(item.getName())
                    && item.getCreateDefinition().contains("NEW.id")));
        } finally {
            client.close();
        }
    }

    /**
     * 测试重命名表时失效触发器挂载在被重命名表上，恢复时需改写表引用。
     */
    @Test
    public void testRenameTableWithBrokenTriggerOnRenamedTable() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-rename-broken-trigger-on-table-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE table_to_rename (name TEXT)");
            client.executeSqlSimple(null, null, "CREATE TABLE trigger_log (value INTEGER)");
            client.executeSqlSimple(null, null, "CREATE TRIGGER trg_broken AFTER UPDATE ON table_to_rename "
                    + "BEGIN INSERT INTO trigger_log(value) VALUES(NEW.id); END");

            client.renameTable(new DBRenameParam(null, null, "table_to_rename", "table_renamed"));

            assertNotNull(client.selectTable(client.tableParam(null, null, "table_renamed")));
            assertNull(client.selectTable(client.tableParam(null, null, "table_to_rename")));
            List<SQLiteTrigger> triggers = client.selectTriggers(DBTriggerSelectParam.of("main", null, null));
            assertEquals(1, triggers.size());
            SQLiteTrigger trigger = triggers.get(0);
            assertEquals("table_renamed", trigger.getTableName());
            assertTrue(trigger.getCreateDefinition().contains("table_renamed"));
            assertTrue(trigger.getCreateDefinition().contains("NEW.id"));
        } finally {
            client.close();
        }
    }

    /**
     * 测试修改表时库中存在失效触发器（NEW 引用了不存在的字段）。
     */
    @Test
    public void testUpdateTableWithBrokenTrigger() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-update-broken-trigger-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE source_table (name TEXT)");
            client.executeSqlSimple(null, null, "CREATE TABLE trigger_log (value INTEGER)");
            client.executeSqlSimple(null, null, "CREATE TRIGGER trg_broken AFTER UPDATE ON source_table "
                    + "BEGIN INSERT INTO trigger_log(value) VALUES(NEW.id); END");
            client.executeSqlSimple(null, null, "CREATE TABLE table_to_edit (id INTEGER PRIMARY KEY, name TEXT)");
            client.executeSqlSimple(null, null, "INSERT INTO table_to_edit (id, name) VALUES (1, 'a')");

            SQLiteTable table = client.selectTable(client.tableParam(null, null, "table_to_edit"));
            List<SQLiteColumn> columns = new ArrayList<>(client.selectColumns(
                    new DBColumnSelectParam(null, null, "table_to_edit")));
            columns.add(this.column("note", "TEXT", false, false, false));
            table.setColumns(columns);
            client.updateTable(null, null, "table_to_edit", table,
                    List.of(), List.of(), List.of(), List.of());

            assertTrue(client.selectColumns(new DBColumnSelectParam(null, null, "table_to_edit")).stream()
                    .anyMatch(column -> "note".equals(column.getName())));
            List<SQLiteTrigger> triggers = client.selectTriggers(DBTriggerSelectParam.of("main", null, null));
            assertTrue(triggers.stream().anyMatch(item -> "trg_broken".equals(item.getName())
                    && item.getCreateDefinition().contains("NEW.id")));
        } finally {
            client.close();
        }
    }

    /**
     * 测试字段改名后立即删除：拷贝列表需与建表定义同步过滤删除列。
     */
    @Test
    public void testUpdateTableWithRenamedThenDeletedColumn() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-update-renamed-deleted-column-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE t (id INTEGER PRIMARY KEY, old_name TEXT, keep TEXT)");
            client.executeSqlSimple(null, null, "INSERT INTO t (id, old_name, keep) VALUES (1, 'a', 'b')");

            SQLiteTable table = client.selectTable(client.tableParam(null, null, "t"));
            List<SQLiteColumn> columns = new ArrayList<>(client.selectColumns(
                    new DBColumnSelectParam(null, null, "t")));
            SQLiteColumn renamedThenDeleted = columns.stream()
                    .filter(column -> "old_name".equals(column.getName()))
                    .findFirst().orElseThrow();
            renamedThenDeleted.setName("new_name");
            renamedThenDeleted.setDeleted(true);
            table.setColumns(columns);

            client.updateTable(null, null, "t", table,
                    List.of(), List.of(), List.of(), List.of());

            List<SQLiteColumn> saved = client.selectColumns(new DBColumnSelectParam(null, null, "t"));
            assertTrue(saved.stream().noneMatch(column -> "old_name".equals(column.getName())
                    || "new_name".equals(column.getName())));
            assertTrue(saved.stream().anyMatch(column -> "keep".equals(column.getName())));
            assertEquals("b", client.queryString(null, null, "SELECT keep FROM t WHERE id = 1"));
        } finally {
            client.close();
        }
    }

    /**
     * 测试DesignBroken视图
     *
     * @throws Throwable 异常
     */
    @Test
    public void testDesignBrokenView() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-design-broken-view-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE view_source (id INTEGER PRIMARY KEY, name TEXT)");
            client.executeSqlSimple(null, null, "CREATE VIEW broken_view AS SELECT * FROM missing_view_source");

            SQLiteView view = client.selectView(client.viewParam(null, null, "broken_view"));

            assertNotNull(view);
            assertEquals("SELECT * FROM missing_view_source", view.getDefinition());
            assertNull(view.getColumns());

            view.setDefinition("SELECT id, name FROM view_source");
            client.saveView(null, null, "broken_view", view);

            assertEquals(2, client.selectColumns(new DBColumnSelectParam(null, null, "broken_view")).size());
            assertTrue(client.showCreate("broken_view").contains("view_source"));
        } finally {
            client.close();
        }
    }

    /**
     * 测试Sqlite记录FilterIntegration
     *
     * @throws Throwable 异常
     */
    @Test
    public void testSqliteRecordFilterIntegration() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-filter-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE filter_item ("
                    + "id INTEGER PRIMARY KEY, name TEXT, age INTEGER, note TEXT)");
            client.executeSqlSimple(null, null, "INSERT INTO filter_item (name, age, note) VALUES "
                    + "('Alice', 30, 'red'), ('Bob', 20, NULL), ('Carol', 40, ''), "
                    + "('Dave', 25, 'blue'), ('Eve', 35, NULL)");
            List<SQLiteColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "filter_item"));

            SQLiteRecordFilter contains = this.filter(columns, "name",
                    CONTAINS, "a", "AND");
            assertTrue(DBUtil.buildCondition(List.of(contains))
                    .contains("LIKE '%a%'"));
            assertEquals(3, client.selectRowCount("filter_item",
                    DBUtil.buildCondition(List.of(contains))));

            SQLiteRecordFilter isNull = this.filter(columns, "note",
                    NULL, null, "AND");
            assertEquals(2, client.selectRowCount("filter_item",
                    DBUtil.buildCondition(List.of(isNull))));

            SQLiteRecordFilter inList = this.filter(columns, "name",
                    IN, "Alice, Carol", "AND");
            assertEquals(2, client.selectRowCount("filter_item",
                    DBUtil.buildCondition(List.of(inList))));

            SQLiteRecordFilter between = this.filter(columns, "age",
                    BETWEEN, List.of(20, 30), "AND");
            assertEquals(3, client.selectRowCount("filter_item",
                    DBUtil.buildCondition(List.of(between))));
            assertEquals(2, client.selectRecords(null, null, "filter_item", columns, 1, 2,
                    DBUtil.buildCondition(List.of(between))).size());

            SQLiteRecordFilter blank = this.filter(columns, "name",
                    CONTAINS, null, "AND");
            String blankCondition = DBUtil.buildCondition(List.of(blank, contains));
            assertFalse(blankCondition.startsWith("AND"));
            assertFalse(blankCondition.endsWith("AND"));
            assertEquals(3, client.selectRowCount("filter_item", blankCondition));

            SQLiteRecordFilter older = this.filter(columns, "age",
                    GT_EQ, 30, "OR");
            SQLiteRecordFilter nullNote = this.filter(columns, "note",
                    NULL, null, "AND");
            String mixedCondition = DBUtil.buildCondition(List.of(older, nullNote));
            assertTrue(mixedCondition.contains(">= 30 OR"));
            assertTrue(mixedCondition.contains("IS NULL"));
            assertEquals(4, client.selectRowCount("filter_item", mixedCondition));
        } finally {
            client.close();
        }
    }

    /**
     * 测试DesignerDdl视图Function表Rebuild
     *
     * @throws Throwable 异常
     */
    @Test
    public void testDesignerDdlViewFunctionAndTableRebuild() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-design-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            SQLiteColumn id = this.column("id", "INTEGER", true, false, true);
            SQLiteColumn name = this.column("name", "TEXT", false, true, false);
            SQLiteColumn price = this.column("price", "REAL", false, false, false);
            SQLiteColumn quantity = this.column("quantity", "INTEGER", false, false, false);
            SQLiteColumn amount = this.column("amount", "REAL", false, false, false);
            amount.setGeneratedExpression("price * quantity");
            amount.setGeneratedStorage("STORED");
            SQLiteTable table = new SQLiteTable();
            table.setName("person");
            table.setColumns(List.of(id, name, price, quantity, amount));
            table.setConstraints("CHECK (price >= 0)");
            DBTableCreateParam<SQLiteTable> createParam = new DBTableCreateParam<>(table);
            createParam.setColumns(new DBColumns<>(table.getColumns()));
            client.createTable(createParam);
            client.executeSqlSimple(null, null, "INSERT INTO person (name, price, quantity) VALUES ('Ada', 2, 3)");

            SQLiteColumn note = this.column("note", "TEXT", false, false, false);
            table.setColumns(new ArrayList<>(List.of(id, name, price, quantity, amount, note)));
            client.updateTable(null, null, "person", table);
            assertEquals(1, client.selectRowCount("person"));
            assertNotNull(client.selectColumns(new DBColumnSelectParam(null, null, "person")).stream()
                    .filter(column -> "amount".equals(column.getName())).findFirst().orElse(null));

            SQLiteView view = new SQLiteView();
            view.setName("person_view");
            view.setDefinition("SELECT name, amount FROM person");
            client.saveView(null, null, null, view);
            assertNotNull(client.selectView(client.viewParam(null, null, "person_view")));

            SQLiteView dependent = new SQLiteView();
            dependent.setName("person_view_dependent");
            dependent.setDefinition("SELECT * FROM person_view");
            client.saveView(null, null, null, dependent);
            client.executeSqlSimple(null, null, "CREATE TRIGGER person_dependent_insert INSTEAD OF INSERT ON "
                    + "person_view_dependent BEGIN SELECT NEW.name; END");
            SQLiteView renamed = new SQLiteView();
            renamed.setName("person_renamed");
            renamed.setDefinition("SELECT name, amount FROM person");
            client.saveView(null, null, "person_view", renamed);
            assertNotNull(client.selectView(client.viewParam(null, null, "person_renamed")));
            assertTrue(client.showCreate("person_view_dependent").contains("person_renamed"));
            assertTrue(client.showCreate("person_dependent_insert").contains("ON person_view_dependent"));

            SQLiteFunction function = new SQLiteFunction();
            function.setKind(SQLiteFunction.KIND_TABLE_VIEW);
            function.setName("person_function");
            function.setDefinition("SELECT name FROM person");
            client.saveFunction(null, null, null, function);
            assertNotNull(client.selectView(client.viewParam(null, null, "person_function")));

            function.setKind(SQLiteFunction.KIND_GENERATED_COLUMN);
            function.setName("discount");
            function.setTargetTable("person");
            function.setReturnType("REAL");
            function.setExpression("price * 0.9");
            client.saveFunction(null, null, null, function);
            assertTrue(client.selectColumns(new DBColumnSelectParam(null, null, "person")).stream()
                    .anyMatch(column -> "discount".equals(column.getName())));

            // SQL 表达式函数：用户输入完整 SELECT 查询时不应再套一层 SELECT（SELECT SELECT 语法错误）
            SQLiteFunction queryFunction = new SQLiteFunction();
            queryFunction.setKind(SQLiteFunction.KIND_SQL_EXPRESSION);
            queryFunction.setName("expr_query");
            queryFunction.setExpression("SELECT * FROM person");
            client.saveFunction(null, null, null, queryFunction);

            // 表达式片段仍按 SELECT ... AS name 验证
            SQLiteFunction exprFunction = new SQLiteFunction();
            exprFunction.setKind(SQLiteFunction.KIND_SQL_EXPRESSION);
            exprFunction.setName("expr_scalar");
            exprFunction.setExpression("2 * 3");
            client.saveFunction(null, null, null, exprFunction);
        } finally {
            client.close();
        }
    }

    /**
     * 测试Function保存RejectsInvalid数据
     */
    @Test
    public void testFunctionSaveRejectsInvalidData() {
        SQLiteFunction function = new SQLiteFunction();
        function.setName("bad");
        function.setKind(SQLiteFunction.KIND_GENERATED_COLUMN);
        try {
            SQLiteFunction.validate(function);
            fail("Generated column must require a table");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("target table"));
        }
    }

    /**
     * 测试视图DefinitionParsing
     */
    @Test
    public void testViewDefinitionParsing() {
        assertEquals("SELECT 'as' AS value",
                SQLiteViewCreateSqlGenerator.viewDefinition("CREATE VIEW \"as\" AS SELECT 'as' AS value;"));
        assertEquals("SELECT 1", SQLiteViewCreateSqlGenerator.viewDefinition("SELECT 1"));
        assertNull(SQLiteViewCreateSqlGenerator.viewDefinition(null));
        assertEquals("a\"b", SQLiteGeneratorUtil.unquote("\"a\"\"b\""));
        assertEquals("a`b", SQLiteGeneratorUtil.unquote("`a``b`"));
        assertEquals("a b", SQLiteGeneratorUtil.unquote("[a b]"));

        SQLiteColumn parsed = SQLiteColumnDefinitionParser.parseColumn(
                "\"amount due\" DOUBLE PRECISION NOT NULL DEFAULT 0 CHECK (\"amount due\" >= 0)");
        assertEquals("amount due", parsed.getName());
        assertEquals("DOUBLE PRECISION", parsed.getType());
        assertFalse(parsed.isNullable());
        assertEquals("0", parsed.getDefaultValue());
        assertEquals("\"amount due\" >= 0", parsed.getCheck());

        SQLiteColumn typeless = SQLiteColumnDefinitionParser.parseColumn("\"plain\" PRIMARY KEY");
        assertEquals("plain", typeless.getName());
        assertEquals("", typeless.getType());
        assertTrue(SQLiteColumnDefinitionParser.isTableConstraint("PRIMARY KEY (left, right)"));
        assertTrue(SQLiteColumnDefinitionParser.isTableConstraint("CONSTRAINT fk FOREIGN KEY (id) REFERENCES parent(id)"));
        assertFalse(SQLiteColumnDefinitionParser.isTableConstraint("\"name\" TEXT UNIQUE"));
    }

    /**
     * 测试SQLGeneratorValidatesGeneratedAutoIncrementColumns
     */
    @Test
    public void testSqlGeneratorValidatesGeneratedAndAutoIncrementColumns() {
        SQLiteColumn generated = this.column("value", "INTEGER", false, false, false);
        generated.setGenerated(true);
        generated.setGeneratedExpression("1");
        generated.setUnique(true);
        try {
            SQLiteTableCreateSqlGenerator.createTable("invalid_generated", List.of(generated), null, false, false);
            fail("Generated column cannot be unique");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Generated column"));
        }

        SQLiteColumn autoIncrement = this.column("id", "TEXT", true, false, true);
        try {
            SQLiteTableCreateSqlGenerator.createTable("invalid_autoincrement", List.of(autoIncrement), null, false, false);
            fail("AUTOINCREMENT requires INTEGER");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("INTEGER PRIMARY KEY"));
        }

        SQLiteColumn sized = this.column("name", "TEXT", false, false, false);
        sized.setSize(120);
        String sql = SQLiteTableCreateSqlGenerator.createTable("sized", List.of(sized), null, false, false);
        assertTrue(sql.contains("\"name\" TEXT(120)"));
    }

    /**
     * 测试CompositePrimary键WithoutRowidValidation
     */
    @Test
    public void testCompositePrimaryKeyAndWithoutRowidValidation() {
        SQLiteColumn left = this.column("left", "TEXT", true, true, false);
        SQLiteColumn right = this.column("right", "TEXT", true, true, false);
        SQLiteTable table = new SQLiteTable();
        table.setName("composite");
        table.setColumns(List.of(left, right));
        table.setConstraints("PRIMARY KEY (left, right)");
        String sql = SQLiteTableCreateSqlGenerator.createTable("composite", table.getColumns(),
                table.getConstraints(), false, false);
        assertEquals(sql.indexOf("PRIMARY KEY"), sql.lastIndexOf("PRIMARY KEY"));

        try {
            SQLiteTableCreateSqlGenerator.createTable("invalid", List.of(left, right), null, false, false);
            fail("Multiple column-level primary keys must fail");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("table constraint"));
        }

        SQLiteColumn id = this.column("id", "INTEGER", true, false, true);
        try {
            SQLiteTableCreateSqlGenerator.createTable("invalid", List.of(id), null, true, false);
            fail("WITHOUT ROWID AUTOINCREMENT must fail");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("WITHOUT ROWID"));
        }
    }

    /**
     * 测试Definition控件Normalization
     */
    @Test
    public void testDefinitionControlNormalization() {
        SQLiteIndex index = new SQLiteIndex();
        index.setName("new_index");
        index.setTableName("old_table");
        index.setDefinition("CREATE INDEX old_index ON old_table(name)");
        String indexSql = index.normalizedDefinition("old_table", "new_table");
        assertTrue(indexSql.contains("CREATE INDEX \"new_index\" ON new_table(name)"));

        SQLiteTrigger trigger = new SQLiteTrigger();
        trigger.setName("new_trigger");
        trigger.setTableName("old_table");
        trigger.setDefinition("CREATE TRIGGER old_trigger AFTER INSERT ON old_table BEGIN SELECT 1; END");
        String triggerSql = trigger.normalizedDefinition("old_table", "new_table");
        assertTrue(triggerSql.startsWith("CREATE TRIGGER \"new_trigger\" AFTER INSERT ON \"new_table\""));
    }

    /**
     * 测试Foreign键表CheckParsing
     */
    @Test
    public void testForeignKeyAndTableCheckParsing() {
        String ddl = "CREATE TABLE child ("
                + "id INTEGER PRIMARY KEY, parent_id INTEGER, amount REAL CHECK (amount > 0), "
                + "CONSTRAINT fk_parent FOREIGN KEY (parent_id) REFERENCES parent(id) "
                + "ON DELETE CASCADE ON UPDATE SET NULL, "
                + "CONSTRAINT chk_amount CHECK (amount >= 0), "
                + "UNIQUE (parent_id, amount))";
        List<SQLiteForeignKey> foreignKeys = SQLiteColumnDefinitionParser.foreignKeys(ddl);
        assertEquals(1, foreignKeys.size());
        SQLiteForeignKey foreignKey = foreignKeys.getFirst();
        assertEquals("fk_parent", foreignKey.getName());
        assertEquals(List.of("parent_id"), foreignKey.getColumns());
        assertEquals("parent", foreignKey.getReferencedTable());
        assertEquals(List.of("id"), foreignKey.getReferencedColumns());
        assertEquals("CASCADE", foreignKey.getDeletePolicy());
        assertEquals("SET NULL", foreignKey.getUpdatePolicy());
        assertTrue(foreignKey.toConstraintSql().contains("FOREIGN KEY (\"parent_id\") REFERENCES \"parent\" (\"id\")"));

        List<SQLiteCheck> checks = SQLiteColumnDefinitionParser.checks(ddl);
        assertEquals(1, checks.size());
        assertEquals("chk_amount", checks.getFirst().getName());
        assertEquals("amount >= 0", checks.getFirst().getClause());
        assertTrue(checks.getFirst().toConstraintSql().contains("CONSTRAINT \"chk_amount\" CHECK (amount >= 0)"));

        String base = SQLiteColumnDefinitionParser.baseTableConstraints(ddl);
        assertTrue(base.contains("UNIQUE (parent_id, amount)"));
        assertFalse(base.contains("FOREIGN KEY"));
        assertFalse(base.contains("CHECK (amount >= 0)"));

        // 未显式声明 ON DELETE/ON UPDATE 时按 SQLite 默认策略 NO ACTION 回填，避免设计页回显首项 CASCADE
        List<SQLiteForeignKey> defaultKeys = SQLiteColumnDefinitionParser.foreignKeys(
                "CREATE TABLE child2 (id INTEGER PRIMARY KEY, parent_id INTEGER, "
                        + "FOREIGN KEY (parent_id) REFERENCES parent(id))");
        assertEquals(1, defaultKeys.size());
        assertEquals("NO ACTION", defaultKeys.getFirst().getDeletePolicy());
        assertEquals("NO ACTION", defaultKeys.getFirst().getUpdatePolicy());
    }

    /**
     * 测试Foreign键CheckConstraintCreation
     *
     * @throws Throwable 异常
     */
    @Test
    public void testForeignKeyAndCheckConstraintCreation() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-fk-check-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE parent (id INTEGER PRIMARY KEY)");
            List<SQLiteColumn> columns = List.of(
                    this.column("id", "INTEGER", true, false, true),
                    this.column("parent_id", "INTEGER", false, false, false),
                    this.column("amount", "REAL", false, false, false));
            SQLiteForeignKey foreignKey = new SQLiteForeignKey();
            foreignKey.setName("fk_child_parent");
            foreignKey.setColumns(List.of("parent_id"));
            foreignKey.setReferencedTable("parent");
            foreignKey.setReferencedColumns(List.of("id"));
            foreignKey.setDeletePolicy("CASCADE");
            SQLiteCheck check = new SQLiteCheck();
            check.setName("chk_amount");
            check.setClause("amount >= 0");
            String constraints = foreignKey.toConstraintSql() + ",\n" + check.toConstraintSql()
                    + ",\nUNIQUE (parent_id, amount)";
            client.executeSqlSimple(null, null, SQLiteTableCreateSqlGenerator.createTable("child", columns, constraints, false, false));
            String ddl = client.showCreate("child");
            assertEquals(1, SQLiteColumnDefinitionParser.foreignKeys(ddl).size());
            assertEquals(1, SQLiteColumnDefinitionParser.checks(ddl).size());
            assertTrue(ddl.contains("FOREIGN KEY (\"parent_id\") REFERENCES \"parent\" (\"id\") ON DELETE CASCADE"));
            assertTrue(ddl.contains("CONSTRAINT \"chk_amount\" CHECK (amount >= 0)"));
        } finally {
            client.close();
        }
    }

    /**
     * 测试重命名列RewritesCheckCopies数据
     *
     * @throws Throwable 异常
     */
    @Test
    public void testRenameColumnRewritesCheckAndCopiesData() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-rename-check-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE \"aa\" ("
                    + "\"id\" INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "\"age\" TEXT CHECK (age > 5))");
            client.executeSqlSimple(null, null, "INSERT INTO \"aa\" (\"age\") VALUES ('6')");

            SQLiteTable table = client.selectTable(client.tableParam(null, null, "aa"));
            List<SQLiteColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "aa"));
            SQLiteColumn renamed = columns.stream()
                    .filter(column -> "age".equalsIgnoreCase(column.getName()))
                    .findFirst()
                    .orElseThrow();
            renamed.setName("aget");
            renamed.setCheck("age > 5");
            table.setColumns(columns);
            table.setConstraints("CHECK (age > 5)");

            client.updateTable(null, null, "aa", table);

            String ddl = client.showCreate("aa");
            assertTrue(ddl.contains("\"aget\" TEXT CHECK (\"aget\" > 5)"));
            List<SQLiteColumn> savedColumns = client.selectColumns(new DBColumnSelectParam(null, null, "aa"));
            assertEquals("6", String.valueOf(client.selectRecords(null, null, "aa", savedColumns, 0, 10)
                    .getFirst().get("aget")));
        } finally {
            client.close();
        }
    }

    /**
     * 测试表RebuildDisablesForeignKeysBeforeCopying
     *
     * @throws Throwable 异常
     */
    @Test
    public void testTableRebuildDisablesForeignKeysBeforeCopying() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-fk-rebuild-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "PRAGMA foreign_keys=ON");
            client.executeSqlSimple(null, null, "CREATE TABLE t2 (id INTEGER PRIMARY KEY)");
            client.executeSqlSimple(null, null, "CREATE TABLE test2 ("
                    + "t2_id INTEGER, a TEXT, id INTEGER PRIMARY KEY)");
            client.executeSqlSimple(null, null, "INSERT INTO test2 (t2_id, a, id) VALUES (1, 'value', 1)");

            SQLiteTable table = client.selectTable(client.tableParam(null, null, "test2"));
            table.setColumns(client.selectColumns(new DBColumnSelectParam(null, null, "test2")));
            SQLiteForeignKey foreignKey = new SQLiteForeignKey();
            foreignKey.setName("fk_test2_t2");
            foreignKey.setColumns(List.of("t2_id", "a"));
            foreignKey.setReferencedTable("t2");
            foreignKey.setReferencedColumns(List.of("id", "a"));
            table.setConstraints(foreignKey.toConstraintSql());

            client.updateTable(null, null, "test2", table);

            List<SQLiteColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "test2"));
            assertEquals("value", String.valueOf(client.selectRecords(null, null, "test2", columns, 0, 10)
                    .getFirst().get("a")));
        } finally {
            client.close();
        }
    }

    /**
     * 测试SchemaManagerRestoresForeignKeys状态
     *
     * @throws Throwable 异常
     */
    @Test
    public void testSchemaManagerRestoresForeignKeysState() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-pragma-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file, false);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE item (id INTEGER PRIMARY KEY)");
            SQLiteView view = new SQLiteView();
            view.setName("item_view");
            view.setDefinition("SELECT id FROM item");
            client.saveView(null, null, null, view);
            assertFalse(client.database(client.defaultDatabaseName()).isForeignKeys());
        } finally {
            client.close();
        }
    }

    /**
     * 测试SQLExportSkipsGeneratedColumns
     *
     * @throws Throwable 异常
     */
    @Test
    public void testSqlExportSkipsGeneratedColumns() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-generated-export-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE generated (id INTEGER PRIMARY KEY, price REAL, "
                    + "amount REAL GENERATED ALWAYS AS (price * 2) VIRTUAL)");
            client.executeSqlSimple(null, null, "INSERT INTO generated (price) VALUES (3)");
            Path directory = Files.createTempDirectory("easyshell-sqlite-generated-output-");
            ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
            exportTable.setName("generated");
            List<SQLiteColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "generated"));
            exportTable.columns(columns);
            exportTable.setRecords(List.of(SQLiteRecord.of(columns, Map.of("id", 1, "price", 3.0, "amount", 6.0))));
            exportTable.setFilePath(directory.resolve("generated.sql").toString());
            ShellSqliteDataExportHandler exportHandler = new ShellSqliteDataExportHandler(client, "main");
            exportHandler.setFileType("sql");
            exportHandler.setTables(List.of(exportTable));
            exportHandler.doAction();
            String sql = Files.readString(directory.resolve("generated.sql"));
            assertTrue(sql.contains("INSERT INTO"));
            assertFalse(sql.contains("amount"));
        } finally {
            client.close();
        }
    }

    /**
     * 测试ExportImportDumpRunSQL文件
     *
     * @throws Throwable 异常
     */
    @Test
    public void testExportImportDumpAndRunSqlFile() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-data-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE item (id INTEGER PRIMARY KEY, name TEXT NOT NULL)");
            client.executeSqlSimple(null, null, "CREATE INDEX idx_item_name ON item(name)");
            client.executeSqlSimple(null, null, "CREATE VIEW item_view AS SELECT id, name FROM item");
            client.executeSqlSimple(null, null, "CREATE TRIGGER item_view_insert INSTEAD OF INSERT ON item_view "
                    + "BEGIN INSERT INTO item(name) VALUES (NEW.name); END");
            client.executeSqlSimple(null, null, "INSERT INTO item (name) VALUES ('one'), ('two')");
            Path directory = Files.createTempDirectory("easyshell-sqlite-output-");
            ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
            exportTable.setName("item");
            exportTable.columns(client.selectColumns(new DBColumnSelectParam(null, null, "item")));
            exportTable.setFilePath(directory.resolve("item.sql").toString());
            ShellSqliteDataExportHandler exportHandler = new ShellSqliteDataExportHandler(client, "main");
            exportHandler.setFileType("sql");
            exportHandler.setTables(List.of(exportTable));
            exportHandler.doAction();
            assertTrue(Files.readString(directory.resolve("item.sql")).contains("INSERT INTO"));

            exportTable.setFilePath(directory.resolve("item.csv").toString());
            exportHandler.setFileType("csv");
            exportHandler.doAction();
            assertTrue(Files.readString(directory.resolve("item.csv")).contains("one"));

            ShellDBDataExportTable viewExportTable = new ShellDBDataExportTable();
            viewExportTable.setName("item_view");
            viewExportTable.columns(client.selectColumns(new DBColumnSelectParam(null, null, "item_view")));
            viewExportTable.setFilePath(directory.resolve("item-view.csv").toString());
            ShellSqliteDataExportHandler viewExportHandler = new ShellSqliteDataExportHandler(client, "main");
            viewExportHandler.setFileType("csv");
            viewExportHandler.setTables(List.of(viewExportTable));
            viewExportHandler.doAction();
            assertTrue(Files.readString(directory.resolve("item-view.csv")).contains("one"));

            client.executeSqlSimple(null, null, "CREATE TABLE imported (id INTEGER PRIMARY KEY, name TEXT)");
            Path csv = directory.resolve("import.csv");
            Files.writeString(csv, "id,name\n3,three\n");
            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setClient(client);
            importFile.setFile(csv.toFile());
            importFile.setTargetTableName("imported");
            ShellSqliteDataImportHandler importHandler = new ShellSqliteDataImportHandler(client, "main");
            importHandler.setFileType("csv");
            importHandler.setFiles(List.of(importFile));
            importHandler.importMode("insert");
            importHandler.columnIndex(0);
            importHandler.dataRowStarts(1);
            importHandler.fieldSeparator(",");
            importHandler.doAction();
            assertEquals(1, client.selectRowCount("imported"));

            Path dump = directory.resolve("dump.sql");
            ShellSqliteDataDumpHandler dumpHandler = new ShellSqliteDataDumpHandler(client, "main");
            dumpHandler.dumpFile(dump.toFile()).setDumpType((byte) 1).setDataType((byte) 0);
            dumpHandler.doAction();
            String dumpSql = Files.readString(dump);
            assertTrue(dumpSql.contains("CREATE TABLE"));
            assertEquals(1, occurrences(dumpSql, "CREATE INDEX idx_item_name"));
            assertTrue(dumpSql.indexOf("CREATE VIEW item_view") < dumpSql.indexOf("CREATE TRIGGER item_view_insert"));

            Path restoreFile = directory.resolve("restore.db");
            ShellSqliteClient restore = this.client(restoreFile);
            restore.start();
            try {
                restore.executeSqlSimple(null, null, dumpSql);
                assertEquals(2, restore.selectRowCount("item"));
                assertNotNull(restore.selectView(restore.viewParam(null, null, "item_view")));
                assertNotNull(restore.showCreate("item_view_insert"));
            } finally {
                restore.close();
            }

            Path script = directory.resolve("run.sql");
            Files.writeString(script, "CREATE TABLE run_sql_table (id INTEGER PRIMARY KEY, name TEXT);"
                    + "INSERT INTO run_sql_table(name) VALUES ('from script');"
                    + "INSERT INTO run_sql_table(name) VALUES ('from script 2');"
                    + "UPDATE item SET name='updated' WHERE id=1;");
            ShellSqliteDataRunSqlFileHandler runHandler = new ShellSqliteDataRunSqlFileHandler(client, "main");
            List<String> messages = new ArrayList<>();
            runHandler.setMessageHandler(messages::add);
            runHandler.file(script.toFile());
            runHandler.doAction();
            assertNotNull(client.selectTable(client.tableParam(null, null, "run_sql_table")));
            assertEquals(2, client.selectRowCount("run_sql_table"));
            assertTrue(client.selectRowCount("item") >= 2);
            assertFalse(messages.stream().anyMatch(message -> message != null && message.startsWith("Executed SQL:")));
        } finally {
            client.close();
        }
    }

    /**
     * 测试TransportBetweenSqliteFiles
     *
     * @throws Throwable 异常
     */
    @Test
    public void testTransportBetweenSqliteFiles() throws Throwable {
        Path sourceFile = Files.createTempFile("easyshell-sqlite-source-", ".db");
        Path targetFile = Files.createTempFile("easyshell-sqlite-target-", ".db");
        Files.delete(sourceFile);
        Files.delete(targetFile);
        ShellSqliteClient source = this.client(sourceFile);
        ShellSqliteClient target = this.client(targetFile);
        source.start();
        target.start();
        try {
            source.executeSqlSimple(null, null, "CREATE TABLE item (id INTEGER PRIMARY KEY, name TEXT, "
                    + "CONSTRAINT name_not_empty CHECK (length(name) > 0))");
            source.executeSqlSimple(null, null, "CREATE INDEX idx_item_name ON item(name)");
            source.executeSqlSimple(null, null, "INSERT INTO item (name) VALUES ('transported')");
            source.executeSqlSimple(null, null, "CREATE VIEW item_view AS SELECT id, name FROM item");
            source.executeSqlSimple(null, null, "CREATE TRIGGER item_view_insert INSTEAD OF INSERT ON item_view "
                    + "BEGIN INSERT INTO item(name) VALUES (NEW.name); END");
            source.executeSqlSimple(null, null, "CREATE TABLE audit (message TEXT)");
            source.executeSqlSimple(null, null, "CREATE TRIGGER item_audit AFTER INSERT ON item "
                    + "BEGIN INSERT INTO audit(message) VALUES (NEW.name); END");
            source.executeSqlSimple(null, null, "CREATE TABLE auto_item (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT)");
            ShellSqliteDataTransportHandler handler = new ShellSqliteDataTransportHandler();
            handler.setSourceClient(source);
            handler.setTargetClient(target);
            handler.setSourceDatabase("main");
            handler.setTargetDatabase("main");
            DBDataTransportObject table = new DBDataTransportObject();
            table.setName("item");
            DBDataTransportObject autoTable = new DBDataTransportObject();
            autoTable.setName("auto_item");
            DBDataTransportObject auditTable = new DBDataTransportObject();
            auditTable.setName("audit");
            handler.setTables(List.of(table, autoTable, auditTable));
            DBDataTransportObject view = new DBDataTransportObject();
            view.setName("item_view");
            handler.setViews(List.of(view));
            handler.setDataType(0);
            handler.doAction();
            assertEquals(1, target.selectRowCount("item"));
            assertFalse(target.showCreate("item").toUpperCase(Locale.ROOT).contains("AUTOINCREMENT"));
            assertTrue(target.showCreate("item").contains("CONSTRAINT name_not_empty"));
            assertNotNull(target.showCreate("idx_item_name"));
            assertTrue(target.showCreate("auto_item").toUpperCase(Locale.ROOT).contains("AUTOINCREMENT"));
            assertNotNull(target.showCreate("item_view_insert"));
            assertNotNull(target.showCreate("item_audit"));
            assertEquals(0, target.selectRowCount("audit"));
        } finally {
            source.close();
            target.close();
        }
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @param primaryKey primary键
     * @param notNull notNull
     * @param autoIncrement autoIncrement
     * @return 处理结果
     */
    private SQLiteColumn column(String name, String type, boolean primaryKey,
                                boolean notNull, boolean autoIncrement) {
        SQLiteColumn column = new SQLiteColumn();
        column.setName(name);
        column.setType(type);
        column.setPrimaryKey(primaryKey);
        column.setNullable(!notNull);
        column.setAutoIncrement(autoIncrement);
        return column;
    }

    /**
     * 过滤
     *
     * @param columns 参数
     * @param column 列
     * @param condition 条件
     * @param value 值
     * @param joinSymbol joinSymbol
     * @return 处理结果
     */
    private SQLiteRecordFilter filter(List<SQLiteColumn> columns, String column,
                                      DBCondition condition, Object value, String joinSymbol) {
        SQLiteRecordFilter filter = new SQLiteRecordFilter();
        filter.setColumns(columns);
        filter.setColumn(columns.stream()
                .filter(item -> item.getName().equals(column)).findFirst().orElseThrow());
        filter.setCondition(condition);
        filter.setValue(value);
        filter.setJoinSymbol(joinSymbol);
        return filter;
    }

    /**
     * 获取客户端
     *
     * @param file 文件
     * @return 处理结果
     */
    private ShellSqliteClient client(Path file) {
        return this.client(file, true);
    }

    /**
     * 获取客户端
     *
     * @param file 文件
     * @param foreignKeys foreignKeys
     * @return 处理结果
     */
    private ShellSqliteClient client(Path file, boolean foreignKeys) {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("createIfMissing=true\nforeign_keys=" + foreignKeys + "\n");
        return new ShellSqliteClient(connect);
    }

    /**
     * 等待查询索引
     *
     * @param condition 条件
     * @throws InterruptedException 异常
     */
    private void awaitQueryIndex(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(20);
        }
        fail("SQLite query index update timed out");
    }

    /**
     * 获取occurrences
     *
     * @param value 值
     * @param token 令牌
     * @return 处理结果
     */
    private int occurrences(String value, String token) {
        int count = 0;
        int index = 0;
        while ((index = value.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }

    /**
     * 复现：表设计保存时先 DROP 索引、重建表、再 CREATE 新索引，
     * 若 CREATE 失败（如唯一约束冲突）则旧索引已删、新索引未建，导致索引永久丢失。
     */
    @Test
    public void testIndexLostWhenRecreateFails() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-index-loss-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            SQLiteColumn id = this.column("id", "INTEGER", true, false, true);
            SQLiteColumn name = this.column("name", "TEXT", false, true, false);
            SQLiteTable table = new SQLiteTable();
            table.setName("t");
            table.setColumns(new ArrayList<>(List.of(id, name)));
            DBTableCreateParam<SQLiteTable> createParam = new DBTableCreateParam<>(table);
            createParam.setColumns(new DBColumns<>(table.getColumns()));
            client.createTable(createParam);
            client.executeSqlSimple(null, null, "CREATE INDEX idx_name ON t(name)");
            client.executeSqlSimple(null, null, "INSERT INTO t(name) VALUES ('dup'), ('dup')");
            assertEquals(1, client.selectIndexes(client.indexesParam(null, null, "t")).size());

            // 表设计保存：DROP 旧索引 → 重建表 → CREATE 新索引放在同一事务。
            // 新索引因重复数据创建失败时，旧索引必须保留。
            try {
                client.updateTable(null, null, "t", table,
                        List.of("idx_name"),
                        List.of("CREATE UNIQUE INDEX idx_name ON t(name)"),
                        List.of(), List.of());
                fail("重复数据下创建唯一索引应当失败");
            } catch (Exception expected) {
                // 预期失败
            }
            assertEquals("保存失败不应导致索引丢失", 1,
                    client.selectIndexes(client.indexesParam(null, null, "t")).size());
            assertFalse("回滚后应保留原普通索引定义",
                    client.selectIndexDefinition(client.selectIndexes(client.indexesParam(null, null, "t")).get(0))
                            .toUpperCase(Locale.ROOT).contains("UNIQUE"));
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    /**
     * 原子表更新：无冲突时索引变更应正常生效。
     */
    @Test
    public void testIndexChangeSucceedsWhenNoConflict() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-index-change-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            SQLiteColumn id = this.column("id", "INTEGER", true, false, true);
            SQLiteColumn name = this.column("name", "TEXT", false, true, false);
            SQLiteTable table = new SQLiteTable();
            table.setName("t");
            table.setColumns(new ArrayList<>(List.of(id, name)));
            DBTableCreateParam<SQLiteTable> createParam = new DBTableCreateParam<>(table);
            createParam.setColumns(new DBColumns<>(table.getColumns()));
            client.createTable(createParam);
            client.executeSqlSimple(null, null, "CREATE INDEX idx_name ON t(name)");
            client.executeSqlSimple(null, null, "INSERT INTO t(name) VALUES ('a'), ('b')");

            client.updateTable(null, null, "t", table,
                    List.of("idx_name"),
                    List.of("CREATE UNIQUE INDEX idx_name ON t(name)"),
                    List.of(), List.of());

            assertEquals(1, client.selectIndexes(client.indexesParam(null, null, "t")).size());
            assertTrue("无冲突时唯一索引应创建成功",
                    client.selectIndexDefinition(client.selectIndexes(client.indexesParam(null, null, "t")).get(0))
                            .toUpperCase(Locale.ROOT).contains("UNIQUE"));
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    /**
     * 原子表更新：触发器重建失败时旧触发器必须保留。
     */
    @Test
    public void testTriggerPreservedWhenRecreateFails() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-trigger-loss-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            SQLiteColumn id = this.column("id", "INTEGER", true, false, true);
            SQLiteColumn name = this.column("name", "TEXT", false, true, false);
            SQLiteTable table = new SQLiteTable();
            table.setName("t");
            table.setColumns(new ArrayList<>(List.of(id, name)));
            DBTableCreateParam<SQLiteTable> createParam = new DBTableCreateParam<>(table);
            createParam.setColumns(new DBColumns<>(table.getColumns()));
            client.createTable(createParam);
            client.executeSqlSimple(null, null, "CREATE TRIGGER trg_t AFTER INSERT ON t BEGIN SELECT NEW.id; END");
            assertEquals(1, client.selectTriggers(DBTriggerSelectParam.of(null, null, "t")).size());

            try {
                client.updateTable(null, null, "t", table,
                        List.of(), List.of(),
                        List.of("trg_t"),
                        List.of("CREATE TRIGGER trg_t AFTER INSERT ON no_such_table BEGIN SELECT NEW.id; END"));
                fail("引用不存在表的触发器应当创建失败");
            } catch (Exception expected) {
                // 预期失败
            }
            assertEquals("保存失败不应导致触发器丢失", 1,
                    client.selectTriggers(DBTriggerSelectParam.of(null, null, "t")).size());
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    /**
     * 创建绑定到当前连接的补全解析器
     *
     * @param client 客户端
     * @return 解析器
     */
    private ShellSqliteQueryTokenAnalyzer analyzer(ShellSqliteClient client) {
        ShellSqliteQueryTokenAnalyzer analyzer = new ShellSqliteQueryTokenAnalyzer();
        analyzer.context(client.iid(), null);
        return analyzer;
    }
}
