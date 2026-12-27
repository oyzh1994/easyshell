package cn.oyzh.easyshell.ui.connect;

import cn.oyzh.easyshell.controller.connect.zk.ShellAddZKConnectController;
import cn.oyzh.easyshell.controller.connect.zk.ShellUpdateZKConnectController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.zk.ShellZKAuthMethodComboBox;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * ShellZKFxmlTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellZKFxmlTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 验证ZK新增连接窗口FXML可加载，认证配置已合并到基础页
     *
     * @throws Throwable 异常
     */
    @Test
    public void addZkConnectFxmlLoads() throws Throwable {
        FXMLResult result = load("/fxml/connect/zk/shellAddZKConnect.fxml");
        assertTrue(result.getController() instanceof ShellAddZKConnectController);
        Parent parent = (Parent) result.getNode();
        assertAuthFields(parent);
    }

    /**
     * 验证ZK修改连接窗口FXML可加载，认证配置已合并到基础页
     *
     * @throws Throwable 异常
     */
    @Test
    public void updateZkConnectFxmlLoads() throws Throwable {
        FXMLResult result = load("/fxml/connect/zk/shellUpdateZKConnect.fxml");
        assertTrue(result.getController() instanceof ShellUpdateZKConnectController);
        Parent parent = (Parent) result.getNode();
        assertAuthFields(parent);
    }

    private static void assertAuthFields(Parent parent) {
        Object authMethod = parent.lookup("#authMethod");
        assertTrue(authMethod instanceof ShellZKAuthMethodComboBox);
        ShellZKAuthMethodComboBox comboBox = (ShellZKAuthMethodComboBox) authMethod;
        assertEquals("Digest", comboBox.getSelectedItem());
        assertEquals(ShellConnect.ZK_AUTH_DIGEST, comboBox.getAuthMethod());
        assertNotNull(parent.lookup("#authUser"));
        assertNotNull(parent.lookup("#authPassword"));
        assertNull(parent.lookup("#saslTab"));
        assertNull(parent.lookup("#saslAuth"));
        assertNull(parent.lookup("#saslType"));
        assertNull(parent.lookup("#saslUser"));
        assertNull(parent.lookup("#saslPassword"));
    }

    private static FXMLResult load(String fxml) throws Throwable {
        AtomicReference<FXMLResult> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult loaded = FXMLLoaderExt.loadFromUrl(fxml);
                if (loaded != null && loaded.getNode() instanceof Parent parent) {
                    parent.applyCss();
                    parent.layout();
                }
                result.set(loaded);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        assertNotNull(result.get());
        return result.get();
    }
}
