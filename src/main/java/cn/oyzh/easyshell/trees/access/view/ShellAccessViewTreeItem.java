package cn.oyzh.easyshell.trees.access.view;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.trees.access.root.ShellAccessRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Access 视图节点。
 * <p>
 * 视图通过 Jackcess 直接读写 Jet 查询对象，支持设计、重命名、删除、克隆与导出；
 * 简单单表查询视图可随基础表编辑；聚合、连接、计算列等不可更新查询记录页保持只读。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, DBView, ShellAccessClient, ShellDBViewsTreeItem<ShellAccessClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellAccessViewTreeItem(DBView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public ShellAccessRootTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    public DBColumns<AccessColumn> columns() {
        return DBColumns.of(super.columns());
    }

    @Override
    protected boolean recordReadonly() {
//        return true;
        // 简单单表查询视图可更新，复杂查询（聚合/连接/计算列等）保持只读
        return !this.isUpdatable();
    }

    @Override
    public void export() {
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName(), 0, null, true);
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        AccessView view = this.client().selectView(this.client().viewParam(this.dbName(), null, this.viewName()));
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(view.getCreateDefinition());
    }

    @Override
    protected void dropObject() {
        AccessView view = new AccessView();
        view.setDbName(this.dbName());
        view.setName(this.viewName());
        this.client().dropView(view);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameView(new DBRenameParam(this.dbName(), null, oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.value().setColumns(null);
        this.parent().doSort();
    }
}
