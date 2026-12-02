package cn.oyzh.easyshell.trees.mariadb.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.mariadb.ShellMariadbEventUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * mariadb查询类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellMariadbClient, ShellMariadbDatabaseTreeItem> {

    /**
     * 构造查询类型节点
     *
     * @param treeView 树视图
     */
    public ShellMariadbQueriesTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    protected ShellDBQueryTreeItem<?, ShellMariadbClient, ?> createQueryNode(ShellQuery query) {
        return new ShellMariadbQueryTreeItem(query, this.getTreeView());
    }

    @Override
    protected void onAddQuery() {
        ShellMariadbEventUtil.queryAdd(this.parent());
    }

    /**
     * 新增查询子节点
     *
     * @param query 查询对象
     */
    public void addChild(ShellQuery query) {
        this.addQuery(query);
    }

    /**
     * 获取查询数量
     *
     * @return 查询数量
     */
    public int querySize() {
        return this.getQuerySize();
    }
}
