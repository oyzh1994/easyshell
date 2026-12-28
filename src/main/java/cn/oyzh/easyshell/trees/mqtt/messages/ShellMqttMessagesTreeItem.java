package cn.oyzh.easyshell.trees.mqtt.messages;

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
 * MQTT 消息节点
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttMessagesTreeItem extends ShellMqttTreeItem<ShellMqttMessagesTreeItemValue> {

    /**
     * 构造消息节点
     *
     * @param treeView 树视图
     */
    public ShellMqttMessagesTreeItem(ShellMqttTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMqttMessagesTreeItemValue(this));
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openMessages();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(3);
        items.add(MenuItemHelper.menuItem(I18nHelper.open(), new OpenSVGGlyph(),
                () -> this.getTreeView().openMessages()));
        items.add(MenuItemHelper.separator());
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().refreshMessages());
        items.add(refresh);
        return items;
    }
}