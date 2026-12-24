package cn.oyzh.easyshell.trees.kingbase.root;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseDatabase;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.database.ShellKingbaseDatabaseTreeItem;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseViewFactory;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

/**
 * Kingbase数据库树根节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellKingbaseRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellKingbaseClient> implements ShellDBScopeItem {

    /**
     * 构造Kingbase数据库树根节点
     *
     * @param treeView 树视图
     */
    public ShellKingbaseRootTreeItem(ShellKingbaseTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::database, DatabaseSVGGlyph::new));
    }

    /**
     * 加载Scopes
     *
     * @return 结果集合
     */
    protected List<KingbaseDatabase> loadScopes() {
        return this.client().selectDatabases();
    }

    /**
     * 加载作用域
     *
     * @param name 名称
     * @return 处理结果
     */
    protected KingbaseDatabase loadScope(String name) {
        return this.client().database(name);
    }

    /**
     * 创建作用域节点
     *
     * @param scope 作用域
     * @return 处理结果
     */
    protected ShellKingbaseDatabaseTreeItem createScopeNode(KingbaseDatabase scope) {
        return new ShellKingbaseDatabaseTreeItem(scope, this.getTreeView());
    }

    /**
     * 显示新增数据库页面
     * <p>
     * 节点挂载由数据库新增事件统一完成（{@code ShellDBTreeView} 订阅后回调 {@link #addDatabase(String)}），
     * 这里只负责打开页面，不再通过页面属性回传名称。
     */
    protected void showAddScope() {
        ShellKingbaseViewFactory.addDatabase(this);
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (KingbaseDatabase scope : this.loadScopes()) {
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
            if (child instanceof ShellKingbaseDatabaseTreeItem item) {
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
        KingbaseDatabase scope = this.loadScope(name);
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
    public void createDatabase(KingbaseDatabase database) {
        this.client().createDatabase(database);
    }

    /**
     * 修改数据库
     *
     * @param database 数据库对象
     * @return 是否成功
     */
    public boolean alterDatabase(KingbaseDatabase database) {
        return this.client().alterDatabase(database);
    }

    /**
     * 删除数据库
     *
     * @param dbName 数据库名称
     * @return 是否成功
     */
    public boolean dropDatabase(String dbName) {
        return this.client().dropDatabase(dbName);
    }

    /**
     * 新增数据库节点
     *
     * @param databaseName 数据库名称
     */
    @Override
    public void addDatabase(String databaseName) {
        this.addScopeNode(databaseName);
    }
}
