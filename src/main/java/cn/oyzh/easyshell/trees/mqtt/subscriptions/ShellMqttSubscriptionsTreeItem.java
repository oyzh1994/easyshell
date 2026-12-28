package cn.oyzh.easyshell.trees.mqtt.subscriptions;

import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeItem;
import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.AddSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT订阅分类节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttSubscriptionsTreeItem extends ShellMqttTreeItem<ShellMqttSubscriptionsTreeItemValue> {

    /**
     * 构造订阅分类节点
     *
     * @param treeView 树视图
     */
    public ShellMqttSubscriptionsTreeItem(ShellMqttTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMqttSubscriptionsTreeItemValue(this));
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
        MenuItem open = MenuItemHelper.menuItem(ShellI18nHelper.mqttOpenSubscription(), new OpenSVGGlyph(),
                () -> this.getTreeView().openSubscriptions());
        items.add(open);
        MenuItem add = MenuItemHelper.menuItem(ShellI18nHelper.mqttSubAdd(),
                new AddSVGGlyph(), this::addSubscription);
        items.add(add);
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().reloadAllAsync());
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