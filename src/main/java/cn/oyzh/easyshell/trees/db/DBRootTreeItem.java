package cn.oyzh.easyshell.trees.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库树根节点
 * <p>
 * 统一作用域加载、刷新、关闭子节点与右键菜单。
 * 支持 DATABASE、SCHEMA、FLAT 三种模式，FLAT 模式不创建虚构的库/模式节点，
 * 由 {@link #createFlatChildNodes()} 直接提供分组节点（如 SQLite）。
 *
 * @param <V> 节点值类型
 * @param <T> 作用域对象类型，FLAT 模式不使用
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class DBRootTreeItem<V extends RichTreeItemValue, T, C extends ShellBaseClient & DBClient> extends DBTreeItem<V, C> implements DBScopeOwner {

    /**
     * 作用域类型
     */
    private final DBScopeType scopeType;

    /**
     * 构造数据库树根节点
     *
     * @param treeView  树视图
     * @param scopeType 作用域类型
     */
    protected DBRootTreeItem(RichTreeView treeView, DBScopeType scopeType) {
        super(treeView);
        this.scopeType = scopeType;
    }

    /**
     * 获取作用域类型
     *
     * @return 作用域类型
     */
    public DBScopeType scopeType() {
        return this.scopeType;
    }

    @Override
    public String scopeName() {
        return null;
    }

    /**
     * 加载作用域列表
     * <p>
     * 仅 DATABASE、SCHEMA 模式使用，FLAT 模式无需实现。
     *
     * @return 作用域列表
     */
    protected List<T> loadScopes() {
        return new ArrayList<>();
    }

    /**
     * 按名称查询作用域
     * <p>
     * 仅 DATABASE、SCHEMA 模式使用。
     *
     * @param name 作用域名称
     * @return 作用域对象
     */
    protected T loadScope(String name) {
        return null;
    }

    /**
     * 创建作用域节点
     * <p>
     * 仅 DATABASE、SCHEMA 模式使用。
     *
     * @param scope 作用域对象
     * @return 作用域节点
     */
    protected DBTreeItem<?, C> createScopeNode(T scope) {
        return null;
    }

    /**
     * 弹出新增作用域对话框
     * <p>
     * 仅 DATABASE、SCHEMA 模式使用。
     *
     * @return 作用域名称，取消时返回null
     */
    protected String showAddScope() {
        return null;
    }

    /**
     * 创建 FLAT 模式的子节点
     * <p>
     * 仅 {@link DBScopeType#FLAT} 模式生效，默认无子节点。
     *
     * @return 子节点列表
     */
    protected List<TreeItem<?>> createFlatChildNodes() {
        return new ArrayList<>();
    }

    @Override
    public void loadChild() {
        this.clearChild();
        if (this.scopeType == DBScopeType.FLAT) {
            this.setChild(this.createFlatChildNodes());
        } else {
            List<TreeItem<?>> list = new ArrayList<>();
            for (T scope : this.loadScopes()) {
                TreeItem<?> node = this.createScopeNode(scope);
                if (node != null) {
                    list.add(node);
                }
            }
            this.setChild(list);
        }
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
        ObservableList<TreeItem<?>> children = this.unfilteredChildren();
        for (TreeItem<?> child : children) {
            if (child instanceof DBScopeTreeItem<?, ?, ?, ?> item) {
                item.closeDB();
            }
        }
        super.clearChild();
    }

    /**
     * 新增作用域
     */
    protected void addScope() {
        String name = this.showAddScope();
        if (StringUtil.isNotBlank(name)) {
            this.addScopeNode(name);
        }
    }

    /**
     * 新增作用域节点
     *
     * @param name 作用域名称
     */
    protected void addScopeNode(String name) {
        T scope = this.loadScope(name);
        if (scope != null) {
            TreeItem<?> node = this.createScopeNode(scope);
            if (node != null) {
                this.addChild(node);
            }
        }
    }

    /**
     * 创建刷新菜单
     *
     * @return 刷新菜单
     */
    protected FXMenuItem reloadMenuItem() {
        return this.scopeType == DBScopeType.DATABASE
                ? MenuItemHelper.reloadDatabase(this::reloadChild)
                : MenuItemHelper.reloadSchema(this::reloadChild);
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        // FLAT 模式没有库/模式层级，不提供新增入口
        if (this.scopeType != DBScopeType.FLAT) {
            FXMenuItem add = this.scopeType == DBScopeType.DATABASE
                    ? MenuItemHelper.addDatabase(this::addScope)
                    : MenuItemHelper.addSchema(this::addScope);
            items.add(add);
        }
        items.add(this.reloadMenuItem());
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
}
