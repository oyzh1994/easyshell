package cn.oyzh.easyshell.trees.etcd;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.trees.etcd.folder.ShellEtcdFolderTreeItem;
import cn.oyzh.easyshell.util.etcd.ShellEtcdViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.control.TreeItem;

/**
 * etcd树节点基类
 *
 * @author oyzh
 * @since 2026-12-24
 */
public abstract class ShellEtcdTreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造etcd树节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdTreeItem(ShellEtcdTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellEtcdTreeView getTreeView() {
        return (ShellEtcdTreeView) super.getTreeView();
    }

    /**
     * 获取etcd客户端
     *
     * @return etcd客户端
     */
    public ShellEtcdClient client() {
        return this.getTreeView().client();
    }

    /**
     * 获取shell连接信息
     *
     * @return shell连接信息
     */
    public ShellConnect connect() {
        return this.client().getShellConnect();
    }

    /**
     * 是否根节点
     *
     * @return 结果
     */
    public boolean isRootItem() {
        return false;
    }

    /**
     * 获取过滤文本
     *
     * @return 过滤文本
     */
    public abstract String filterText();

    /**
     * 获取键值信息（目录节点可能同时承载该路径的键）
     *
     * @return 键值信息
     */
    public ShellEtcdKV kv() {
        return null;
    }

    /**
     * 设置键值信息（仅键节点与承载键的目录节点有效）
     *
     * @param kv 键值信息
     */
    public void kv(ShellEtcdKV kv) {
    }

    /**
     * 是否承载键
     *
     * @return 结果
     */
    public boolean hasKey() {
        return this.kv() != null;
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String key() {
        ShellEtcdKV kv = this.kv();
        return kv == null ? null : kv.keyText();
    }

    /**
     * 键是否关联租约
     *
     * @return 结果
     */
    public boolean hasLease() {
        ShellEtcdKV kv = this.kv();
        return kv != null && kv.hasLease();
    }

    /**
     * 获取节点显示名称（路径最后一段）
     *
     * @return 显示名称
     */
    public String displayName() {
        return this.path();
    }

    /**
     * 获取节点完整路径
     *
     * @return 完整路径
     */
    public String path() {
        return this.key();
    }

    /**
     * 修改TTL（与redis一致：右键菜单或键标签页底部TTL展示均可修改）
     */
    public void updateTtl() {
        ShellEtcdClient client = this.client();
        String key = this.key();
        if (client == null || key == null) {
            return;
        }
        if (client.getShellConnect().isReadonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                // 查询当前租约剩余存活时间
                long ttl = -1;
                ShellEtcdKV kv = client.get(key);
                if (kv != null && kv.hasLease()) {
                    try {
                        ShellEtcdLease lease = client.timeToLive(kv.getLease(), false);
                        if (lease != null && lease.getTtl() > 0) {
                            ttl = lease.getTtl();
                        }
                    } catch (Exception ex) {
                        JulLog.warn("etcd load lease ttl error", ex);
                    }
                }
                long finalTtl = ttl;
                FXUtil.runWait(() -> ShellEtcdViewFactory.ttlKey(client, key, finalTtl, this.getTreeView()));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 调整所有父目录节点的键数量
     *
     * @param delta 变化数量
     */
    public void changeParentKeyCount(int delta) {
        TreeItem<?> parent = this.getParent();
        while (parent != null) {
            if (parent instanceof ShellEtcdFolderTreeItem folder) {
                folder.changeKeyCount(delta);
            }
            parent = parent.getParent();
        }
    }
}