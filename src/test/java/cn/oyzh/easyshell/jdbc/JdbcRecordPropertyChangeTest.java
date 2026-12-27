package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import org.junit.Test;

import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 记录属性变更通知测试。
 * <p>
 * 记录页控制器按「scope:表名」注册监听器启用保存按钮，模式级方言的 scope 是模式名；
 * 字段变更必须按同一键值通知，否则单元格改完保存按钮仍保持禁用。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcRecordPropertyChangeTest {

    /**
     * 模式下变更按「模式名:表名」通知监听器，而不是库名
     */
    @Test
    public void changedNotifiesListenerByScope() {
        JdbcColumn column = new JdbcColumn(Types.SMALLINT);
        column.setName("c_smallint");
        column.setDbName("kingbase");
        column.setSchema("demo");
        column.setTableName("complex_types");
        JdbcRecord record = new JdbcRecord(List.of(column));
        JdbcRecordProperty property = record.putValue(column, 13);
        List<String> events = new ArrayList<>();
        DBStatusListener listener = new DBStatusListener("demo", "complex_types") {
            @Override
            public void changed(javafx.beans.value.ObservableValue<?> observable, Object oldValue, Object newValue) {
                events.add("changed");
            }
        };
        try {
            property.setChanged(true);
            assertEquals("按模式作用域通知记录页监听器", 1, events.size());
            assertTrue(property.isChanged());
        } finally {
            DBStatusListenerManager.removeListener(listener);
        }
    }

    /**
     * 无模式方言（schema 为空）回退库名作为作用域
     */
    @Test
    public void changedFallsBackToDbNameWhenSchemaBlank() {
        JdbcColumn column = new JdbcColumn(Types.INTEGER);
        column.setName("id");
        column.setDbName("mydb");
        column.setTableName("demo_table");
        JdbcRecord record = new JdbcRecord(List.of(column));
        JdbcRecordProperty property = record.putValue(column, 1);
        List<String> events = new ArrayList<>();
        DBStatusListener listener = new DBStatusListener("mydb", "demo_table") {
            @Override
            public void changed(javafx.beans.value.ObservableValue<?> observable, Object oldValue, Object newValue) {
                events.add("changed");
            }
        };
        try {
            property.setChanged(true);
            assertEquals("schema 为空时回退库名通知", 1, events.size());
        } finally {
            DBStatusListenerManager.removeListener(listener);
        }
    }
}
