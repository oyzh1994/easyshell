package cn.oyzh.easyshell.trees.access.table;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.object.AccessTable;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.trees.access.root.ShellAccessRootTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.util.access.ShellAccessViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * Access 表节点。
 * <p>
 * 菜单与模板方法与 SQLite 对齐：打开数据、设计、重命名、清空、截断、删除、
 * 转储、导出、克隆（含数据/仅结构）与表信息。JET 表结构变更由客户端重建表策略实现。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, DBTable, ShellAccessClient, ShellDBTablesTreeItem<ShellAccessClient>> {

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellAccessTableTreeItem(DBTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    @Override
    public ShellAccessRootTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    protected boolean reloadBeforeDesign() {
        return false;
    }

    @Override
    protected void dropObject() {
        this.client().dropTable(this.client().table(this.dbName(), null, this.tableName()));
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameTable(new DBRenameParam(this.dbName(), null, oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.clearColumnsCache();
        this.parent().doSort();
    }

    @Override
    public void dump() {
        ShellAccessViewFactory.dumpData(this.client(), this.tableName(), 2, 0);
    }

    @Override
    public void export() {
        ShellAccessViewFactory.exportData(this.client(), this.tableName());
    }

    @Override
    protected ShellInfoTable loadTableInfo() {
        AccessTable table = this.client().selectTable(this.client().tableParam(this.dbName(), null, this.tableName()));
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(DBDialect.ACCESS, table.getName())
                .type(table.getType())
                .comment(table.getComment())
                .createDefinition(this.client().showCreateTable(table));
    }

    @Override
    public String cloneWithDataText() {
        return I18nHelper.dataAndStructure();
    }

    @Override
    public String cloneStructureText() {
        return I18nHelper.structure();
    }
}
