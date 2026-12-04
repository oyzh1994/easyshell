package cn.oyzh.easyshell.sqlite;
import cn.oyzh.easyshell.sqlite.check.SQLiteCheck;
import cn.oyzh.easyshell.sqlite.foreignKey.SQLiteForeignKey;
import cn.oyzh.easyshell.sqlite.index.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.trigger.SQLiteTrigger;

import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.function.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.view.SQLiteViewCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.table.SQLiteTable;
import cn.oyzh.easyshell.sqlite.view.SQLiteView;
import cn.oyzh.fx.db.param.ShellFunctionAlertParam;
import cn.oyzh.fx.db.param.ShellFunctionCreateParam;
import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.fx.db.param.ShellViewAlertParam;
import cn.oyzh.fx.db.param.ShellViewCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * SQLite SQL生成器测试。
 *
 * @since 2026-11-03
 */
public class SQLiteGeneratorSqlTest {

    @Test
    public void testTableGenerateApi() {
        ShellTableCreateParam<SQLiteTable, SQLiteColumn, SQLiteCheck, SQLiteIndex, SQLiteTrigger, SQLiteForeignKey> createParam = this.createTableParam();
        List<String> createSqlList = SQLiteTableCreateSqlGenerator.generateSql(createParam);
        assertEquals(1, createSqlList.size());
        assertEquals(1, count(createSqlList.getFirst(), "CREATE TABLE"));

        String createSql = SQLiteTableCreateSqlGenerator.generateSqlSingle(createParam);
        assertEquals(1, count(createSql, "CREATE TABLE"));

        ShellTableAlertParam<SQLiteTable, SQLiteColumn, SQLiteCheck, SQLiteIndex, SQLiteTrigger, SQLiteForeignKey> alertParam = new ShellTableAlertParam<>(createParam.getTable());
        alertParam.setTable(createParam.getTable());
        alertParam.setColumns(createParam.getColumns());
        List<String> alertSqlList = SQLiteTableAlertSqlGenerator.generateSql(alertParam);
        assertEquals(1, alertSqlList.size());
        assertTrue(alertSqlList.getFirst().startsWith("BEGIN;"));
        assertTrue(alertSqlList.getFirst().endsWith("COMMIT;"));
    }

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

        ShellTableAlertParam<SQLiteTable, SQLiteColumn, SQLiteCheck, SQLiteIndex, SQLiteTrigger, SQLiteForeignKey> alertParam = new ShellTableAlertParam<>(table);
        alertParam.setTable(table);
        alertParam.setColumns(DBColumns.of(List.of(renamed)));
        String sql = SQLiteTableAlertSqlGenerator.generateSqlSingle(alertParam);

