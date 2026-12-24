package cn.oyzh.easyshell.util.duckdb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecord;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecordPrimaryKey;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * DuckDB 数据值规整与 DML 生成工具。
 * <p>
 * 标识符按 Duckdb 反引号规则包装，字面量统一单引号转义。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public final class ShellDuckdbDataUtil {

    /**
     * 构造ShellDuckdbDataUtil实例
     */
    private ShellDuckdbDataUtil() {
    }

    /**
     * 值规整化，处理 JDBC 返回的 LOB、XML 等扩展类型。
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        value = lobStandardization(value);
        if (value instanceof Array || value instanceof Struct || value instanceof Ref || value instanceof RowId) {
            return value.toString();
        }
        return value;
    }

    /**
     * 转换 LOB/XML 类型，但保留数组、结构等复合对象，供 SQL 字面量生成递归处理。
     *
     * @param value JDBC 值
     * @return 转换后的值
     */
    public static Object lobStandardization(Object value) {
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof Clob clob) {
            try {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof Blob blob) {
            try {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof SQLXML sqlXml) {
            try {
                return sqlXml.getString();
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        return value;
    }

    /**
     * 格式化值
     *
     * @param value  值
     * @param column 列
     * @return 结果字符串
     */
    public static String formatValue(Object value, DBColumn column) {
        value = valueStandardization(value);
        if (value == null) {
            return null;
        }
        if (value instanceof byte[] bytes) {
            return HexFormat.of().formatHex(bytes);
        }
        return String.valueOf(value);
    }

    /**
     * 生成 SQL 字面量
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String literal(Object value) {
        value = valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        return DBUtil.wrapString(String.valueOf(value), DBDialect.DUCKDB);
    }

    /**
     * 转换为插入 SQL
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 是否包含字段名
     * @return 插入 SQL
     */
    public static String toInsertSql(DBColumns<DBColumn> columns, DuckdbRecord record, boolean includeFields) {
        if (columns == null || record == null) {
            return null;
        }
        String tableName = columns.tableName();
        List<DBColumn> columnList = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(DBUtil.wrap(tableName, DBDialect.DUCKDB));
        if (columnList.isEmpty()) {
            sql.append(" DEFAULT VALUES;");
            return sql.toString();
        }
        if (includeFields) {
            sql.append(" (");
            for (DBColumn column : columnList) {
                sql.append(DBUtil.wrap(column.getName(), DBDialect.DUCKDB)).append(", ");
            }
            sql.delete(sql.length() - 2, sql.length());
            sql.append(")");
        }
        sql.append(" VALUES (");
        for (DBColumn column : columnList) {
            Object value = valueStandardization(record.getValue(column.getName()));
            sql.append(literal(value)).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length());
        sql.append(");");
        return sql.toString();
    }

    /**
     * 转换为修改 SQL
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 修改 SQL
     */
    public static String toUpdateSql(DBColumns<DBColumn> columns, DuckdbRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        DuckdbRecordPrimaryKey primaryKey = DuckdbRecordPrimaryKeyUtil.init(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder("UPDATE ")
                .append(DBUtil.wrap(tableName, DBDialect.DUCKDB))
                .append(" SET ");
        boolean doSet = false;
        for (DBColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (primaryKey != null && primaryKey.getColumn() == column) {
                continue;
            }
            Object value = valueStandardization(record.getValue(column.getName()));
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DUCKDB))
                    .append(" = ")
                    .append(literal(value))
                    .append(", ");
            doSet = true;
        }
        if (doSet) {
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append(" WHERE ");
        if (primaryKey == null) {
            boolean first = true;
            for (DBColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                Object value = valueStandardization(record.getValue(column.getName()));
                builder.append(DBUtil.wrap(column.getName(), DBDialect.DUCKDB))
                        .append(value == null ? " IS NULL" : " = " + literal(value));
            }
        } else {
            Object value = valueStandardization(primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DUCKDB))
                    .append(value == null ? " IS NULL" : " = " + literal(value));
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 转换为删除 SQL
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 删除 SQL
     */
    public static String toDeleteSql(DBColumns<DBColumn> columns, DuckdbRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        DuckdbRecordPrimaryKey primaryKey = DuckdbRecordPrimaryKeyUtil.init(columns, record);
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(DBUtil.wrap(columns.tableName(), DBDialect.DUCKDB))
                .append(" WHERE ");
        if (primaryKey != null) {
            Object value = valueStandardization(primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DUCKDB))
                    .append(value == null ? " IS NULL" : " = " + literal(value));
        } else {
            boolean first = true;
            for (DBColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                Object value = valueStandardization(record.getValue(column.getName()));
                builder.append(DBUtil.wrap(column.getName(), DBDialect.DUCKDB))
                        .append(value == null ? " IS NULL" : " = " + literal(value));
            }
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 主键推导工具（避免与本类循环依赖单独收纳）。
     */
    private static final class DuckdbRecordPrimaryKeyUtil {

        /**
         * 推导主键
         *
         * @param columns 字段列表
         * @param record  记录
         * @return 主键
         */
        private static DuckdbRecordPrimaryKey init(DBColumns<DBColumn> columns, DuckdbRecord record) {
            if (columns == null || record == null) {
                return null;
            }
            DBColumn pk = null;
            for (DBColumn column : columns) {
                if (column.isPrimaryKey()) {
                    pk = column;
                    break;
                }
            }
            if (pk == null) {
                return null;
            }
            DuckdbRecordPrimaryKey key = new DuckdbRecordPrimaryKey();
            key.init(pk, record);
            return key;
        }
    }

    /**
     * 规整值列表
     *
     * @param values 值列表
     * @return 是否为空
     */
    public static boolean isEmpty(List<?> values) {
        return CollectionUtil.isEmpty(values);
    }

    /**
     * 字符串列表转数组
     *
     * @param values 字符串
     * @return 数组
     */
    public static List<String> asList(String... values) {
        List<String> list = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                list.add(value);
            }
        }
        return list;
    }
}
