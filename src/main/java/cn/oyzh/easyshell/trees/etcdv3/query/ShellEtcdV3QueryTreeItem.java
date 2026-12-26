package cn.oyzh.easyshell.trees.etcdv3.query;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeItem;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellQueryUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * etcdv3查询节点
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryTreeItem extends ShellEtcdV3TreeItem<ShellEtcdV3QueryTreeItemValue> {

    /**
     * 当前查询
     */
    private final ShellQuery value;

    /**
     * 构造查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellEtcdV3QueryTreeItem(ShellQuery query, ShellEtcdV3TreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        this.value = query;
        this.setValue(new ShellEtcdV3QueryTreeItemValue(this));
    }

    /**
     * 获取查询对象
     *
     * @return 查询对象
     */
    public ShellQuery value() {
        return this.value;
    }

    @Override
    public ShellEtcdV3QueriesTreeItem parent() {
        return (ShellEtcdV3QueriesTreeItem) super.parent();
    }

    /**
     * 获取查询名称
     *
     * @return 查询名称
     */
    public String queryName() {
        return this.value.getName();
    }

    /**
     * 获取查询id
     *
     * @return 查询id
     */
    public String queryId() {
        return this.value.getUid();
    }

    @Override
    public String filterText() {
        return this.queryName();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem openQuery = MenuItemHelper.openQuery(this::onPrimaryDoubleClick);
        items.add(openQuery);
        FXMenuItem renameQuery = MenuItemHelper.renameQuery(this::rename);
        items.add(renameQuery);
        FXMenuItem deleteQuery = MenuItemHelper.deleteQuery(this::delete);
        items.add(deleteQuery);
        FXMenuItem cloneQuery = new FXMenuItem(new CopySVGGlyph(), ShellI18nHelper.cloneQuery(), this::cloneQuery);
        items.add(cloneQuery);
        return items;
    }

    /**
     * 克隆查询
     */
    private void cloneQuery() {
        ShellQuery query = ShellQueryUtil.cloneQuery(this.value);
        if (ShellQueryStore.INSTANCE.insert(query)) {
            this.parent().addQuery(query);
        } else {
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    @Override
    public void delete() {
        if (MessageBox.confirm(ShellI18nHelper.confirmDelete(this.queryName()), this.getWindow())) {
            if (ShellQueryStore.INSTANCE.delete(this.value)) {
                this.getTreeView().closeQueryTab(this.queryId());
                this.parent().clearQuerySize();
                this.parent().refresh();
                this.remove();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        }
    }

    @Override
    public void rename() {
        String name = MessageBox.prompt(I18nHelper.pleaseInputName(), this.queryName(), this.getWindow());
        // 名称为null或者与当前名称相同，则忽略
        if (name == null || Objects.equals(name, this.queryName())) {
            return;
        }
        // 检查名称
        if (StringUtil.isBlank(name)) {
            MessageBox.warn(I18nHelper.pleaseInputName(), this.getWindow());
            return;
        }
        String oldName = this.value.getName();
        this.value.setName(name);
        // 修改名称
        if (ShellQueryStore.INSTANCE.update(this.value)) {
            this.getTreeView().renameQueryTab(this.queryId(), name);
            this.refresh();
        } else {
            this.value.setName(oldName);
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }

    @Override
    public void onPrimaryDoubleClick() {
        this.getTreeView().openQuery(this);
    }
}