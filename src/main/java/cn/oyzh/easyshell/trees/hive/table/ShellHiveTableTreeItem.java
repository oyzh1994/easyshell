package cn.oyzh.easyshell.trees.hive.table;

import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.hive.database.ShellHiveDatabaseTreeItem;
import cn.oyzh.easyshell.util.hive.ShellHiveViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;

/**
 * Hive 表节点。
 * <p>
 * 支持打开数据、表设计、重命名、截断、删除、转储、导出、克隆与表信息；
 * Hive 不支持清空行（以 TRUNCATE TABLE 替代），清空菜单隐藏。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, HiveTable, ShellHiveClient, ShellDBTablesTreeItem<ShellHiveClient>> {

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellHiveTableTreeItem(HiveTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    @Override
    public ShellHiveDatabaseTreeItem dbItem() {
        return (ShellHiveDatabaseTreeItem) this.parent().parent();
    }

    @Override
    protected boolean clearSupported() {
        return false;
    }

    @Override
    public void dump() {
        ShellHiveViewFactory.dumpData(this.client(), this.dbName(), this.tableName(), 2);
    }

    @Override
    public void export() {
        ShellHiveViewFactory.exportData(this.client(), this.dbName(), this.tableName());
    }

    @Override
    protected ShellInfoTable loadTableInfo() {
        DBTableSelectParam param = new DBTableSelectParam(this.dbName(), this.schema());
        param.setTableName(this.tableName());
        param.setFull(true);
        HiveTable table = this.client().selectTable(param);
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(DBDialect.HIVE, table.getName())
                .type(table.isExternal() ? "EXTERNAL_TABLE" : "TABLE")
                .comment(table.getComment())
                .rowFormat(table.getStoredAs())
                .tableSpace(table.getLocation())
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
