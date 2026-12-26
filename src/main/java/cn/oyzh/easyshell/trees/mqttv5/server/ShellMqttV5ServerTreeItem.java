package cn.oyzh.easyshell.trees.mqttv5.server;

import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeItem;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5 服务器节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5ServerTreeItem extends ShellMqttV5TreeItem<ShellMqttV5ServerTreeItemValue> {

    /**
     * 构造服务器节点
     *
     * @param treeView 树视图
     */
    public ShellMqttV5ServerTreeItem(ShellMqttV5TreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMqttV5ServerTreeItemValue(this));
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openServer();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(2);
        MenuItem open = MenuItemHelper.menuItem(ShellI18nHelper.mqttv5OpenServer(), new OpenSVGGlyph(), this::onPrimaryDoubleClick);
        items.add(open);
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().refreshServer());
        items.add(refresh);
        return items;
    }
}