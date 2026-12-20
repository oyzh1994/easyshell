package cn.oyzh.easyshell.trees.jdbc.table;

import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeView;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * 通用 JDBC 表分组节点。
 * <p>
 * 兼容模式不提供表设计（新增表）能力，保留刷新与数据导入/导出菜单。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcTablesTreeItem extends ShellDBTablesTreeItem<ShellJdbcClient> {

    /**
     * 构造表分组节点
     *
     * @param treeView 树视图
     */
    public ShellJdbcTablesTreeItem(ShellJdbcTreeView treeView) {
        super(treeView);
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return null;
    }

    @Override
    protected void appendMenuItems(List<MenuItem> items) {
        // 通用 JDBC 已提供通用数据导入/导出，复用基类菜单
        super.appendMenuItems(items);
    }
}
