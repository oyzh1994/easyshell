package cn.oyzh.easyshell.trees.db.scope;

import cn.oyzh.easyshell.event.db.event.ShellDBEventEventUtil;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceEventUtil;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellTriggerFeatureClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBScope;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.view.DBView;

import java.sql.SQLException;
import java.util.List;

/**
 * 作用域节点数据库对象操作契约
 * <p>
 * 库节点与模式节点面对的是同一批对象（表、视图、函数、过程、序列、事件、记录与 SQL），
 * 差异只在作用域维度：库节点由 {@link #dbName()} 回答库名、{@link #schema()} 返回 null，
 * 模式节点两者都回答。因此这里以默认方法给出统一模板，参数作用域统一交给
 * {@link DBClient#applyScope(DBScope, String, String)} 折算，作用域节点只需保留真正的差异实现。
 * <p>
 * 返回值使用 {@code <T extends 基类型>} 泛型方法，让调用点仍能推断出方言具体类型。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-06
 */
public interface ShellDBScopeTarget<C extends ShellBaseClient & DBClient> {

    /**
     * 获取数据库客户端
     *
     * @return 客户端
     */
    C client();

    /**
     * 获取所属库名称
     *
     * @return 库名称
     */
    String dbName();

    /**
     * 获取所属模式名称
     *
     * @return 模式名称
     */
    String schema();

    /**
     * 把当前作用域写入参数对象
     *
     * @param param 参数对象
     */
    private void applyScope(DBScope param) {
        this.client().applyScope(param, this.dbName(), this.schema());
    }

    // ===== 表操作 =====

    /**
     * 创建表
     *
     * @param param 创建表参数
     */
    default void createTable(DBTableCreateParam<?> param) {
        this.client().createTable(param);
    }

