package cn.oyzh.easyshell.greatsql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryEditor;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertTrue;

/**
 * GreatsqlQueryEditorProbeTempTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class GreatsqlQueryEditorProbeTempTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    @Test
    public void probe() throws Throwable {
        AtomicReference<Throwable> err = new AtomicReference<>();
        AtomicReference<String> out = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellGreatsqlQueryEditor editor = new ShellGreatsqlQueryEditor();
                editor.initNode();
                editor.text("DELETE FROM trigger_target WHERE action_at < DATE_SUB(NOW(), INTERVAL 1 DAY)");
                out.set("after text: [" + editor.getText() + "]");
                editor.forgetHistory();
                out.set(out.get() + " after forget: [" + editor.getText() + "]");
            } catch (Throwable ex) {
                err.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (err.get() != null) {
            JulLog.error("Exception caught", err.get());
        }
        System.out.println("PROBE-EDITOR " + out.get());
        if (err.get() != null) {
            throw err.get();
        }
    }
}