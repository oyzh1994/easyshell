package cn.oyzh.easyshell.trees.db.group;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBGroupItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;

/**
 * 数据库函数分组节点
 * <p>
 * 函数分组的加载、增量更新、过滤、排序与懒数量在此独立实现，
 * 不与其它对象分组共用父类。
 *
 * @param <V> 节点值类型
 * @param <T> 函数对象类型
 * @param <C> 客户端类型
 * @param <P> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBFunctionGroupTreeItem<V extends RichTreeItemValue, T extends DBFunction, C extends ShellBaseClient & DBClient, P extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> implements ShellDBGroupItem {

    /**
     * 构造函数分组节点
     *
     * @param treeView 树视图
     */
    protected ShellDBFunctionGroupTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
    }

    @SuppressWarnings("unchecked")
    @Override
    public P parent() {
        return (P) this.getParent();
    }

    /**
     * 查询函数列表
     *
     * @return 函数列表
     */
    protected abstract List<T> selectItems();

    /**
     * 创建函数节点
     *
     * @param item 函数对象
     * @return 函数节点
     */
    protected abstract ShellDBFunctionTreeItem<?, T, C, ?> createItemNode(T item);

    /**
     * 更新函数节点的值
     *
     * @param node 函数节点
     * @param item 新函数对象
     */
    protected void updateItemValue(ShellDBFunctionTreeItem<?, T, C, ?> node, T item) {
    }

    /**
     * 是否为同一个函数
     *
     * @param object1 函数1
     * @param object2 函数2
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
        ObservableList<ShellDBFunctionTreeItem<?, T, C, ?>> nodes = children;
        List<ShellDBFunctionTreeItem<?, T, C, ?>> delList = new ArrayList<>();
        List<ShellDBFunctionTreeItem<?, T, C, ?>> addList = new ArrayList<>();
        // 删除
        for (ShellDBFunctionTreeItem<?, T, C, ?> node : nodes) {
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
        for (ShellDBFunctionTreeItem<?, T, C, ?> node : nodes) {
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
     * 获取函数数量
     * <p>
     * 懒加载：仅在列表加载完成后取已加载的子节点数量，未加载时不访问数据库。
     *
     * @return 函数数量，未加载时返回null
     */
    public Integer getObjectSize() {
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    /**
     * 新增函数节点并排序
     *
     * @param item 函数对象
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
        return MenuItemHelper.addFunction(this::addFunction);
    }

    /**
     * 新增函数
     */
    protected abstract void addFunction();

    /**
     * 新增函数节点并发布新增事件
     * <p>
     * 新增入口不只在树上（SQL 编辑器可直接执行 DDL），事件统一在这里发布，
     * 各方言子类不再各写一份「挂载节点 + 发事件」的模板。
     *
     * @param function 函数对象
     */
    public void addFunction(T function) {
        if (function == null) {
            return;
        }
        this.addItem(function);
        ShellDBFunctionEventUtil.functionAdded(function, this.parent());
    }

    /**
     * 创建刷新菜单
     *
     * @return 刷新菜单
     */
    protected MenuItem createReloadMenuItem() {
        return MenuItemHelper.refreshData(this::reloadChild);
    }

    /**
     * 追加其他菜单
     *
     * @param items 菜单列表
     */
    protected void appendMenuItems(List<MenuItem> items) {
    }
}
