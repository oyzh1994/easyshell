package cn.oyzh.easyshell.greatsql;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * GreatSQL 建表字段长度测试。
 */
public class GreatsqlTableCreateLengthTest {

    /**
     * 初始化测试环境
     */
    @Before
    public void setUp() {
        ShellGreatsqlColumnUtil.init();
    }

    /**
     * 测试VarcharUsesSpecified大小
     */
    @Test
    public void testVarcharUsesSpecifiedSize() {
        GreatsqlColumn name = new GreatsqlColumn("name");
        name.setType("VARCHAR");
        name.setSize(11);

        String sql = DBTableCreateSqlGenerator.generateSqlSingle(this.param(name), GreatsqlTableCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("`name` VARCHAR(11)"));
    }

    /**
     * 测试Required字符串BinarySizesHaveSafeFallback
     */
    @Test
    public void testRequiredStringAndBinarySizesHaveSafeFallback() {
        GreatsqlColumn id = new GreatsqlColumn("id");
        id.setType("INT");

        GreatsqlColumn name = new GreatsqlColumn("name");
        name.setType("VARCHAR");

        GreatsqlColumn data = new GreatsqlColumn("data");
        data.setType("VARBINARY");

        DBTableCreateParam<GreatsqlTable> param = this.param(id, name, data);
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, GreatsqlTableCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("`name` VARCHAR(255)"));
        assertTrue(sql, sql.contains("`data` VARBINARY(65535)"));
        assertFalse(sql, sql.contains("`id` INT(255)"));
    }

    /**
     * 测试New列大小SuggestionIsWrittenTo模型AcrossDialects
     *
     * @throws Exception 异常
     */
    @Test
    public void testNewColumnSizeSuggestionIsWrittenToModelAcrossDialects() throws Exception {
        // 建议长度的回填逻辑已上提到共享助手，各方言 ColumnControl 只负责委派
        String helper = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/db/ShellDBColumnControlHelper.java"));
        assertTrue(helper, helper.contains("textField.setValue(suggestValue);"));
        assertTrue(helper, helper.contains("column.setSize(suggestValue);"));
        // 类型变更后的长度补齐也要走共享逻辑：新建字段和已存在字段改类型都要补，
        // 否则会生成 VARCHAR 这种没长度的非法定义
        assertTrue(helper, helper.contains("applySuggestSize(column);"));
        assertTrue(helper, helper.contains("column.getSize() != null || !column.supportSize()"));

        for (String dialect : List.of("mysql", "mariadb", "greatsql", "oracle", "postgresql", "sqlserver", "dameng")) {
            String source = Files.readString(Path.of(
                    "src/main/java/cn/oyzh/easyshell", dialect, "column",
                    this.columnControl(dialect)));
            assertTrue(dialect, source.contains("ShellDBColumnControlHelper.sizeControl("));
        }
    }

    /**
     * 获取参数
     *
     * @param columns 参数
     * @return 处理结果
     */
    private DBTableCreateParam<GreatsqlTable> param(GreatsqlColumn... columns) {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName("demo");
        table.setName("length_test");

        DBTableCreateParam<GreatsqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(columns)));
        return param;
    }

    /**
     * 获取列控件
     *
     * @param dialect 参数
     * @return 结果字符串
     */
    private String columnControl(String dialect) {
        if ("sqlserver".equals(dialect)) {
            return "SqlServerColumnControl.java";
        }
        return Character.toUpperCase(dialect.charAt(0)) + dialect.substring(1)
                + "ColumnControl.java";
    }
}
