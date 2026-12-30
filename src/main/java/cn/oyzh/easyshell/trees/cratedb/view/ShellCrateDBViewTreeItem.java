package cn.oyzh.easyshell.trees.cratedb.view;

import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.trees.cratedb.schema.ShellCrateDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * CrateDB 视图节点。
 * <p>
 * 视图通过客户端读写 information_schema.views 与保存查询定义，支持设计、重命名、删除、克隆与导出；
 * 简单单表查询视图可随基础表编辑；聚合、连接、计算列等不可更新查询记录页保持只读。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, DBView, ShellCrateDBClient, ShellDBViewsTreeItem<ShellCrateDBClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellCrateDBViewTreeItem(DBView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public ShellCrateDBSchemaTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    public DBColumns<CrateDBColumn> columns() {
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
        CrateDBView view = this.client().selectView(this.client().viewParam(this.dbName(), this.schema(), this.viewName()));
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
        CrateDBView view = new CrateDBView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        view.setName(this.viewName());
        this.client().dropView(view);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameView(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.value().setColumns(null);
        this.parent().doSort();
    }
}
