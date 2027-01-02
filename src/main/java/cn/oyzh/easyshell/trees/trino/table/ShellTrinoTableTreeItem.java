package cn.oyzh.easyshell.trees.trino.table;

import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.trino.database.ShellTrinoDatabaseTreeItem;
import cn.oyzh.easyshell.trees.trino.schema.ShellTrinoSchemaTreeItem;
import cn.oyzh.easyshell.util.trino.ShellTrinoViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * Trino 表节点。
 * <p>
 * 支持打开数据、表设计、重命名、截断、删除、转储、导出、克隆与表信息；
 * Trino 不支持清空行（以 TRUNCATE TABLE 替代），清空菜单隐藏。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, TrinoTable, ShellTrinoClient, ShellDBTablesTreeItem<ShellTrinoClient>> {

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellTrinoTableTreeItem(TrinoTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    @Override
    protected ShellTrinoSchemaTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    protected boolean clearSupported() {
        return false;
    }

    @Override
    public void dump() {
        ShellTrinoViewFactory.dumpData(this.client(), this.dataScope(), this.tableName(), 2);
    }

    @Override
    public void export() {
        ShellTrinoViewFactory.exportData(this.client(), this.dataScope(), this.tableName());
    }

    @Override
    protected ShellInfoTable loadTableInfo() {
        DBTableSelectParam param = new DBTableSelectParam(this.dbName(), this.schema());
        param.setTableName(this.tableName());
        param.setFull(true);
        TrinoTable table = this.client().selectTable(param);
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(DBDialect.TRINO, table.getName())
                .type("TABLE")
                .comment(table.getComment())
                .createDefinition(this.client().showCreateTable(table));
    }

    @Override
    protected String cloneWithDataText() {
        return I18nHelper.dataAndStructure();
    }

    @Override
    protected String cloneStructureText() {
        return I18nHelper.structure();
    }
}