    /**
     * 创建表
     *
     * @param table       表对象
     * @param columns     列集合
     * @param indexes     索引集合
     * @param foreignKeys 外键集合
     * @param triggers    触发器集合
     * @param checks      检查约束集合
     */
    default void createTable(DBTable table, DBColumns<? extends DBColumn> columns,
                             DBIndexs<? extends DBIndex> indexes, DBForeignKeys<? extends DBForeignKey> foreignKeys,
                             DBTriggers<? extends DBTrigger> triggers, DBChecks<? extends DBCheck> checks) {
        this.createTable(this.createTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    }

    /**
     * 构造创建表参数
     *
     * @param table       表对象
     * @param columns     列集合
     * @param indexes     索引集合
     * @param foreignKeys 外键集合
     * @param triggers    触发器集合
     * @param checks      检查约束集合
     * @return 创建表参数
     */
    default DBTableCreateParam<?> createTableParam(DBTable table, DBColumns<? extends DBColumn> columns,
                                                   DBIndexs<? extends DBIndex> indexes, DBForeignKeys<? extends DBForeignKey> foreignKeys,
                                                   DBTriggers<? extends DBTrigger> triggers, DBChecks<? extends DBCheck> checks) {
        DBTableCreateParam<DBTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setForeignKeys(foreignKeys);
        param.setTriggers(triggers);
        param.setChecks(checks);
        this.applyScope(param);
        return param;
    }

    /**
     * 修改表
     *
     * @param param 修改表参数
     */
    default void alterTable(DBTableAlertParam<?> param) {
        this.client().alertTable(param);
    }

    /**
     * 修改表
     *
     * @param table       表对象
     * @param columns     列集合
     * @param indexes     索引集合
     * @param foreignKeys 外键集合
     * @param triggers    触发器集合
     * @param checks      检查约束集合
     */
    default void alterTable(DBTable table, DBColumns<? extends DBColumn> columns,
                            DBIndexs<? extends DBIndex> indexes, DBForeignKeys<? extends DBForeignKey> foreignKeys,
                            DBTriggers<? extends DBTrigger> triggers, DBChecks<? extends DBCheck> checks) {
        this.alterTable(this.alterTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    }

    /**
     * 构造修改表参数
     *
     * @param table       表对象
     * @param columns     列集合
     * @param indexes     索引集合
     * @param foreignKeys 外键集合
     * @param triggers    触发器集合
     * @param checks      检查约束集合
     * @return 修改表参数
     */
    default DBTableAlertParam<?> alterTableParam(DBTable table, DBColumns<? extends DBColumn> columns,
                                                 DBIndexs<? extends DBIndex> indexes, DBForeignKeys<? extends DBForeignKey> foreignKeys,
                                                 DBTriggers<? extends DBTrigger> triggers, DBChecks<? extends DBCheck> checks) {
        DBTableAlertParam<DBTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setForeignKeys(foreignKeys);
        param.setTriggers(triggers);
        param.setChecks(checks);
        this.fillAlertTableParam(param, table.getName());
        this.applyScope(param);
        return param;
    }

    /**
     * 填充修改表参数中的「原表主键」信息
     * <p>
     * 主键判定方式存在方言差异：库级方言（MySQL、MariaDB）按主键索引是否存在判定，
     * 模式级方言按字段上的主键标记判定。默认按字段标记，库级方言覆写本方法。
     *
     * @param param     修改表参数
     * @param tableName 表名称
     */
    default void fillAlertTableParam(DBTableAlertParam<?> param, String tableName) {
        param.setPrimaryKeys(this.selectPrimaryKeys(tableName));
        param.setExistAutoIncrement(this.existAutoIncrement(tableName));
    }

    /**
     * 查询表
     *
     * @param tableName 表名称
     * @return 表对象
     */
    @SuppressWarnings("unchecked")
    default <T extends DBTable> T selectTable(String tableName) {
        return (T) this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    /**
     * 查询主键列
     *
     * @param tableName 表名称
     * @return 主键列
     */
    default List<String> selectPrimaryKeys(String tableName) {
        return this.client().selectPrimaryKeys(this.client().table(this.dbName(), this.schema(), tableName));
    }

    /**
     * 判断表是否存在自增列
     *
     * @param tableName 表名称
     * @return 是否存在
     */
    default boolean existAutoIncrement(String tableName) {
        return this.client().existAutoIncrement(this.client().table(this.dbName(), this.schema(), tableName));
    }

    /**
     * 重命名表
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    default void renameTable(String oldName, String newName) {
        this.client().renameTable(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    /**
     * 清空表
     *
     * @param tableName 表名称
     */
    default void clearTable(String tableName) {
        this.client().clearTable(this.client().table(this.dbName(), this.schema(), tableName));
    }

    /**
     * 截断表
     *
     * @param tableName 表名称
     */
    default void truncateTable(String tableName) {
        this.client().truncateTable(this.client().table(this.dbName(), this.schema(), tableName));
    }

    /**
     * 删除表
     *
     * @param tableName 表名称
     */
    default void dropTable(String tableName) {
        this.client().dropTable(this.client().table(this.dbName(), this.schema(), tableName));
    }

    /**
     * 克隆表
     *
     * @param tableName     表名称
     * @param newTableName  新表名称
     * @param includeRecord 是否包含数据
     */
    default void cloneTable(String tableName, String newTableName, boolean includeRecord) {
        this.client().cloneTable(new DBCloneParam(this.dbName(), this.schema(), tableName, newTableName, includeRecord));
    }

    // ===== 视图操作 =====

    /**
     * 查询视图
     *
     * @param viewName 视图名称
     * @return 视图对象
     */
    @SuppressWarnings("unchecked")
    default <V extends DBView> V selectView(String viewName) {
        return (V) this.client().selectView(this.client().viewParam(this.dbName(), this.schema(), viewName));
    }

    /**
     * 创建视图
     *
     * @param view 视图对象
     * @param <V>  视图类型
     */
    default <V extends DBView> void createView(V view) {
        DBViewCreateParam<V> param = new DBViewCreateParam<>(view);
        param.setView(view);
        this.applyScope(param);
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param view 视图对象
     * @param <V>  视图类型
     */
    default <V extends DBView> void alertView(V view) {
        DBViewAlertParam<V> param = new DBViewAlertParam<>(view);
        param.setView(view);
        this.applyScope(param);
        this.client().alertView(param);
    }

    /**
     * 删除视图
     *
     * @param view 视图对象
     */
    default void dropView(DBView view) {
        this.client().dropView(view);
    }

    /**
     * 重命名视图
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    default void renameView(String oldName, String newName) {
        this.client().renameView(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    /**
     * 视图是否存在
     *
     * @param viewName 视图名称
     * @return 是否存在
     */
    default boolean existView(String viewName) {
        return this.client().existView(this.client().view(this.dbName(), this.schema(), viewName));
    }

    /**
     * 克隆视图
     *
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
    default void cloneView(String viewName, String newViewName) {
        this.client().cloneView(new DBCloneParam(this.dbName(), this.schema(), viewName, newViewName, false));
    }

    // ===== 函数与过程 =====

    // 模型工厂已上移到 ShellDBTreeItem（库节点与模式节点共用），此处不再声明

    /**
     * 查询函数
     *
     * @param functionName 函数名称
     * @return 函数对象
     */
    @SuppressWarnings("unchecked")
    default <F extends DBFunction> F selectFunction(String functionName) {
        return (F) this.client().selectFunction(this.client().functionParam(this.dbName(), this.schema(), functionName));
    }

    /**
     * 查询函数（DB2 同名重载按 SPECIFICNAME 精确查询）
     *
     * @param functionName 函数名称
     * @param specificName 具体名称，为空时退化为按名称查询
     * @param <F>          函数类型
     * @return 函数对象
     */
    @SuppressWarnings("unchecked")
    default <F extends DBFunction> F selectFunction(String functionName, String specificName) {
        DBFunctionSelectParam param = this.client().functionParam(this.dbName(), this.schema(), functionName);
        param.setSpecificName(specificName);
        return (F) this.client().selectFunction(param);
    }

    /**
     * 创建函数
     *
     * @param function 函数对象
     * @param <F>      函数类型
     */
    default <F extends DBFunction> void createFunction(F function) {
        DBFunctionCreateParam<F> param = new DBFunctionCreateParam<>(this.dbName(), this.schema());
        param.setFunction(function);
        this.applyScope(param);
        this.client().createFunction(param);
    }

    /**
     * 修改函数
     *
     * @param function 函数对象
     * @param <F>      函数类型
     */
    default <F extends DBFunction> void alertFunction(F function) {
        DBFunctionAlertParam<F> param = new DBFunctionAlertParam<>(this.dbName(), this.schema());
        param.setFunction(function);
        this.applyScope(param);
        this.client().alertFunction(param);
        // 结构变更后统一发布变更事件，供已打开页面刷新函数缓存
        ShellDBFunctionEventUtil.functionAlerted(function, (ShellDBTreeItem<?, ?>) this);
    }

    /**
     * 删除函数
     *
     * @param function 函数对象
     */
    default void dropFunction(DBFunction function) throws Exception {
        this.client().dropFunction(function);
    }

    /**
     * 重命名函数
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    default void renameFunction(String oldName, String newName) {
        this.client().renameFunction(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    /**
     * 重命名函数（带具体名称定位信息，供 DB2 等重载方言使用）。
     *
     * @param param 重命名参数
     */
    default void renameFunction(DBRenameParam param) {
        this.client().renameFunction(param);
    }

    /**
     * 克隆函数
     *
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     */
    default void cloneFunction(String functionName, String newFunctionName) {
        this.client().cloneFunction(new DBRenameParam(this.dbName(), this.schema(), functionName, newFunctionName));
    }

    /**
     * 查询过程
     *
     * @param procedureName 过程名称
     * @return 过程对象
     */
    @SuppressWarnings("unchecked")
    default <P extends DBProcedure> P selectProcedure(String procedureName) {
        return (P) this.client().selectProcedure(this.client().procedureParam(this.dbName(), this.schema(), procedureName));
    }

    /**
     * 查询过程（DB2 同名重载按 SPECIFICNAME 精确查询）
     *
     * @param procedureName 过程名称
     * @param specificName  具体名称，为空时退化为按名称查询
     * @param <P>           过程类型
     * @return 过程对象
     */
    @SuppressWarnings("unchecked")
    default <P extends DBProcedure> P selectProcedure(String procedureName, String specificName) {
        DBProcedureSelectParam param = this.client().procedureParam(this.dbName(), this.schema(), procedureName);
        param.setSpecificName(specificName);
        return (P) this.client().selectProcedure(param);
    }

    /**
     * 创建过程
     *
     * @param procedure 过程对象
     * @param <P>       过程类型
     */
    default <P extends DBProcedure> void createProcedure(P procedure) {
        DBProcedureCreateParam<P> param = new DBProcedureCreateParam<>(this.dbName(), this.schema());
        param.setProcedure(procedure);
        this.applyScope(param);
        this.client().createProcedure(param);
    }

    /**
     * 修改过程
     *
     * @param procedure 过程对象
     * @param <P>       过程类型
     */
    default <P extends DBProcedure> void alertProcedure(P procedure) {
        DBProcedureAlertParam<P> param = new DBProcedureAlertParam<>(this.dbName(), this.schema());
        param.setProcedure(procedure);
        this.applyScope(param);
        this.client().alertProcedure(param);
        // 结构变更后统一发布变更事件，供已打开页面刷新过程缓存
        ShellDBProcedureEventUtil.procedureAlerted(procedure, (ShellDBTreeItem<?, ?>) this);
    }

    /**
     * 删除过程
     *
     * @param procedure 过程对象
     */
    default void dropProcedure(DBProcedure procedure) throws Exception {
        this.client().dropProcedure(procedure);
    }

    /**
     * 重命名过程
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    default void renameProcedure(String oldName, String newName) {
        this.client().renameProcedure(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    /**
     * 重命名过程（带具体名称定位信息，供 DB2 等重载方言使用）。
     *
     * @param param 重命名参数
     */
    default void renameProcedure(DBRenameParam param) {
        this.client().renameProcedure(param);
    }

    /**
     * 克隆过程
     *
     * @param procedureName    过程名称
     * @param newProcedureName 新过程名称
     */
    default void cloneProcedure(String procedureName, String newProcedureName) {
        this.client().cloneProcedure(new DBRenameParam(this.dbName(), this.schema(), procedureName, newProcedureName));
    }

    // ===== 序列 =====

    // 模型工厂已上移到 ShellDBTreeItem（库节点与模式节点共用），此处不再声明

    /**
     * 查询序列
     *
     * @param sequenceName 序列名称
     * @return 序列对象
     */
    @SuppressWarnings("unchecked")
    default <S extends DBSequence> S selectSequence(String sequenceName) {
        DBSequenceSelectParam param = new DBSequenceSelectParam(this.dbName(), this.schema(), sequenceName);
        this.applyScope(param);
        return (S) this.client().selectSequence(param);
    }

    /**
     * 创建序列
     *
     * @param sequence 序列对象
     * @param <S>      序列类型
     */
    default <S extends DBSequence> void createSequence(S sequence) {
        DBSequenceCreateParam<S> param = new DBSequenceCreateParam<>(this.dbName(), this.schema());
        param.setSequence(sequence);
        this.applyScope(param);
        this.client().createSequence(param);
    }

    /**
     * 修改序列
     *
     * @param sequence 序列对象
     * @param <S>      序列类型
     */
    default <S extends DBSequence> void alertSequence(S sequence) {
        this.alertSequence(sequence, null);
    }

    /**
     * 修改序列，并把原始对象通过 DBClient 参数传递给方言生成器。
     *
     * @param sequence 序列对象
     * @param original 原始序列，可为空
     * @param <S>      序列类型
     */
    @SuppressWarnings("unchecked")
    default <S extends DBSequence> void alertSequence(S sequence, DBSequence original) {
        DBSequenceAlertParam<S> param = new DBSequenceAlertParam<>(this.dbName(), this.schema());
        param.setSequence(sequence);
        param.setOriginalSequence((S) original);
        this.applyScope(param);
        this.client().alertSequence(param);
        // 结构变更后统一发布变更事件，供已打开页面刷新序列缓存
        ShellDBSequenceEventUtil.sequenceAlerted(sequence, (ShellDBTreeItem<?, ?>) this);
    }

    /**
     * 删除序列
     *
     * @param sequence 序列对象
     */
    default void dropSequence(DBSequence sequence) throws SQLException {
        this.client().dropSequence(sequence);
    }

    /**
     * 重命名序列
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    default void renameSequence(String oldName, String newName) {
        this.client().renameSequence(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    /**
     * 克隆序列
     *
     * @param sequenceName    序列名称
     * @param newSequenceName 新序列名称
     */
    default void cloneSequence(String sequenceName, String newSequenceName) {
        this.client().cloneSequence(new DBCloneParam(this.dbName(), this.schema(), sequenceName, newSequenceName, false));
    }

    // ===== 事件（仅库级方言存在） =====

    /**
     * 查询事件
     *
     * @param eventName 事件名称
     * @return 事件对象
     */
    @SuppressWarnings("unchecked")
    default <E extends DBEvent> E selectEvent(String eventName) {
        return (E) this.client().selectEvent(this.client().eventParam(this.dbName(), this.schema(), eventName));
    }

    /**
     * 创建事件
     *
     * @param event 事件对象
     * @param <E>   事件类型
     */
    default <E extends DBEvent> void createEvent(E event) {
        DBEventCreateParam<E> param = new DBEventCreateParam<>(this.dbName(), this.schema());
        param.setEvent(event);
        this.applyScope(param);
        this.client().createEvent(param);
    }

    /**
     * 修改事件
     *
     * @param event 事件对象
     * @param <E>   事件类型
     */
    default <E extends DBEvent> void alertEvent(E event) {
        DBEventAlertParam<E> param = new DBEventAlertParam<>(this.dbName(), this.schema());
        param.setEvent(event);
        this.applyScope(param);
        this.client().alertEvent(param);
        // 结构变更后统一发布变更事件，供已打开页面刷新事件缓存
        ShellDBEventEventUtil.eventAlerted(event, (ShellDBTreeItem<?, ?>) this);
    }

    /**
     * 删除事件
     *
     * @param event 事件对象
     */
    default void dropEvent(DBEvent event) {
        this.client().dropEvent(event);
    }

    /**
     * 重命名事件
     *
     * @param oldName 原名称
     * @param newName 新名称
     */
    default void renameEvent(String oldName, String newName) {
        this.client().renameEvent(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    /**
     * 克隆事件
     *
     * @param eventName    事件名称
     * @param newEventName 新事件名称
     */
    default void cloneEvent(String eventName, String newEventName) {
        this.client().cloneEvent(new DBCloneParam(this.dbName(), this.schema(), eventName, newEventName, false));
    }

    // ===== 对象属性查询 =====

    /**
     * 查询表字段
     *
     * @param tableName 表名称
     * @param <T>       字段类型
     * @return 字段列表
     */
    default <T extends DBColumn> List<T> columns(String tableName) {
        DBColumnSelectParam param = new DBColumnSelectParam(this.dbName(), this.schema(), tableName);
        param.setTableName(tableName);
        this.applyScope(param);
        return this.client().selectColumns(param);
    }

    /**
     * 查询表索引
     *
     * @param tableName 表名称
     * @param <T>       索引类型
     * @return 索引列表
     */
    default <T extends DBIndex> List<T> indexes(String tableName) {
        return this.client().selectIndexes(this.client().indexesParam(this.dbName(), this.schema(), tableName));
    }

    /**
     * 查询表外键
     *
     * @param tableName 表名称
     * @param <T>       外键类型
     * @return 外键列表
     */
    default <T extends DBForeignKey> List<T> foreignKeys(String tableName) {
        return this.client().selectForeignKeys(new DBForeignKeySelectParam(this.dbName(), this.schema(), tableName));
    }

    /**
     * 查询表检查约束
     *
     * @param tableName 表名称
     * @param <T>       检查约束类型
     * @return 检查约束列表
     */
    default <T extends DBCheck> List<T> checks(String tableName) {
        return this.client().selectChecks(new DBCheckSelectParam(this.dbName(), this.schema(), tableName));
    }

    /**
     * 查询表触发器
     *
     * @param tableName 表名称
     * @param <T>       触发器类型
     * @return 触发器列表
     */
    default <T extends DBTrigger> List<T> triggers(String tableName) {
        DBTriggerSelectParam param = DBTriggerSelectParam.of(this.dbName(), this.schema(), tableName);
        this.applyScope(param);
        return this.client().selectTriggers(param);
    }

    // ===== 记录与 SQL =====

    /**
     * 删除记录
     *
     * @param param 删除参数
     * @return 受影响行数
     */
    default long deleteRecord(DBRecordDeleteParam<?> param) {
        return this.client().deleteRecord(param);
    }

    /**
     * 执行 SQL
     *
     * @param sql SQL 语句
     * @return 执行结果
     */
    @SuppressWarnings("unchecked")
    default <R extends DBQueryResult> DBQueryResults<R> executeSql(String sql) {
        return (DBQueryResults<R>) this.client().executeSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 执行单条 SQL
     *
     * @param sql SQL 语句
     * @return 执行结果
     */
    @SuppressWarnings("unchecked")
    default <R extends DBExecuteResult<?, ?>> R executeSingleSql(String sql) {
        return (R) this.client().executeSingleSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 解析 SQL
     *
     * @param sql SQL 语句
     * @return 解析结果
     */
    @SuppressWarnings("unchecked")
    default <R extends DBQueryResult> DBQueryResults<R> explainSql(String sql) {
        return (DBQueryResults<R>) this.client().explainSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 是否支持检查约束特性
     *
     * @return 是否支持
     */
    default boolean isSupportCheckFeature() {
        return this.client().isSupportCheckFeature();
    }

    /**
     * 是否支持触发器特性。
     *
     * @return 是否支持
     */
    default boolean isSupportTriggerFeature() {
        if (this.client() instanceof ShellTriggerFeatureClient client) {
            return client.isSupportTriggerFeature();
        }
        return true;
    }
}
