package cn.oyzh.easyshell.ui.etcd;

import cn.oyzh.easyshell.controller.connect.etcd.ShellAddEtcdConnectController;
import cn.oyzh.easyshell.controller.connect.etcd.ShellUpdateEtcdConnectController;
import cn.oyzh.easyshell.tabs.etcd.ShellEtcdTabController;
import cn.oyzh.easyshell.tabs.etcd.home.ShellEtcdHomeTabController;
import cn.oyzh.easyshell.tabs.etcd.node.ShellEtcdKeyTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdServerTabController;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * etcd界面FXML加载测试
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdFxmlTest {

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
     * 校验etcd连接表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void connectFormsLoad() throws Throwable {
        verify("/fxml/connect/etcd/shellAddEtcdConnect.fxml", ShellAddEtcdConnectController.class, "name", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType", "readonlyMode", "proxyPane", "jumpPane");
        verify("/fxml/connect/etcd/shellUpdateEtcdConnect.fxml", ShellUpdateEtcdConnectController.class, "name", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType", "readonlyMode", "proxyPane", "jumpPane");
    }

    /**
     * 校验etcd主标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/etcd/shellEtcdTab.fxml", ShellEtcdTabController.class, "root", "tabPane", "treeView", "filterKW");
    }

    /**
     * 校验etcd首页标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/etcd/home/shellEtcdHomeTab.fxml", ShellEtcdHomeTabController.class, "serverVersion", "clusterVersion", "clusterId", "memberId", "revision", "leader");
    }

    /**
     * 校验etcd服务端标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverTabLoads() throws Throwable {
        verify("/tabs/etcd/server/shellEtcdServerTab.fxml", ShellEtcdServerTabController.class, "version", "clusterVersion", "clusterId", "memberId", "revision", "raftTerm", "raftIndex", "raftAppliedIndex", "leader", "learner", "dbSize", "dbSizeInUse", "authStatus", "alarms", "memberTable");
    }

    /**
     * 校验etcd键标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTabLoads() throws Throwable {
        verify("/tabs/etcd/node/shellEtcdKeyTab.fxml", ShellEtcdKeyTabController.class, "format", "dataSave", "dataUndo", "dataRedo", "keyData", "ttl", "dataSize", "loadTime", "createRevision", "modRevision", "version", "lease");
    }

    /**
     * 校验FXML加载及控制器字段
     *
     * @param fxml       FXML路径
     * @param controller 控制器类型
     * @param fields     字段名
     * @throws Throwable 异常
     */
    private static void verify(String fxml, Class<?> controller, String... fields) throws Throwable {
        AtomicReference<FXMLResult> ref = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(fxml);
                ref.set(result);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        FXMLResult result = ref.get();
        assertNotNull("FXML加载失败：" + fxml, result);
        assertTrue("根节点类型错误：" + fxml, result.getNode() instanceof Parent);
        assertTrue("控制器类型错误：" + fxml, controller.isInstance(result.getController()));
        for (String fieldName : fields) {
            Field field = findField(controller, fieldName);
            assertNotNull("控制器缺少字段：" + fieldName, field);
            field.setAccessible(true);
            assertNotNull("FXML未注入字段：" + fxml + "#" + fieldName, field.get(result.getController()));
        }
    }

    /**
     * 查找字段
     *
     * @param type 类型
     * @param name 名称
     * @return 字段
     */
    private static Field findField(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ex) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
}