package cn.oyzh.easyshell.trees.tdengine.table;

import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.List;

/**
 * TDengine 超级表分组节点。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineStablesTreeItem extends ShellDBTablesTreeItem<ShellTdengineClient> {

    /**
     * 构造超级表分组节点
     *
     * @param treeView 树视图
     */
    public ShellTdengineStablesTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellTdengineStablesTreeItemValue(this));
    }

    @Override
    protected List<? extends DBTable> selectItems() {
        DBTableSelectParam param = new DBTableSelectParam(this.dbName(), this.schema());
        param.setFull(true);
        return this.client().selectStables(param);
    }

    @Override
    protected void addTable() {
        DBTable table = this.parent().newTable();
        if (table instanceof TdengineTable tdengineTable) {
            tdengineTable.setType(TdengineTable.TYPE_STABLE);
        }
        ShellDBTableEventUtil.designTable(table, this.parent());
    }
}
