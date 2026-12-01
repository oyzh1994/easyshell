package cn.oyzh.easyshell.trees.db;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.MenuItemManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库树作用域节点
 * <p>
 * 以中性语义承载 database 与 schema 两种层级：{@link #scopeName()} 表示库名或模式名，
 * {@link #scopeType()} 表达真实层级。索引与触发器操作在此统一实现，方言只需提供对象构造。
 *
 * @param <V> 节点值类型
 * @param <T> 作用域对象类型
 * @param <C> 客户端类型
 * @param <R> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class DBScopeTreeItem<V extends RichTreeItemValue, T extends DBName, C extends ShellBaseClient & DBClient, R extends DBTreeItem<?, C>>
        extends DBTreeItem<V, C> implements DBScopeOwner, ShellIndexTarget, ShellTriggerTarget {

    /**
     * 作用域对象
     */
    private final T value;

    /**
     * 构造作用域节点
     *
     * @param treeView 树视图
     * @param value    作用域对象
     */
    protected DBScopeTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取作用域对象
     *
     * @return 作用域对象
     */
    public T value() {
        return this.value;
    }

    @SuppressWarnings("unchecked")
    @Override
    public R parent() {
        return (R) this.getParent();
    }

    @Override
    public String scopeName() {
        return this.value == null ? null : this.value.getName();
    }

    /**
     * 获取作用域类型
     *
     * @return 作用域类型
     */
    protected DBScopeType scopeType() {
        return DBScopeType.SCHEMA;
    }

    /**
     * 创建分组子节点
     * <p>
     * 各数据库在此声明真实存在的分组，差异只体现在这一处。
     *
     * @return 分组子节点列表
     */
    protected abstract List<TreeItem<?>> createGroupNodes();

    @Override
    public void loadChild() {
        if (!this.isLoading() && !this.isLoaded()) {
            this.setLoaded(true);
            this.setLoading(true);
            Task task = TaskBuilder.newBuilder()
                    .onStart(() -> this.setChild(this.createGroupNodes()))
                    .onSuccess(this::expend)
                    .onError(ex -> {
                        this.setLoaded(false);
                        MessageBox.exception(ex, this.getWindow());
                    })
                    .onFinish(() -> this.setLoading(false))
                    .build();
            super.startWaiting(task);
        }
    }

    /**
     * 关闭作用域（释放子节点与生命周期）
     */
    public void closeDB() {
        this.clearChild();
        this.collapse();
        this.setLoaded(false);
        this.onClosed();
    }

    /**
     * 关闭后回调
     */
    protected void onClosed() {
    }

    /**
     * 是否可以删除
     *
     * @return 结果
     */
    protected boolean deletable() {
        return true;
    }

    @Override
    public void delete() {
        if (!this.deletable()) {
            return;
        }
        Task task = TaskBuilder.newBuilder()
                .onStart(() -> {
                    if (MessageBox.confirm(this.confirmDeleteMessage(), this.getWindow())) {
                        if (this.dropScope()) {
                            this.onDropped();
                            super.remove();
                        } else {
                            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                        }
                    }
                })
                .onSuccess(super::refresh)
                .onError(ex -> MessageBox.exception(ex, this.getWindow()))
                .build();
        super.startWaiting(task);
    }

    /**
     * 删除确认文案
     *
     * @return 确认文案
     */
    protected abstract String confirmDeleteMessage();

    /**
     * 执行删除作用域
     *
     * @return 是否成功
     */
    protected abstract boolean dropScope();

    /**
     * 删除后回调
     */
    protected void onDropped() {
    }

    /**
     * 编辑作用域
     */
    public abstract void editDB();

    /**
     * 转储
     */
    protected abstract void dump();

    /**
     * 运行sql文件
     */
    protected abstract void runSqlFile();

    /**
     * 传输数据
     */
    protected abstract void transportData();

    @Override
    public List<MenuItem> getMenuItems() {
        boolean database = this.scopeType() == DBScopeType.DATABASE;
        List<MenuItem> items = new ArrayList<>();
        if (!this.isChildEmpty()) {
            items.add(database ? MenuItemHelper.closeDatabase(this::closeDB) : MenuItemHelper.closeSchema(this::closeDB));
        }
        items.add(database ? MenuItemHelper.editDatabase(this::editDB) : MenuItemHelper.editSchema(this::editDB));
        items.add(database ? MenuItemHelper.deleteDatabase(this::delete) : MenuItemHelper.deleteSchema(this::delete));
        items.add(MenuItemManager.getSeparatorMenuItem());
        items.add(MenuItemHelper.dumpData(this::dump));
        items.add(MenuItemHelper.runSqlFile(this::runSqlFile));
        items.add(MenuItemHelper.transportData(this::transportData));
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }

    /**
     * 获取索引分组子节点
     *
     * @return 索引分组子节点
     */
    public ShellIndexesTreeItem getIndexTypeChild() {
        return this.child(ShellIndexesTreeItem.class);
    }

    /**
     * 获取触发器分组子节点
     *
     * @return 触发器分组子节点
     */
    public ShellTriggersTreeItem getTriggerTypeChild() {
        return this.child(ShellTriggersTreeItem.class);
    }

    // ===== 索引能力 =====

    @Override
    public String indexScope() {
        return this.scopeName();
    }

    @Override
    public List<? extends DBIndex> selectIndexes() {
        return this.client().selectSchemaIndexes(this.indexScope());
    }

    @Override
    public String selectIndexDefinition(String indexName) {
        return this.client().selectIndexDefinition(this.indexScope(), indexName);
    }

    @Override
    public void executeIndexSql(List<String> sqlList) {
        this.client().executeIndexSql(this.indexScope(), sqlList);
    }

    @Override
    public boolean existIndex(String indexName) {
        return this.client().existIndex(this.indexScope(), indexName);
    }

    /**
     * 删除索引
     * <p>
     * 方言实现：部分数据库按名称删除，部分按索引对象删除。
     *
     * @param indexName 索引名称
     * @param tableName 表名称
     */
    @Override
    public abstract void dropIndex(String indexName, String tableName);

    @Override
    public void reloadIndexes() {
        ShellIndexesTreeItem typeChild = this.getIndexTypeChild();
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }

    // ===== 触发器能力 =====

    @Override
    public String triggerScope() {
        return this.scopeName();
    }

    @Override
    public List<? extends DBTrigger> selectTriggers() {
        return this.client().selectSchemaTriggers(this.triggerScope());
    }

    @Override
    public String selectTriggerDefinition(String triggerName) {
        return this.client().selectTriggerDefinition(this.triggerScope(), triggerName);
    }

    @Override
    public void executeTriggerSql(List<String> sqlList) {
        this.client().executeTriggerSql(this.triggerScope(), sqlList);
    }

    @Override
    public boolean existTrigger(String triggerName) {
        return this.client().existTrigger(this.triggerScope(), triggerName);
    }

    @Override
    public void dropTrigger(String triggerName, String tableName) {
        this.client().dropTrigger(this.triggerScope(), triggerName, tableName);
    }

    @Override
    public void reloadTriggers() {
        ShellTriggersTreeItem typeChild = this.getTriggerTypeChild();
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }
}
