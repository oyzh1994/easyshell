package cn.oyzh.easyshell.trees.etcdv3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.trees.etcdv3.folder.ShellEtcdV3FolderTreeItem;
import cn.oyzh.easyshell.util.etcdv3.ShellEtcdV3ViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.control.TreeItem;

/**
 * etcdv3树节点基类
 *
 * @author oyzh
 * @since 2026-12-24
 */
public abstract class ShellEtcdV3TreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造etcdv3树节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdV3TreeItem(ShellEtcdV3TreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellEtcdV3TreeView getTreeView() {
        return (ShellEtcdV3TreeView) super.getTreeView();
    }

    /**
     * 获取etcdv3客户端
     *
     * @return etcdv3客户端
     */
    public ShellEtcdV3Client client() {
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
    public ShellEtcdV3KV kv() {
        return null;
    }

    /**
     * 设置键值信息（仅键节点与承载键的目录节点有效）
     *
     * @param kv 键值信息
     */
    public void kv(ShellEtcdV3KV kv) {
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
        ShellEtcdV3KV kv = this.kv();
        return kv == null ? null : kv.keyText();
    }

    /**
     * 键是否关联租约
     *
     * @return 结果
     */
    public boolean hasLease() {
        ShellEtcdV3KV kv = this.kv();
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
        ShellEtcdV3Client client = this.client();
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
                ShellEtcdV3KV kv = client.get(key);
                if (kv != null && kv.hasLease()) {
                    try {
                        ShellEtcdV3Lease lease = client.timeToLive(kv.getLease(), false);
                        if (lease != null && lease.getTtl() > 0) {
                            ttl = lease.getTtl();
                        }
                    } catch (Exception ex) {
                        JulLog.warn("etcdv3 load lease ttl error", ex);
                    }
                }
                long finalTtl = ttl;
                FXUtil.runWait(() -> ShellEtcdV3ViewFactory.ttlKey(client, key, finalTtl, this.getTreeView()));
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
            if (parent instanceof ShellEtcdV3FolderTreeItem folder) {
                folder.changeKeyCount(delta);
            }
            parent = parent.getParent();
        }
    }
}