package cn.oyzh.easyshell.db.data;

import cn.oyzh.easyshell.data.h2.dto.H2DataExportTable;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataExportCollection;
import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataExportTable;
import cn.oyzh.easyshell.db.data.adapter.H2DataAdapter;
import cn.oyzh.easyshell.db.data.adapter.MongoDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.SqliteDataAdapter;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 数据导出包装对象选中状态传递测试。
 *
 * <p>查询导出在方言专用 DTO 上预置选中标记，导出页通过适配器的
 * {@code wrapExportTable} 读取该标记，决定第二步是否默认勾选查询结果。
 * SQLite/H2/Mongo 走专用 DTO 包装路径，必须完整传递选中状态。</p>
 *
 * @since 2026-12-15
 */
public class ShellDataExportWrapSelectedTest {

    /**
     * 执行sqliteWrapKeepsSelected处理
     */
    @Test
    public void sqliteWrapKeepsSelected() {
        SQLiteDataExportTable origin = new SQLiteDataExportTable();
        origin.setName("query_result");
        // 先设路径再选中，避免选中监听器触发桌面路径计算带来的环境依赖
        origin.setFilePath("query_result.csv");
        origin.setSelected(true);
        ShellDataExportTable wrapped = new SqliteDataAdapter().wrapExportTable(origin);
        assertTrue("SQLite 查询导出包装后应保留选中状态", wrapped.isSelected());
        assertEquals("query_result", wrapped.getName());
        assertEquals("query_result.csv", wrapped.getFilePath());
    }

    /**
     * 执行sqliteWrapKeepsUnselected处理
     */
    @Test
    public void sqliteWrapKeepsUnselected() {
        SQLiteDataExportTable origin = new SQLiteDataExportTable();
        origin.setName("plain_table");
        origin.setSelected(false);
        assertFalse(new SqliteDataAdapter().wrapExportTable(origin).isSelected());
    }

    /**
     * 执行h2WrapKeepsSelected处理
     */
    @Test
    public void h2WrapKeepsSelected() {
        H2DataExportTable origin = new H2DataExportTable();
        origin.setName("query_result");
        origin.setFilePath("query_result.csv");
        origin.setSelected(true);
        ShellDataExportTable wrapped = new H2DataAdapter().wrapExportTable(origin);
        assertTrue("H2 查询导出包装后应保留选中状态", wrapped.isSelected());
        assertEquals("query_result", wrapped.getName());
    }

    /**
     * 执行mongoWrapKeepsSelected处理
     */
    @Test
    public void mongoWrapKeepsSelected() {
        ShellMongoDataExportCollection origin = new ShellMongoDataExportCollection();
        origin.setName("query_result");
        origin.setFilePath("query_result.csv");
        origin.setColumns(List.of());
        origin.setSelected(true);
        ShellDataExportTable wrapped = new MongoDataAdapter().wrapExportTable(origin);
        assertTrue("Mongo 导出包装后应保留选中状态", wrapped.isSelected());
        assertEquals("query_result", wrapped.getName());
    }

    /**
     * Access 查询导出包装后保留选中状态与导出配置
     */
    @Test
    public void accessWrapKeepsSelected() {
        cn.oyzh.easyshell.data.access.dto.AccessDataExportTable origin =
                new cn.oyzh.easyshell.data.access.dto.AccessDataExportTable();
        origin.setName("query_result");
        origin.setFilePath("query_result.csv");
        cn.oyzh.easyshell.access.object.AccessColumn column =
                new cn.oyzh.easyshell.access.object.AccessColumn("id");
        origin.columns(List.of(column));
        origin.setSelected(true);
        ShellDataExportTable wrapped = new cn.oyzh.easyshell.db.data.adapter.AccessDataAdapter()
                .wrapExportTable(origin);
        assertTrue("Access 查询导出包装后应保留选中状态", wrapped.isSelected());
        assertEquals("query_result", wrapped.getName());
        assertEquals("query_result.csv", wrapped.getFilePath());
        assertEquals(1, wrapped.getColumns().size());
        assertEquals(1, wrapped.getColumnSelected().size());
    }
}
