package cn.oyzh.easyshell.trees.mqtt.root;

import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeItem;
import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeView;
import cn.oyzh.easyshell.trees.mqtt.messages.ShellMqttMessagesTreeItem;
import cn.oyzh.easyshell.trees.mqtt.server.ShellMqttServerTreeItem;
import cn.oyzh.easyshell.trees.mqtt.subscriptions.ShellMqttSubscriptionsTreeItem;
import cn.oyzh.easyshell.trees.mqtt.topics.ShellMqttTopicsTreeItem;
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
 * MQTT树根节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttRootTreeItem extends ShellMqttTreeItem<ShellMqttRootTreeItemValue> {

    /**
     * 构造MQTT树根节点
     *
     * @param treeView 树视图
     */
    public ShellMqttRootTreeItem(ShellMqttTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellMqttRootTreeItemValue(this));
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
        items.add(new ShellMqttSubscriptionsTreeItem(this.getTreeView()));
        items.add(new ShellMqttTopicsTreeItem(this.getTreeView()));
        items.add(new ShellMqttMessagesTreeItem(this.getTreeView()));
        items.add(new ShellMqttServerTreeItem(this.getTreeView()));
        this.setChild(items);
        this.expend();
        super.loadChild();
    }

    /**
     * 获取订阅分类节点
     *
     * @return 订阅分类节点
     */
    public ShellMqttSubscriptionsTreeItem getSubscriptionsChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttSubscriptionsTreeItem item) {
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
    public ShellMqttTopicsTreeItem getTopicsChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttTopicsTreeItem item) {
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
    public ShellMqttMessagesTreeItem getMessagesChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttMessagesTreeItem item) {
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
    public ShellMqttServerTreeItem getServerChild() {
        for (Object child : this.getChildren()) {
            if (child instanceof ShellMqttServerTreeItem item) {
                return item;
            }
        }
        return null;
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(7);
        MenuItem addSubscription = MenuItemHelper.menuItem(ShellI18nHelper.mqttSubAdd(),
                new AddSVGGlyph(), () -> this.getTreeView().addSubscription());
        items.add(addSubscription);
        MenuItem publish = MenuItemHelper.menuItem(ShellI18nHelper.mqttPublishMessage(),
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