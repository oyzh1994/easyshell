package cn.oyzh.easyshell.polardb;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.easyshell.polardb.object.PolardbColumn;
import cn.oyzh.easyshell.polardb.generator.table.PolardbTableAlertSqlGenerator;
import cn.oyzh.easyshell.polardb.generator.table.PolardbTableCreateSqlGenerator;
import cn.oyzh.easyshell.polardb.object.PolardbTable;
import cn.oyzh.easyshell.util.polardb.ShellPolardbColumnUtil;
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
 * PolarDB 生成列设计与 DDL 测试。
 */
public class PolardbGeneratedColumnTest {

    /**
     * 初始化测试环境
     */
    @Before
    public void setUp() {
        ShellPolardbColumnUtil.init();
    }

    /**
     * 执行createsVirtualStoredColumns处理
     */
    @Test
    public void createsVirtualAndStoredColumns() {
        PolardbColumn name = column("name", "VARCHAR", 100);
        PolardbColumn virtual = column("name_virtual", "VARCHAR", 100);
        virtual.setGenerated(true);
        virtual.setGeneratedExpression("CONCAT(`name`, '-v')");
        virtual.setGeneratedStorage("VIRTUAL");
        PolardbColumn stored = column("name_stored", "VARCHAR", 100);
        stored.setGenerated(true);
        stored.setGeneratedExpression("CONCAT(`name`, '-s')");
        stored.setGeneratedStorage("STORED");

        DBTableCreateParam<PolardbTable> param = new DBTableCreateParam<>(table());
        param.setTable(table());
        param.setColumns(DBColumns.of(List.of(name, virtual, stored)));
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, PolardbTableCreateSqlGenerator.class);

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
        PolardbColumn generated = column("name_upper", "VARCHAR", 100);
        generated.setCreated(true);
        generated.setGenerated(true);
        generated.setGeneratedExpression("UPPER(`name`)");
        generated.setGeneratedStorage("VIRTUAL");

        DBTableAlertParam<PolardbTable> param = new DBTableAlertParam<>(table());
        param.setTable(table());
        param.setColumns(DBColumns.of(List.of(generated)));
        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PolardbTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" ADD COLUMN `name_upper` VARCHAR(100) "
                + "GENERATED ALWAYS AS (UPPER(`name`)) VIRTUAL"));

        PolardbColumn rebuilt = column("name_upper", "VARCHAR", 100);
        rebuilt.setGenerated(false);
        rebuilt.setGeneratedStorage(null);
        rebuilt.setGenerated(true);
        rebuilt.setGeneratedStorage("VIRTUAL");
        rebuilt.setGeneratedExpression("UPPER(`name`)");
        rebuilt.setChanged(true);
        param.setColumns(DBColumns.of(List.of(rebuilt)));
        sql = DBTableAlertSqlGenerator.generateSqlSingle(param, PolardbTableAlertSqlGenerator.class);
        assertTrue(sql, sql.contains(" DROP COLUMN `name_upper`,\n"
                + " ADD COLUMN `name_upper` VARCHAR(100) "
                + "GENERATED ALWAYS AS (UPPER(`name`)) VIRTUAL"));

        PolardbColumn invalid = column("invalid_generated", "VARCHAR", 100);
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
        assertEquals(expected, ShellPolardbHelper.unescapeGenerationExpression(escaped));
    }

    /**
     * 执行designUiContainsGenerated列Controls处理
     *
     * @throws Exception 异常
     */
    @Test
    public void designUiContainsGeneratedColumnControls() throws Exception {
        String fxml = Files.readString(Path.of(
                "src/main/resources/tabs/polardb/table/shellPolardbTableColumnExtra.fxml"));
        String controller = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/polardb/table/ShellPolardbTableColumnExtraController.java"));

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
    private static PolardbTable table() {
        PolardbTable table = new PolardbTable();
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
    private static PolardbColumn column(String name, String type, int size) {
        PolardbColumn column = new PolardbColumn(name);
        column.setType(type);
        column.setSize(size);
        column.setNullable(true);
        return column;
    }
}
