package cn.oyzh.easyshell.trees.db.group;

import cn.oyzh.easyshell.trees.db.value.ShellDBViewsTreeItemValue;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBGroupItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库视图分组节点
 * <p>
 * 视图分组的加载、增量更新、过滤、排序、懒数量与新增入口在此统一实现，
 * 全方言共用同一份代码：视图对象类型统一为 {@link DBView}，具体视图节点类由所属作用域节点的
 * {@link ShellDBTreeItem#newViewNode(DBView)} 回答，视图模型由 {@link ShellDBTreeItem#newView()} 回答。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBViewsTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBViewsTreeItemValue, C> implements ShellDBGroupItem {

    /**
     * 构造视图分组节点
     *
     * @param treeView 树视图
     */
    public ShellDBViewsTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        ShellDBViewsTreeItemValue value = new ShellDBViewsTreeItemValue(this);
        this.setValue(value);
    }

    /**
     * 获取父节点
     * <p>
     * 分组本身不限定具体作用域节点类型（库节点、模式节点或根节点），
     * 只约定它必须是数据库树节点，因此返回类型统一收窄到 {@link ShellDBTreeItem}。
     *
     * @return 父节点
     */
    @SuppressWarnings("unchecked")
    @Override
    public ShellDBTreeItem<?, C> parent() {
        return (ShellDBTreeItem<?, C>) this.getParent();
    }

    /**
     * 查询视图列表
     *
     * @return 视图列表
     */
    protected List<? extends DBView> selectItems() {
        return this.client().selectViewsSimple(this.dbName(), this.schema());
    }

    /**
     * 创建视图节点
     *
     * @param item 视图对象
     * @return 视图节点
     */
    @SuppressWarnings("unchecked")
    protected ShellDBViewTreeItem<?, ?, C, ?> createItemNode(DBView item) {
        return (ShellDBViewTreeItem<?, ?, C, ?>) this.parent().newViewNode(item);
    }

    /**
     * 更新视图节点的值
     *
     * @param node 视图节点
     * @param item 新视图对象
     */
    protected void updateItemValue(ShellDBViewTreeItem<?, ?, C, ?> node, DBView item) {
        // 各方言视图模型都实现了 ObjectCopier，按对象复制契约统一更新，方言不再各写一份 instanceof 判断
        if (node.value() instanceof ObjectCopier copier) {
            copier.copy(item);
        }
    }

    /**
     * 是否为同一个视图
     *
     * @param object1 视图1
     * @param object2 视图2
     * @return 结果
     */
    protected boolean isSame(DBView object1, DBView object2) {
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
     * 同步加载子节点
     * <p>
     * {@link #loadChild()} 走异步任务，查找节点等需要立即拿到结果的场景无法直接使用；
     * 这里提供同步入口，避免调用方在任务完成前遍历空的子节点列表。
     */
    public void loadChildSync() {
        if (this.isLoading() || this.isLoaded()) {
            return;
        }
        this.setLoaded(true);
        this.doLoadChild();
        this.doFilter();
        this.doSort();
    }

    /**
     * 执行加载与增量更新
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected void doLoadChild() {
        List<? extends DBView> items = this.selectItems();
        // 无数据直接更新列表
        if (this.isChildEmpty()) {
            List<TreeItem<?>> nodes = new ArrayList<>();
            for (DBView item : items) {
                nodes.add(this.createItemNode(item));
            }
            this.setChild(nodes);
            return;
        }
        ObservableList children = this.richChildren();
        ObservableList<ShellDBViewTreeItem<?, ?, C, ?>> nodes = children;
        List<ShellDBViewTreeItem<?, ?, C, ?>> delList = new ArrayList<>();
        List<ShellDBViewTreeItem<?, ?, C, ?>> addList = new ArrayList<>();
        // 删除
        for (ShellDBViewTreeItem<?, ?, C, ?> node : nodes) {
            if (items.parallelStream().noneMatch(f -> this.isSame(f, node.value()))) {
                delList.add(node);
            }
        }
        // 新增
        for (DBView item : items) {
            if (nodes.parallelStream().noneMatch(node -> this.isSame(item, node.value()))) {
                addList.add(this.createItemNode(item));
            }
        }
        // 更新
        for (ShellDBViewTreeItem<?, ?, C, ?> node : nodes) {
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
     * 获取视图数量
     * <p>
     * 懒加载：仅在列表加载完成后取已加载的子节点数量，未加载时不访问数据库。
     *
     * @return 视图数量，未加载时返回null
     */
    /**
     * 刷新数量展示
     * <p>
     * 节点值里的数量是懒加载的，列表变化后通知节点值重算，供根节点等外部调用。
     */
    public void refreshCount() {
        this.refresh();
    }

    public Integer getObjectSize() {
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    /**
     * 获取视图数量
     *
     * @return 视图数量
     */
    public Integer getViewSize() {
        return this.getObjectSize();
    }

    /**
     * 新增视图节点并排序
     *
     * @param item 视图对象
     */
    public void addItem(DBView item) {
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
        return MenuItemHelper.addView(this::addView);
    }

    /**
     * 新增视图
     * <p>
     * 空白视图模型由所属作用域节点的 {@link ShellDBTreeItem#newView()} 提供，
     * 库名与模式名也在工厂里设置好；不支持视图模型的方言返回 null，设计页自行创建。
     */
    protected void addView() {
        ShellDBViewEventUtil.designView(this.parent().newView(), this.parent());
    }

    /**
     * 新增视图节点并发布新增事件
     * <p>
     * 新增入口不只在树上（SQL 编辑器可直接执行 DDL），事件统一在这里发布。
     *
     * @param view 视图对象
     */
    public void addView(DBView view) {
        if (view == null || StringUtil.isBlank(view.getName())) {
            return;
        }
        // 同一对象重复新增（例如 SQL 编辑器执行 DDL 后回调）只刷新数量，不再挂载第二个节点
        for (var child : this.richChildren()) {
            if (child instanceof ShellDBViewTreeItem<?, ?, ?, ?> item
                    && StringUtil.equals(item.objectName(), view.getName())) {
                this.refreshCount();
                return;
            }
        }
        this.addItem(view);
        ShellDBViewEventUtil.viewAdded(view, this.parent());
        this.expend();
        this.refreshCount();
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
        // 与表分组右键菜单位置一致：刷新之后；视图只读，只导出不导入
        items.add(MenuItemHelper.exportData(this::exportData));
    }

    /**
     * 导出当前作用域下的视图数据
     * <p>
     * 作用域沿用父节点（库或模式）的 dataScope()，与表分组同源。
     */
    protected void exportData() {
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), null, 0, null, true);
    }
}
