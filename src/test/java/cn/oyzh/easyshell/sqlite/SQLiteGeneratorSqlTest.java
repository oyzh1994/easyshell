package cn.oyzh.easyshell.sqlite;

import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * SQLite SQL生成器测试。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class SQLiteGeneratorSqlTest {

    /**
     * 测试表GenerateApi
     */
    @Test
    public void testTableGenerateApi() {
        DBTableCreateParam<SQLiteTable> createParam = this.createTableParam();
        List<String> createSqlList = DBTableCreateSqlGenerator.generateSql(createParam, SQLiteTableCreateSqlGenerator.class);
        assertEquals(1, createSqlList.size());
        assertEquals(1, count(createSqlList.getFirst(), "CREATE TABLE"));

        String createSql = DBTableCreateSqlGenerator.generateSqlSingle(createParam, SQLiteTableCreateSqlGenerator.class);
        assertEquals(1, count(createSql, "CREATE TABLE"));

        DBTableAlertParam<SQLiteTable> alertParam = new DBTableAlertParam<>(createParam.getTable());
        alertParam.setTable(createParam.getTable());
        alertParam.setColumns(createParam.getColumns());
        List<String> alertSqlList = DBTableAlertSqlGenerator.generateSql(alertParam, SQLiteTableAlertSqlGenerator.class);
        assertEquals(1, alertSqlList.size());
        assertTrue(alertSqlList.getFirst().startsWith("BEGIN;"));
        assertTrue(alertSqlList.getFirst().endsWith("COMMIT;"));
    }

    /**
     * 测试表重命名RewritesCheckGeneratedReferences
     */
    @Test
    public void testTableRenameRewritesCheckAndGeneratedReferences() {
        SQLiteColumn renamed = new SQLiteColumn();
        renamed.setName("age");
        renamed.setType("TEXT");
        renamed.setName("aget");
        renamed.setCheck("age > 5 AND note <> 'age'");

        SQLiteColumn generated = new SQLiteColumn();
        generated.setName("double_age");
        generated.setType("INTEGER");
        generated.setGenerated(true);
        generated.setGeneratedExpression("age * 2");
        generated.setGeneratedStorage("VIRTUAL");

        String constraints = "CONSTRAINT \"age\" CHECK (age > 5),\nUNIQUE (age)";
        String sql = SQLiteTableCreateSqlGenerator.createTable(
                "person", List.of(renamed, generated), constraints, false, false);

        assertTrue(sql.contains("\"aget\" TEXT CHECK (\"aget\" > 5 AND note <> 'age')"));
        assertTrue(sql.contains("GENERATED ALWAYS AS (\"aget\" * 2) VIRTUAL"));
        assertTrue(sql.contains("CONSTRAINT \"age\" CHECK (\"aget\" > 5)"));
        assertTrue(sql.contains("UNIQUE (\"aget\")"));
    }

    /**
     * 测试表AlertCopiesRenamed列From原始值名称
     */
    @Test
    public void testTableAlertCopiesRenamedColumnFromOriginalName() {
        SQLiteColumn renamed = new SQLiteColumn();
        renamed.setName("age");
        renamed.setType("TEXT");
        renamed.setName("aget");
        renamed.setCheck("age > 5");

        SQLiteTable table = new SQLiteTable();
        table.setName("person");
        table.setConstraints("CHECK (age > 5)");

        DBTableAlertParam<SQLiteTable> alertParam = new DBTableAlertParam<>(table);
        alertParam.setTable(table);
        alertParam.setColumns(DBColumns.of(List.of(renamed)));
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam, SQLiteTableAlertSqlGenerator.class);

        assertTrue(sql.contains("CHECK (\"aget\" > 5)"));
        assertTrue(sql.contains("INSERT INTO \"__easyshell_new_"));
        assertTrue(sql.contains("(\"aget\")\nSELECT \"age\" FROM \"person\""));
    }

    /**
     * 删列重建表时，新表定义必须排除被删除的列。
     *
     * <p>SQLite 通过临时表重建实现 ALTER。旧实现只让数据迁移跳过 deleted 列，
     * 却把 deleted 列留在重建表的 CREATE 定义里，导致删列后列仍在（数据变 NULL）。</p>
     */
    @Test
    public void testTableAlertDropColumnExcludedFromRebuildDefinition() {
        SQLiteColumn id = new SQLiteColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        SQLiteColumn keep = new SQLiteColumn("name");
        keep.setType("TEXT");
        SQLiteColumn removed = new SQLiteColumn("note");
        removed.setType("TEXT");
        removed.setDeleted(true);

        SQLiteTable table = new SQLiteTable("person");
        DBTableAlertParam<SQLiteTable> alertParam = new DBTableAlertParam<>(table);
        alertParam.setTable(table);
        alertParam.setColumns(DBColumns.of(List.of(id, keep, removed)));
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam, SQLiteTableAlertSqlGenerator.class);

        // 重建表定义保留 id、name，不含被删的 note
        assertTrue(sql.contains("\"id\" INTEGER PRIMARY KEY"));
        assertTrue(sql.contains("\"name\" TEXT"));
        assertFalse("重建表定义不应含被删除的 note 列: " + sql, sql.contains("\"note\" TEXT"));
        // 数据迁移同样跳过 note
        assertTrue(sql.contains("\"id\", \"name\""));
        assertFalse(sql.contains("\"id\", \"name\", \"note\""));
    }

    /**
     * 测试视图GenerateApiAlertOrder
     */
    @Test
    public void testViewGenerateApiAndAlertOrder() {
        SQLiteView view = new SQLiteView();
        view.setName("simple_view");
        view.setDefinition("SELECT 1 AS value");

        DBViewCreateParam<SQLiteView> createParam = new DBViewCreateParam<>(view);
        List<String> createSqlList = DBViewCreateSqlGenerator.generateSql(createParam, SQLiteViewCreateSqlGenerator.class);
        assertEquals(List.of(DBViewCreateSqlGenerator.generateSqlSingle(createParam, SQLiteViewCreateSqlGenerator.class)), createSqlList);

        DBViewAlertParam<SQLiteView> alertParam = new DBViewAlertParam<>(view);
        List<String> alertSqlList = DBViewAlertSqlGenerator.generateSql(alertParam, SQLiteViewAlertSqlGenerator.class);
        assertEquals(2, alertSqlList.size());
        assertTrue(alertSqlList.getFirst().startsWith("DROP VIEW IF EXISTS "));
        assertTrue(alertSqlList.getLast().startsWith("CREATE VIEW "));

        String alertSql = DBViewAlertSqlGenerator.generateSqlSingle(alertParam, SQLiteViewAlertSqlGenerator.class);
        assertTrue(alertSql.indexOf("DROP VIEW IF EXISTS ") < alertSql.indexOf("CREATE VIEW "));
    }

    /**
     * 测试视图PreviewUses默认值值列表WhenRequired信息IsEmpty
     */
    @Test
    public void testViewPreviewUsesDefaultValuesWhenRequiredInfoIsEmpty() {
        assertEquals("CREATE VIEW \"Unnamed_View\" AS\nSELECT 1;",
                SQLiteViewCreateSqlGenerator.createViewPreview(null, null));
        assertEquals("CREATE VIEW \"preview_view\" AS\nSELECT 1;",
                SQLiteViewCreateSqlGenerator.createViewPreview("preview_view", " ; "));
        assertEquals("CREATE VIEW \"preview_view\" AS\nSELECT 2;",
                SQLiteViewCreateSqlGenerator.createViewPreview("preview_view", " SELECT 2; "));
    }

    /**
     * 测试FunctionGenerateApi
     */
    @Test
    public void testFunctionGenerateApi() {
        SQLiteFunction function = new SQLiteFunction();
        function.setName("simple_view");
        function.setKind(SQLiteFunction.KIND_TABLE_VIEW);
        function.setDefinition("SELECT 1 AS value");

        DBFunctionCreateParam<SQLiteFunction> createParam = new DBFunctionCreateParam<>(null, null);
        createParam.setFunction(function);
        assertEquals("CREATE VIEW \"simple_view\" AS\nSELECT 1 AS value;",
                DBFunctionCreateSqlGenerator.generateSqlSingle(createParam, SQLiteFunctionCreateSqlGenerator.class));

        DBFunctionAlertParam<SQLiteFunction> alertParam = new DBFunctionAlertParam<>(null, null);
        alertParam.setFunction(function);
        List<String> alertSqlList = DBFunctionAlertSqlGenerator.generateSql(alertParam, SQLiteFunctionAlertSqlGenerator.class);
        assertEquals(2, alertSqlList.size());
        assertTrue(alertSqlList.getFirst().startsWith("DROP VIEW IF EXISTS "));
        assertTrue(alertSqlList.getLast().startsWith("CREATE VIEW "));

        String alertSql = DBFunctionAlertSqlGenerator.generateSqlSingle(alertParam, SQLiteFunctionAlertSqlGenerator.class);
        assertTrue(alertSql.startsWith("DROP VIEW IF EXISTS \"simple_view\";"));
        assertTrue(alertSql.indexOf("CREATE VIEW ") > alertSql.indexOf("DROP VIEW IF EXISTS "));
    }

    /**
     * 测试FunctionGenerateUsesRaw值列表
     */
    @Test
    public void testFunctionGenerateUsesRawValues() {
        SQLiteFunction function = new SQLiteFunction();
        function.setName(" raw_name ");
        function.setKind(SQLiteFunction.KIND_GENERATED_COLUMN);
        function.setTargetTable(" raw_table ");
        function.setReturnType("REAL");
        function.setExpression(" price * 2 ");
        function.setGeneratedStorage("invalid");

        DBFunctionCreateParam<SQLiteFunction> param = new DBFunctionCreateParam<>(null, null);
        param.setFunction(function);
        assertEquals("ALTER TABLE \" raw_table \" ADD COLUMN \"raw_name\" REAL "
                        + "GENERATED ALWAYS AS ( price * 2 ) invalid;",
                DBFunctionCreateSqlGenerator.generateSqlSingle(param, SQLiteFunctionCreateSqlGenerator.class));

        SQLiteFunction invalid = new SQLiteFunction();
        invalid.setName("bad");
        invalid.setKind(SQLiteFunction.KIND_GENERATED_COLUMN);
        assertEquals("ALTER TABLE \"\" ADD COLUMN \"bad\" GENERATED ALWAYS AS () VIRTUAL;",
                SQLiteFunctionCreateSqlGenerator.createFunction(invalid));
    }

    /**
     * SQL 表达式函数：完整查询不应再套 SELECT，避免出现 SELECT SELECT 语法错误。
     */
    @Test
    public void testSqlExpressionFunctionFullQueryNotWrapped() {
        SQLiteFunction function = new SQLiteFunction();
        function.setName("func1");
        function.setKind(SQLiteFunction.KIND_SQL_EXPRESSION);

        // 用户输入完整 SELECT（函数页补全场景下最自然的写法）
        function.setExpression("SELECT * FROM complex_types");
        assertEquals("SELECT * FROM complex_types;",
                SQLiteFunctionCreateSqlGenerator.createFunction(function));

        // 末尾已有分号时不重复追加
        function.setExpression("SELECT * FROM complex_types;");
        assertEquals("SELECT * FROM complex_types;",
                SQLiteFunctionCreateSqlGenerator.createFunction(function));

        // WITH / VALUES 开头的完整查询同样不包装
        function.setExpression("WITH t AS (SELECT 1 AS n) SELECT n FROM t");
        assertEquals("WITH t AS (SELECT 1 AS n) SELECT n FROM t;",
                SQLiteFunctionCreateSqlGenerator.createFunction(function));
        function.setExpression("VALUES (1, 2)");
        assertEquals("VALUES (1, 2);",
                SQLiteFunctionCreateSqlGenerator.createFunction(function));

        // 纯表达式片段仍按原样包装 SELECT ... AS name
        function.setExpression("price * 0.9");
        assertEquals("SELECT price * 0.9 AS \"func1\";",
                SQLiteFunctionCreateSqlGenerator.createFunction(function));
    }

    /**
     * 创建表参数
     *
     * @return 处理结果
     */
    private DBTableCreateParam<SQLiteTable> createTableParam() {
        SQLiteColumn id = new SQLiteColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);

        SQLiteTable table = new SQLiteTable("sample");
        DBTableCreateParam<SQLiteTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id)));
        return param;
    }

    /**
     * 统计
     *
     * @param sql SQL
     * @param keyword 参数
     * @return 处理结果
     */
    private int count(String sql, String keyword) {
        int count = 0;
        int index = 0;
        while ((index = sql.indexOf(keyword, index)) >= 0) {
            count++;
            index += keyword.length();
        }
        return count;
    }
}
