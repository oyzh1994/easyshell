package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2RecordProperty;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import javafx.beans.value.ObservableValue;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 记录页状态监听器键值契约。
 *
 * <p>记录属性（{@code XxxRecordProperty#setChanged}）通知时按「库/模式名:表名」查监听器，
 * 记录页注册的键值必须与之一致，否则单元格改完「应用」按钮一直是禁用的，
 * Ctrl+S 也会被 apply 的启用判断直接挡掉。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class RecordStatusListenerKeyTest {

    /**
     * 记录页注册键值不能带 :table/:view 后缀
     *
     * @throws Exception 异常
     */
    @Test
    public void recordControllerKeyMatchesRecordProperty() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/db/record/ShellDBRecordTabController.java"));
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");

        assertTrue(stripped, stripped.contains("target.scope() + \":\" + target.objectName()"));
        assertFalse(stripped, stripped.contains("(target.view() ? \":view\" : \":table\")"));
    }

    /**
     * 记录属性按「库:表」键值通知到监听器
     */
    @Test
    public void recordPropertyNotifiesListenerWithScopeKey() {
        MysqlColumn column = new MysqlColumn("c_int");
        column.setDbName("demo2");
        column.setTableName("complex_types");

        AtomicInteger counter = new AtomicInteger();
        DBStatusListener listener = new DBStatusListener("demo2:complex_types") {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                counter.incrementAndGet();
            }
        };

        MysqlRecordProperty property = new MysqlRecordProperty(null, column, 1, false);
        property.setChanged(true);

        assertEquals(1, counter.get());
        DBStatusListenerManager.removeListener(listener);
    }

    /**
     * H2 记录属性按「模式名:表名」通知监听器
     *
     * <p>H2 是库+模式结构，记录页 scope 取模式名，字段 dbName 是库名；
     * 用库名拼键会通知不到控制器，单元格改完 apply/Ctrl+S 一直禁用。</p>
     */
    @Test
    public void h2RecordPropertyNotifiesListenerWithSchemaKey() {
        H2Column column = new H2Column("c_int");
        column.setDbName("easyshell");
        column.setSchema("DEMO");
        column.setTableName("object_test");

        AtomicInteger schemaHits = new AtomicInteger();
        DBStatusListener schemaListener = new DBStatusListener("DEMO:object_test") {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                schemaHits.incrementAndGet();
            }
        };
        AtomicInteger dbHits = new AtomicInteger();
        DBStatusListener dbListener = new DBStatusListener("easyshell:object_test") {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                dbHits.incrementAndGet();
            }
        };

        try {
            H2RecordProperty property = new H2RecordProperty(null, column, 1, false);
            property.setChanged(true);

            assertEquals("模式名键应收到通知", 1, schemaHits.get());
            assertEquals("库名键不应再收到通知", 0, dbHits.get());
        } finally {
            DBStatusListenerManager.removeListener(schemaListener);
            DBStatusListenerManager.removeListener(dbListener);
        }
    }

    /**
     * H2 字段没有模式名时回退到库名，保持旧行为
     */
    @Test
    public void h2RecordPropertyFallsBackToDbNameWithoutSchema() {
        H2Column column = new H2Column("c_int");
        column.setDbName("easyshell");
        column.setTableName("object_test");

        AtomicInteger counter = new AtomicInteger();
        DBStatusListener listener = new DBStatusListener("easyshell:object_test") {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                counter.incrementAndGet();
            }
        };

        try {
            H2RecordProperty property = new H2RecordProperty(null, column, 1, false);
            property.setChanged(true);
            assertEquals(1, counter.get());
        } finally {
            DBStatusListenerManager.removeListener(listener);
        }
    }
}
