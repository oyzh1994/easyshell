package cn.oyzh.easyshell.trees.jdbc.view;

import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeView;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * 通用 JDBC 视图分组节点。
 * <p>
 * 兼容模式不提供视图设计/导出功能，因此移除新增视图与导出菜单，只保留刷新。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcViewsTreeItem extends ShellDBViewsTreeItem<ShellJdbcClient> {

    /**
     * 构造视图分组节点
     *
     * @param treeView 树视图
     */
    public ShellJdbcViewsTreeItem(ShellJdbcTreeView treeView) {
        super(treeView);
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return null;
    }

    @Override
    protected void appendMenuItems(List<MenuItem> items) {
        // 兼容模式不支持数据导出
    }
}
