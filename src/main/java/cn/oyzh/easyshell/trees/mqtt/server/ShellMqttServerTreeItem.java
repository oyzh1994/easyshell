package cn.oyzh.easyshell.trees.mqtt.server;

import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeItem;
import cn.oyzh.easyshell.trees.mqtt.ShellMqttTreeView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT 服务器节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttServerTreeItem extends ShellMqttTreeItem<ShellMqttServerTreeItemValue> {

    /**
     * 构造服务器节点
     *
     * @param treeView 树视图
     */
    public ShellMqttServerTreeItem(ShellMqttTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMqttServerTreeItemValue(this));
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
        MenuItem open = MenuItemHelper.menuItem(I18nHelper.openServer(), new OpenSVGGlyph(), this::onPrimaryDoubleClick);
        items.add(open);
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().refreshServer());
        items.add(refresh);
        return items;
    }
}