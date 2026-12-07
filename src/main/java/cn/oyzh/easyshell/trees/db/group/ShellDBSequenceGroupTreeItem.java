package cn.oyzh.easyshell.trees.db.group;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBGroupItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库序列分组节点
 * <p>
 * 序列在各方言之间的差异只有「取哪个客户端的序列列表」与「新建哪种序列模型」，
 * 前者由 {@link DBClient} 契约提供，后者由作用域节点的
 * {@link ShellDBScopeTarget#newSequence()} 提供，因此分组的加载、增量更新、
 * 过滤、排序、懒数量与菜单全部收敛到本类，方言直接实例化即可。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBSequenceGroupTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBObjectGroupTreeItemValue, C> implements ShellDBGroupItem {

    /**
     * 构造序列分组节点
     *
     * @param treeView 树视图
     */
    public ShellDBSequenceGroupTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        ShellDBObjectGroupTreeItemValue value = new ShellDBObjectGroupTreeItemValue(this,
                I18nHelper::sequence, SequenceSVGGlyph::new, this::getObjectSize);
        this.setValue(value);
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBTreeItem<?, C> parent() {
        return (ShellDBTreeItem<?, C>) (Object) this.getParent();
    }

    /**
     * 查询序列列表
     *
     * @return 序列列表
     */
    protected List<DBSequence> selectItems() {
        return this.client().selectSequencesSimple(this.dbName(), this.schema());
    }

    /**
     * 创建序列节点
     *
     * @param item 序列对象
     * @return 序列节点
     */
    protected ShellDBSequenceTreeItem<C> createItemNode(DBSequence item) {
        return new ShellDBSequenceTreeItem<>(item, this.getTreeView());
    }

    /**
     * 更新序列节点的值
     *
     * @param node 序列节点
     * @param item 新序列对象
     */
    protected void updateItemValue(ShellDBSequenceTreeItem<C> node, DBSequence item) {
        node.value().copySequence(item);
    }

    /**
     * 是否为同一个序列
     *
     * @param object1 序列1
     * @param object2 序列2
     * @return 结果
     */
    protected boolean isSame(DBSequence object1, DBSequence object2) {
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
        List<DBSequence> items = this.selectItems();
        // 无数据直接更新列表
        if (this.isChildEmpty()) {
            List<TreeItem<?>> nodes = new ArrayList<>();
            for (DBSequence item : items) {
                nodes.add(this.createItemNode(item));
            }
            this.setChild(nodes);
            return;
        }
        ObservableList children = this.richChildren();
        ObservableList<ShellDBSequenceTreeItem<C>> nodes = children;
        List<ShellDBSequenceTreeItem<C>> delList = new ArrayList<>();
        List<ShellDBSequenceTreeItem<C>> addList = new ArrayList<>();
        // 删除
        for (ShellDBSequenceTreeItem<C> node : nodes) {
            if (items.parallelStream().noneMatch(f -> this.isSame(f, node.value()))) {
                delList.add(node);
            }
        }
        // 新增
        for (DBSequence item : items) {
            if (nodes.parallelStream().noneMatch(node -> this.isSame(item, node.value()))) {
                addList.add(this.createItemNode(item));
            }
        }
        // 更新
        for (ShellDBSequenceTreeItem<C> node : nodes) {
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
     * 获取序列数量
     * <p>
     * 懒加载：仅在列表加载完成后取已加载的子节点数量，未加载时不访问数据库。
     *
     * @return 序列数量，未加载时返回null
     */
    public Integer getObjectSize() {
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    /**
     * 获取序列数量
     *
     * @return 序列数量
     */
    public Integer getSequenceSize() {
        return this.getObjectSize();
    }

    /**
     * 新增序列节点并排序
     *
     * @param item 序列对象
     */
    public void addItem(DBSequence item) {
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
        return MenuItemHelper.addSequence(this::addSequence);
    }

    /**
     * 新增序列
     * <p>
     * 序列模型由作用域节点提供，作用域取当前分组所在库与模式。
     */
    protected void addSequence() {
        DBSequence sequence = this.parent().newSequence();
        if (sequence == null) {
            return;
        }
        sequence.setDbName(this.dbName());
        sequence.setSchema(this.schema());
        ShellDBSequenceEventUtil.designSequence(sequence, this.parent());
    }

    /**
     * 新增序列节点并发布新增事件
     * <p>
     * 新增入口不只在树上（SQL 编辑器可直接执行 DDL），事件统一在这里发布，
     * 各方言子类不再各写一份「挂载节点 + 发事件」的模板。
     *
     * @param sequence 序列对象
     */
    public void addSequence(DBSequence sequence) {
        if (sequence == null) {
            return;
        }
        this.addItem(sequence);
        ShellDBSequenceEventUtil.sequenceAdded(sequence, this.parent());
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
