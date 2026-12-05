package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.sqlite.foreignKey.SQLiteForeignKey;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

/**
 * SQLite 外键设计组件测试。
 *
 * @since 2026-11-03
 */
public class SQLiteForeignKeyControlTest {

    /**
     * 测试Foreign键Controls加载数据库Metadata
     *
     * @throws Exception 异常
     */
    @Test
    public void testForeignKeyControlsLoadDatabaseMetadata() throws Exception {
        String control = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/sqlite/foreignKey/SQLiteForeignKeyControl.java"));
        assertTrue(control.contains("new ShellDBFieldTextFiled("));
        assertTrue(control.contains("new ShellDBTableComboBox("));
        assertTrue(control.contains("this.dbClient.selectColumns(new DBColumnSelectParam(null, null, this.getReferencedTable()))"));
        assertTrue(control.contains("this.referencedTableProperty().addListener"));

        String tableComboBox = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/fx/db/table/ShellDBTableComboBox.java"));
        assertTrue(tableComboBox.contains("client.selectTablesSimple(database, schema)"));

        String controller = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/sqlite/table/ShellSqliteTableDesignTabController.java"));
        assertTrue(controller.contains("private void initForeignKeyTable()"));
        assertTrue(controller.contains("foreignKey.setColumnList(this.columnTable.getItems())"));
        assertTrue(controller.contains("foreignKey.setDbClient(this.client)"));
    }

    /**
     * 测试Referenced表UsesObservable值
     */
    @Test
    public void testReferencedTableUsesObservableValue() {
        SQLiteForeignKey foreignKey = new SQLiteForeignKey();
        foreignKey.setReferencedTable("parent");
        assertEquals("parent", foreignKey.getReferencedTable());
        assertEquals("parent", foreignKey.referencedTableProperty().get());

        foreignKey.referencedTableProperty().set("parent_new");
        assertEquals("parent_new", foreignKey.getReferencedTable());
    }
}
