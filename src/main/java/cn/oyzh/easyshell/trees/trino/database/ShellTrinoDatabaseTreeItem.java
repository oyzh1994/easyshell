package cn.oyzh.easyshell.trees.trino.database;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.util.db.ShellDBDatabaseInfoUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoDatabase;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.easyshell.trino.object.TrinoSchema;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.trino.root.ShellTrinoRootTreeItem;
import cn.oyzh.easyshell.trees.trino.schema.ShellTrinoSchemaTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.easyshell.util.trino.ShellTrinoViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.MenuItemManager;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Trino catalog 节点（库层级）。
 * <p>
 * catalog 下挂载 schema 节点（SHOW SCHEMAS FROM catalog），schema 节点下再挂载
 * Tables / Views / Queries / Terminal 分组。catalog 由 Trino connectors 配置决定，
 * 菜单只提供新增/刷新 schema、查看信息等，不提供通过 SQL 增删改 catalog 的入口。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoDatabaseTreeItem extends ShellDBTreeItem<ShellDBScopeTreeItemValue, ShellTrinoClient> implements ShellDBScopeItem {

    /**
     * catalog 对象
     */
    private final TrinoDatabase value;

    /**
     * 构造 Trino catalog 节点
     *
     * @param database catalog
     * @param treeView 树视图
     */
    public ShellTrinoDatabaseTreeItem(TrinoDatabase database, RichTreeView treeView) {
        super(treeView);
        this.value = database;
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::dbName, DatabaseSVGGlyph::new));
    }

    /**
     * 获取 catalog 对象
     *
     * @return catalog 对象
     */
    public TrinoDatabase value() {
        return this.value;
    }

    /**
     * 查看 catalog 信息
     */
    public void showInfo() {
        ShellInfoViewFactory.databaseInfo(() -> ShellDBDatabaseInfoUtil.of(this.getDialect(), this.scopeName(), this.value));
    }

    @Override
    public ShellTrinoRootTreeItem parent() {
        return (ShellTrinoRootTreeItem) (TreeItem<?>) this.getParent();
    }

    @Override
    public String scopeName() {
        return this.dbName();
    }

    @Override
    public String dbName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 获取用户名
     *
     * @return 用户名
     */
    public String userName() {
        ShellConnect connect = this.connect();
        return connect == null ? null : connect.getUser();
    }

    @Override
    public void loadChild() {
        if (!this.isLoading() && !this.isLoaded()) {
            this.setLoaded(true);
            this.setLoading(true);
            Task task = TaskBuilder.newBuilder()
                    .onStart(() -> this.setChild(this.createSchemaNodes()))
                    .onSuccess(this::expend)
                    .onError(ex -> {
                        this.setLoaded(false);
                        MessageBox.exception(ex, this.getWindow());
                    })
                    .onFinish(() -> this.setLoading(false))
                    .build();
            super.startWaiting(task);
        }
    }

    /**
     * 创建 schema 节点列表
     *
     * @return schema 节点列表
     */
    protected List<TreeItem<?>> createSchemaNodes() {
        List<TreeItem<?>> list = new ArrayList<>();
        for (Object schema : this.client().selectSchemas(this.dbName())) {
            if (schema instanceof TrinoSchema trinoSchema) {
                list.add(new ShellTrinoSchemaTreeItem(trinoSchema, this.getTreeView()));
            }
        }
        return list;
    }

    /**
     * 确保 schema 子节点已加载（供根节点快速定位当前作用域）
     *
     * @return 是否加载出 schema 子节点
     */
    public boolean ensureSchemas() {
        if (!this.isLoaded()) {
            List<TreeItem<?>> nodes = this.createSchemaNodes();
            this.setChild(nodes);
            this.setLoaded(true);
        }
        return !this.isChildEmpty();
    }

    /**
     * 关闭 catalog（释放子节点）
     */
    public void closeDB() {
        this.closeScopeChildren();
        this.clearChild();
        this.collapse();
        this.setLoaded(false);
        ShellDBDatabaseEventUtil.databaseClosed(this);
    }

    /**
     * 获取 schema 节点列表
     *
     * @return schema 节点列表
     */
    public List<ShellTrinoSchemaTreeItem> getSchemaChild() {
        List<ShellTrinoSchemaTreeItem> list = new ArrayList<>();
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellTrinoSchemaTreeItem item) {
                list.add(item);
            }
        }
        return list;
    }

    /**
     * 新增 schema 节点
     *
     * @param schema schema 对象
     * @return schema 节点
     */
    public ShellTrinoSchemaTreeItem addSchemaNode(TrinoSchema schema) {
        ShellTrinoSchemaTreeItem node = new ShellTrinoSchemaTreeItem(schema, this.getTreeView());
        this.addChild(node);
        return node;
    }

    /**
     * 新增 schema
     */
    protected void addSchema() {
        String name = ShellTrinoViewFactory.addSchema(this);
        if (StringUtil.isNotBlank(name)) {
            DBSchema created = this.client().newSchema();
            TrinoSchema schema = new TrinoSchema();
            schema.setName(name);
            schema.setDbName(this.dbName());
            this.addSchemaNode(schema);
        }
    }

    /**
     * 刷新指定 schema 节点
     *
     * @param schemaName schema 名称
     */
    @Override
    public void refreshSchema(String schemaName) {
        for (ShellTrinoSchemaTreeItem item : this.getSchemaChild()) {
            if (StringUtil.equals(item.schema(), schemaName)) {
                item.refresh();
                break;
            }
        }
    }

    /**
     * 刷新 schema 列表
     */
    public void reloadSchema() {
        this.clearChild();
        this.setLoaded(false);
        this.loadChild();
    }

    /**
     * schema 是否存在
     *
     * @param schemaName schema 名称
     * @return 是否存在
     */
    public boolean existSchema(String schemaName) {
        return this.client().existSchema(this.dbName(), schemaName);
    }

    /**
     * 创建 schema
     *
     * @param schema schema
     */
    public void createSchema(TrinoSchema schema) {
        schema.setDbName(this.dbName());
        this.client().createSchema(schema);
    }

    /**
     * 修改 schema
     *
     * @param schema schema
     * @return 是否成功
     */
    public boolean alterSchema(TrinoSchema schema) {
        schema.setDbName(this.dbName());
        return this.client().alterSchema(schema);
    }

    /**
     * 删除 schema
     *
     * @param schemaName schema 名称
     * @return 是否成功
     */
    public boolean dropSchema(String schemaName) {
        return this.client().dropSchema(this.dbName(), schemaName);
    }

    /**
     * 编辑 catalog（不支持 SQL 修改，仅展示信息）
     */
    public void editDB() {
        this.showInfo();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        if (!this.isChildEmpty()) {
            items.add(MenuItemHelper.closeDatabase(this::closeDB));
        }
        items.add(MenuItemHelper.addSchema(this::addSchema));
        items.add(MenuItemHelper.reloadDatabase(this::reloadSchema));
        items.add(MenuItemManager.getSeparatorMenuItem());
        items.add(MenuItemHelper.databaseInfo(this::showInfo));
        items.add(MenuItemManager.getSeparatorMenuItem());
        // catalog 层级没有单独的模式定位，整库转储/传输需进入 schema 节点操作
        items.add(this.wholeDatabaseDumpMenuItem(this::wholeDatabaseUnsupported));
        items.add(this.wholeDatabaseTransportMenuItem(this::wholeDatabaseUnsupported));
        ShellDBCopyHelper.appendCopyMenu(items, this.scopeName(), ShellDBCopyHelper.qualifiedName(
                this.getDialect(), this.dbName()));
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }
}
