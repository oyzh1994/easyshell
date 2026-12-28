package cn.oyzh.easyshell.ui.etcd;

import cn.oyzh.easyshell.controller.connect.etcd.ShellAddEtcdConnectController;
import cn.oyzh.easyshell.controller.connect.etcd.ShellUpdateEtcdConnectController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdPermissionAddController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdRoleAddController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdUserAddController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdUserPasswordController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdUserRoleController;
import cn.oyzh.easyshell.controller.etcd.history.ShellEtcdHistoryDataController;
import cn.oyzh.easyshell.controller.etcd.node.ShellEtcdAddKeyController;
import cn.oyzh.easyshell.controller.etcd.node.ShellEtcdKeyTTLController;
import cn.oyzh.easyshell.tabs.etcd.ShellEtcdTabController;
import cn.oyzh.easyshell.tabs.etcd.auth.ShellEtcdAuthTabController;
import cn.oyzh.easyshell.tabs.etcd.home.ShellEtcdHomeTabController;
import cn.oyzh.easyshell.tabs.etcd.node.ShellEtcdKeyDataTabController;
import cn.oyzh.easyshell.tabs.etcd.node.ShellEtcdKeyHexTabController;
import cn.oyzh.easyshell.tabs.etcd.node.ShellEtcdKeyTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryAlarmTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryDataTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryInfoTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryKeysTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryLeaseTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryMemberTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryMsgTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryStatTabController;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryTabController;
import cn.oyzh.easyshell.tabs.etcd.terminal.ShellEtcdTerminalTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdAlarmTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdClusterTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdInfoBasicTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdInfoRaftTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdInfoRuntimeTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdInfoStorageTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdMonitorTabController;
import cn.oyzh.easyshell.tabs.etcd.server.ShellEtcdServerTabController;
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
        verify("/fxml/connect/etcd/shellAddEtcdConnect.fxml", ShellAddEtcdConnectController.class, "name", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType", "protocolVersion", "readonlyMode", "proxyPane", "jumpPane");
        verify("/fxml/connect/etcd/shellUpdateEtcdConnect.fxml", ShellUpdateEtcdConnectController.class, "name", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType", "protocolVersion", "readonlyMode", "proxyPane", "jumpPane");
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
        verify("/tabs/etcd/server/shellEtcdServerTab.fxml", ShellEtcdServerTabController.class, "refreshBtn", "endpointLabel", "updatedLabel", "tabPane", "monitorPane", "monitorController", "infoBasicController", "infoStorageController", "infoRaftController", "infoRuntimeController", "clusterController", "alarmsController");
    }

    /**
     * 校验etcd服务端监控子标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverMonitorTabsLoad() throws Throwable {
        verify("/tabs/etcd/server/shellEtcdMonitorTab.fxml", ShellEtcdMonitorTabController.class, "dbChart", "revisionChart", "raftChart", "writeChart");
        verify("/tabs/etcd/server/shellEtcdInfoBasicTab.fxml", ShellEtcdInfoBasicTabController.class, "infoTable");
        verify("/tabs/etcd/server/shellEtcdInfoStorageTab.fxml", ShellEtcdInfoStorageTabController.class, "infoTable");
        verify("/tabs/etcd/server/shellEtcdInfoRaftTab.fxml", ShellEtcdInfoRaftTabController.class, "infoTable");
        verify("/tabs/etcd/server/shellEtcdInfoRuntimeTab.fxml", ShellEtcdInfoRuntimeTabController.class, "infoTable");
        verify("/tabs/etcd/server/shellEtcdClusterTab.fxml", ShellEtcdClusterTabController.class, "summary", "memberTable");
        verify("/tabs/etcd/server/shellEtcdAlarmTab.fxml", ShellEtcdAlarmTabController.class, "alarmTable");
    }

    /**
     * 校验etcd键标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTabLoads() throws Throwable {
        verify("/tabs/etcd/node/shellEtcdKeyTab.fxml", ShellEtcdKeyTabController.class, "tabPane", "dataTabController", "hexTabController");
        verify("/tabs/etcd/node/shellEtcdKeyDataTab.fxml", ShellEtcdKeyDataTabController.class, "format", "dataSave", "dataUndo", "dataRedo", "keyData", "ttl", "dataSize", "loadTime", "createRevision", "modRevision", "version", "lease");
        verify("/tabs/etcd/node/shellEtcdKeyHexTab.fxml", ShellEtcdKeyHexTabController.class, "hexView", "statusLabel");
    }

    /**
     * 校验etcd新增键表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void addKeyDialogLoads() throws Throwable {
        verify("/fxml/etcd/node/shellEtcdAddKey.fxml", ShellEtcdAddKeyController.class, "parentPrefixBox", "parentPrefix", "keyPath", "ttl", "keyData", "keyPathPreview");
    }

    /**
     * 校验etcd修改TTL表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTtlDialogLoads() throws Throwable {
        verify("/fxml/etcd/node/shellEtcdKeyTTL.fxml", ShellEtcdKeyTTLController.class, "ttl", "expirePreview");
    }

    /**
     * 校验etcd键历史版本窗口加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void historyDialogLoads() throws Throwable {
        verify("/fxml/etcd/history/shellEtcdHistoryData.fxml", ShellEtcdHistoryDataController.class, "listTable", "editor", "historyTip");
    }

    /**
     * 校验etcd查询标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void queryTabLoads() throws Throwable {
        verify("/tabs/etcd/query/shellEtcdQueryTab.fxml", ShellEtcdQueryTabController.class, "content", "splitPane", "resultTabPane");
        verify("/tabs/etcd/query/shellEtcdQueryMsgTab.fxml", ShellEtcdQueryMsgTabController.class, "msg");
        verify("/tabs/etcd/query/shellEtcdQueryDataTab.fxml", ShellEtcdQueryDataTabController.class, "save", "undo", "redo", "filter", "data", "format");
        verify("/tabs/etcd/query/shellEtcdQueryStatTab.fxml", ShellEtcdQueryStatTabController.class, "statTable");
        verify("/tabs/etcd/query/shellEtcdQueryKeysTab.fxml", ShellEtcdQueryKeysTabController.class, "keyTable");
        verify("/tabs/etcd/query/shellEtcdQueryInfoTab.fxml", ShellEtcdQueryInfoTabController.class, "infoTable");
        verify("/tabs/etcd/query/shellEtcdQueryMemberTab.fxml", ShellEtcdQueryMemberTabController.class, "memberTable");
        verify("/tabs/etcd/query/shellEtcdQueryAlarmTab.fxml", ShellEtcdQueryAlarmTabController.class, "emptyLabel", "alarmTable");
        verify("/tabs/etcd/query/shellEtcdQueryLeaseTab.fxml", ShellEtcdQueryLeaseTabController.class, "leaseTable", "keyTable");
    }

    /**
     * 校验etcd终端标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void terminalTabLoads() throws Throwable {
        verify("/tabs/etcd/terminal/shellEtcdTerminalTab.fxml", ShellEtcdTerminalTabController.class, "terminal");
    }

    /**
     * 校验etcd用户管理标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void authTabLoads() throws Throwable {
        verify("/tabs/etcd/auth/shellEtcdAuthTab.fxml", ShellEtcdAuthTabController.class,
                "authSwitch", "userSearch", "addUserGlyph", "deleteUserGlyph", "copyUserGlyph",
                "rolesUserGlyph", "passwordUserGlyph", "userTable", "roleSearch", "addRoleGlyph", "deleteRoleGlyph",
                "roleTable", "grantPermGlyph", "revokePermGlyph", "permTable");
    }

    /**
     * 校验etcd用户管理弹窗加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void authDialogsLoad() throws Throwable {
        verify("/fxml/etcd/auth/shellEtcdUserAdd.fxml", ShellEtcdUserAddController.class, "user", "password", "confirmPassword", "roleList");
        verify("/fxml/etcd/auth/shellEtcdUserPassword.fxml", ShellEtcdUserPasswordController.class, "user", "password", "confirmPassword");
        verify("/fxml/etcd/auth/shellEtcdUserRole.fxml", ShellEtcdUserRoleController.class, "user", "roleList");
        verify("/fxml/etcd/auth/shellEtcdPermissionAdd.fxml", ShellEtcdPermissionAddController.class, "role", "permType", "keyType", "key", "preview");
        verify("/fxml/etcd/auth/shellEtcdRoleAdd.fxml", ShellEtcdRoleAddController.class, "role", "key", "keyType", "permType", "preview");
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