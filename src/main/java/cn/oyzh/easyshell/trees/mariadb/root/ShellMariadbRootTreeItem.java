package cn.oyzh.easyshell.trees.mariadb.root;

import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.database.MariadbDatabase;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbViewFactory;
import cn.oyzh.fx.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

/**
 * mariadb树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellMariadbClient> implements ShellDBScopeItem {

    /**
     * 构造mariadb树根节点
     *
     * @param treeView 树视图
     */
    public ShellMariadbRootTreeItem(ShellMariadbTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::database, DatabaseSVGGlyph::new));
    }

    /**
     * 加载Scopes
     *
     * @return 结果集合
     */
    protected List<MariadbDatabase> loadScopes() {
        return this.client().selectDatabases();
    }

    /**
     * 加载作用域
     *
     * @param name 名称
     * @return 处理结果
     */
    protected MariadbDatabase loadScope(String name) {
        return this.client().database(name);
    }

    /**
     * 创建作用域节点
     *
     * @param scope 作用域
     * @return 处理结果
     */
    protected ShellMariadbDatabaseTreeItem createScopeNode(MariadbDatabase scope) {
        return new ShellMariadbDatabaseTreeItem(scope, this.getTreeView());
    }

    /**
     * 获取show添加作用域
     *
     * @return 结果字符串
     */
    protected String showAddScope() {
        StageAdapter adapter = ShellMariadbViewFactory.addDatabase(this);
        return adapter == null ? null : adapter.getProp("databaseName");
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (MariadbDatabase scope : this.loadScopes()) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                list.add(node);
            }
        }
        this.setChild(list);
        this.expend();
        this.doFilter();
        this.doSort();
    }

    @Override
    public void reloadChild() {
        this.loadChild();
    }

    @Override
    public void clearChild() {
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellMariadbDatabaseTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    /**
     * 新增数据库
     */
    protected void addScope() {
        String name = this.showAddScope();
        if (StringUtil.isNotBlank(name)) {
            this.addScopeNode(name);
        }
    }

    /**
     * 新增数据库节点
     *
     * @param name 数据库名称
     */
    public void addScopeNode(String name) {
        MariadbDatabase scope = this.loadScope(name);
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
    public void createDatabase(MariadbDatabase database) {
        this.client().createDatabase(database);
    }

    /**
     * 修改数据库
     *
     * @param database 数据库对象
     * @return 是否修改成功
     */
    public boolean alterDatabase(MariadbDatabase database) {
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

    /**
     * 新增数据库节点
     *
     * @param databaseName 数据库名称
     */
    public void addDatabase(String databaseName) {
        this.addScopeNode(databaseName);
    }
}
