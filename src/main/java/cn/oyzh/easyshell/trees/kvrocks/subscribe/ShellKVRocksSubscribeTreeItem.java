package cn.oyzh.easyshell.trees.kvrocks.subscribe;

import cn.oyzh.easyshell.trees.kvrocks.ShellKVRocksTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * redis订阅节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksSubscribeTreeItem extends ShellKVRocksTreeItem<ShellKVRocksSubscribeTreeItemValue> {

    /**
     * 构造订阅节点
     *
     * @param treeView 树视图
     */
    public ShellKVRocksSubscribeTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellKVRocksSubscribeTreeItemValue(this));
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        MenuItem open = MenuItemHelper.menuItem(ShellI18nHelper.kvrocksOpenSubscribe(), new OpenSVGGlyph(), this::onPrimaryDoubleClick);
        items.add(open);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openSubscribe();
    }
}
