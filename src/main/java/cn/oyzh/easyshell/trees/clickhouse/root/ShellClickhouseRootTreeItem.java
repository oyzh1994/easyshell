package cn.oyzh.easyshell.trees.clickhouse.root;

import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseDatabase;
import cn.oyzh.easyshell.trees.clickhouse.ShellClickhouseTreeView;
import cn.oyzh.easyshell.trees.clickhouse.database.ShellClickhouseDatabaseTreeItem;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseViewFactory;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

/**
 * clickhouse树根节点
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellClickhouseClient> implements ShellDBScopeItem {

    /**
     * 构造clickhouse树根节点
     *
     * @param treeView 树视图
     */
    public ShellClickhouseRootTreeItem(ShellClickhouseTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::database, DatabaseSVGGlyph::new));
    }

    /**
     * 加载Scopes
     *
     * @return 结果集合
     */
    protected List<ClickhouseDatabase> loadScopes() {
        return this.client().selectDatabases();
    }

    /**
     * 加载作用域
     *
     * @param name 名称
     * @return 处理结果
     */
    protected ClickhouseDatabase loadScope(String name) {
        return this.client().database(name);
    }

    /**
     * 创建作用域节点
     *
     * @param scope 作用域
     * @return 处理结果
     */
    protected ShellClickhouseDatabaseTreeItem createScopeNode(ClickhouseDatabase scope) {
        return new ShellClickhouseDatabaseTreeItem(scope, this.getTreeView());
    }

    /**
     * 显示新增数据库页面
     * <p>
     * 节点挂载由数据库新增事件统一完成（{@code ShellDBTreeView} 订阅后回调 {@link #addDatabase(String)}），
     * 这里只负责打开页面，不再通过页面属性回传名称。
     */
    protected void showAddScope() {
        ShellClickhouseViewFactory.addDatabase(this);
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (ClickhouseDatabase scope : this.loadScopes()) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                list.add(node);
            }
        }
        this.setChild(list);
        this.expend();
        this.doFilter();
        this.doSort();
        super.loadChild();
    }

    @Override
    public void clearChild() {
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellClickhouseDatabaseTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    /**
     * 新增数据库
     */
    protected void addScope() {
        this.showAddScope();
    }

    /**
     * 新增数据库节点
     *
     * @param name 数据库名称
     */
    public void addScopeNode(String name) {
        ClickhouseDatabase scope = this.loadScope(name);
        if (scope != null) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                this.addChild(node);
            }
        }
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.addDatabase(this::addScope));
        items.add(MenuItemHelper.reloadDatabase(this::reloadChild));
        this.appendMenuItems(items);
        return items;
    }

    /**
     * 追加其他菜单
     *
     * @param items 菜单列表
     */
    protected void appendMenuItems(List<MenuItem> items) {
    }

    /**
     * 数据库是否存在
     *
     * @param dbName 数据库名称
     * @return 是否存在
     */
    public boolean existDatabase(String dbName) {
        return this.client().existDatabase(dbName);
    }

    /**
     * 创建数据库
     *
     * @param database 数据库对象
     */
    public void createDatabase(ClickhouseDatabase database) {
        this.client().createDatabase(database);
    }

    /**
     * 修改数据库
     *
     * @param database 数据库对象
     * @return 是否修改成功
     */
    public boolean alterDatabase(ClickhouseDatabase database) {
        return this.client().alterDatabase(database);
    }

    /**
     * 获取数据库排序规则
     *
     * @param dbName 数据库名称
     * @return 排序规则
     */
    public String databaseCollation(String dbName) {
        return this.client().databaseCollation(dbName);
    }

    /**
     * 删除数据库
     *
     * @param dbName 数据库名称
     * @return 是否删除成功
     */
    public boolean dropDatabase(String dbName) {
        return this.client().dropDatabase(dbName);
    }

    @Override
    public void addDatabase(String databaseName) {
        this.addScopeNode(databaseName);
    }
    public ShellClickhouseDatabaseTreeItem schemaItem(String dbName) {
        ShellClickhouseDatabaseTreeItem fallback = null;
        if (StringUtil.isBlank(dbName)) {
            String current = this.client() == null ? null : this.client().databaseName(null);
            for (Object childObject : this.getChildren()) {
                if (childObject instanceof ShellClickhouseDatabaseTreeItem item) {
                    if (StringUtil.isNotBlank(current) && StringUtil.equals(item.dbName(), current)) {
                        return item;
                    }
                    if (fallback == null) {
                        String name = item.dbName();
                        if (!"system".equalsIgnoreCase(name)
                                && !"information_schema".equalsIgnoreCase(name)
                                && !"default".equalsIgnoreCase(name)) {
                            fallback = item;
                        }
                    }
                }
            }
            if (fallback != null) {
                return fallback;
            }
        }
        for (Object childObject : this.getChildren()) {
            if (childObject instanceof ShellClickhouseDatabaseTreeItem item) {
                if (StringUtil.isBlank(dbName) || StringUtil.equals(item.dbName(), dbName)) {
                    return item;
                }
            }
        }
        return null;
    }
}