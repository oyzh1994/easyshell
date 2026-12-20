package cn.oyzh.easyshell.trees.jdbc.schema;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcScopeItemTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcScopeTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeView;
import cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTableTreeItem;
import cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTablesTreeItem;
import cn.oyzh.easyshell.trees.jdbc.terminal.ShellJdbcTerminalTreeItem;
import cn.oyzh.easyshell.trees.jdbc.view.ShellJdbcViewTreeItem;
import cn.oyzh.easyshell.trees.jdbc.view.ShellJdbcViewsTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用 JDBC 模式（schema）树节点。
 * <p>
 * 标准 JDBC 元数据中模式对应 schema，位于库节点之下（无库层级的驱动直接位于根节点下）。
 * 模式节点是表、视图、查询与终端分组的宿主；兼容模式不提供建模式/删模式/改模式等方言级 DDL，
 * 菜单只保留刷新与复制。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellJdbcSchemaTreeItem extends ShellJdbcScopeItemTreeItem<ShellDBScopeTreeItemValue> {

    /**
     * 模式对象
     */
    private final JdbcSchema value;

    /**
     * 构造模式节点
     *
     * @param schema   模式对象
     * @param treeView 树视图
     */
    public ShellJdbcSchemaTreeItem(JdbcSchema schema, RichTreeView treeView) {
        super(treeView);
        this.value = schema;
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    /**
     * 获取模式对象
     *
     * @return 模式对象
     */
    public JdbcSchema value() {
        return this.value;
    }

    @Override
    public ShellJdbcTreeView getTreeView() {
        return (ShellJdbcTreeView) super.getTreeView();
    }

    @Override
    public String scopeName() {
        return this.value == null ? null : this.value.getName();
    }

    @Override
    public String schema() {
        return this.scopeName();
    }

    @Override
    public String dbName() {
        if (this.value != null && StringUtil.isNotBlank(this.value.getDbName())) {
            return this.value.getDbName();
        }
        return super.dbName();
    }

    /**
     * 数据工作流作用域：分层驱动返回「库.模式」，仅模式驱动的驱动返回模式名。
     *
     * @return 作用域名称
     */
    @Override
    public String dataScope() {
        ShellJdbcClient client = this.client();
        if (client == null) {
            return this.schema();
        }
        return ShellJdbcHelper.scopeName(
                client.supportCatalogs() ? this.dbName() : null,
                client.supportSchemas() ? this.schema() : null);
    }

    /**
     * 创建分组子节点
     *
     * @return 分组节点列表
     */
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellJdbcTablesTreeItem(this.getTreeView()));
        items.add(new ShellJdbcViewsTreeItem(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellJdbcClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellJdbcClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellJdbcClient>(this.getTreeView()));
        items.add(new ShellJdbcTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void loadChild() {
        if (this.isLoading() || this.isLoaded()) {
            return;
        }
        this.setLoaded(true);
        this.setLoading(true);
        Task task = TaskBuilder.newBuilder()
                .onStart(() -> this.setChild(this.createGroupNodes()))
                .onSuccess(this::expend)
                .onError(ex -> {
                    this.setLoaded(false);
                    MessageBox.exception(ex, this.getWindow());
                })
                .onFinish(() -> {
                    this.setLoading(false);
                    this.doFilter();
                    this.doSort();
                })
                .build();
        this.startWaiting(task);
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.refreshData(this::reloadChild));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.runSqlFile(() -> cn.oyzh.easyshell.util.jdbc.ShellJdbcViewFactory.runSqlFile(
                this.client(), cn.oyzh.easyshell.jdbc.ShellJdbcHelper.scopeName(this.dbName(), this.schema()))));
        ShellDBCopyHelper.appendCopyMenu(items, this.scopeName(), ShellDBCopyHelper.qualifiedName(
                this.getDialect(), this.dbName(), this.schema()));
        return items;
    }

    @Override
    public ShellJdbcTableTreeItem newTableNode(DBTable table) {
        return new ShellJdbcTableTreeItem(table, this.getTreeView());
    }

    @Override
    public ShellJdbcViewTreeItem newViewNode(DBView view) {
        return new ShellJdbcViewTreeItem(view, this.getTreeView());
    }

    /**
     * 按本地记录的作用域匹配
     *
     * @param dbName 库名称
     * @param schema 模式名称
     * @return 是否匹配
     */
    public boolean matchScope(String dbName, String schema) {
        return StringUtil.equalsIgnoreCase(this.dbName(), dbName)
                && StringUtil.equalsIgnoreCase(this.schema(), schema);
    }
}
