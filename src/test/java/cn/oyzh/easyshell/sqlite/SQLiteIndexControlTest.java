package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import org.junit.Test;
import cn.oyzh.fx.db.index.DBIndexColumn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * SQLite索引设计组件测试。
 *
 * @since 2026-11-03
 *
 * @author oyzh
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
     * 表设计页加载的索引不应一打开就被标为「已变更」。
     *
     * <p>SQLite 索引从定义语句加载时没有独立的 columns 数据，列控件渲染时会把解析出的
     * 字段通过 setColumns 回填。若原始快照为空，回填就会被误判成变更。</p>
     */
    @Test
    public void testCopiedIndexNotMarkedChangedAfterColumnBackfill() {
        SQLiteIndex source = new SQLiteIndex("idx_item");
        source.setTableName("item");
        source.setDefinition("CREATE INDEX \"idx_item\" ON item (\"id\");");

        // 表设计页通过 ShellDBModelUtil.copyOf 复制索引
        SQLiteIndex copy = new SQLiteIndex();
        copy.copy(source);
        assertFalse("复制后不应为已变更", copy.isChanged());

        // 渲染列控件时会把解析出的字段回填到模型
        copy.setColumns(copy.getIndexColumns());
        assertFalse("列控件回填解析字段不应把索引标为已变更", copy.isChanged());

        // 真正编辑字段后仍应正确标记已变更
        copy.setColumns(java.util.List.of(new DBIndexColumn("name")));
        assertTrue("编辑字段后应标记为已变更", copy.isChanged());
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
