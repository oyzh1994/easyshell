package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Hsqldb 简单视图到基表的更新映射。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public final class HsqldbViewUpdateMapping {

    private final String tableName;

    /**
     * 视图字段名 -> 基表字段名
     */
    private final Map<String, String> columns;

    /**
     * 视图虚拟字段名 -> 表达式
     */
    private final Map<String, String> virtualColumns;

    /**
     * 构造HsqldbViewUpdateMapping实例
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param virtualColumns virtualColumns
     */
    public HsqldbViewUpdateMapping(String tableName, Map<String, String> columns,
                               Map<String, String> virtualColumns) {
        this.tableName = tableName;
        this.columns = Map.copyOf(new LinkedHashMap<>(columns));
        this.virtualColumns = Map.copyOf(new LinkedHashMap<>(virtualColumns));
    }

    /**
     * 获取表名称
     *
     * @return 获取到的表名称
     */
    public String getTableName() {
        return tableName;
    }

    /**
     * 获取Columns
     *
     * @return 获取到的Columns
     */
    public Map<String, String> getColumns() {
        return columns;
    }

    /**
     * 获取VirtualColumns
     *
     * @return 获取到的VirtualColumns
     */
    public Map<String, String> getVirtualColumns() {
        return virtualColumns;
    }

    /**
     * 判断是否为Virtual列
     *
     * @param viewColumn 视图列
     * @return 是否满足条件
     */
    public boolean isVirtualColumn(String viewColumn) {
        return this.virtualColumns.keySet().stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, viewColumn));
    }

    /**
     * 获取virtualExpression
     *
     * @param viewColumn 视图列
     * @return 结果字符串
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
     * 获取来源列
     *
     * @param viewColumn 视图列
     * @return 结果字符串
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
     * 把虚拟字段信息写入视图字段。
     *
     * <p>虚拟字段由基表生成列计算，视图侧不可写，因此同时标记为生成列并记录表达式，
     * 记录编辑页据此把该列渲染为只读。</p>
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
            }
        }
    }
}
