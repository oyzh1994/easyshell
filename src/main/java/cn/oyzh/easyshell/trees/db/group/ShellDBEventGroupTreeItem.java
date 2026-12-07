package cn.oyzh.easyshell.trees.db.group;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.db.event.ShellDBEventEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBGroupItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.EventSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库事件分组节点
 * <p>
 * 事件在各方言之间的差异只有「取哪个客户端的事件列表」与「新建哪种事件模型」，
 * 这两点都由 {@link DBClient} 契约提供，因此分组节点的加载、增量更新、过滤、排序、
 * 懒数量与菜单全部收敛到本类，方言直接实例化即可，不再各写一份子类。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBEventGroupTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBObjectGroupTreeItemValue, C> implements ShellDBGroupItem {

    /**
     * 构造事件分组节点
     *
     * @param treeView 树视图
     */
    public ShellDBEventGroupTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        ShellDBObjectGroupTreeItemValue value = new ShellDBObjectGroupTreeItemValue(this,
                I18nHelper::event, EventSVGGlyph::new, this::getObjectSize);
        this.setValue(value);
    }

    /**
     * 查询事件列表
     *
     * @return 事件列表
     */
    protected List<DBEvent> selectItems() {
        return this.client().selectEventsSimple(this.dbName(), this.schema());
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBTreeItem<?, C> parent() {
        return (ShellDBTreeItem<?, C>) (Object) this.getParent();
    }

    /**
     * 创建事件节点
     *
     * @param item 事件对象
     * @return 事件节点
     */
    protected ShellDBEventTreeItem<C> createItemNode(DBEvent item) {
        return new ShellDBEventTreeItem<>(item, this.getTreeView());
    }

    /**
     * 更新事件节点的值
     *
     * @param node 事件节点
     * @param item 新事件对象
     */
    protected void updateItemValue(ShellDBEventTreeItem<C> node, DBEvent item) {
        node.value().copyEvent(item);
    }

    /**
     * 是否为同一个事件
     *
     * @param object1 事件1
     * @param object2 事件2
     * @return 结果
     */
    protected boolean isSame(DBEvent object1, DBEvent object2) {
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
        List<DBEvent> items = this.selectItems();
        // 无数据直接更新列表
        if (this.isChildEmpty()) {
            List<TreeItem<?>> nodes = new ArrayList<>();
            for (DBEvent item : items) {
                nodes.add(this.createItemNode(item));
            }
            this.setChild(nodes);
            return;
        }
        ObservableList children = this.richChildren();
        ObservableList<ShellDBEventTreeItem<C>> nodes = children;
        List<ShellDBEventTreeItem<C>> delList = new ArrayList<>();
        List<ShellDBEventTreeItem<C>> addList = new ArrayList<>();
        // 删除
        for (ShellDBEventTreeItem<C> node : nodes) {
            if (items.parallelStream().noneMatch(f -> this.isSame(f, node.value()))) {
                delList.add(node);
            }
        }
        // 新增
        for (DBEvent item : items) {
            if (nodes.parallelStream().noneMatch(node -> this.isSame(item, node.value()))) {
                addList.add(this.createItemNode(item));
            }
        }
        // 更新
        for (ShellDBEventTreeItem<C> node : nodes) {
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
     * 获取事件数量
     * <p>
     * 懒加载：仅在列表加载完成后取已加载的子节点数量，未加载时不访问数据库。
     *
     * @return 事件数量，未加载时返回null
     */
    public Integer getObjectSize() {
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    /**
     * 获取事件数量
     *
     * @return 事件数量
     */
    public Integer getEventSize() {
        return this.getObjectSize();
    }

    /**
     * 新增事件节点并排序
     *
     * @param item 事件对象
     */
    public void addItem(DBEvent item) {
        this.addChild(this.createItemNode(item));
        this.sortChild(this.isSortAsc());
    }

    /**
     * 新增事件节点并发布新增事件
     * <p>
     * 新增入口不只在树上（SQL 编辑器可直接执行 DDL），事件统一在这里发布，
     * 各方言子类不再各写一份「挂载节点 + 发事件」的模板。
     *
     * @param event 事件对象
     */
    public void addEvent(DBEvent event) {
        if (event == null) {
            return;
        }
        this.addItem(event);
        ShellDBEventEventUtil.eventAdded(event, this.parent());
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
        return MenuItemHelper.addEvent(this::addEvent);
    }

    /**
     * 新增事件
     * <p>
     * 事件模型由客户端提供，作用域取当前分组所在库与模式。
     */
    protected void addEvent() {
        DBEvent event = this.client().newEventInstance();
        event.setDbName(this.dbName());
        event.setSchema(this.schema());
        ShellDBEventEventUtil.designEvent(event, this.parent());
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
