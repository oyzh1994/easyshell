package cn.oyzh.easyshell.trees.influxdb.root;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.influxdb.ShellInfluxdbTreeView;
import cn.oyzh.easyshell.trees.influxdb.database.ShellInfluxdbDatabaseTreeItem;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * InfluxDB 树根节点。
 * <p>
 * 根节点下按数据库（database）分组，每个数据库节点展开 measurement、查询与终端分组。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbRootTreeItem extends ShellDBTreeItem<ShellDBRootTreeItemValue, ShellInfluxdbClient> implements ShellDBScopeItem {

    /**
     * 构造 InfluxDB 树根节点
     *
     * @param treeView 树视图
     */
    public ShellInfluxdbRootTreeItem(ShellInfluxdbTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBRootTreeItemValue(I18nHelper::database, InfluxDBSVGGlyph::new));
    }

    /**
     * 加载数据库列表
     *
     * @return 数据库列表
     */
    protected List<InfluxdbDatabase> loadScopes() {
        return this.client().selectDatabases();
    }

    /**
     * 加载单个数据库
     *
     * @param name 数据库名称
     * @return 数据库对象
     */
    protected InfluxdbDatabase loadScope(String name) {
        return new InfluxdbDatabase(name);
    }

    /**
     * 创建数据库节点
     *
     * @param scope 数据库对象
     * @return 数据库节点
     */
    protected ShellInfluxdbDatabaseTreeItem createScopeNode(InfluxdbDatabase scope) {
        return new ShellInfluxdbDatabaseTreeItem(scope, this.getTreeView());
    }

    @Override
    public void loadChild() {
        this.clearChild();
        List<TreeItem<?>> list = new ArrayList<>();
        for (InfluxdbDatabase scope : this.loadScopes()) {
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
            if (child instanceof ShellInfluxdbDatabaseTreeItem item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.addDatabase(this::addScope));
        items.add(MenuItemHelper.reloadDatabase(this::reloadChild));
        return items;
    }

    /**
     * 显示新增数据库页面
     */
    protected void addScope() {
        ShellInfluxdbViewFactory.addDatabase(this);
    }

    /**
     * 新增数据库节点
     *
     * @param name 数据库名称
     */
    public void addScopeNode(String name) {
        try {
            InfluxdbDatabase scope = this.client().database(name);
            if (scope == null && StringUtil.isNotBlank(name)) {
                scope = this.loadScope(name);
            }
            if (scope != null) {
                TreeItem<?> node = this.createScopeNode(scope);
                if (node != null) {
                    this.addChild(node);
                }
            }
        } catch (Exception ex) {
            this.addChild(this.createScopeNode(this.loadScope(name)));
        }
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
    public void createDatabase(InfluxdbDatabase database) {
        this.client().createDatabase(database);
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
     * 获取数据库节点（表设计事件定位用）
     *
     * @param dbName 数据库名称
     * @return 数据库节点
     */
    public ShellInfluxdbDatabaseTreeItem schemaItem(String dbName) {
        return this.databaseItem(dbName);
    }

    /**
     * 查找数据库节点
     *
     * @param dbName 数据库名称
     * @return 数据库节点
     */
    public ShellInfluxdbDatabaseTreeItem databaseItem(String dbName) {
        ShellInfluxdbDatabaseTreeItem fallback = null;
        for (Object childObject : this.getChildren()) {
            if (childObject instanceof ShellInfluxdbDatabaseTreeItem item) {
                if (StringUtil.isBlank(dbName) || StringUtil.equals(item.dbName(), dbName)) {
                    return item;
                }
                if (fallback == null) {
                    fallback = item;
                }
            }
        }
        return fallback;
    }
}
