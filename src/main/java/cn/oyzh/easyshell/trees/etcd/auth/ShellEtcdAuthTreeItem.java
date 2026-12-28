package cn.oyzh.easyshell.trees.etcd.auth;

import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.OpenSVGGlyph;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd用户管理节点（认证用户/角色/权限入口，对齐zk认证节点）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdAuthTreeItem extends ShellEtcdTreeItem<ShellEtcdAuthTreeItemValue> {

    /**
     * 构造用户管理节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdAuthTreeItem(ShellEtcdTreeView treeView) {
        super(treeView);
        super.setFilterable(false);
        super.setSortable(false);
        this.setValue(new ShellEtcdAuthTreeItemValue(this));
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        MenuItem open = MenuItemHelper.menuItem(ShellI18nHelper.etcdOpenAuth(), new OpenSVGGlyph(), this::onPrimaryDoubleClick);
        items.add(open);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openAuth();
    }
}