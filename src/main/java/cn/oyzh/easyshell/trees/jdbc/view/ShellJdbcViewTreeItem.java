package cn.oyzh.easyshell.trees.jdbc.view;

import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用 JDBC 视图节点。
 * <p>
 * 提供打开数据页、查看信息、数据导出与复制等基础能力；视图设计、删除、重命名、
 * 克隆等依赖方言 DDL 语义的高级功能在兼容模式下不提供。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, DBView, ShellJdbcClient, ShellDBViewsTreeItem<ShellJdbcClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellJdbcViewTreeItem(DBView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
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

    /**
     * 记录查询是否只读
     * <p>
     * 通用 JDBC 无法可靠判断视图是否可更新，统一按只读处理。
     *
     * @return 只读返回 true
     */
    @Override
    protected boolean recordReadonly() {
        return true;
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        DBView view = this.client().selectView(this.client().viewParam(this.dbName(), this.schema(), this.viewName()));
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(view.getCreateDefinition());
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openView(this::open));
        if (this.infoSupported()) {
            items.add(MenuItemHelper.viewInfo(this::showInfo));
        }
        items.add(MenuItemHelper.exportData(this::export));
        ShellDBCopyHelper.appendObjectMenu(items, this, this.viewName());
        return items;
    }
}
