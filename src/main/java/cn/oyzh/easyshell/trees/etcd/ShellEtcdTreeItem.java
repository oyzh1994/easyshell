package cn.oyzh.easyshell.trees.etcd;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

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
}