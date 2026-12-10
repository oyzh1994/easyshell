package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * SQLite索引设计组件测试。
 *
 * @since 2026-11-03
 */
public class SQLiteIndexControlTest {

    /**
     * 测试索引PartsAreParsedFromDefinition
     */
    @Test
    public void testIndexPartsAreParsedFromDefinition() {
        SQLiteIndex control = new SQLiteIndex();
        control.setName("idx_item");
        control.setTableName("item");
        control.setDefinition("CREATE UNIQUE INDEX \"idx(item)\" ON item "
                + "(lower(name), status COLLATE NOCASE DESC) WHERE status = 1 AND name <> '(';");

        assertEquals("lower(name), status COLLATE NOCASE DESC", control.getColumnDefinition());
        assertEquals("status = 1 AND name <> '('", control.getWhere());
        assertEquals("NORMAL", control.getIndexType());
        assertTrue(control.isUnique());
        assertEquals(java.util.List.of("lower(name)", "status"), control.getColumnNames());
    }

    /**
     * 测试Normal索引类型Is默认值
     */
    @Test
    public void testNormalIndexTypeIsDefault() {
        SQLiteIndex control = new SQLiteIndex();
        control.setDefinition("CREATE INDEX IF NOT EXISTS main.idx_item ON item (id);");

        assertEquals("id", control.getColumnDefinition());
        assertEquals("", control.getWhere());
        assertEquals("NORMAL", control.getIndexType());
    }

    /**
     * 测试列OrderIsPreserved
     */
    @Test
    public void testColumnOrderIsPreserved() {
        SQLiteIndex control = new SQLiteIndex();
        control.setDefinition("CREATE INDEX idx_item ON item (z, a, m, b, y);");

        assertEquals(java.util.List.of("z", "a", "m", "b", "y"), control.getColumnNames());
    }

    /**
     * 测试ParenthesesInQuoted表名称AreIgnored
     */
    @Test
    public void testParenthesesInQuotedTableNameAreIgnored() {
        SQLiteIndex control = new SQLiteIndex();
        control.setDefinition("CREATE INDEX idx_item ON \"item(log)\" (id) WHERE id > 0;");

        assertEquals("id", control.getColumnDefinition());
        assertEquals("id > 0", control.getWhere());
    }

    /**
     * 测试列控件UsesSqlite字段Selector
     *
     * @throws Exception 异常
     */
    @Test
    public void testColumnControlUsesSqliteFieldSelector() throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/cn/oyzh/easyshell/sqlite/object/SQLiteIndex.java"));
        String controller = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/db/table/ShellDBTableDesignTabController.java"));
        String target = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java"));

        assertTrue(source.contains("new ShellDBIndexFieldTextFiled("));
        assertTrue(controller.contains("this.target.initDesignIndex(index,"));
        assertTrue(target.contains("base.setColumnList(columns)"));
    }
}
