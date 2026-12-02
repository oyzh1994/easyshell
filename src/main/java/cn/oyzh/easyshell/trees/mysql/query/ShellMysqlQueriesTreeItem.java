package cn.oyzh.easyshell.trees.mysql.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.mysql.ShellMysqlEventUtil;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * mysql查询类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellMysqlClient, ShellMysqlDatabaseTreeItem> {

    /**
     * 构造查询类型节点
     *
     * @param treeView 树视图
     */
    public ShellMysqlQueriesTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    protected ShellDBQueryTreeItem<?, ShellMysqlClient, ?> createQueryNode(ShellQuery query) {
        return new ShellMysqlQueryTreeItem(query, this.getTreeView());
    }

    @Override
    protected void onAddQuery() {
        ShellMysqlEventUtil.queryAdd(this.parent());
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
