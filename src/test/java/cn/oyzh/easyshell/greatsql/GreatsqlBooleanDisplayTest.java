package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlRecordUtil;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.plus.gui.text.field.BooleanTextFiled;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * GreatsqlBooleanDisplayTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlBooleanDisplayTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 执行tinyIntOneUsesBoolean控件Formatting处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void tinyIntOneUsesBooleanControlAndFormatting() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                GreatsqlColumn column = new GreatsqlColumn("c_bool");
                column.setType("TINYINT(1)");

                assertTrue(column.supportBoolean());
                assertTrue(DBNodeUtil.getNode(false, column) instanceof BooleanTextFiled);
                assertTrue(DBNodeUtil.getNode(true, column) instanceof BooleanTextFiled);
                assertEquals("false", ShellGreatsqlRecordUtil.formatValue(false, column));
                assertEquals("true", ShellGreatsqlRecordUtil.formatValue(true, column));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("Boolean display test timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("Boolean display test failed", error.get());
        }
    }
}
