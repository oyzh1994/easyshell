package cn.oyzh.easyshell.redis.trees.subscribe;

import cn.oyzh.easyshell.redis.trees.ShellRedisTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.OpenSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * redis订阅节点
 *
 * @author oyzh
 * @since 2026-11-07
 */
public class ShellRedisSubscribeTreeItem extends ShellRedisTreeItem<ShellRedisSubscribeTreeItemValue> {

    /**
     * 构造订阅节点
     *
     * @param treeView 树视图
     */
    public ShellRedisSubscribeTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellRedisSubscribeTreeItemValue(this));
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        MenuItem open = MenuItemHelper.menuItem(ShellI18nHelper.redisOpenSubscribe(), new OpenSVGGlyph(), this::onPrimaryDoubleClick);
        items.add(open);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openSubscribe();
    }
}
