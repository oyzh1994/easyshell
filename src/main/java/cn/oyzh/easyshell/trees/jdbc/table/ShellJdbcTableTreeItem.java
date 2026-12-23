package cn.oyzh.easyshell.trees.jdbc.table;

import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用 JDBC 表节点。
 * <p>
 * 提供打开数据页、查看信息、数据导出与复制等基础能力；表设计、清空、截断、删除、
 * 重命名、克隆等依赖方言 DDL 语义的高级功能在兼容模式下不提供。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, DBTable, ShellJdbcClient, ShellDBTablesTreeItem<ShellJdbcClient>> {

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellJdbcTableTreeItem(DBTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    /**
     * 获取所属作用域节点
     *
     * @return 作用域节点
     */
    @Override
    public ShellDBTreeItem<?, ShellJdbcClient> dbItem() {
        return this.scopeItem();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openTable(this::open));
        if (this.infoSupported()) {
            items.add(MenuItemHelper.tableInfo(this::showInfo));
        }
        items.add(MenuItemHelper.exportData(this::export));
        ShellDBCopyHelper.appendObjectMenu(items, this, this.tableName());
        return items;
    }

    /**
     * 导出表数据
     */
    @Override
    public void export() {
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.tableName(), 0, null, false);
    }
}
