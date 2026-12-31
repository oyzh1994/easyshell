package cn.oyzh.easyshell.trees.tdengine.table;

import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.ArrayList;
import java.util.List;

/**
 * TDengine 表分组节点。
 * <p>
 * 普通表、子表与超级表统一在同一分组展示，节点值通过额外信息标注超级表/子表类型。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTablesTreeItem extends ShellDBTablesTreeItem<ShellTdengineClient> {

    /**
     * 构造表分组节点
     *
     * @param treeView 树视图
     */
    public ShellTdengineTablesTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    protected List<? extends DBTable> selectItems() {
        DBTableSelectParam param = new DBTableSelectParam(this.dbName(), this.schema());
        List<DBTable> items = new ArrayList<>();
        for (TdengineTable table : this.client().<TdengineTable>selectTables(param)) {
            items.add(table);
        }
        for (TdengineTable stable : this.client().<TdengineTable>selectStables(param)) {
            items.add(stable);
        }
        return items;
    }
}
