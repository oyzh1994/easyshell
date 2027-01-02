package cn.oyzh.easyshell.trino;

import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.generator.table.TrinoTableAlertSqlGenerator;
import cn.oyzh.easyshell.trino.generator.table.TrinoTableCreateSqlGenerator;
import cn.oyzh.easyshell.trino.generator.view.TrinoViewAlertSqlGenerator;
import cn.oyzh.easyshell.trino.generator.view.TrinoViewCreateSqlGenerator;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Trino DDL 与生成器测试：catalog/schema 三段限定、双引号标识符、注释与改表/视图语句。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoDdlUtilTest {

    private static TrinoColumn column(String name, String type, String comment) {
        TrinoColumn column = new TrinoColumn(name);
        column.setType(type);
        column.setComment(comment);
        return column;
    }

    @Test
    public void createTableUsesCatalogSchemaAndQuotes() {
        TrinoTable table = new TrinoTable("t_quote");
        table.setComment("表 '注释'");
        TrinoColumn id = column("id", "BIGINT", null);
        TrinoColumn name = column("select", "VARCHAR", "col 'x'");
        name.setSize(64);
        String sql = TrinoTableCreateSqlGenerator.createTable("memory", "default", "t_quote", List.of(id, name), table);
        assertEquals("CREATE TABLE \"memory\".\"default\".\"t_quote\" (\"id\" BIGINT, \"select\" VARCHAR(64) COMMENT 'col ''x''') COMMENT '表 ''注释''';", sql);
        assertFalse("Trino 435 不支持列 DEFAULT", sql.toUpperCase().contains(" DEFAULT "));
        String preview = TrinoTableCreateSqlGenerator.createTablePreview("memory", "default", "t_quote", List.of(id, name), table);
        assertEquals(sql, preview);
    }

    @Test
    public void createTableRequiresColumns() {
        TrinoTable table = new TrinoTable("t_empty");
        Exception ex = org.junit.Assert.assertThrows(IllegalArgumentException.class,
                () -> TrinoTableCreateSqlGenerator.createTable("memory", "default", "t_empty", List.of(), table));
        assertTrue(ex.getMessage().contains("column"));
    }

    @Test
    public void tableCreateGeneratorWritesSqlBuilder() {
        TrinoTable table = new TrinoTable("t_gen");
        DBTableCreateParam<TrinoTable> param = new DBTableCreateParam<>(table);
        param.setDbName("memory");
        param.setSchema("default");
        param.setColumns(DBColumns.of(List.of(column("id", "INTEGER", null))));
        TrinoTableCreateSqlGenerator generator = new TrinoTableCreateSqlGenerator();
        List<String> sqls = generator.generate(param);
        assertEquals(1, sqls.size());
        assertEquals("CREATE TABLE \"memory\".\"default\".\"t_gen\" (\"id\" INTEGER);", sqls.getFirst());
    }

    @Test
    public void alterTableProducesRenameAddDropRenameColumnTypeAndComments() {
        TrinoColumn oldId = column("id", "BIGINT", "原注释");
        oldId.setPosition(1);
        TrinoColumn oldName = column("name", "VARCHAR", null);
        oldName.setPosition(2);
        oldName.setSize(32);
        TrinoColumn oldDrop = column("obsolete", "INTEGER", null);
        oldDrop.setPosition(3);
        oldDrop.setDeleted(true);

        TrinoColumn newId = column("id", "BIGINT", "新注释");
        newId.setPosition(1);
        TrinoColumn renamed = column("title", "VARCHAR", null);
        renamed.setPosition(2);
        renamed.setSize(64);
        renamed.setOriginalName("name");
        renamed.setChanged(true);
        TrinoColumn added = column("extra", "DECIMAL", "新增列");
        added.setPosition(3);
        added.setSize(10);
        added.setDigits(2);
        added.setCreated(true);

        TrinoTable original = new TrinoTable("t_old");
        original.setDbName("memory");
        original.setSchema("default");
        original.setComment("旧注释");
        TrinoTable current = new TrinoTable("t_new");
        current.setDbName("memory");
        current.setSchema("default");
        current.setComment("新注释");
        current.setColumns(DBColumns.of(List.of(newId, renamed, added)));

        List<String> statements = TrinoDdlUtil.alterTableStatements("memory", "default", "t_old", "t_new",
                original, current, List.of(oldId, oldName, oldDrop), List.of(newId, renamed, added));
        assertEquals(7, statements.size());
        assertEquals("ALTER TABLE \"memory\".\"default\".\"t_old\" RENAME TO \"memory\".\"default\".\"t_new\";", statements.get(0));
        assertEquals("ALTER TABLE \"memory\".\"default\".\"t_new\" DROP COLUMN \"obsolete\";", statements.get(1));
        assertEquals("COMMENT ON COLUMN \"memory\".\"default\".\"t_new\".\"id\" IS '新注释';", statements.get(2));
        assertEquals("ALTER TABLE \"memory\".\"default\".\"t_new\" ALTER COLUMN \"name\" SET DATA TYPE VARCHAR(64);", statements.get(3));
        assertEquals("ALTER TABLE \"memory\".\"default\".\"t_new\" RENAME COLUMN \"name\" TO \"title\";", statements.get(4));
        assertEquals("ALTER TABLE \"memory\".\"default\".\"t_new\" ADD COLUMN \"extra\" DECIMAL(10, 2) COMMENT '新增列';", statements.get(5));
        assertEquals("COMMENT ON TABLE \"memory\".\"default\".\"t_new\" IS '新注释';", statements.get(6));
    }

    @Test
    public void alterTableNoChangesProducesNoStatements() {
        TrinoTable table = new TrinoTable("t_same");
        table.setDbName("memory");
        table.setSchema("default");
        TrinoColumn col = column("id", "INTEGER", null);
        table.setColumns(DBColumns.of(List.of(col)));
        List<String> statements = TrinoDdlUtil.alterTableStatements("memory", "default", "t_same", "t_same",
                table, table, List.of(col), List.of(col));
        assertTrue("无变更不应生成任何改表语句: " + statements, statements.isEmpty());
    }

    @Test
    public void tableAlertGeneratorJoinsStatements() {
        TrinoTable table = new TrinoTable("t_old");
        table.setDbName("memory");
        table.setSchema("default");
        TrinoColumn oldCol = column("id", "BIGINT", null);
        table.setColumns(DBColumns.of(List.of(oldCol)));
        TrinoTable edited = new TrinoTable("t_new");
        edited.setDbName("memory");
        edited.setSchema("default");
        edited.setColumns(DBColumns.of(List.of(oldCol)));
        edited.setOriginalName("t_old");
        DBTableAlertParam<TrinoTable> param = new DBTableAlertParam<>(edited);
        param.setDbName("memory");
        param.setSchema("default");
        param.setTableName("t_new");
        param.setColumns(DBColumns.of(List.of(oldCol)));
        List<String> sqls = new TrinoTableAlertSqlGenerator().generate(param);
        assertEquals(1, sqls.size());
        assertEquals("ALTER TABLE \"memory\".\"default\".\"t_old\" RENAME TO \"memory\".\"default\".\"t_new\";", sqls.getFirst());
    }

    @Test
    public void viewCreateAndReplaceUseQuotes() {
        String create = TrinoViewCreateSqlGenerator.createView("memory", "default", "v_item",
                "SELECT \"id\" FROM \"memory\".\"default\".\"t_item\";");
        assertEquals("CREATE VIEW \"memory\".\"default\".\"v_item\" AS SELECT \"id\" FROM \"memory\".\"default\".\"t_item\";", create);
        assertEquals(create, TrinoViewCreateSqlGenerator.createViewPreview("memory", "default", "v_item",
                "SELECT \"id\" FROM \"memory\".\"default\".\"t_item\";"));
        String replaced = TrinoDdlUtil.replaceViewSql("memory", "default", "v_item",
                "SELECT \"name\" FROM \"memory\".\"default\".\"t_item\";");
        assertEquals("CREATE OR REPLACE VIEW \"memory\".\"default\".\"v_item\" AS SELECT \"name\" FROM \"memory\".\"default\".\"t_item\";", replaced);
    }

    @Test
    public void viewGeneratorsWriteSqlBuilder() {
        TrinoView view = new TrinoView("v_item");
        view.setDbName("memory");
        view.setSchema("default");
        view.setDefinition("SELECT id FROM \"memory\".\"default\".\"t_item\"");
        DBViewCreateParam<TrinoView> createParam = new DBViewCreateParam<>(view);
        createParam.setDbName("memory");
        createParam.setSchema("default");
        createParam.setViewName("v_item");
        List<String> createSqls = new TrinoViewCreateSqlGenerator().generate(createParam);
        assertEquals(1, createSqls.size());
        assertEquals("CREATE VIEW \"memory\".\"default\".\"v_item\" AS SELECT id FROM \"memory\".\"default\".\"t_item\";", createSqls.getFirst());

        view.setOriginalName("v_old");
        DBViewAlertParam<TrinoView> alertParam = new DBViewAlertParam<>(view);
        alertParam.setDbName("memory");
        alertParam.setSchema("default");
        alertParam.setViewName("v_item");
        TrinoViewAlertSqlGenerator generator = new TrinoViewAlertSqlGenerator();
        List<String> alertSqls = generator.generate(alertParam);
        assertEquals(1, alertSqls.size());
        String sql = alertSqls.getFirst();
        assertTrue(sql, sql.contains("ALTER VIEW \"memory\".\"default\".\"v_old\" RENAME TO \"memory\".\"default\".\"v_item\""));
        assertTrue(sql, sql.contains("CREATE OR REPLACE VIEW \"memory\".\"default\".\"v_item\" AS SELECT id FROM \"memory\".\"default\".\"t_item\""));
    }

    @Test
    public void showCreateNormalizationAndViewExtraction() {
        String show = "CREATE TABLE memory.default.t (\n   id bigint\n)";
        assertEquals(show + ";", TrinoDdlUtil.normalizeShowCreateTable(show));
        assertEquals("CREATE VIEW memory.default.t;", TrinoDdlUtil.normalizeShowCreateTable("CREATE VIEW memory.default.t;"));
        String viewCreate = "CREATE VIEW memory.default.v SECURITY DEFINER AS\nSELECT\n  id\n, name\nFROM\n  memory.default.t\n";
        assertEquals("SELECT\n  id\n, name\nFROM\n  memory.default.t",
                TrinoDdlUtil.extractViewQuery(viewCreate));
        assertNull(TrinoDdlUtil.extractViewQuery("not a view"));
        assertEquals(List.of("CREATE TABLE memory.default.t;"), TrinoDdlUtil.normalizeShowCreateStatements(
                List.of("CREATE TABLE memory.default.t;", " ")));
    }

    @Test
    public void columnTypeHandlesComplexAndSize() {
        TrinoColumn arr = new TrinoColumn("tags");
        arr.setType("ARRAY");
        arr.setFullType("array(varchar)");
        assertEquals("array(varchar)", TrinoDdlUtil.columnType(arr));
        TrinoColumn dec = new TrinoColumn("amount");
        dec.setType("DECIMAL");
        dec.setSize(12);
        dec.setDigits(2);
        assertEquals("DECIMAL(12, 2)", TrinoDdlUtil.columnType(dec));
        TrinoColumn varchar = new TrinoColumn("name");
        varchar.setType("VARCHAR");
        assertEquals("VARCHAR", TrinoDdlUtil.columnType(varchar));
        varchar.setSize(32);
        assertEquals("VARCHAR(32)", TrinoDdlUtil.columnType(varchar));
    }
}
