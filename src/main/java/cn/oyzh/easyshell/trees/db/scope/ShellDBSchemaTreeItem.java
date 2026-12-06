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
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBProcedure;
import cn.oyzh.fx.db.DBSequence;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBView;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
// 旧实现（dump 里拼「库.模式」）依赖以下 import，随实现一并注释保留待清理：
// import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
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
 * 不与数据库节点共用父类；表、视图、函数、过程、序列、事件、记录与 SQL 的对象操作则由
 * {@link ShellDBScopeTarget} 的默认方法统一提供（库节点与模式节点共用同一套模板）。
 *
 * @param <V> 节点值类型
 * @param <T> 模式对象类型
 * @param <C> 客户端类型
 * @param <R> 父节点类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBSchemaTreeItem<V extends RichTreeItemValue, T extends DBName, C extends ShellBaseClient & DBClient, R extends ShellDBTreeItem<?, C>>
        extends ShellDBTreeItem<V, C> implements ShellDBScopeItem, ShellDBScopeTarget<C>, ShellIndexTarget, ShellTriggerTarget {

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

    @Override
    public String schema() {
        return this.scopeName();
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

    // 旧实现：只按「库 + 模式」删除模式，已被 ShellDBTreeItem#dropScope() 的模板方法取代
    // （有模式维度删模式、否则删库，库维度与模式维度的差异集中在基类一处），原文注释保留待清理
//    /**
//     * 执行删除模式
//     *
//     * @return 是否成功
//     */
//    protected boolean dropScope() {
//        return this.client().dropSchema(this.dbName(), this.schema());
//    }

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
     * 数据操作使用的作用域名称
     * <p>
     * 转储、运行 SQL 文件、数据传输都按此名称定位数据对象。默认只有模式维度
     * （H2、DB2、Oracle、达梦等方言的库名不对数据页面生效，混入库名反而找不到对象）；
     * 库与模式分层且数据页面按「库.模式」定位的方言（PostgreSQL、SQL Server）覆写本方法。
     *
     * @return 作用域名称
     */
    @Override
    public String dataScope() {
        return this.schema();
    }

    /**
     * 转储
     */
    protected void dump() {
        // 旧实现：ShellDataViewFactory.dumpData(this.client(), DBUtil.scopeName(this.dbName(), this.schema()), null, 1);
        // 旧实现把库名与模式名拼在一起，H2/DB2 会拼出「库.模式」导致数据页面找不到对象
        ShellDataViewFactory.dumpData(this.client(), this.dataScope(), null, 1);
    }

    /**
     * 运行sql文件
     * <p>
     * 默认打开当前作用域的 SQL 文件执行页面，方言无差异时无需覆写。
     */
    protected void runSqlFile() {
        ShellDataViewFactory.runFile(this.client(), this.dataScope());
    }

    /**
     * 传输数据
     * <p>
     * 默认以当前作用域为源打开数据传输页面，方言无差异时无需覆写。
     */
    protected void transportData() {
        ShellDataViewFactory.transportData(this.connect(), this.dataScope());
    }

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

    // 旧实现：用户名访问器已上移到 ShellDBTreeItem（库节点与模式节点共用），原文注释保留待清理
//    /**
//     * 获取用户名
//     *
//     * @return 用户名
//     */
//    public String userName() {
//        return this.connect().getUser();
//    }

    // ===== 类型能力（ShellTypeTarget 的公共模板） =====

    /**
     * 获取类型所属范围
     *
     * @return 范围名称
     */
    public String typeScope() {
        return this.scopeName();
    }

    /**
     * 查询类型列表
     *
     * @return 类型列表
     */
    public List<? extends DBTypeDefinition> selectTypes() {
        return this.client().selectTypes(new DBTypeSelectParam(this.dbName(), this.typeScope()));
    }

    /**
     * 查询建类型语句
     *
     * @param typeName 类型名称
     * @return 建类型语句
     */
    public String showCreateType(String typeName) {
        return this.client().showCreateType(this.dbName(), this.typeScope(), typeName);
    }

    /**
     * 执行类型相关 SQL
     *
     * @param sqlList SQL 列表
     */
    public void executeTypeSql(List<String> sqlList) {
        this.client().executeTypeSql(this.dbName(), this.typeScope(), sqlList);
    }

    /**
     * 判断类型是否存在
     *
     * @param typeName 类型名称
     * @return 是否存在
     */
    public boolean existType(String typeName) {
        return this.client().existType(this.dbName(), this.typeScope(), typeName);
    }

    /**
     * 删除类型
     *
     * @param typeName   类型名称
     * @param objectType 对象类型
     */
    public void dropType(String typeName, String objectType) {
        this.client().dropType(this.dbName(), this.typeScope(), typeName, objectType);
    }

    /**
     * 刷新类型节点
     */
    public void reloadTypes() {
        ShellTypesTreeItem typeChild = this.getTypeListChild();
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }

    // 旧实现：分组子节点查找、子节点列表与 childItems 已上移到 ShellDBTreeItem（库节点与模式节点共用），原文注释保留待清理
//    /**
//     * 获取索引分组子节点
//     *
//     * @return 索引分组子节点
//     */
//    public ShellIndexesTreeItem getIndexTypeChild() {
//        return this.child(ShellIndexesTreeItem.class);
//    }
//
//    /**
//     * 获取触发器分组子节点
//     *
//     * @return 触发器分组子节点
//     */
//    public ShellTriggersTreeItem getTriggerTypeChild() {
//        return this.child(ShellTriggersTreeItem.class);
//    }
//
//    /**
//     * 获取表分组子节点
//     *
//     * @return 表分组子节点
//     */
//    public RichTreeItem<?> getTableTypeChild() {
//        return this.child(ShellDBTableGroupTreeItem.class);
//    }
//
//    /**
//     * 获取视图分组子节点
//     *
//     * @return 视图分组子节点
//     */
//    public RichTreeItem<?> getViewTypeChild() {
//        return this.child(ShellDBViewGroupTreeItem.class);
//    }
//
//    /**
//     * 获取函数分组子节点
//     *
//     * @return 函数分组子节点
//     */
//    @SuppressWarnings("unchecked")
//    public ShellDBFunctionGroupTreeItem<C> getFunctionTypeChild() {
//        return this.child(ShellDBFunctionGroupTreeItem.class);
//    }
//
//    /**
//     * 获取过程分组子节点
//     *
//     * @return 过程分组子节点
//     */
//    public RichTreeItem<?> getProcedureTypeChild() {
//        return this.child(ShellDBProcedureGroupTreeItem.class);
//    }
//
//    /**
//     * 获取序列分组子节点
//     *
//     * @return 序列分组子节点
//     */
//    @SuppressWarnings("unchecked")
//    public ShellDBSequenceGroupTreeItem<C> getSequenceTypeChild() {
//        return this.child(ShellDBSequenceGroupTreeItem.class);
//    }
//
//    /**
//     * 获取查询分组子节点
//     * <p>
//     * 查询分组已由 {@link ShellDBQueryGroupTreeItem} 统一实现，方言不再各写一份子类，
//     * 因此这里可以直接返回带客户端泛型的节点，调用方无需再强转。
//     *
//     * @return 查询分组子节点
//     */
//    @SuppressWarnings("unchecked")
//    public ShellDBQueryGroupTreeItem<C> getQueryTypeChild() {
//        return this.child(ShellDBQueryGroupTreeItem.class);
//    }
//
//    /**
//     * 获取类型分组子节点
//     *
//     * @return 类型分组子节点
//     */
//    public ShellTypesTreeItem getTypeListChild() {
//        return this.child(ShellTypesTreeItem.class);
//    }
//
//    /**
//     * 从分组节点下收集指定类型的子节点
//     *
//     * @param group 分组节点
//     * @param type  子节点类型
//     * @param <T>   子节点类型
//     * @return 子节点列表
//     */
//    private <T> List<T> childItems(Object group, Class<T> type) {
//        List<T> list = new ArrayList<>();
//        if (group == null) {
//            return list;
//        }
//        for (var child : ((RichTreeItem<?>) group).richChildren()) {
//            if (type.isInstance(child)) {
//                list.add(type.cast(child));
//            }
//        }
//        return list;
//    }
//
//    /**
//     * 获取表节点列表
//     *
//     * @return 表节点列表
//     */
//    public List<?> getTableChild() {
//        return this.childItems(this.getTableTypeChild(), ShellDBTreeItem.class);
//    }
//
//    /**
//     * 获取视图节点列表
//     *
//     * @return 视图节点列表
//     */
//    public List<?> getViewChild() {
//        return this.childItems(this.getViewTypeChild(), ShellDBTreeItem.class);
//    }
//
//    /**
//     * 获取索引节点列表
//     *
//     * @return 索引节点列表
//     */
//    public List<ShellIndexTreeItem> getIndexChild() {
//        return this.childItems(this.getIndexTypeChild(), ShellIndexTreeItem.class);
//    }
//
//    /**
//     * 获取函数节点列表
//     *
//     * @return 函数节点列表
//     */
//    public List<?> getFunctionChild() {
//        return this.childItems(this.getFunctionTypeChild(), ShellDBTreeItem.class);
//    }
//
//    /**
//     * 获取过程节点列表
//     *
//     * @return 过程节点列表
//     */
//    public List<?> getProcedureChild() {
//        return this.childItems(this.getProcedureTypeChild(), ShellDBTreeItem.class);
//    }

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
    public String selectIndexDefinition(DBIndex index) {
        return this.client().selectIndexDefinition(this.dbName(), this.indexScope(), index.getName());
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

    @Override
    public void dropIndex(DBIndex index) {
        this.client().dropIndex(index);
    }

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
    public String triggerDefinition(DBTrigger trigger) {
        return ShellTriggerHelper.stripTerminator(this.client().showCreateTrigger(trigger));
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
    public void dropTrigger(DBTrigger trigger) {
        this.client().dropTrigger(trigger);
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

    // 旧实现：六个查询方法均为「作用域 + 名称」转发，已由 ShellDBSchemaTarget 的默认实现统一提供，
    // 方言节点保留差异覆写即可，原文注释保留待清理
//    /**
//     * 查询主键列
//     *
//     * @param tableName 表名称
//     * @return 主键列
//     */
//    public abstract List<String> selectPrimaryKeys(String tableName);
//
//    /**
//     * 查询函数
//     *
//     * @param functionName 函数名称
//     * @return 函数对象
//     */
//    public abstract DBFunction selectFunction(String functionName);
//
//    /**
//     * 查询过程
//     *
//     * @param procedureName 过程名称
//     * @return 过程对象
//     */
//    public abstract DBProcedure selectProcedure(String procedureName);
//
//    /**
//     * 查询视图
//     *
//     * @param viewName 视图名称
//     * @return 视图对象
//     */
//    public abstract DBView selectView(String viewName);
//
//    /**
//     * 查询表
//     *
//     * @param tableName 表名称
//     * @return 表对象
//     */
//    public abstract DBTable selectTable(String tableName);
//
//    /**
//     * 查询序列
//     *
//     * @param sequenceName 序列名称
//     * @return 序列对象
//     */
//    public abstract DBSequence selectSequence(String sequenceName);
}
