package cn.oyzh.easyshell.trees.mariadb.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.mariadb.ShellMariadbEventUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * mariadb查询节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellMariadbClient, ShellMariadbQueriesTreeItem> {

    /**
     * 构造查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellMariadbQueryTreeItem(ShellQuery query, RichTreeView treeView) {
        super(treeView, query);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::queryName, QuerySVGGlyph::new));
    }

    @Override
    protected void openQuery() {
        ShellMariadbEventUtil.queryOpen(this.value(), this.dbItem());
    }

    @Override
    protected void onDeleted() {
        ShellMariadbEventUtil.queryDeleted(this);
    }

    @Override
    protected void onRenamed(String oldName) {
        ShellMariadbEventUtil.queryRenamed(this, oldName);
    }

    /**
     * 获取所属数据库节点
     *
     * @return 数据库节点
     */
    public ShellMariadbDatabaseTreeItem dbItem() {
        return this.parent().parent();
    }
}
