package cn.oyzh.easyshell.ui.etcdv3;

import cn.oyzh.easyshell.controller.connect.etcdv3.ShellAddEtcdV3ConnectController;
import cn.oyzh.easyshell.controller.connect.etcdv3.ShellUpdateEtcdV3ConnectController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3PermissionAddController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3RoleAddController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3UserAddController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3UserPasswordController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3UserRoleController;
import cn.oyzh.easyshell.controller.etcdv3.history.ShellEtcdV3HistoryDataController;
import cn.oyzh.easyshell.controller.etcdv3.node.ShellEtcdV3AddKeyController;
import cn.oyzh.easyshell.controller.etcdv3.node.ShellEtcdV3KeyTTLController;
import cn.oyzh.easyshell.tabs.etcdv3.ShellEtcdV3TabController;
import cn.oyzh.easyshell.tabs.etcdv3.auth.ShellEtcdV3AuthTabController;
import cn.oyzh.easyshell.tabs.etcdv3.home.ShellEtcdV3HomeTabController;
import cn.oyzh.easyshell.tabs.etcdv3.node.ShellEtcdV3KeyDataTabController;
import cn.oyzh.easyshell.tabs.etcdv3.node.ShellEtcdV3KeyHexTabController;
import cn.oyzh.easyshell.tabs.etcdv3.node.ShellEtcdV3KeyTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryAlarmTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryDataTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryInfoTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryKeysTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryLeaseTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryMemberTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryMsgTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryStatTabController;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryTabController;
import cn.oyzh.easyshell.tabs.etcdv3.terminal.ShellEtcdV3TerminalTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3AlarmTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3ClusterTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3InfoBasicTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3InfoRaftTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3InfoRuntimeTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3InfoStorageTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3MonitorTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3ServerTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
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
 * etcdv3界面FXML加载测试
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3FxmlTest {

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
     * 校验etcdv3连接表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void connectFormsLoad() throws Throwable {
        verify("/fxml/connect/etcdv3/shellAddEtcdV3Connect.fxml", ShellAddEtcdV3ConnectController.class, "name", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType", "readonlyMode", "proxyPane", "jumpPane");
        verify("/fxml/connect/etcdv3/shellUpdateEtcdV3Connect.fxml", ShellUpdateEtcdV3ConnectController.class, "name", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType", "readonlyMode", "proxyPane", "jumpPane");
    }

    /**
     * 校验etcdv3主标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/etcdv3/shellEtcdV3Tab.fxml", ShellEtcdV3TabController.class, "root", "tabPane", "treeView", "filterKW");
    }

    /**
     * 校验etcdv3首页标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/etcdv3/home/shellEtcdV3HomeTab.fxml", ShellEtcdV3HomeTabController.class, "serverVersion", "clusterVersion", "clusterId", "memberId", "revision", "leader");
    }

    /**
     * 校验etcdv3服务端标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverTabLoads() throws Throwable {
        verify("/tabs/etcdv3/server/shellEtcdV3ServerTab.fxml", ShellEtcdV3ServerTabController.class, "refreshBtn", "endpointLabel", "updatedLabel", "tabPane", "monitorPane", "monitorController", "infoBasicController", "infoStorageController", "infoRaftController", "infoRuntimeController", "clusterController", "alarmsController");
    }

    /**
     * 校验etcdv3服务端监控子标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverMonitorTabsLoad() throws Throwable {
        verify("/tabs/etcdv3/server/shellEtcdV3MonitorTab.fxml", ShellEtcdV3MonitorTabController.class, "dbChart", "revisionChart", "raftChart", "writeChart");
        verify("/tabs/etcdv3/server/shellEtcdV3InfoBasicTab.fxml", ShellEtcdV3InfoBasicTabController.class, "infoTable");
        verify("/tabs/etcdv3/server/shellEtcdV3InfoStorageTab.fxml", ShellEtcdV3InfoStorageTabController.class, "infoTable");
        verify("/tabs/etcdv3/server/shellEtcdV3InfoRaftTab.fxml", ShellEtcdV3InfoRaftTabController.class, "infoTable");
        verify("/tabs/etcdv3/server/shellEtcdV3InfoRuntimeTab.fxml", ShellEtcdV3InfoRuntimeTabController.class, "infoTable");
        verify("/tabs/etcdv3/server/shellEtcdV3ClusterTab.fxml", ShellEtcdV3ClusterTabController.class, "summary", "memberTable");
        verify("/tabs/etcdv3/server/shellEtcdV3AlarmTab.fxml", ShellEtcdV3AlarmTabController.class, "alarmTable");
    }

    /**
     * 校验etcdv3键标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTabLoads() throws Throwable {
        verify("/tabs/etcdv3/node/shellEtcdV3KeyTab.fxml", ShellEtcdV3KeyTabController.class, "tabPane", "dataTabController", "hexTabController");
        verify("/tabs/etcdv3/node/shellEtcdV3KeyDataTab.fxml", ShellEtcdV3KeyDataTabController.class, "format", "dataSave", "dataUndo", "dataRedo", "keyData", "ttl", "dataSize", "loadTime", "createRevision", "modRevision", "version", "lease");
        verify("/tabs/etcdv3/node/shellEtcdV3KeyHexTab.fxml", ShellEtcdV3KeyHexTabController.class, "hexView", "statusLabel");
    }

    /**
     * 校验etcdv3新增键表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void addKeyDialogLoads() throws Throwable {
        verify("/fxml/etcdv3/node/shellEtcdV3AddKey.fxml", ShellEtcdV3AddKeyController.class, "parentPrefixBox", "parentPrefix", "keyPath", "ttl", "keyData", "keyPathPreview");
    }

    /**
     * 校验etcdv3修改TTL表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTtlDialogLoads() throws Throwable {
        verify("/fxml/etcdv3/node/shellEtcdV3KeyTTL.fxml", ShellEtcdV3KeyTTLController.class, "ttl", "expirePreview");
    }

    /**
     * 校验etcdv3键历史版本窗口加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void historyDialogLoads() throws Throwable {
        verify("/fxml/etcdv3/history/shellEtcdV3HistoryData.fxml", ShellEtcdV3HistoryDataController.class, "listTable", "editor", "historyTip");
    }

    /**
     * 校验etcdv3查询标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void queryTabLoads() throws Throwable {
        verify("/tabs/etcdv3/query/shellEtcdV3QueryTab.fxml", ShellEtcdV3QueryTabController.class, "content", "splitPane", "resultTabPane");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryMsgTab.fxml", ShellEtcdV3QueryMsgTabController.class, "msg");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryDataTab.fxml", ShellEtcdV3QueryDataTabController.class, "save", "undo", "redo", "filter", "data", "format");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryStatTab.fxml", ShellEtcdV3QueryStatTabController.class, "statTable");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryKeysTab.fxml", ShellEtcdV3QueryKeysTabController.class, "keyTable");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryInfoTab.fxml", ShellEtcdV3QueryInfoTabController.class, "infoTable");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryMemberTab.fxml", ShellEtcdV3QueryMemberTabController.class, "memberTable");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryAlarmTab.fxml", ShellEtcdV3QueryAlarmTabController.class, "emptyLabel", "alarmTable");
        verify("/tabs/etcdv3/query/shellEtcdV3QueryLeaseTab.fxml", ShellEtcdV3QueryLeaseTabController.class, "leaseTable", "keyTable");
    }

    /**
     * 校验etcdv3终端标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void terminalTabLoads() throws Throwable {
        verify("/tabs/etcdv3/terminal/shellEtcdV3TerminalTab.fxml", ShellEtcdV3TerminalTabController.class, "terminal");
    }

    /**
     * 校验etcdv3用户管理标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void authTabLoads() throws Throwable {
        verify("/tabs/etcdv3/auth/shellEtcdV3AuthTab.fxml", ShellEtcdV3AuthTabController.class,
                "authSwitch", "userSearch", "addUserGlyph", "deleteUserGlyph", "copyUserGlyph",
                "rolesUserGlyph", "passwordUserGlyph", "userTable", "roleSearch", "addRoleGlyph", "deleteRoleGlyph",
                "roleTable", "grantPermGlyph", "revokePermGlyph", "permTable");
    }

    /**
     * 校验etcdv3用户管理弹窗加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void authDialogsLoad() throws Throwable {
        verify("/fxml/etcdv3/auth/shellEtcdV3UserAdd.fxml", ShellEtcdV3UserAddController.class, "user", "password", "confirmPassword", "roleList");
        verify("/fxml/etcdv3/auth/shellEtcdV3UserPassword.fxml", ShellEtcdV3UserPasswordController.class, "user", "password", "confirmPassword");
        verify("/fxml/etcdv3/auth/shellEtcdV3UserRole.fxml", ShellEtcdV3UserRoleController.class, "user", "roleList");
        verify("/fxml/etcdv3/auth/shellEtcdV3PermissionAdd.fxml", ShellEtcdV3PermissionAddController.class, "role", "permType", "keyType", "key", "preview");
        verify("/fxml/etcdv3/auth/shellEtcdV3RoleAdd.fxml", ShellEtcdV3RoleAddController.class, "role", "key", "keyType", "permType", "preview");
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
        assertTrue("根节点类型错误：" + fxml + ", 实际节点=" + result.getNode(), result.getNode() instanceof Parent || result.getNode() instanceof FXTab);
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