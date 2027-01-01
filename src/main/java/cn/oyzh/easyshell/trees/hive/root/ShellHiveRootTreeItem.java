package cn.oyzh.easyshell.trees.hive.root;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.hive.object.HiveDatabase;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.hive.ShellHiveTreeView;
import cn.oyzh.easyshell.trees.hive.database.ShellHiveDatabaseTreeItem;
import cn.oyzh.easyshell.util.hive.ShellHiveViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Hive 树根节点。
 * <p>
 * 根节点下挂载 Hive database（SHOW DATABASES），每个 database 是一级作用域节点，
 * 内部再挂载 Tables / Views / Queries / Terminal 分组。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellHiveClient> implements ShellDBScopeItem {

    /**
     * 构造 Hive 树根节点
     *
     * @param treeView 树视图
     */
    public ShellHiveRootTreeItem(ShellHiveTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::database, DatabaseSVGGlyph::new));
    }

    /**
     * 加载全部数据库
     *
     * @return 数据库列表
     */
    protected List<HiveDatabase> loadScopes() {
        return this.client().selectDatabases();
    }

    /**
     * 读取数据库对象
     *
     * @param name 数据库名称
     * @return 数据库对象
     */
    protected HiveDatabase loadScope(String name) {
        return this.client().database(name);
    }

    /**
     * 创建数据库节点
     *
     * @param scope 数据库
     * @return 数据库节点
     */
    protected ShellHiveDatabaseTreeItem createScopeNode(HiveDatabase scope) {
        return new ShellHiveDatabaseTreeItem(scope, this.getTreeView());
    }

    /**
     * 打开新增数据库页面
     */
    protected void showAddScope() {
        ShellHiveViewFactory.addDatabase(this);
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (HiveDatabase scope : this.loadScopes()) {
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
            if (child instanceof ShellHiveDatabaseTreeItem item) {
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
        HiveDatabase scope = this.loadScope(name);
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
    public void createDatabase(HiveDatabase database) {
        this.client().createDatabase(database);
    }

    /**
     * 修改数据库
     *
     * @param database 数据库对象
     * @return 是否修改成功
     */
    public boolean alterDatabase(HiveDatabase database) {
        return this.client().alterDatabase(database);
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

    /**
     * 查找数据库节点
     *
     * @param dbName 数据库名称
     * @return 数据库节点
     */
    public ShellHiveDatabaseTreeItem schemaItem(String dbName) {
        if (StringUtil.isBlank(dbName)) {
            String current = this.client() == null ? null : this.client().databaseName(null);
            ShellHiveDatabaseTreeItem fallback = null;
            for (Object child : this.getChildren()) {
                if (child instanceof ShellHiveDatabaseTreeItem item) {
                    if (StringUtil.isNotBlank(current) && StringUtil.equals(item.dbName(), current)) {
                        return item;
                    }
                    if (fallback == null && !ShellHiveHelper.isSystemDatabase(item.dbName())) {
                        fallback = item;
                    }
                }
            }
            if (fallback != null) {
                return fallback;
            }
        }
        for (Object child : this.getChildren()) {
            if (child instanceof ShellHiveDatabaseTreeItem item) {
                if (StringUtil.isBlank(dbName) || StringUtil.equals(item.dbName(), dbName)) {
                    return item;
                }
            }
        }
        return null;
    }
}
