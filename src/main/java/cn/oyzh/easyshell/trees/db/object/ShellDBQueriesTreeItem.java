package cn.oyzh.easyshell.trees.db.object;

import cn.oyzh.easyshell.trees.db.value.ShellDBQueriesTreeItemValue;
import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.trees.db.ShellDBGroupItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库查询分组节点
 * <p>
 * 查询保存在本地，与数据库对象模型无关，所有方言的行为完全一致：
 * 库名与模式名都沿父链解析（两级结构取库名，三级结构取「库 + 模式」），
 * 因此各方言直接使用本类，不再各自实现一份分组节点。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBQueriesTreeItem<C extends ShellBaseClient & DBClient>
        extends ShellDBTreeItem<ShellDBQueriesTreeItemValue, C> implements ShellDBGroupItem {

    /**
     * 查询数量缓存
     */
    private Integer querySize;

    /**
     * 构造查询分组节点
     *
     * @param treeView 树视图
     */
    public ShellDBQueriesTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        // 与其他数据库对象分组一致：数量走标准文本渲染，不启用富文本模式。
        // 富文本模式会在名称与数量之间插入额外间距并单独着色，导致查询节点样式不一致。
        this.setValue(new ShellDBQueriesTreeItemValue(this));
    }

    @SuppressWarnings("unchecked")
    @Override
    public ShellDBTreeItem<?, C> parent() {
        return (ShellDBTreeItem<?, C>) this.getParent();
    }

    /**
     * 加载查询列表
     * <p>
     * 三级结构按「库+模式」查询，两级结构按数据库名称（即模式名称）查询。
     *
     * @return 查询列表
     */
    protected List<ShellQuery> loadQueries() {
        return ShellQueryStore.INSTANCE.list(this.connect().getId(), this.queryDatabase(), this.querySchema());
    }

    /**
     * 获取查询所属的数据库名称
     * <p>
     * 直接取上级作用域节点的库维度：两级结构下即为库名称，三级结构下为库名称。
     *
     * @return 数据库名称
     */
    protected String queryDatabase() {
        ShellDBTreeItem<?, C> parent = this.parent();
        if (parent == null) {
            return null;
        }
        // Firebird 等单库方言没有库层级，唯一作用域节点只暴露模式名，按两级结构以作用域名作为库名保存
        String dbName = parent.dbName();
        return dbName != null ? dbName : parent.schema();
    }

    /**
     * 获取查询所属的模式名称
     * <p>
     * 直接取上级作用域节点的模式维度：两级结构返回 null（库名即模式名），
     * 三级结构返回模式名称。
     *
     * @return 模式名称
     */
    protected String querySchema() {
        ShellDBTreeItem<?, C> parent = this.parent();
        if (parent == null || parent.dbName() == null) {
            // 两级结构不单独记录模式名，避免与保存时的 dbName 维度错位
            return null;
        }
        return parent.schema();
    }

    /**
     * 创建查询节点
     *
     * @param query 查询对象
     * @return 查询节点
     */
    protected ShellDBQueryTreeItem<C> createQueryNode(ShellQuery query) {
        return new ShellDBQueryTreeItem<>(query, this.getTreeView());
    }

    /**
     * 新增查询入口
     */
    protected void onAddQuery() {
        ShellDBQueryEventUtil.queryAdd(this.parent());
    }

    @Override
    public void loadChild() {
        if (this.isLoading() || this.isLoaded()) {
            return;
        }
        this.setLoaded(true);
        this.setLoading(true);
        Task task = TaskBuilder.newBuilder()
                .onStart(() -> {
                    List<TreeItem<?>> list = new ArrayList<>();
                    for (ShellQuery query : this.loadQueries()) {
                        list.add(this.createQueryNode(query));
                    }
                    this.setChild(list);
                })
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

    @Override
    public void reloadChild() {
        // 父类统一负责 clearChild()+loadChild()，查询数量缓存必须在这里一并失效。
        this.clearQuerySize();
        super.reloadChild();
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
        items.add(MenuItemHelper.addQuery(this::onAddQuery));
        items.add(MenuItemHelper.refreshData(this::reloadChild));
        return items;
    }

    /**
     * 获取查询数量
     * <p>
     * 与其他数据库对象分组一致：未加载时不显示数量，加载完成后只统计已加载的子节点。
     *
     * @return 查询数量，未加载时返回null
     */
    public Integer getQuerySize() {
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        if (this.querySize == null) {
            this.querySize = this.unfilteredChildrenSize();
        }
        return this.querySize;
    }

    /**
     * 清空查询数量缓存
     */
    public void clearQuerySize() {
        this.querySize = null;
    }

    /**
     * 新增查询并刷新排序
     *
     * @param query 查询对象
     */
    public void addQuery(ShellQuery query) {
        this.addChild(this.createQueryNode(query));
        this.sortChild(this.isSortAsc());
        this.clearQuerySize();
    }

    /**
     * 新增或更新查询节点
     * <p>
     * 以 {@code uid} 作为查询的唯一标识（重命名后 {@code name} 已变化，不能作为匹配依据）；
     * 命中已有节点时只同步内容，避免重建整棵查询树导致选中态与展开态丢失。
     *
     * @param query 查询对象
     */
    public void upsertQuery(ShellQuery query) {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDBQueryTreeItem<?> item && this.isSameQuery(item.value(), query)) {
                ShellQuery target = item.value();
                target.setName(query.getName());
                target.setContent(query.getContent());
                target.setDbName(query.getDbName());
                target.setSchema(query.getSchema());
                target.setDbIndex(query.getDbIndex());
                this.refresh();
                return;
            }
        }
        this.addQuery(query);
    }

    /**
     * 判断是否为同一个查询：优先按 uid 比较，历史数据缺少 uid 时退化为按名称比较。
     *
     * @param source 已有查询
     * @param target 待写入查询
     * @return 是否同一个查询
     */
    private boolean isSameQuery(ShellQuery source, ShellQuery target) {
        if (source == null || target == null) {
            return false;
        }
        if (StringUtil.isNotBlank(source.getUid()) && StringUtil.isNotBlank(target.getUid())) {
            return source.getUid().equals(target.getUid());
        }
        return source.getName() != null && source.getName().equals(target.getName());
    }

    /**
     * 删除查询节点
     *
     * @param query 查询对象
     */
    public void removeQuery(ShellQuery query) {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDBQueryTreeItem<?> item && item.value() == query) {
                item.remove();
                this.clearQuerySize();
                return;
            }
        }
    }
}
