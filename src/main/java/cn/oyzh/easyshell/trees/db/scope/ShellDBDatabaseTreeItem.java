package cn.oyzh.easyshell.trees.db.scope;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.info.ShellInfoDatabase;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBScopeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.easyshell.util.db.ShellDBDatabaseInfoUtil;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.MenuItemManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.db.view.ShellViewTarget;

/**
 * 数据库节点
 * <p>
 * 数据库节点的关闭、编辑、删除、转储、SQL 文件、数据传输与索引/触发器能力在此独立实现，
 * 不与模式节点共用父类；表、视图、函数、过程、序列、事件、记录与 SQL 的对象操作则由
 * {@link ShellDBScopeTarget} 的默认方法统一提供（库节点 schema 维度为 null，模式节点两者都有）。
 *
 * @param <V> 节点值类型
 * @param <T> 数据库对象类型
 * @param <C> 客户端类型
 * @param <R> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBDatabaseTreeItem<V extends RichTreeItemValue, T extends DBName, C extends ShellBaseClient & DBClient, R extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> implements ShellDBScopeItem, ShellDBScopeTarget<C>, ShellIndexTarget, ShellTriggerTarget, ShellViewTarget<C> {

    /**
     * 数据库对象
     */
    private final T value;

    /**
     * 构造数据库节点
     *
     * @param treeView 树视图
     * @param value    数据库对象
     */
    protected ShellDBDatabaseTreeItem(RichTreeView treeView, T value) {
        super(treeView);
        this.value = value;
    }

    /**
     * 获取数据库对象
     *
     * @return 数据库对象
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

    @Override
    public String dbName() {
        return this.scopeName();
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
     * 关闭数据库（释放子节点与生命周期）
     */
    public void closeDB() {
        this.clearChild();
        this.collapse();
        this.setLoaded(false);
        this.onClosed();
    }

    /**
     * 关闭后回调
     * <p>
     * 默认发出数据库关闭事件，供标签页等监听方清理；方言如需额外处理可覆写并调用父实现。
     */
    protected void onClosed() {
        ShellDBDatabaseEventUtil.databaseClosed(this);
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
     * <p>
     * 默认按数据库名生成确认文案，方言无差异时无需覆写。
     *
     * @return 确认文案
     */
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteDatabase(this.dbName());
    }

    // 旧实现：abstract，由各方言库节点各自实现（其实都是 parent().dropDatabase() 的一层转发），
    // 已由 ShellDBTreeItem#dropScope() 统一为「有模式维度删模式、否则删库」的模板方法，原文注释保留待清理
