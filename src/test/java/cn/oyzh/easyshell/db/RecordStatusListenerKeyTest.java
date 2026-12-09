package cn.oyzh.easyshell.db;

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
}
