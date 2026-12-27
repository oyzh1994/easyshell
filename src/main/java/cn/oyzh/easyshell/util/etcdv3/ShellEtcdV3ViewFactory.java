package cn.oyzh.easyshell.util.etcdv3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3PermissionAddController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3RoleAddController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3UserAddController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3UserPasswordController;
import cn.oyzh.easyshell.controller.etcdv3.auth.ShellEtcdV3UserRoleController;
import cn.oyzh.easyshell.controller.etcdv3.history.ShellEtcdV3HistoryDataController;
import cn.oyzh.easyshell.controller.etcdv3.node.ShellEtcdV3AddKeyController;
import cn.oyzh.easyshell.controller.etcdv3.node.ShellEtcdV3KeyTTLController;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Role;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3User;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

import java.util.List;

/**
 * etcdv3页面工厂
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3ViewFactory {

    /**
     * 新增etcdv3键
     *
     * @param prefix 父目录前缀（可为null）
     * @param client etcdv3客户端
     * @return StageAdapter
     */
    public static StageAdapter addKey(String prefix, ShellEtcdV3Client client) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3AddKeyController.class, StageManager.getPrimaryStage());
            adapter.setProp("prefix", prefix);
            adapter.setProp("client", client);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 修改etcdv3键TTL
     *
     * @param client   etcdv3客户端
     * @param key      键
     * @param ttl      当前TTL（秒，-1表示无租约）
     * @param treeView 键树
     */
    public static void ttlKey(ShellEtcdV3Client client, String key, long ttl, ShellEtcdV3TreeView treeView) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3KeyTTLController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("key", key);
            adapter.setProp("ttl", ttl);
            adapter.setProp("treeView", treeView);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增etcdv3用户
     *
     * @param client etcdv3客户端
     * @param roles  可选角色
     * @return StageAdapter
     */
    public static StageAdapter addUser(ShellEtcdV3Client client, List<ShellEtcdV3Role> roles) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3UserAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("roles", roles);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 修改etcdv3用户密码
     *
     * @param client etcdv3客户端
     * @param user   用户
     * @return StageAdapter
     */
    public static StageAdapter changeUserPassword(ShellEtcdV3Client client, ShellEtcdV3User user) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3UserPasswordController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("user", user.getName());
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 管理etcdv3用户角色
     *
     * @param client etcdv3客户端
     * @param user   用户
     * @param roles  全部角色
     * @return StageAdapter
     */
    public static StageAdapter manageUserRoles(ShellEtcdV3Client client, ShellEtcdV3User user, List<ShellEtcdV3Role> roles) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3UserRoleController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("user", user);
            adapter.setProp("roles", roles);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 授予etcdv3角色权限
     *
     * @param client etcdv3客户端
     * @param role   角色名
     * @return StageAdapter
     */
    public static StageAdapter grantPermission(ShellEtcdV3Client client, String role) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3PermissionAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("role", role);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 查看etcdv3键历史版本
     *
     * @param client   etcdv3客户端
     * @param key      键
     * @param treeView 键树
     */
    public static void historyData(ShellEtcdV3Client client, String key, ShellEtcdV3TreeView treeView) {
        try {
            // StageManager 按引用匹配属性，这里使用驻留字符串确保同一键只打开一个历史窗口
            String historyId = (System.identityHashCode(client) + ":" + key).intern();
            if (StageManager.frontStage(ShellEtcdV3HistoryDataController.class, "historyId", historyId)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3HistoryDataController.class, StageManager.getPrimaryStage());
            adapter.setProp("historyId", historyId);
            adapter.setProp("client", client);
            adapter.setProp("key", key);
            adapter.setProp("treeView", treeView);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 新增etcdv3角色
     *
     * @param client    etcdv3客户端
     * @param roleNames 已有角色名
     * @return StageAdapter
     */
    public static StageAdapter addRole(ShellEtcdV3Client client, List<String> roleNames) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdV3RoleAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("roleNames", roleNames);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }
}
