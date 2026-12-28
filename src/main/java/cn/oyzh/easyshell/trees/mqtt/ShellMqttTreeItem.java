package cn.oyzh.easyshell.trees.mqtt;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * MQTT树节点基类
 *
 * @author oyzh
 * @since 2026-12-26
 */
public abstract class ShellMqttTreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造MQTT树节点
     *
     * @param treeView 树视图
     */
    public ShellMqttTreeItem(ShellMqttTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellMqttTreeView getTreeView() {
        return (ShellMqttTreeView) super.getTreeView();
    }

    /**
     * 获取MQTT客户端
     *
     * @return 客户端
     */
    public ShellMqttClient client() {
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