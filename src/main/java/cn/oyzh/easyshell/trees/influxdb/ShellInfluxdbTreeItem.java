package cn.oyzh.easyshell.trees.influxdb;

import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * InfluxDB 树节点基类。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2027-01-02
 */
public abstract class ShellInfluxdbTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellInfluxdbClient> {

    /**
     * 构造 InfluxDB 树节点
     *
     * @param treeView 树视图
     */
    public ShellInfluxdbTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellInfluxdbTreeView getTreeView() {
        return (ShellInfluxdbTreeView) super.getTreeView();
    }
}