        assertTrue(sql.contains("CHECK (\"aget\" > 5)"));
        assertTrue(sql.contains("INSERT INTO \"__easyshell_new_"));
        assertTrue(sql.contains("(\"aget\")\nSELECT \"age\" FROM \"person\""));
    }

    @Test
    public void testViewGenerateApiAndAlertOrder() {
        SQLiteView view = new SQLiteView();
        view.setName("simple_view");
        view.setDefinition("SELECT 1 AS value");

        ShellViewCreateParam<SQLiteView> createParam = new ShellViewCreateParam<>(view);
        List<String> createSqlList = SQLiteViewCreateSqlGenerator.generateSql(createParam);
        assertEquals(List.of(SQLiteViewCreateSqlGenerator.generateSqlSingle(createParam)), createSqlList);

        ShellViewAlertParam<SQLiteView> alertParam = new ShellViewAlertParam<>(view);
        List<String> alertSqlList = SQLiteViewAlertSqlGenerator.generateSql(alertParam);
        assertEquals(2, alertSqlList.size());
        assertTrue(alertSqlList.getFirst().startsWith("DROP VIEW IF EXISTS "));
        assertTrue(alertSqlList.getLast().startsWith("CREATE VIEW "));

        String alertSql = SQLiteViewAlertSqlGenerator.generateSqlSingle(alertParam);
        assertTrue(alertSql.indexOf("DROP VIEW IF EXISTS ") < alertSql.indexOf("CREATE VIEW "));
    }

    @Test
    public void testViewPreviewUsesDefaultValuesWhenRequiredInfoIsEmpty() {
        assertEquals("CREATE VIEW \"Unnamed_View\" AS\nSELECT 1;",
                SQLiteViewCreateSqlGenerator.createViewPreview(null, null));
        assertEquals("CREATE VIEW \"preview_view\" AS\nSELECT 1;",
                SQLiteViewCreateSqlGenerator.createViewPreview("preview_view", " ; "));
        assertEquals("CREATE VIEW \"preview_view\" AS\nSELECT 2;",
                SQLiteViewCreateSqlGenerator.createViewPreview("preview_view", " SELECT 2; "));
    }

    @Test
    public void testFunctionGenerateApi() {
        SQLiteFunction function = new SQLiteFunction();
        function.setName("simple_view");
        function.setKind(SQLiteFunction.KIND_TABLE_VIEW);
        function.setDefinition("SELECT 1 AS value");

        ShellFunctionCreateParam<SQLiteFunction> createParam = new ShellFunctionCreateParam<>(null, null);
        createParam.setFunction(function);
        assertEquals("CREATE VIEW \"simple_view\" AS\nSELECT 1 AS value;",
                SQLiteFunctionCreateSqlGenerator.generateSqlSingle(createParam));

        ShellFunctionAlertParam<SQLiteFunction> alertParam = new ShellFunctionAlertParam<>(null, null);
        alertParam.setFunction(function);
        List<String> alertSqlList = SQLiteFunctionAlertSqlGenerator.generateSql(alertParam);
        assertEquals(2, alertSqlList.size());
        assertTrue(alertSqlList.getFirst().startsWith("DROP VIEW IF EXISTS "));
        assertTrue(alertSqlList.getLast().startsWith("CREATE VIEW "));

        String alertSql = SQLiteFunctionAlertSqlGenerator.generateSqlSingle(alertParam);
        assertTrue(alertSql.startsWith("DROP VIEW IF EXISTS \"simple_view\";"));
        assertTrue(alertSql.indexOf("CREATE VIEW ") > alertSql.indexOf("DROP VIEW IF EXISTS "));
    }

    @Test
    public void testFunctionGenerateUsesRawValues() {
        SQLiteFunction function = new SQLiteFunction();
        function.setName(" raw_name ");
        function.setKind(SQLiteFunction.KIND_GENERATED_COLUMN);
        function.setTargetTable(" raw_table ");
        function.setReturnType("REAL");
        function.setExpression(" price * 2 ");
        function.setGeneratedStorage("invalid");

        ShellFunctionCreateParam<SQLiteFunction> param = new ShellFunctionCreateParam<>(null, null);
        param.setFunction(function);
        assertEquals("ALTER TABLE \" raw_table \" ADD COLUMN \" raw_name \" REAL "
                        + "GENERATED ALWAYS AS ( price * 2 ) invalid;",
                SQLiteFunctionCreateSqlGenerator.generateSqlSingle(param));

        SQLiteFunction invalid = new SQLiteFunction();
        invalid.setName("bad");
        invalid.setKind(SQLiteFunction.KIND_GENERATED_COLUMN);
        assertEquals("ALTER TABLE \"\" ADD COLUMN \"bad\" GENERATED ALWAYS AS () VIRTUAL;",
                SQLiteFunctionCreateSqlGenerator.createFunction(invalid));
    }

    private ShellTableCreateParam<SQLiteTable, SQLiteColumn, SQLiteCheck, SQLiteIndex, SQLiteTrigger, SQLiteForeignKey> createTableParam() {
        SQLiteColumn id = new SQLiteColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);

        SQLiteTable table = new SQLiteTable("sample");
        ShellTableCreateParam<SQLiteTable, SQLiteColumn, SQLiteCheck, SQLiteIndex, SQLiteTrigger, SQLiteForeignKey> param = new ShellTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id)));
        return param;
    }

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
