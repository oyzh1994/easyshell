package cn.oyzh.easyshell.trees.memcached;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * memcached树节点基类
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellMemcachedTreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造memcached树节点
     *
     * @param treeView 树视图
     */
    public ShellMemcachedTreeItem(ShellMemcachedTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellMemcachedTreeView getTreeView() {
        return (ShellMemcachedTreeView) super.getTreeView();
    }

    /**
     * 获取memcached客户端
     *
     * @return memcached客户端
     */
    public ShellMemcachedClient client() {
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
     * 获取键名
     *
     * @return 键名
     */
    public String key() {
        return null;
    }
}
