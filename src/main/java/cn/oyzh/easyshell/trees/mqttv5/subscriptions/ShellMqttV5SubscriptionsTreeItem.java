package cn.oyzh.easyshell.trees.mqttv5.subscriptions;

import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeItem;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.AddSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5订阅分类节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5SubscriptionsTreeItem extends ShellMqttV5TreeItem<ShellMqttV5SubscriptionsTreeItemValue> {

    /**
     * 订阅数量
     */
    private int subscriptionCount;

    /**
     * 构造订阅分类节点
     *
     * @param treeView 树视图
     */
    public ShellMqttV5SubscriptionsTreeItem(ShellMqttV5TreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMqttV5SubscriptionsTreeItemValue(this));
        this.calCount();
    }

    /**
     * 计算订阅数量
     */
    public void calCount() {
        try {
            this.subscriptionCount = this.client() == null ? 0 : this.client().getSubscriptions().size();
        } catch (Exception ex) {
            this.subscriptionCount = 0;
        }
        this.refresh();
    }

    /**
     * 获取订阅数量
     *
     * @return 订阅数量
     */
    public int getSubscriptionCount() {
        return this.subscriptionCount;
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openSubscriptions();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(4);
        MenuItem open = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5OpenSubscription(), new OpenSVGGlyph(),
                () -> this.getTreeView().openSubscriptions());
        items.add(open);
        MenuItem add = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5SubAdd(),
                new AddSVGGlyph(), this::addSubscription);
        items.add(add);
        FXMenuItem refresh = MenuItemHelper.refreshData(this::calCount);
        items.add(refresh);
        return items;
    }

    /**
     * 新增订阅
     */
    private void addSubscription() {
        this.getTreeView().addSubscription();
    }
}