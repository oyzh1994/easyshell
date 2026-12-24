package cn.oyzh.easyshell.db.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import javafx.scene.Node;

import java.util.List;
import java.util.function.Consumer;

/**
 * 数据库记录页目标。
 * <p>
 * 表记录与视图记录共用同一个页面，差异全部由本接口承载：
 * 查询、列信息、主键、增删改、过滤、字段说明、导入导出均委托给对应的树节点。
 * Mongo 文档模型不实现本接口，继续使用原有页面。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public interface ShellRecordTarget {

    /**
     * 获取目标来源对象（表或视图树节点），用于标签页去重。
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
     * 获取对象范围（数据库名或模式名）。
     *
     * @return 范围名称
     */
    String scope();

    /**
     * 获取表名称或视图名称。
     *
     * @return 对象名称
     */
    String objectName();

    /**
     * 更新对象名称。
     * <p>
     * 对象重命名后记录页原地保留，需要同步更新目标内保存的名称，
     * 否则页签标题、变更监听键和后续数据访问仍使用旧名称。
     *
     * @param newName 新名称
     */
    default void updateObjectName(String newName) {
    }

    /**
     * 是否为视图记录。
     *
     * @return 是视图返回 true
     */
    boolean view();

    /**
     * 是否允许编辑记录。
     *
     * @return 可编辑返回 true
     */
    boolean editable();

    /**
     * 是否提供数据导入/导出入口。
     * <p>
     * 通用 JDBC 兼容模式已提供通用导入/导出适配器，默认均提供；
     * 若某方言暂不支持导入/导出，可覆写返回 false 以隐藏记录页导入导出按钮组。
     *
     * @return 支持返回 true
     */
    default boolean importExport() {
        return true;
    }

    /**
     * 获取字段列表。
     *
     * @return 字段列表
     */
    List<? extends DBColumn> columns();

    /**
     * 获取主键字段，没有则返回 null。
     *
     * @return 主键字段
     */
    DBColumn primaryKey();

    /**
     * 分页查询记录。
     *
     * @param pageNo  页码
     * @param limit   每页条数
     * @param filters 过滤条件
     * @return 分页数据
     */
    Paging<DBRecord> selectPage(long pageNo, long limit, List<? extends DBRecordFilter> filters);

    /**
     * 创建一条新记录。
     *
     * @return 新记录
     */
    DBRecord newRecord();

    /**
     * 创建主键载体，具体类型由各数据库实现。
     *
     * @param column 主键字段
     * @param record 当前记录
     * @return 主键对象
     */
    Object createKey(DBColumn column, DBRecord record);

    /**
     * 插入记录。
     *
     * @param data 记录数据
     * @param key  主键对象，可为 null
     */
    void insert(DBRecordData data, Object key);

    /**
     * 按主键更新记录。
     *
     * @param data 变更数据
     * @param key  主键对象
     */
    void update(DBRecordData data, Object key);

    /**
     * 无主键时按原始数据更新记录。
     *
     * @param data     变更数据
     * @param original 原始数据
     */
    void updateByOriginal(DBRecordData data, DBRecordData original);

    /**
     * 按主键回查记录。
     *
     * @param key 主键对象
     * @return 记录
     */
    DBRecord select(Object key);

    /**
     * 删除记录。
     *
     * @param data 原始数据
     * @param key  主键对象，可为 null
     * @return 影响行数
     */
    long delete(DBRecordData data, Object key);

    /**
     * 打开过滤条件弹窗。
     *
     * @param owner    触发节点
     * @param filters  当前过滤条件
     * @param onSubmit 提交回调
     */
    void openFilter(Node owner, List<DBRecordFilter> filters, Consumer<List<DBRecordFilter>> onSubmit);

    /**
     * 显示字段说明。
     *
     * @param column 字段
     */
    void showColumnInfo(DBColumn column);

    /**
     * 打开数据导入页。
     */
    void importData();

    /**
     * 打开数据导出页。
     */
    void exportData();
}
