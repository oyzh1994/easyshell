package cn.oyzh.easyshell.trees.resp.terminal;

import cn.oyzh.easyshell.trees.resp.ShellRespTreeItem;
import cn.oyzh.easyshell.trees.resp.database.ShellRespDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * redis终端节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespTerminalTreeItem extends ShellRespTreeItem<ShellRespTerminalTreeItemValue> {

    /**
     * 数据库节点
     */
    private final ShellRespDatabaseTreeItem dbItem;

    /**
     * 构造终端节点
     *
     * @param dbItem   数据库节点
     * @param treeView 树视图
     */
    public ShellRespTerminalTreeItem(ShellRespDatabaseTreeItem dbItem, RichTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        this.dbItem = dbItem;
        this.setValue(new ShellRespTerminalTreeItemValue(this));
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    public ShellRespDatabaseTreeItem dbItem() {
        return dbItem;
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
        this.getTreeView().openTerminal(this.dbItem);
    }
}
