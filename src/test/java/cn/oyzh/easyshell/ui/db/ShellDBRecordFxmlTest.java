package cn.oyzh.easyshell.ui.db;

import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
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
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBRecordFxmlTest {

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
     * 执行记录PageLoads处理
     *
     * @throws Throwable 异常
     */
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

    /**
     * 执行unsupported来源IsRejected处理
     */
    @Test
    public void unsupportedSourceIsRejected() {
        assertNull(ShellRecordTargets.of(null));
        assertNull(ShellRecordTargets.of(new Object()));
    }

    /**
     * 执行primary键DetectionHandlesSequence处理
     */
    @Test
    public void primaryKeyDetectionHandlesSequence() {
        MysqlColumn id = new MysqlColumn("id");
        id.setPrimaryKey(true);
        assertTrue(ShellRecordUtil.hasPrimaryKey(List.of(id)));
        assertFalse(ShellRecordUtil.hasPrimaryKey(List.of(new MysqlColumn("name"))));
        assertFalse(ShellRecordUtil.hasPrimaryKey(null));
    }

    /**
     * 只读目标（如 SQLite 视图）不能更新/删除记录，缺少主键警告不应显示。
     * 可编辑目标仍按是否具备主键决定是否告警。
     */
    @Test
    public void missingPrimaryKeyWarningOnlyForEditableTargets() {
        List<MysqlColumn> noKeyColumns = List.of(new MysqlColumn("name"));
        // 只读目标（SQLite 视图等）：即使没有主键也不告警
        assertFalse(ShellRecordUtil.shouldWarnMissingPrimaryKey(false, noKeyColumns));
        assertFalse(ShellRecordUtil.shouldWarnMissingPrimaryKey(false, null));
        // 可编辑且无主键：告警
        assertTrue(ShellRecordUtil.shouldWarnMissingPrimaryKey(true, noKeyColumns));
        // 可编辑且有主键：不告警
        MysqlColumn id = new MysqlColumn("id");
        id.setPrimaryKey(true);
        assertFalse(ShellRecordUtil.shouldWarnMissingPrimaryKey(true, List.of(id)));
    }
}
