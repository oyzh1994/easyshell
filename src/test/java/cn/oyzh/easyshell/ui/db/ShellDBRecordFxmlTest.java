package cn.oyzh.easyshell.ui.db;

import cn.oyzh.easyshell.db.record.ShellDBRecordTargets;
import cn.oyzh.easyshell.db.record.ShellDBRecordUtil;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 统一数据库记录页装载与基础适配测试。
 */
public class ShellDBRecordFxmlTest {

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

    @Test
    public void recordPageLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/record/shellDBRecordTab.fxml");
                assertTrue(result.getController() instanceof ShellDBRecordTabController);
                assertNotNull(result.getNode());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("record page FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("record page FXML load failed", error.get());
        }
    }

    @Test
    public void unsupportedSourceIsRejected() {
        assertNull(ShellDBRecordTargets.of(null));
        assertNull(ShellDBRecordTargets.of(new Object()));
    }

    @Test
    public void primaryKeyDetectionHandlesSequence() {
        MysqlColumn id = new MysqlColumn("id");
        id.setPrimaryKey(true);
        assertTrue(ShellDBRecordUtil.hasPrimaryKey(List.of(id)));
        assertFalse(ShellDBRecordUtil.hasPrimaryKey(List.of(new MysqlColumn("name"))));
        assertFalse(ShellDBRecordUtil.hasPrimaryKey(null));
    }
}
