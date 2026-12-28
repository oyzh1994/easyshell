package cn.oyzh.easyshell.util.etcd;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdPermissionAddController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdRoleAddController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdUserAddController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdUserPasswordController;
import cn.oyzh.easyshell.controller.etcd.auth.ShellEtcdUserRoleController;
import cn.oyzh.easyshell.controller.etcd.history.ShellEtcdHistoryDataController;
import cn.oyzh.easyshell.controller.etcd.node.ShellEtcdAddKeyController;
import cn.oyzh.easyshell.controller.etcd.node.ShellEtcdKeyTTLController;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdUser;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

import java.util.List;

/**
 * etcd页面工厂
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdViewFactory {

    /**
     * 新增etcd键
     *
     * @param prefix 父目录前缀（可为null）
     * @param client etcd客户端
     * @return StageAdapter
     */
    public static StageAdapter addKey(String prefix, ShellEtcdClient client) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdAddKeyController.class, StageManager.getPrimaryStage());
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
     * 修改etcd键TTL
     *
     * @param client   etcd客户端
     * @param key      键
     * @param ttl      当前TTL（秒，-1表示无租约）
     * @param treeView 键树
     */
    public static void ttlKey(ShellEtcdClient client, String key, long ttl, ShellEtcdTreeView treeView) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdKeyTTLController.class, StageManager.getPrimaryStage());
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
     * 新增etcd用户
     *
     * @param client etcd客户端
     * @param roles  可选角色
     * @return StageAdapter
     */
    public static StageAdapter addUser(ShellEtcdClient client, List<ShellEtcdRole> roles) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdUserAddController.class, StageManager.getPrimaryStage());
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
     * 修改etcd用户密码
     *
     * @param client etcd客户端
     * @param user   用户
     * @return StageAdapter
     */
    public static StageAdapter changeUserPassword(ShellEtcdClient client, ShellEtcdUser user) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdUserPasswordController.class, StageManager.getPrimaryStage());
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
     * 管理etcd用户角色
     *
     * @param client etcd客户端
     * @param user   用户
     * @param roles  全部角色
     * @return StageAdapter
     */
    public static StageAdapter manageUserRoles(ShellEtcdClient client, ShellEtcdUser user, List<ShellEtcdRole> roles) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdUserRoleController.class, StageManager.getPrimaryStage());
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
     * 授予etcd角色权限
     *
     * @param client etcd客户端
     * @param role   角色名
     * @return StageAdapter
     */
    public static StageAdapter grantPermission(ShellEtcdClient client, String role) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdPermissionAddController.class, StageManager.getPrimaryStage());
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
     * 查看etcd键历史版本
     *
     * @param client   etcd客户端
     * @param key      键
     * @param treeView 键树
     */
    public static void historyData(ShellEtcdClient client, String key, ShellEtcdTreeView treeView) {
        if (client == null || !client.supportsHistory()) {
            return;
        }
        try {
            // StageManager 按引用匹配属性，这里使用驻留字符串确保同一键只打开一个历史窗口
            String historyId = (System.identityHashCode(client) + ":" + key).intern();
            if (StageManager.frontStage(ShellEtcdHistoryDataController.class, "historyId", historyId)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(ShellEtcdHistoryDataController.class, StageManager.getPrimaryStage());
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
     * 新增etcd角色
     *
     * @param client    etcd客户端
     * @param roleNames 已有角色名
     * @return StageAdapter
     */
    public static StageAdapter addRole(ShellEtcdClient client, List<String> roleNames) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellEtcdRoleAddController.class, StageManager.getPrimaryStage());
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
