package cn.oyzh.easyshell.trees.memcached.terminal;

import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeItem;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached终端节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTerminalTreeItem extends ShellMemcachedTreeItem<ShellMemcachedTerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellMemcachedTerminalTreeItem(ShellMemcachedTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellMemcachedTerminalTreeItemValue(this));
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        MenuItem open = MenuItemHelper.menuItem(I18nHelper.openTerminal(), new OpenSVGGlyph(), this::onPrimaryDoubleClick);
        items.add(open);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openTerminal();
    }
}