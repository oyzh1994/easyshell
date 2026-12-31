package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * CrateDB 简单视图到基表的更新映射。
 * <p>
 * CrateDB 视图本身不支持 INSERT/UPDATE/DELETE（服务端报
 * OperationOnInaccessibleRelationException），单表纯字段投影的简单视图
 * 需要把记录编辑写入对应基表；本类保存视图字段到基表字段的映射、
 * 只读虚拟字段（表达式列与基表生成列）以及视图主键对应的基表主键。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class CrateDBViewUpdateMapping {

    /**
     * 基表名称
     */
    private final String tableName;

    /**
     * 视图字段名 -> 基表字段名
     */
    private final Map<String, String> columns;

    /**
     * 视图只读字段名 -> 表达式
     */
    private final Map<String, String> virtualColumns;

    /**
     * 基表主键字段名
     */
    private final String primaryKeyColumn;

    /**
     * 构造 CrateDB 视图更新映射。
     *
     * @param tableName        基表名
     * @param columns          视图字段到基表字段的映射
     * @param virtualColumns   只读字段到表达式的映射
     * @param primaryKeyColumn 基表主键字段名
     */
    public CrateDBViewUpdateMapping(String tableName, Map<String, String> columns,
                                    Map<String, String> virtualColumns, String primaryKeyColumn) {
        this.tableName = tableName;
        this.columns = Map.copyOf(new LinkedHashMap<>(columns));
        this.virtualColumns = Map.copyOf(new LinkedHashMap<>(virtualColumns));
        this.primaryKeyColumn = primaryKeyColumn;
    }

    /**
     * 获取基表名称。
     *
     * @return 基表名
     */
    public String getTableName() {
        return tableName;
    }

    /**
     * 获取视图字段到基表字段的映射。
     *
     * @return 映射
     */
    public Map<String, String> getColumns() {
        return columns;
    }

    /**
     * 获取只读字段到表达式的映射。
     *
     * @return 映射
     */
    public Map<String, String> getVirtualColumns() {
        return virtualColumns;
    }

    /**
     * 获取基表主键字段名。
     *
     * @return 基表主键字段名
     */
    public String getPrimaryKeyColumn() {
        return primaryKeyColumn;
    }

    /**
     * 判断字段是否为只读字段。
     *
     * @param viewColumn 视图字段
     * @return 是否只读字段
     */
    public boolean isVirtualColumn(String viewColumn) {
        if (StringUtil.isBlank(viewColumn)) {
            return false;
        }
        return this.virtualColumns.keySet().stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, viewColumn));
    }

    /**
     * 获取只读字段表达式。
     *
     * @param viewColumn 视图字段
     * @return 表达式
     */
    public String virtualExpression(String viewColumn) {
        if (StringUtil.isBlank(viewColumn)) {
            return null;
        }
        for (Map.Entry<String, String> entry : this.virtualColumns.entrySet()) {
            if (StringUtil.equalsIgnoreCase(entry.getKey(), viewColumn)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 获取视图字段对应的基表字段。
     *
     * @param viewColumn 视图字段
     * @return 基表字段名；只读字段返回 null
     */
    public String sourceColumn(String viewColumn) {
        if (StringUtil.isBlank(viewColumn)) {
            return null;
        }
        for (Map.Entry<String, String> entry : this.columns.entrySet()) {
            if (StringUtil.equalsIgnoreCase(entry.getKey(), viewColumn)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 把只读字段信息与主键标记写入视图字段。
     * <p>
     * 表达式列和基表生成列在视图中都只读，同时标记为生成列并记录表达式，
     * 记录编辑页据此把该列渲染为只读，并在写入基表时跳过；映射到基表主键
     * 的视图字段补回主键标记，记录编辑页才能精确定位并显示保存入口。
     *
     * @param columns 视图字段
     */
    public void applyTo(DBColumns<?> columns) {
        if (CollectionUtil.isEmpty(columns)) {
            return;
        }
        for (DBColumn column : columns) {
            if (this.isVirtualColumn(column.getName())) {
                column.setGenerated(true);
                column.setGeneratedExpression(this.virtualExpression(column.getName()));
            } else if (StringUtil.isNotBlank(this.primaryKeyColumn)
                    && StringUtil.equalsIgnoreCase(this.sourceColumn(column.getName()), this.primaryKeyColumn)) {
                column.setPrimaryKey(true);
            }
        }
    }
}
