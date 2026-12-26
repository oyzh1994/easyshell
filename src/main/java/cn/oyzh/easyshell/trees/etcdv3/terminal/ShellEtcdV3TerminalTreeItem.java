package cn.oyzh.easyshell.trees.etcdv3.terminal;

import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeItem;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3终端节点
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3TerminalTreeItem extends ShellEtcdV3TreeItem<ShellEtcdV3TerminalTreeItemValue> {

    /**
     * 构造终端节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdV3TerminalTreeItem(ShellEtcdV3TreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellEtcdV3TerminalTreeItemValue(this));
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