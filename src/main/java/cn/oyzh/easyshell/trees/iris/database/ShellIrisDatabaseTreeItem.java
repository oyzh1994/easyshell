package cn.oyzh.easyshell.trees.iris.database;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisDatabase;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.iris.root.ShellIrisRootTreeItem;
import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.easyshell.util.db.ShellDBDatabaseInfoUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.MenuItemManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Iris数据库节点
 * <p>
 * SQL Server 一个连接只对应一个库，但服务下可以有多个库，因此数据库节点承载库下的模式，
 * 表/视图/函数/过程等对象由模式节点承载。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisDatabaseTreeItem extends ShellDBTreeItem<ShellDBScopeTreeItemValue, ShellIrisClient> implements ShellDBScopeItem {

    /**
     * 数据库对象
     */
    private final IrisDatabase value;

    /**
     * 构造Iris数据库节点
     *
     * @param database 数据库对象
     * @param treeView 树视图
     */
    public ShellIrisDatabaseTreeItem(IrisDatabase database, RichTreeView treeView) {
        super(treeView);
        this.value = database;
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::dbName, DatabaseSVGGlyph::new));
    }

    /**
     * 获取数据库对象
     *
     * @return 数据库对象
     */
    public IrisDatabase value() {
        return this.value;
    }

    /**
     * 查看数据库信息
     */
    public void showInfo() {
        ShellInfoViewFactory.databaseInfo(() -> ShellDBDatabaseInfoUtil.of(this.getDialect(), this.scopeName(), this.value));
    }

    @Override
    public ShellIrisRootTreeItem parent() {
        return (ShellIrisRootTreeItem) (TreeItem<?>) this.getParent();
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
     * 创建模式节点列表
     *
     * @return 模式节点列表
     */
    protected List<TreeItem<?>> createSchemaNodes() {
        List<TreeItem<?>> list = new ArrayList<>();
        for (IrisSchema schema : this.client().selectSchemas(this.dbName())) {
            list.add(new ShellIrisSchemaTreeItem(schema, this.getTreeView()));
        }
        return list;
    }

    /**
     * 关闭数据库（释放子节点与连接）
     */
    public void closeDB() {
        this.closeScopeChildren();
        this.clearChild();
        this.collapse();
        this.setLoaded(false);
        this.client().closeDatabase(this.dbName());
        ShellDBDatabaseEventUtil.databaseClosed(this);
    }

    /**
     * 获取模式节点列表
     *
     * @return 模式节点列表
     */
    public List<ShellIrisSchemaTreeItem> getSchemaChild() {
        List<ShellIrisSchemaTreeItem> list = new ArrayList<>();
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellIrisSchemaTreeItem item) {
                list.add(item);
            }
        }
        return list;
    }

    /**
     * 新增模式节点
     *
     * @param schema 模式对象
     * @return 模式节点
     */
    public ShellIrisSchemaTreeItem addSchemaNode(IrisSchema schema) {
        ShellIrisSchemaTreeItem node = new ShellIrisSchemaTreeItem(schema, this.getTreeView());
        this.addChild(node);
        return node;
    }

    /**
     * 新增模式
     */
    protected void addSchema() {
        String name = ShellIrisViewFactory.addSchema(this);
        if (StringUtil.isNotBlank(name)) {
            this.addSchemaNode(this.client().schema(this.dbName(), name));
        }
    }

    /**
     * 刷新指定模式节点
     *
     * @param schemaName 模式名称
     */
    public void refreshSchema(String schemaName) {
        for (ShellIrisSchemaTreeItem item : this.getSchemaChild()) {
            if (StringUtil.equals(item.schema(), schemaName)) {
                item.refresh();
                break;
            }
        }
    }

    /**
     * 刷新模式节点
     */
    public void reloadSchema() {
        this.clearChild();
        this.setLoaded(false);
        this.loadChild();
    }

    /**
     * 是否可以删除
     *
     * @return 结果
     */
    protected boolean deletable() {
        return true;
    }

    /**
     * 删除数据库
     */
    public void delete() {
        if (!this.deletable()) {
            return;
        }
        Task task = TaskBuilder.newBuilder()
                .onStart(() -> {
                    if (MessageBox.confirm(ShellI18nHelper.confirmDeleteDatabase(this.dbName()), this.getWindow())) {
                        this.closeScopeChildren();
                        if (this.dropScope()) {
                            ShellDBDatabaseEventUtil.databaseDropped(this);
                            super.remove();
                        } else {
                            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                        }
                    }
                })
                .onSuccess(super::refresh)
                .onError(ex -> MessageBox.exception(ex, this.getWindow()))
                .build();
        super.startWaiting(task);
    }

    /**
     * 模式是否存在
     *
     * @param schemaName 模式名称
     * @return 是否存在
     */
    public boolean existSchema(String schemaName) {
        return this.client().existSchema(this.dbName(), schemaName);
    }

    /**
     * 创建模式
     *
     * @param schema 模式
     */
    public void createSchema(IrisSchema schema) {
        schema.setDbName(this.dbName());
        this.client().createSchema(schema);
    }

    /**
     * 修改模式
     *
     * @param schema 模式
     * @return 是否成功
     */
    public boolean alterSchema(IrisSchema schema) {
        schema.setDbName(this.dbName());
        return this.client().alterSchema(schema);
    }

    /**
     * 删除模式
     *
     * @param schemaName 模式名称
     * @return 是否成功
     */
    public boolean dropSchema(String schemaName) {
        return this.client().dropSchema(this.dbName(), schemaName);
    }

    /**
     * 修改数据库
     *
     * @param database 数据库
     * @return 是否成功
     */
    public boolean alterDatabase(IrisDatabase database) {
        return this.client().alterDatabase(database);
    }

    /**
     * 编辑数据库
     */
    public void editDB() {
        ShellIrisViewFactory.updateDatabase(this.value(), this);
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
        items.add(MenuItemHelper.editDatabase(this::editDB));
        items.add(MenuItemHelper.databaseInfo(this::showInfo));
        items.add(MenuItemHelper.deleteDatabase(this::delete));
        items.add(MenuItemManager.getSeparatorMenuItem());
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
