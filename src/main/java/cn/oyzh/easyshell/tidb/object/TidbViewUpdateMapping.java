package cn.oyzh.easyshell.tidb.object;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * TiDB 简单视图到基表的更新映射。
 * <p>
 * TiDB 服务端将视图的 IS_UPDATABLE 始终报告为 NO，且不支持直接对视图执行
 * INSERT/UPDATE/DELETE。对于单表、纯字段投影的简单视图，记录编辑需要写入
 * 对应基表；本类保存视图字段到基表字段的映射，以及只读虚拟字段的表达式。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class TidbViewUpdateMapping {

    /**
     * 基表名称
     */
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
     * 构造 TiDB 视图更新映射。
     *
     * @param tableName      基表名
     * @param columns        视图字段到基表字段的映射
     * @param virtualColumns 虚拟字段到表达式的映射
     */
    public TidbViewUpdateMapping(String tableName, Map<String, String> columns,
                                 Map<String, String> virtualColumns) {
        this.tableName = tableName;
        this.columns = Map.copyOf(new LinkedHashMap<>(columns));
        this.virtualColumns = Map.copyOf(new LinkedHashMap<>(virtualColumns));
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
     * 获取虚拟字段到表达式的映射。
     *
     * @return 映射
     */
    public Map<String, String> getVirtualColumns() {
        return virtualColumns;
    }

    /**
     * 判断字段是否为虚拟字段。
     *
     * @param viewColumn 视图字段
     * @return 是否虚拟字段
     */
    public boolean isVirtualColumn(String viewColumn) {
        if (StringUtil.isBlank(viewColumn)) {
            return false;
        }
        return this.virtualColumns.keySet().stream()
                .anyMatch(item -> StringUtil.equalsIgnoreCase(item, viewColumn));
    }

    /**
     * 获取虚拟字段表达式。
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
     * @return 基表字段名；虚拟字段返回 null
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
     * <p>
     * 表达式列和基表生成列在视图中都只读，同时标记为生成列并记录表达式，
     * 记录编辑页据此把该列渲染为只读，并在写入基表时跳过。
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
                if (column instanceof TidbColumn tidbColumn
                        && StringUtil.isBlank(tidbColumn.getGeneratedStorage())) {
                    tidbColumn.setGeneratedStorage("VIRTUAL");
                }
            }
        }
    }
}