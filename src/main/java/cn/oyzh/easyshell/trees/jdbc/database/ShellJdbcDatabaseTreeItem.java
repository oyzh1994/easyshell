package cn.oyzh.easyshell.trees.jdbc.database;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.jdbc.object.JdbcDatabase;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcScopeItemTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcScopeTreeItem;
import cn.oyzh.easyshell.trees.jdbc.ShellJdbcTreeView;
import cn.oyzh.easyshell.trees.jdbc.root.ShellJdbcRootTreeItem;
import cn.oyzh.easyshell.trees.jdbc.schema.ShellJdbcSchemaTreeItem;
import cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTableTreeItem;
import cn.oyzh.easyshell.trees.jdbc.table.ShellJdbcTablesTreeItem;
import cn.oyzh.easyshell.trees.jdbc.terminal.ShellJdbcTerminalTreeItem;
import cn.oyzh.easyshell.trees.jdbc.view.ShellJdbcViewTreeItem;
import cn.oyzh.easyshell.trees.jdbc.view.ShellJdbcViewsTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用 JDBC 库（catalog）树节点。
 * <p>
 * 标准 JDBC 元数据中库对应 catalog。库节点位于根节点之下：
 * <ul>
 *     <li>驱动提供模式（schema）层级时，子节点为模式节点；</li>
 *     <li>驱动不提供模式层级（如 MySQL）时，库即作用域，子节点直接为表/视图/查询/终端分组。</li>
 * </ul>
 * 兼容模式不提供建库/删库/改库等方言级 DDL，菜单只保留刷新与复制。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellJdbcDatabaseTreeItem extends ShellJdbcScopeItemTreeItem<ShellDBScopeTreeItemValue> {

    /**
     * 数据库对象
     */
    private final JdbcDatabase value;

    /**
     * 构造库节点
     *
     * @param database 数据库对象
     * @param treeView 树视图
     */
    public ShellJdbcDatabaseTreeItem(JdbcDatabase database, RichTreeView treeView) {
        super(treeView);
        this.value = database;
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, () -> ShellJdbcHelper.displayDatabase(this.dbName()), DatabaseSVGGlyph::new));
    }

    /**
     * 获取数据库对象
     *
     * @return 数据库对象
     */
    public JdbcDatabase value() {
        return this.value;
    }

    @Override
    public ShellJdbcRootTreeItem parent() {
        return (ShellJdbcRootTreeItem) super.parent();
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
    public String dbName() {
        return this.scopeName();
    }

    /**
     * 库节点自身没有模式维度。
     *
     * @return null
     */
    @Override
    public String schema() {
        return null;
    }

    /**
     * 创建模式子节点
     *
     * @return 模式节点列表
     */
    protected List<TreeItem<?>> createSchemaNodes() {
        List<TreeItem<?>> list = new ArrayList<>();
        for (cn.oyzh.fx.db.DBSchema schema : this.client().selectSchemas(this.dbName())) {
            if (schema instanceof JdbcSchema jdbcSchema) {
                list.add(new ShellJdbcSchemaTreeItem(jdbcSchema, this.getTreeView()));
            }
        }
        return list;
    }

    /**
     * 创建分组子节点（无模式层级的驱动直接挂库下）
     *
     * @return 分组节点列表
     */
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellJdbcTablesTreeItem(this.getTreeView()));
        items.add(new ShellJdbcViewsTreeItem(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellJdbcClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellJdbcClient>(this.getTreeView()));
        // 无模式层级的驱动（如 MySQL/SQLite）在库/根节点同样提供类型分组
        items.add(new ShellDBTypesTreeItem(this.getTreeView(), this));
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
                .onStart(() -> {
                    List<TreeItem<?>> list = new ArrayList<>();
                    if (this.client().supportSchemas()) {
                        list.addAll(this.createSchemaNodes());
                    }
                    if (list.isEmpty()) {
                        list.addAll(this.createGroupNodes());
                    }
                    this.setChild(list);
                })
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
                this.client(), this.scopeName())));
        ShellDBCopyHelper.appendCopyMenu(items, this.scopeName(), ShellDBCopyHelper.qualifiedName(
                this.getDialect(), this.dbName()));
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
     * @return 是否匹配
     */
    public boolean matchScope(String dbName) {
        return StringUtil.equalsIgnoreCase(this.dbName(), dbName);
    }
}
