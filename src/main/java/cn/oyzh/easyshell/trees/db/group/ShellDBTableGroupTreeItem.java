package cn.oyzh.easyshell.trees.db.group;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBGroupItem;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;

/**
 * 数据库表分组节点
 * <p>
 * 表分组的加载、增量更新、过滤、排序与懒数量在此独立实现，
 * 不与其它对象分组共用父类。
 *
 * @param <V> 节点值类型
 * @param <T> 表对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTableGroupTreeItem<V extends RichTreeItemValue, T extends DBTable, C extends ShellBaseClient & DBClient, P extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> implements ShellDBGroupItem {

    /**
     * 构造表分组节点
     *
     * @param treeView 树视图
     */
    protected ShellDBTableGroupTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
    }

    @SuppressWarnings("unchecked")
    @Override
    public P parent() {
        return (P) this.getParent();
    }

    /**
     * 查询表列表
     *
     * @return 表列表
     */
    protected abstract List<T> selectItems();

    /**
     * 创建表节点
     *
     * @param item 表对象
     * @return 表节点
     */
    protected abstract ShellDBTableTreeItem<?, T, C, ?> createItemNode(T item);

    /**
     * 更新表节点的值
     *
     * @param node 表节点
     * @param item 新表对象
     */
    protected void updateItemValue(ShellDBTableTreeItem<?, T, C, ?> node, T item) {
    }

    /**
     * 是否为同一个表
     *
     * @param object1 表1
     * @param object2 表2
     * @return 结果
     */
    protected boolean isSame(T object1, T object2) {
        if (object1 == null || object2 == null) {
            return false;
        }
        return StringUtil.equals(object1.getName(), object2.getName());
    }

    @Override
    public void loadChild() {
        if (this.isLoading() || this.isLoaded()) {
            return;
        }
        this.setLoaded(true);
        this.setLoading(true);
        Task task = TaskBuilder.newBuilder()
                .onStart(this::doLoadChild)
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

    /**
     * 执行加载与增量更新
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected void doLoadChild() {
        List<T> items = this.selectItems();
        // 无数据直接更新列表
        if (this.isChildEmpty()) {
            List<TreeItem<?>> nodes = new ArrayList<>();
            for (T item : items) {
                nodes.add(this.createItemNode(item));
            }
            this.setChild(nodes);
            return;
        }
        ObservableList children = this.richChildren();
        ObservableList<ShellDBTableTreeItem<?, T, C, ?>> nodes = children;
        List<ShellDBTableTreeItem<?, T, C, ?>> delList = new ArrayList<>();
        List<ShellDBTableTreeItem<?, T, C, ?>> addList = new ArrayList<>();
        // 删除
        for (ShellDBTableTreeItem<?, T, C, ?> node : nodes) {
            if (items.parallelStream().noneMatch(f -> this.isSame(f, node.value()))) {
                delList.add(node);
            }
        }
        // 新增
        for (T item : items) {
            if (nodes.parallelStream().noneMatch(node -> this.isSame(item, node.value()))) {
                addList.add(this.createItemNode(item));
            }
        }
        // 更新
        for (ShellDBTableTreeItem<?, T, C, ?> node : nodes) {
            if (!addList.contains(node) && !delList.contains(node)) {
                items.parallelStream()
                        .filter(f -> this.isSame(f, node.value()))
                        .findFirst()
                        .ifPresent(f -> this.updateItemValue(node, f));
            }
        }
        children.removeAll(delList);
        children.addAll(addList);
    }

    @Override
    public void reloadChild() {
        this.clearChild();
        this.setLoaded(false);
        this.loadChild();
    }

    /**
     * 获取表数量
     * <p>
     * 懒加载：仅在列表加载完成后取已加载的子节点数量，未加载时不访问数据库。
     *
     * @return 表数量，未加载时返回null
     */
    public Integer getObjectSize() {
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    /**
     * 新增表节点并排序
     *
     * @param item 表对象
     */
    public void addItem(T item) {
        this.addChild(this.createItemNode(item));
        this.sortChild(this.isSortAsc());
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
        MenuItem add = this.createAddMenuItem();
        if (add != null) {
            items.add(add);
        }
        MenuItem reload = this.createReloadMenuItem();
        if (reload != null) {
            items.add(reload);
        }
        this.appendMenuItems(items);
        return items;
    }

    /**
     * 创建新增菜单
     *
     * @return 新增菜单
     */
    protected MenuItem createAddMenuItem() {
        return MenuItemHelper.addTable(this::addTable);
    }

    /**
     * 新增表
     */
    protected abstract void addTable();

    /**
     * 新增表节点并发布新增事件
     * <p>
     * 新增入口不只在树上（SQL 编辑器可直接执行 DDL），事件统一在这里发布，
     * 各方言子类不再各写一份「挂载节点 + 发事件」的模板。
     *
     * @param table 表对象
     */
    public void addTable(T table) {
        if (table == null) {
            return;
        }
        this.addItem(table);
        ShellDBTableEventUtil.tableAdded(table, this.parent());
    }

    /**
     * 创建刷新菜单
     *
     * @return 刷新菜单
     */
    protected MenuItem createReloadMenuItem() {
        return MenuItemHelper.reloadData(this::reloadChild);
    }

    /**
     * 追加其他菜单
     *
     * @param items 菜单列表
     */
    protected void appendMenuItems(List<MenuItem> items) {
        items.add(MenuItemHelper.exportData(this::exportData));
        items.add(MenuItemHelper.importData(this::importData));
    }

    /**
     * 导出数据
     * <p>
     * 表分组导出即「导出当前作用域下的表」，各方言只有作用域维度的取值不同，
     * 统一由 {@link #dataScope()} 回答。
     */
    protected void exportData() {
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), null);
    }

    /**
     * 导入数据
     * <p>
     * 与导出同源，目标作用域同样由 {@link #dataScope()} 决定。
     */
    protected void importData() {
        ShellDataViewFactory.importData(this.client(), this.dataScope());
    }

    /**
     * 获取数据工作流作用域名称
     * <p>
     * 表分组本身不拥有作用域维度，直接沿用所属作用域节点（库节点、模式节点或根节点）的答案，
     * 因此各方言的表分组不需要再各自拼装作用域名称。
     *
     * @return 作用域名称
     */
    protected String dataScope() {
        return this.parent() instanceof ShellDBScopeItem scope ? scope.dataScope() : this.dbName();
    }
}
