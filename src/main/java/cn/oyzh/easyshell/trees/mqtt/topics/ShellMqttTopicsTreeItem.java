package cn.oyzh.easyshell.trees.mqtt.topics;

import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeItem;
import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT主题分类节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTopicsTreeItem extends ShellMqttTreeItem<ShellMqttTopicsTreeItemValue> {

    /**
     * 构造主题分类节点
     *
     * @param treeView 树视图
     */
    public ShellMqttTopicsTreeItem(ShellMqttTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMqttTopicsTreeItemValue(this));
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openTopics();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(4);
        items.add(MenuItemHelper.menuItem(ShellI18nHelper.mqttOpenTopic(), new OpenSVGGlyph(),
                () -> this.getTreeView().openTopics()));
        items.add(MenuItemHelper.menuItem(ShellI18nHelper.mqttPublishMessage(), new SendSVGGlyph(),
                () -> this.getTreeView().openPublish("")));
        items.add(MenuItemHelper.separator());
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().reloadAllAsync());
        items.add(refresh);
        return items;
    }
}