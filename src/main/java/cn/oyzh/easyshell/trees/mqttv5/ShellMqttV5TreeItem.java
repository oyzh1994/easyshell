package cn.oyzh.easyshell.trees.mqttv5;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * MQTT v5树节点基类
 *
 * @author oyzh
 * @since 2026-12-26
 */
public abstract class ShellMqttV5TreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造MQTT v5树节点
     *
     * @param treeView 树视图
     */
    public ShellMqttV5TreeItem(ShellMqttV5TreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellMqttV5TreeView getTreeView() {
        return (ShellMqttV5TreeView) super.getTreeView();
    }

    /**
     * 获取MQTT v5客户端
     *
     * @return 客户端
     */
    public ShellMqttV5Client client() {
        return this.getTreeView().client();
    }

    /**
     * 获取shell连接信息
     *
     * @return 连接信息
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