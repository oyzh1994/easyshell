package cn.oyzh.easyshell.trees.hive.view;

import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.hive.database.ShellHiveDatabaseTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Hive 视图节点。
 * <p>
 * Hive 视图只读：支持打开数据（只读）、设计、重命名、删除、导出、克隆与视图信息，
 * 不提供记录写入与更新。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, HiveView, ShellHiveClient, ShellDBViewsTreeItem<ShellHiveClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellHiveViewTreeItem(HiveView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public ShellHiveDatabaseTreeItem dbItem() {
        return (ShellHiveDatabaseTreeItem) this.parent().parent();
    }

    @Override
    public DBColumns<HiveColumn> columns() {
        DBColumns<HiveColumn> columns = DBColumns.of(super.columns());
        this.value().setColumns(columns);
        return columns;
    }

    @Override
    public DBColumns<HiveColumn> viewColumns() {
        return this.columns();
    }

    @Override
    public boolean isUpdatable() {
        return false;
    }

    @Override
    protected boolean recordReadonly() {
        return true;
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        DBViewSelectParam param = new DBViewSelectParam(this.dbName(), this.schema(), this.viewName());
        param.setFull(true);
        HiveView view = this.client().selectView(param);
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(DBDialect.HIVE, view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(this.client().showCreateView(view));
    }
}
