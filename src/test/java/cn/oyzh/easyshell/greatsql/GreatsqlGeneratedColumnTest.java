package cn.oyzh.easyshell.greatsql;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.table.GreatsqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * GreatSQL 生成列设计与 DDL 测试。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlGeneratedColumnTest {

    /**
     * 初始化测试环境
     */
    @Before
    public void setUp() {
        ShellGreatsqlColumnUtil.init();
    }

    /**
     * 执行createsVirtualStoredColumns处理
     */
    @Test
    public void createsVirtualAndStoredColumns() {
        GreatsqlColumn name = column("name", "VARCHAR", 100);
        GreatsqlColumn virtual = column("name_virtual", "VARCHAR", 100);
        virtual.setGenerated(true);
        virtual.setGeneratedExpression("CONCAT(`name`, '-v')");
        virtual.setGeneratedStorage("VIRTUAL");
        GreatsqlColumn stored = column("name_stored", "VARCHAR", 100);
        stored.setGenerated(true);
        stored.setGeneratedExpression("CONCAT(`name`, '-s')");
        stored.setGeneratedStorage("STORED");

        DBTableCreateParam<GreatsqlTable> param = new DBTableCreateParam<>(table());
        param.setTable(table());
        param.setColumns(DBColumns.of(List.of(name, virtual, stored)));
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, GreatsqlTableCreateSqlGenerator.class);

        assertTrue(sql, sql.contains("`name_virtual` VARCHAR(100) GENERATED ALWAYS AS "
                + "(CONCAT(`name`, '-v')) VIRTUAL"));
        assertTrue(sql, sql.contains("`name_stored` VARCHAR(100) GENERATED ALWAYS AS "
                + "(CONCAT(`name`, '-s')) STORED"));
        assertFalse(sql, sql.contains("`name_virtual` VARCHAR(100) DEFAULT"));
    }

    /**
     * 执行altersGeneratedColumnsRejectsMissingExpression处理
     */
    @Test
    public void altersGeneratedColumnsAndRejectsMissingExpression() {
        GreatsqlColumn generated = column("name_upper", "VARCHAR", 100);
        generated.setCreated(true);
        generated.setGenerated(true);
        generated.setGeneratedExpression("UPPER(`name`)");
        generated.setGeneratedStorage("VIRTUAL");

        DBTableAlertParam<GreatsqlTable> param = new DBTableAlertParam<>(table());
        param.setTable(table());
        param.setColumns(DBColumns.of(List.of(generated)));
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, GreatsqlTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" ADD COLUMN `name_upper` VARCHAR(100) "
                + "GENERATED ALWAYS AS (UPPER(`name`)) VIRTUAL"));

        GreatsqlColumn rebuilt = column("name_upper", "VARCHAR", 100);
        rebuilt.setGenerated(false);
        rebuilt.setGeneratedStorage(null);
        rebuilt.setGenerated(true);
        rebuilt.setGeneratedStorage("VIRTUAL");
        rebuilt.setGeneratedExpression("UPPER(`name`)");
        rebuilt.setChanged(true);
        param.setColumns(DBColumns.of(List.of(rebuilt)));
        sql = DBTableAlertSqlGenerator.generateSqlSingle(param, GreatsqlTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" DROP COLUMN `name_upper`,\n"
                + " ADD COLUMN `name_upper` VARCHAR(100) "
                + "GENERATED ALWAYS AS (UPPER(`name`)) VIRTUAL"));

        GreatsqlColumn invalid = column("invalid_generated", "VARCHAR", 100);
        invalid.setGenerated(true);
        assertTrue(invalid.isInvalid());
    }

    /**
     * 执行unescapesInformationSchemaGenerationExpression处理
     */
    @Test
    public void unescapesInformationSchemaGenerationExpression() {
        String escaped = "concat(`name`,_utf8mb4\\'a\\\\\\'b\\',_utf8mb4\\'C:\\\\\\\\tmp\\')";
        String expected = "concat(`name`,_utf8mb4'a\\'b',_utf8mb4'C:\\\\tmp')";
        assertEquals(expected, ShellGreatsqlHelper.unescapeGenerationExpression(escaped));
    }

    /**
     * GreatSQL 的 CHECK_CLAUSE 会比标准 SQL 多转义一层，直接拼接会报语法错误
     */
    @Test
    public void unescapesInformationSchemaCheckClause() {
        String escaped = "(`status` in (_utf8mb4\\'NEW\\',_utf8mb4\\'ACTIVE\\',_utf8mb4\\'CLOSED\\'))";
        String expected = "(`status` in (_utf8mb4'NEW',_utf8mb4'ACTIVE',_utf8mb4'CLOSED'))";
        assertEquals(expected, ShellGreatsqlHelper.unescapeCheckClause(escaped));

        String literalEscaped = "(`v` <> _utf8mb4\\'a\\\\\\'b\\')";
        String literalExpected = "(`v` <> _utf8mb4'a\\'b')";
        assertEquals(literalExpected, ShellGreatsqlHelper.unescapeCheckClause(literalEscaped));
    }

    /**
     * 执行designUiContainsGenerated列Controls处理
     *
     * @throws Exception 异常
     */
    @Test
    public void designUiContainsGeneratedColumnControls() throws Exception {
        String fxml = Files.readString(Path.of(
                "src/main/resources/tabs/greatsql/table/shellGreatsqlTableColumnExtra.fxml"));
        String controller = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/greatsql/table/ShellGreatsqlTableColumnExtraController.java"));

        assertTrue(fxml.contains("fx:id=\"columnKind\""));
        assertTrue(fxml.contains("fx:id=\"generatedExpression\""));
        assertTrue(fxml.contains("fx:id=\"generatedStorage\""));
        assertTrue(controller.contains("normalizeGeneratedAttributes()"));
        assertTrue(controller.contains("setGeneratedExpression("));
        assertTrue(controller.contains("setGeneratedStorage("));
    }

    /**
     * 获取表
     *
     * @return 处理结果
     */
    private static GreatsqlTable table() {
        GreatsqlTable table = new GreatsqlTable();
        table.setDbName("demo");
        table.setName("generated_test");
        return table;
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static GreatsqlColumn column(String name, String type, int size) {
        GreatsqlColumn column = new GreatsqlColumn(name);
        column.setType(type);
        column.setSize(size);
        column.setNullable(true);
        return column;
    }
}
