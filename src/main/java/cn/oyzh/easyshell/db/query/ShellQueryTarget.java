package cn.oyzh.easyshell.db.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 数据库查询页目标。
 * <p>
 * 查询主页面、结果页、解释页、信息页共用同一套统一页面，方言差异全部由本接口承载：
 * SQL 执行、解释、查询保存、记录增删改与导出均委托给本接口。
 * 表记录页差异由 {@link cn.oyzh.easyshell.db.record.ShellRecordTarget} 承载，二者分离。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public interface ShellQueryTarget {

    /**
     * 获取目标来源对象（库或模式树节点），用于标签页去重。
     *
     * @return 来源对象
     */
    Object source();

    /**
     * 获取数据库方言。
     *
     * @return 方言
     */
    DBDialect getDialect();

    /**
     * 获取连接名称。
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 获取树节点范围（数据库名或模式名）。
     *
     * @return 范围名称
     */
    String scope();

    /**
     * 获取补全索引作用域
     * <p>
     * 与 {@link #scope()} 的差别在于分层方言：补全索引按「库.模式」组合作键，
     * 而树节点范围可能只有模式名。默认与 {@link #scope()} 一致。
     *
     * @return 补全索引作用域
     */
    default String indexScope() {
        return this.scope();
    }

    /**
     * 获取执行结果范围（模式名或数据库名）。
     *
     * @param result 执行结果
     * @return 范围名称
     */
    String scope(DBQueryResult result);

    /**
     * 创建方言查询编辑器。
     *
     * @return 查询编辑器
     */
    ShellQueryEditor newQueryEditor();

    /**
     * 绑定查询对象，方言可按需补齐查询参数。
     *
     * @param query 查询对象
     */
    default void bindQuery(ShellQuery query) {
    }

    /**
     * 激活查询补全索引作用域
     * <p>
     * 查询页打开时按当前「库+模式」作用域加载补全索引，
     * 避免加载其他库与模式的数据。
     */
    default void activateIndex() {
    }

    /**
     * 补全索引是否已加载完成
     * <p>
     * 索引在后台加载，未加载完成前补全应等待，避免首次输入时提示为空。
     *
     * @return 索引是否就绪
     */
    default boolean isIndexReady() {
        return true;
    }

    /**
     * 强制刷新当前作用域的补全索引
     * <p>
     * 查询页执行 DDL 后调用：库表对象可能已变化，而设计页的对象变更事件不会覆盖 SQL 方式建表。
     * 默认不做任何事，由各方言目标按需绑定刷新操作。
     */
    default void refreshIndex() {
    }

    /**
     * 获取会话模式（H2 等方言使用），无则返回 null。
     *
     * @return 会话模式
     */
    default String schema() {
        return null;
    }

    /**
     * 执行SQL。
     *
     * @param sql SQL
     * @return 执行结果集
     */
    DBQueryResults<? extends DBQueryResult> executeSql(String sql);

    /**
     * 解释SQL。
     *
     * @param sql SQL
     * @return 解释结果集
     */
    DBQueryResults<? extends DBQueryResult> explainSql(String sql);

    /**
     * 执行单条SQL。
     *
     * @param sql SQL
     * @return 执行结果
     */
    DBQueryResult executeSingleSql(String sql);

    /**
     * 获取连接信息id。
     *
     * @return 信息id
     */
    Object infoId();

    /**
     * 保存查询对象（含存储与树节点注册）。
     *
     * @param query 查询对象
     * @return 是否成功
     */
    boolean saveQuery(ShellQuery query);

    /**
     * 按方言创建空记录。
     *
     * @param columns 字段列表
     * @return 新记录
     */
    DBRecord createRecord(List<? extends DBColumn> columns);

    /**
     * 插入记录（含主键推导与回显）。
     *
     * @param record 记录
     * @param result 执行结果
     */
    void insertRecord(DBRecord record, DBQueryResult result);

    /**
     * 更改记录（含主键推导与回显）。
     *
     * @param record 记录
     * @param result 执行结果
     */
    void updateRecord(DBRecord record, DBQueryResult result);

    /**
     * 删除记录（含主键推导）。
     *
     * @param record 记录
     * @param result 执行结果
     * @return 是否成功
     */
    boolean deleteRecord(DBRecord record, DBQueryResult result);

    /**
     * 是否支持导出查询结果。
     * <p>
     * 通用 JDBC 兼容模式已提供通用导出适配器，默认均支持；
     * 若某方言暂不支持导出，可覆写返回 false 以隐藏结果页导出按钮。
     *
     * @return 支持返回 true
     */
    default boolean exportable() {
        return true;
    }

    /**
     * 导出记录。
     *
     * @param result 执行结果
     * @param name   导出名称
     */
    void exportData(DBQueryResult result, String name);
}
