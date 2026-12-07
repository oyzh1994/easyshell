package cn.oyzh.easyshell.trees.db.group;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBGroupItem;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库表分组节点
 * <p>
 * 表分组的加载、增量更新、过滤、排序、懒数量、导入导出与新增入口在此统一实现，
 * 全方言共用同一份代码：表对象类型统一为 {@link DBTable}，具体表节点类由所属作用域节点的
 * {@link ShellDBTreeItem#newTableNode(DBTable)} 回答，表模型由 {@link ShellDBTreeItem#newTable()} 回答。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBTableGroupTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBObjectGroupTreeItemValue, C> implements ShellDBGroupItem {

    /**
     * 构造表分组节点
     *
     * @param treeView 树视图
     */
    public ShellDBTableGroupTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        ShellDBObjectGroupTreeItemValue value = new ShellDBObjectGroupTreeItemValue(this,
                I18nHelper::table, TableSVGGlyph::new, this::getObjectSize);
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
     * 查询表列表
     * <p>
     * 各方言只是作用域维度不同，作用域由 {@link DBClient#applyScope} 折算，
     * 分组本身直接向所属作用域节点取库名与模式名。
     *
     * @return 表列表
     */
    protected List<? extends DBTable> selectItems() {
        return this.client().selectTablesSimple(this.dbName(), this.schema());
    }

    /**
     * 创建表节点
     *
     * @param item 表对象
     * @return 表节点
     */
    @SuppressWarnings("unchecked")
    protected ShellDBTableTreeItem<?, ?, C, ?> createItemNode(DBTable item) {
        return (ShellDBTableTreeItem<?, ?, C, ?>) this.parent().newTableNode(item);
    }

    /**
     * 更新表节点的值
     *
     * @param node 表节点
     * @param item 新表对象
     */
    protected void updateItemValue(ShellDBTableTreeItem<?, ?, C, ?> node, DBTable item) {
        // 各方言表模型都实现了 ObjectCopier，按对象复制契约统一更新，方言不再各写一份 instanceof 判断
        if (node.value() instanceof ObjectCopier copier) {
            copier.copy(item);
        }
    }

    /**
     * 是否为同一个表
     *
     * @param object1 表1
     * @param object2 表2
     * @return 结果
     */
    protected boolean isSame(DBTable object1, DBTable object2) {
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
        List<? extends DBTable> items = this.selectItems();
        // 无数据直接更新列表
        if (this.isChildEmpty()) {
            List<TreeItem<?>> nodes = new ArrayList<>();
            for (DBTable item : items) {
                nodes.add(this.createItemNode(item));
            }
            this.setChild(nodes);
            return;
        }
        ObservableList children = this.richChildren();
        ObservableList<ShellDBTableTreeItem<?, ?, C, ?>> nodes = children;
        List<ShellDBTableTreeItem<?, ?, C, ?>> delList = new ArrayList<>();
        List<ShellDBTableTreeItem<?, ?, C, ?>> addList = new ArrayList<>();
        // 删除
        for (ShellDBTableTreeItem<?, ?, C, ?> node : nodes) {
            if (items.parallelStream().noneMatch(f -> this.isSame(f, node.value()))) {
                delList.add(node);
            }
        }
        // 新增
        for (DBTable item : items) {
            if (nodes.parallelStream().noneMatch(node -> this.isSame(item, node.value()))) {
                addList.add(this.createItemNode(item));
            }
        }
        // 更新
        for (ShellDBTableTreeItem<?, ?, C, ?> node : nodes) {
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
     * 刷新数量展示
     * <p>
     * 节点值里的数量是懒加载的，列表变化后通知节点值重算，供根节点等外部调用。
     */
    public void refreshCount() {
        this.refresh();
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
     * 获取表数量
     *
     * @return 表数量
     */
    public Integer getTableSize() {
        return this.getObjectSize();
    }

    /**
     * 新增表节点并排序
     *
     * @param item 表对象
     */
    public void addItem(DBTable item) {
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
     * <p>
     * 空白表模型由所属作用域节点的 {@link ShellDBTreeItem#newTable()} 提供，
     * 库名与模式名也在工厂里设置好；不支持表模型的方言返回 null，设计页自行创建。
     */
    protected void addTable() {
        ShellDBTableEventUtil.designTable(this.parent().newTable(), this.parent());
    }

    /**
     * 新增表节点并发布新增事件
     * <p>
     * 新增入口不只在树上（SQL 编辑器可直接执行 DDL），事件统一在这里发布。
     *
     * @param table 表对象
     */
    public void addTable(DBTable table) {
        if (table == null || StringUtil.isBlank(table.getName())) {
            return;
        }
        // 同一对象重复新增（例如 SQL 编辑器执行 DDL 后回调）只刷新数量，不再挂载第二个节点
        for (var child : this.richChildren()) {
            if (child instanceof ShellDBTableTreeItem<?, ?, ?, ?> item
                    && StringUtil.equals(item.objectName(), table.getName())) {
                this.refreshCount();
                return;
            }
        }
        this.addItem(table);
        ShellDBTableEventUtil.tableAdded(table, this.parent());
        this.expend();
        this.refreshCount();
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
