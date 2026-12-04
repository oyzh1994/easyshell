package cn.oyzh.easyshell.mysql;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.table.MysqlTable;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * MySQL 建表字段长度测试。
 */
public class MysqlTableCreateLengthTest {

    @Before
    public void setUp() {
        ShellMysqlColumnUtil.init();
    }

    @Test
    public void testVarcharUsesSpecifiedSize() {
        MysqlColumn name = new MysqlColumn("name");
        name.setType("VARCHAR");
        name.setSize(11);

        String sql = MysqlTableCreateSqlGenerator.generateSqlSingle(this.param(name));
        assertTrue(sql, sql.contains("`name` VARCHAR(11)"));
    }

    @Test
    public void testRequiredStringAndBinarySizesHaveSafeFallback() {
        MysqlColumn id = new MysqlColumn("id");
        id.setType("INT");

        MysqlColumn name = new MysqlColumn("name");
        name.setType("VARCHAR");

        MysqlColumn data = new MysqlColumn("data");
        data.setType("VARBINARY");

        DBTableCreateParam<MysqlTable> param = this.param(id, name, data);
        String sql = MysqlTableCreateSqlGenerator.generateSqlSingle(param);
        assertTrue(sql, sql.contains("`name` VARCHAR(255)"));
        assertTrue(sql, sql.contains("`data` VARBINARY(65535)"));
        assertFalse(sql, sql.contains("`id` INT(255)"));
    }

    @Test
    public void testNewColumnSizeSuggestionIsWrittenToModelAcrossDialects() throws Exception {
        // 建议长度的回填逻辑已上提到共享助手，各方言 ColumnControl 只负责委派
        String helper = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/db/ShellDBColumnControlHelper.java"));
        assertTrue(helper, helper.contains("textField.setValue(suggestValue);"));
        assertTrue(helper, helper.contains("column.setSize(suggestValue);"));
        assertTrue(helper,
                helper.contains("column.isCreated() && column.getSize() == null && column.supportSize()"));

        for (String dialect : List.of("mysql", "mariadb", "oracle", "postgresql", "sqlserver", "dameng")) {
            String source = Files.readString(Path.of(
                    "src/main/java/cn/oyzh/easyshell", dialect, "column",
                    this.columnControl(dialect)));
            assertTrue(dialect, source.contains("ShellDBColumnControlHelper.sizeControl("));
        }
    }

    private DBTableCreateParam<MysqlTable> param(MysqlColumn... columns) {
        MysqlTable table = new MysqlTable();
        table.setDbName("demo");
        table.setName("length_test");

        DBTableCreateParam<MysqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(columns)));
        return param;
    }

    private String columnControl(String dialect) {
        if ("sqlserver".equals(dialect)) {
            return "SqlServerColumnControl.java";
        }
        return Character.toUpperCase(dialect.charAt(0)) + dialect.substring(1)
                + "ColumnControl.java";
    }
}
