package cn.oyzh.easyshell.trees.memcached.server;

import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeItem;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached服务节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedServerTreeItem extends ShellMemcachedTreeItem<ShellMemcachedServerTreeItemValue> {

    /**
     * 构造服务节点
     *
     * @param treeView 树视图
     */
    public ShellMemcachedServerTreeItem(ShellMemcachedTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMemcachedServerTreeItemValue(this));
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        MenuItem open = MenuItemHelper.menuItem(I18nHelper.openServer(), new OpenSVGGlyph(), this::onPrimaryDoubleClick);
        items.add(open);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openServer();
    }
}