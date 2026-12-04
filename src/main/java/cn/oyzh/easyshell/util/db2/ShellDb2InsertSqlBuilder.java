package cn.oyzh.easyshell.util.db2;

import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Db2插入SQL构建器
 *
 * @author oyzh
 * @since 2026-11-25
 */
public final class ShellDb2InsertSqlBuilder {

    /**
     * 构造方法
     */
    private ShellDb2InsertSqlBuilder() {
    }

    /**
     * 构建插入SQL
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 包含字段
     * @return 插入SQL
     */
    public static String build(DBColumns<Db2Column> columns, Map<String, Object> record, boolean includeFields) {
        List<Db2Column> columnList = columns.sortOfPosition().stream()
                .filter(Db2Column::isDmlWritable)
                .toList();
        Map<Db2Column, Object> values = new LinkedHashMap<>();
        for (Db2Column column : columnList) {
            Object value = ShellDb2DataUtil.valueStandardization(record.get(column.getName()));
            values.put(column, value);
        }
        return buildSimple(columns.tableName(), columnList, values, includeFields);
    }

    /**
     * 构建普通插入SQL
     *
     * @param tableName     表名称
     * @param columns       字段列表
     * @param values        字段值
     * @param includeFields 包含字段
     * @return 插入SQL
     */
    private static String buildSimple(String tableName, List<Db2Column> columns,
                                      Map<Db2Column, Object> values, boolean includeFields) {
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(DBUtil.wrap(tableName, DBDialect.DB2));
        appendColumns(sql, columns, includeFields);
        sql.append(" VALUES (");
        for (Db2Column column : columns) {
            sql.append(ShellDb2DataUtil.parameterizedForSql(column, values.get(column))).append(", ");
        }
        sql.setLength(sql.length() - 2);
        return sql.append(");").toString();
    }

    /**
     * 追加字段列表
     *
     * @param sql            SQL
     * @param columns        字段列表
     * @param includeFields  包含字段
     */
    private static void appendColumns(StringBuilder sql, List<Db2Column> columns, boolean includeFields) {
        if (!includeFields) {
            return;
        }
        sql.append(" (");
        for (Db2Column column : columns) {
            sql.append(DBUtil.wrap(column.getName(), DBDialect.DB2)).append(", ");
        }
        sql.setLength(sql.length() - 2);
        sql.append(")");
    }

}
