package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordProperty;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlRecordUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.plus.gui.text.field.TimeTextField;
import javafx.scene.Node;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL TIME WITH TIME ZONE 字段回显回归。
 *
 * <p>查询结果读取 timetz 时使用 getString 保留时区偏移（如 09:30:15+08），
 * 列类型是 TIME WITH TIME ZONE 会生成 TimeTextField；TimeTextField 若只处理 Date，
 * 字符串值不会写入文本，导致查询结果和记录页该列显示为空。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class PostgresqlTimeWithTimeZoneDisplayTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellPostgresqlColumnUtil.init();
    }

    /**
     * 带时区时间字符串生成编辑控件后应回显原值
     *
     * @throws Throwable 异常
     */
    @Test
    public void timetzValueIsDisplayedInEditableNode() throws Throwable {
        runOnFx(() -> {
            PostgresqlColumn column = new PostgresqlColumn();
            column.setName("c_timetz");
            column.setType("TIME WITH TIME ZONE");
            column.setNullable(true);
            DBColumns<PostgresqlColumn> columns = new DBColumns<>(List.of(column));
            PostgresqlRecord record = new PostgresqlRecord(columns, false);
            record.putValue(column, "09:30:15+08");
            PostgresqlRecordProperty property = (PostgresqlRecordProperty) record.getProperty("c_timetz");
            assertNotNull(property);
            Object rendered = property.getValue();
            assertTrue("timetz 应生成 TimeTextField，实际: " + rendered, rendered instanceof TimeTextField);
            assertEquals("09:30:15+08", ((TimeTextField) rendered).getText());
        });
    }

    /**
     * 直接通过记录工具取节点也应回显带时区时间字符串
     *
     * @throws Throwable 异常
     */
    @Test
    public void timetzValueIsPreservedByGetNode() throws Throwable {
        runOnFx(() -> {
            PostgresqlColumn column = new PostgresqlColumn();
            column.setName("c_timetz");
            column.setType("TIME WITH TIME ZONE");
            column.setNullable(true);
            Node node = ShellPostgresqlRecordUtil.getNode(null, "09:30:15+08", column);
            assertTrue("timetz 应生成 TimeTextField，实际: " + node, node instanceof TimeTextField);
            assertEquals("09:30:15+08", ((TimeTextField) node).getText());
            assertEquals("09:30:15+08", ShellPostgresqlRecordUtil.formatValue("09:30:15+08", column));
        });
    }

    private static void runOnFx(ThrowingRunnable runnable) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        javafx.application.Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX runnable timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }
}
