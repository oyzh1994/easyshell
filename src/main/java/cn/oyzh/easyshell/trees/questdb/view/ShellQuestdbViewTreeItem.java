package cn.oyzh.easyshell.trees.questdb.view;

import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.trees.questdb.root.ShellQuestdbRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * QuestDB 视图节点。
 * <p>
 * 视图基于 SQL 定义（{@code CREATE VIEW ... AS SELECT ...}），支持设计、重命名、删除、克隆与导出；
 * QuestDB 视图只读，不可更新，记录页保持只读。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, DBView, ShellQuestdbClient, ShellDBViewsTreeItem<ShellQuestdbClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellQuestdbViewTreeItem(DBView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public ShellQuestdbRootTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    public DBColumns<QuestdbColumn> columns() {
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
        QuestdbView view = this.client().selectView(this.client().viewParam(this.dbName(), null, this.viewName()));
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
        QuestdbView view = new QuestdbView();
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
