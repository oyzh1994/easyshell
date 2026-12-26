package cn.oyzh.easyshell.trees.mqttv5.root;

import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeItem;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.trees.mqttv5.messages.ShellMqttV5MessagesTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.server.ShellMqttV5ServerTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.subscriptions.ShellMqttV5SubscriptionsTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.topics.ShellMqttV5TopicsTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.AddSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5树根节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5RootTreeItem extends ShellMqttV5TreeItem<ShellMqttV5RootTreeItemValue> {

    /**
     * 构造MQTT v5树根节点
     *
     * @param treeView 树视图
     */
    public ShellMqttV5RootTreeItem(ShellMqttV5TreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellMqttV5RootTreeItemValue(this));
    }

    @Override
    public boolean isRootItem() {
        return true;
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void loadChild() {
        List<TreeItem<?>> items = new ArrayList<>(4);
        items.add(new ShellMqttV5SubscriptionsTreeItem(this.getTreeView()));
        items.add(new ShellMqttV5TopicsTreeItem(this.getTreeView()));
        items.add(new ShellMqttV5MessagesTreeItem(this.getTreeView()));
        items.add(new ShellMqttV5ServerTreeItem(this.getTreeView()));
        this.setChild(items);
        this.expend();
        super.loadChild();
    }

    /**
     * 获取订阅分类节点
     *
     * @return 订阅分类节点
     */
    public ShellMqttV5SubscriptionsTreeItem getSubscriptionsChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttV5SubscriptionsTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取主题分类节点
     *
     * @return 主题分类节点
     */
    public ShellMqttV5TopicsTreeItem getTopicsChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttV5TopicsTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取消息节点
     *
     * @return 消息节点
     */
    public ShellMqttV5MessagesTreeItem getMessagesChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttV5MessagesTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取服务器节点
     *
     * @return 服务器节点
     */
    public ShellMqttV5ServerTreeItem getServerChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttV5ServerTreeItem item) {
                return item;
            }
        }
        return null;
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(7);
        MenuItem addSubscription = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5SubAdd(),
                new AddSVGGlyph(), () -> this.getTreeView().addSubscription());
        items.add(addSubscription);
        MenuItem publish = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5PublishMessage(),
                new SendSVGGlyph(), () -> this.getTreeView().openPublish(""));
        items.add(publish);
        items.add(MenuItemHelper.separator());
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().reloadAllAsync());
        items.add(refresh);
        FXMenuItem expandAll = MenuItemHelper.expandAll(this::expandAllChildren);
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(this::collapseAllChildren);
        items.add(collapseAll);
        return items;
    }

    /**
     * 展开全部子节点
     */
    private void expandAllChildren() {
        this.expandAll(this);
    }

    /**
     * 收缩全部子节点
     */
    private void collapseAllChildren() {
        this.collapseAll(this);
    }
}