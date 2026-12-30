package cn.oyzh.easyshell.trees.iris.table;

import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.easyshell.util.iris.ShellIrisViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Iris数据库树表节点
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, IrisTable, ShellIrisClient, ShellDBTablesTreeItem<ShellIrisClient>> {

    /**
     * 构造Iris数据库树表节点
     *
     * @param table    表
     * @param treeView 树视图
     */
    public ShellIrisTableTreeItem(IrisTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    @Override
    public ShellIrisSchemaTreeItem dbItem() {
        return (ShellIrisSchemaTreeItem) this.parent().parent();
    }

    @Override
    public void dump() {
        ShellIrisViewFactory.dumpData(this.client(), IrisDataAdapter.scopeName(this.dbName(), this.schema()), this.tableName(), 2);
    }

    @Override
    public void export() {
        ShellIrisViewFactory.exportData(this.client(), IrisDataAdapter.scopeName(this.dbName(), this.schema()), this.tableName());
    }

}