//    /**
//     * 执行删除数据库
//     *
//     * @return 是否成功
//     */
//    protected abstract boolean dropScope();

    /**
     * 删除后回调
     * <p>
     * 默认发出数据库删除事件，供标签页等监听方清理；方言如需额外处理可覆写并调用父实现。
     */
    protected void onDropped() {
        ShellDBDatabaseEventUtil.databaseDropped(this);
    }

    /**
     * 编辑数据库
     */
    public abstract void editDB();

    /**
     * 查看数据库信息
     */
    public void showInfo() {
        ShellInfoViewFactory.databaseInfo(this::loadDatabaseInfo);
    }

    /**
     * 加载数据库信息数据
     *
     * @return 数据库信息数据
     */
    protected ShellInfoDatabase loadDatabaseInfo() {
        DBObject object = this.value instanceof DBObject db ? db : null;
        return ShellDBDatabaseInfoUtil.of(this.getDialect(), this.scopeName(), object);
    }

    /**
     * 转储
     * <p>
     * 默认转储整个数据库，方言无差异时无需覆写。
     * 存在模式层级时整库转储拿不到对象，必须先选模式，因此在此拦下（菜单项同时为禁用态）。
     */
    protected void dump() {
        if (!this.supportWholeDatabase()) {
            this.wholeDatabaseUnsupported();
            return;
        }
        ShellDataViewFactory.dumpData(this.client(), this.dbName(), null, 1);
    }

    /**
     * 运行sql文件
     * <p>
     * 默认打开当前数据库的 SQL 文件执行页面，方言无差异时无需覆写。
     */
    protected void runSqlFile() {
        ShellDataViewFactory.runFile(this.client(), this.dbName());
    }

    /**
     * 传输数据
     * <p>
     * 默认以当前数据库为源打开数据传输页面，方言无差异时无需覆写。
     * 与转储同理，存在模式层级时整库传输不可用。
     */
    protected void transportData() {
        if (!this.supportWholeDatabase()) {
            this.wholeDatabaseUnsupported();
            return;
        }
        ShellDataViewFactory.transportData(this.connect(), this.dbName());
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        if (!this.isChildEmpty()) {
            items.add(MenuItemHelper.closeDatabase(this::closeDB));
        }
        items.add(MenuItemHelper.editDatabase(this::editDB));
        items.add(MenuItemHelper.databaseInfo(this::showInfo));
        items.add(MenuItemHelper.deleteDatabase(this::delete));
        items.add(MenuItemManager.getSeparatorMenuItem());
        items.add(this.wholeDatabaseDumpMenuItem(this::dump));
        items.add(MenuItemHelper.runSqlFile(this::runSqlFile));
        items.add(this.wholeDatabaseTransportMenuItem(this::transportData));
        ShellDBCopyHelper.appendCopyMenu(items, this.scopeName(), ShellDBCopyHelper.qualifiedName(
                this.getDialect(), this.dbName()));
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
     * 获取过程分组子节点
     * <p>
     * 库级方言的过程分组就是公共过程分组，这里收窄返回类型，调用方无需再强转。
     *
     * @return 过程分组子节点
     */
    @SuppressWarnings("unchecked")
    @Override
    public ShellDBProceduresTreeItem<C> getProcedureTypeChild() {
        return this.child(ShellDBProceduresTreeItem.class);
    }

    // 旧实现：索引/触发器/查询分组查找已上移到 ShellDBTreeItem（库节点与模式节点共用），原文注释保留待清理
//    /**
//     * 获取索引分组子节点
//     *
//     * @return 索引分组子节点
//     */
//    public ShellDBIndexesTreeItem getIndexTypeChild() {
//        return this.child(ShellDBIndexesTreeItem.class);
//    }
//
//    /**
//     * 获取触发器分组子节点
//     *
//     * @return 触发器分组子节点
//     */
//    public ShellDBTriggersTreeItem getTriggerTypeChild() {
//        return this.child(ShellDBTriggersTreeItem.class);
//    }
//
//    /**
//     * 获取查询分组子节点
//     * <p>
//     * 查询分组已由 {@link ShellDBQueriesTreeItem} 统一实现，方言不再各写一份子类。
//     *
//     * @return 查询分组子节点
//     */
//    @SuppressWarnings("unchecked")
//    public ShellDBQueriesTreeItem<C> getQueryTypeChild() {
//        return this.child(ShellDBQueriesTreeItem.class);
//    }

    // ===== 索引能力 =====

    @Override
    public String indexScope() {
        return this.scopeName();
    }

    @Override
    public List<? extends DBIndex> selectIndexes() {
        return this.client().selectIndexes(this.client().indexesParam(this.scopeName(), null, null));
    }

    @Override
    public String selectIndexDefinition(DBIndex index) {
        if (index == null) {
            return null;
        }
        DBIndex query = this.client().index(this.scopeName(), null, index.getName());
        // 必须保留所属表名：索引名只在表内唯一，同库不同表可能存在同名索引。
        query.setTableName(index.getTableName());
        return this.client().selectIndexDefinition(query);
    }

    @Override
    public void executeIndexSql(List<String> sqlList) {
        this.client().executeIndexSql(this.scopeName(), null, sqlList);
    }

    @Override
    public boolean existIndex(String indexName) {
        return this.client().existIndex(this.client().index(this.scopeName(), null, indexName));
    }

    @Override
    public void dropIndex(DBIndex index) {
        this.client().dropIndex(index);
    }

    @Override
    public void reloadIndexes() {
        ShellDBIndexesTreeItem typeChild = this.getIndexTypeChild();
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
        return this.client().selectTriggers(DBTriggerSelectParam.of(this.scopeName(), null, null));
    }

    @Override
    public String triggerDefinition(DBTrigger trigger) {
        return ShellTriggerHelper.stripTerminator(this.client().showCreateTrigger(trigger));
    }

    @Override
    public void executeTriggerSql(List<String> sqlList) {
        // PL/SQL 触发器从目录回读时 END 后的分号会被去掉，执行前按方言补回
        List<String> executable = sqlList.stream()
                .map(sql -> ShellTriggerHelper.ensureTerminator(sql, this.getDialect()))
                .toList();
        this.client().executeTriggerSql(this.scopeName(), null, executable);
    }

    @Override
    public boolean existTrigger(String triggerName) {
        return this.client().existTrigger(this.client().trigger(this.scopeName(), null, triggerName));
    }

    @Override
    public void dropTrigger(DBTrigger trigger) {
        this.client().dropTrigger(trigger);
    }

    @Override
    public void reloadTriggers() {
        ShellDBTriggersTreeItem typeChild = this.getTriggerTypeChild();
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
