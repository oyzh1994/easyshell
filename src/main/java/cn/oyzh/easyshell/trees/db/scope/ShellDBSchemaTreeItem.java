package cn.oyzh.easyshell.trees.db.scope;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.util.DBUtil;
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
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;

/**
 * 模式节点
 * <p>
 * 模式节点的关闭、编辑、删除、转储、SQL 文件、数据传输、类型以及索引/触发器能力在此独立实现，
 * 不与数据库节点共用父类。
 *
 * @param <V> 节点值类型
 * @param <T> 模式对象类型
 * @param <C> 客户端类型
 * @param <R> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBSchemaTreeItem<V extends RichTreeItemValue, T extends DBName, C extends ShellBaseClient & DBClient, R extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> implements ShellDBScopeItem, ShellIndexTarget, ShellTriggerTarget {

    /**
     * 模式对象
     */
    private final T value;

    /**
     * 构造模式节点
     *
     * @param treeView 树视图
     * @param value    模式对象
     */
    protected ShellDBSchemaTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取模式对象
     *
     * @return 模式对象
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
//
//    /**
//     * 获取模式所属的库名称
//     * <p>
//     * 库与模式扁平的数据库（如 MySQL）模式即库，此处返回null表示无独立库维度；
//     * 库与模式分层的数据库（如 PostgreSQL）需要覆写该方法返回所属库名称。
//     *
//     * @return 库名称，无库维度时返回null
//     */
//    public String scopeDatabase() {
//        return null;
//    }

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
     * 关闭模式（释放子节点与生命周期）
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
        ShellDBSchemaEventUtil.schemaClosed(this);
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
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteSchema(this.schema());
    }

    /**
     * 执行删除模式
     *
     * @return 是否成功
     */
    protected boolean dropScope(){
        return this.client().dropSchema(this.dbName(), this.schema());
    }

    /**
     * 删除后回调
     */
    protected void onDropped() {
        ShellDBSchemaEventUtil.schemaDropped(this);
    }

    /**
     * 编辑模式
     */
    public abstract void editDB();


    /**
     * 转储
     */
    protected  void dump(){
        ShellDataViewFactory.dumpData(this.client(), DBUtil.scopeName(this.dbName(),this.schema()), null, 1);
    }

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
        List<MenuItem> items = new ArrayList<>();
        if (!this.isChildEmpty()) {
            items.add(MenuItemHelper.closeSchema(this::closeDB));
        }
        items.add(MenuItemHelper.editSchema(this::editDB));
        items.add(MenuItemHelper.deleteSchema(this::delete));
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
        return this.client().selectIndexes(this.indexSelectParam());
    }

    /**
     * 构造索引查询参数
     * <p>库级方言只写库，模式级方言只写模式，双层方言两者都写，避免两参重载的语义歧义。
     *
     * @return 索引查询参数
     */
    protected DBIndexSelectParam indexSelectParam() {
        DBIndexSelectParam param = new DBIndexSelectParam(this.dbName(), this.indexScope(), null);
        this.client().applyScope(param, this.dbName(), this.indexScope());
        return param;
    }

    @Override
    public String selectIndexDefinition(String indexName) {
        String database = this.dbName();
        if (database == null) {
            return this.client().selectIndexDefinition(this.dbName(), this.indexScope(), indexName);
        }
        return this.client().selectIndexDefinition(database, this.indexScope(), indexName);
    }

    @Override
    public void executeIndexSql(List<String> sqlList) {
        String database = this.dbName();
        if (database == null) {
            this.client().executeIndexSql(this.dbName(), this.indexScope(), sqlList);
            return;
        }
        this.client().executeIndexSql(database, this.indexScope(), sqlList);
    }

    @Override
    public boolean existIndex(String indexName) {
        String database = this.dbName();
        if (database == null) {
            return this.client().existIndex(this.dbName(), this.indexScope(), indexName);
        }
        return this.client().existIndex(database, this.indexScope(), indexName);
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
        return this.client().selectTriggers(this.triggerSelectParam());
    }

    /**
     * 构造触发器查询参数
     *
     * @return 触发器查询参数
     */
    protected DBTriggerSelectParam triggerSelectParam() {
        DBTriggerSelectParam param = new DBTriggerSelectParam(this.dbName(), this.triggerScope(), null);
        param.setFull(true);
        this.client().applyScope(param, this.dbName(), this.triggerScope());
        return param;
    }

    @Override
    public String triggerDefinition(String triggerName) {
        String database = this.dbName();
        if (database == null) {
            return ShellTriggerHelper.stripTerminator(this.client().showCreateTrigger(this.dbName(), this.triggerScope(), triggerName));
        }
        return ShellTriggerHelper.stripTerminator(this.client().showCreateTrigger(database, this.triggerScope(), triggerName));
    }

    @Override
    public void executeTriggerSql(List<String> sqlList) {
        String database = this.dbName();
        if (database == null) {
            this.client().executeTriggerSql(this.dbName(), this.triggerScope(), sqlList);
            return;
        }
        this.client().executeTriggerSql(database, this.triggerScope(), sqlList);
    }

    @Override
    public boolean existTrigger(String triggerName) {
        String database = this.dbName();
        if (database == null) {
            return this.client().existTrigger(this.dbName(), this.triggerScope(), triggerName);
        }
        return this.client().existTrigger(database, this.triggerScope(), triggerName);
    }

    @Override
    public void dropTrigger(String triggerName, String tableName) {
        String database = this.dbName();
        if (database == null) {
            this.client().dropTrigger(this.dbName(), this.triggerScope(), triggerName, tableName);
            return;
        }
        this.client().dropTrigger(database, this.triggerScope(), triggerName, tableName);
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
