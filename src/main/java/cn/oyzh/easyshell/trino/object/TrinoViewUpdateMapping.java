package cn.oyzh.easyshell.trino.object;

import cn.oyzh.common.util.StringUtil;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Trino 简单视图到基表的更新映射。
 * <p>
 * Trino 视图不能直接作为 INSERT 目标（服务端报 A view cannot be used as target table for LOAD or INSERT），
 * 单表纯字段投影的简单视图需要把记录追加写入对应基表；本类保存视图字段到基表字段的映射。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class TrinoViewUpdateMapping {

    /**
     * 基表名称
     */
    private final String tableName;

    /**
     * 视图字段名 -> 基表字段名
     */
    private final Map<String, String> columns;

    /**
     * 构造 Trino 视图更新映射。
     *
     * @param tableName 基表名
     * @param columns   视图字段到基表字段的映射
     */
    public TrinoViewUpdateMapping(String tableName, Map<String, String> columns) {
        this.tableName = tableName;
        this.columns = Map.copyOf(new LinkedHashMap<>(columns));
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
     * 获取视图字段对应的基表字段。
     *
     * @param viewColumn 视图字段
     * @return 基表字段名；不存在返回 null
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
}
