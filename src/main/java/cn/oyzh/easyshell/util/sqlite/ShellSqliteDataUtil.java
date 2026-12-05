package cn.oyzh.easyshell.util.sqlite;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.sqlite.record.SQLiteRecord;
import cn.oyzh.easyshell.sqlite.record.SQLiteRecordPrimaryKey;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.generator.record.SQLiteRecordSqlGenerator;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQLite 数据值和 DML 转换工具。
 *
 * @since 2026-11-03
 */
public final class ShellSqliteDataUtil {

    /**
     * 构造ShellSqliteDataUtil实例
     */
    private ShellSqliteDataUtil() {
    }

    /**
     * 转换为插入sql
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static String toInsertSql(DBColumns<SQLiteColumn> columns, SQLiteRecord record, boolean includeFields) {
        List<String> sqlList = toInsertSql(columns, List.of(record), includeFields);
        return CollectionUtil.getFirst(sqlList);
    }

    /**
     * 转换为插入sql
     *
     * @param columns 字段列表
     * @param records 记录
     * @return 插入sql
     */
    public static List<String> toInsertSql(DBColumns<SQLiteColumn> columns, List<SQLiteRecord> records) {
        return toInsertSql(columns, records, false);
    }

    /**
     * 转换为插入sql
     *
     * @param columns       字段列表
     * @param records       记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static List<String> toInsertSql(DBColumns<SQLiteColumn> columns, List<SQLiteRecord> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        String tableName = columns.tableName();
        List<SQLiteColumn> columnList = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        final String sqlBase = "INSERT INTO " + DBUtil.wrap(tableName, DBDialect.SQLITE);
        for (SQLiteRecord record : records) {
            StringBuilder sql = new StringBuilder(sqlBase);
            if (columnList.isEmpty()) {
                sql.append(" DEFAULT VALUES;");
                list.add(sql.toString());
                continue;
            }
            if (includeFields) {
                sql.append(" (");
                for (SQLiteColumn column : columnList) {
                    sql.append(DBUtil.wrap(column.getName(), DBDialect.SQLITE)).append(", ");
                }
                if (sql.toString().endsWith(", ")) {
                    sql.delete(sql.length() - 2, sql.length());
                }
                sql.append(")");
            }
            sql.append(" VALUES (");
            for (SQLiteColumn column : columnList) {
                Object value = normalizeValue(column, record.getValue(column.getName()));
                sql.append(SQLiteGeneratorUtil.literal(value)).append(", ");
            }
            if (sql.toString().endsWith(", ")) {
                sql.delete(sql.length() - 2, sql.length());
            }
            sql.append(");");
            list.add(sql.toString());
        }
        return list;
    }

    /**
     * 转换为修改sql
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 修改sql
     */
    public static String toUpdateSql(DBColumns<SQLiteColumn> columns, SQLiteRecord record) {
        SQLiteRecordPrimaryKey primaryKey = ShellSqliteUtil.initPrimaryKey(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder();
        builder.append("UPDATE ")
                .append(DBUtil.wrap(tableName, DBDialect.SQLITE))
                .append(" SET ");
        boolean doSet = false;
        for (SQLiteColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (primaryKey != null && column == primaryKey.getColumn()) {
                continue;
            }
            Object value = normalizeValue(column, record.getValue(column.getName()));
            builder.append(DBUtil.wrap(column.getName(), DBDialect.SQLITE));
            builder.append(" = ");
            builder.append(SQLiteGeneratorUtil.literal(value));
            builder.append(", ");
            doSet = true;
        }
        if (doSet) {
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append(" WHERE ");
        if (primaryKey == null) {
            boolean first = true;
            for (SQLiteColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                Object value = normalizeValue(column, record.getValue(column.getName()));
                builder.append(DBUtil.wrap(column.getName(), DBDialect.SQLITE));
                builder.append(value == null ? " IS NULL" : " = " + SQLiteGeneratorUtil.literal(value));
            }
        } else {
            Object value = normalizeValue(primaryKey.getColumn(), primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.SQLITE));
            builder.append(value == null ? " IS NULL" : " = " + SQLiteGeneratorUtil.literal(value));
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 转换为插入SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param records 参数
     * @return 结果字符串
     */
    public static List<String> toInsertSql(String tableName, List<SQLiteColumn> columns,
                                           List<Map<String, Object>> records) {
        if (columns == null || columns.isEmpty()) {
            throw new IllegalArgumentException("SQLite insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("SQLite insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        for (Map<String, Object> record : records) {
            List<String> insertColumns = insertColumns(columns, record);
            if (insertColumns.isEmpty()) {
                sqlList.add("INSERT INTO " + SQLiteGeneratorUtil.quote(tableName) + " DEFAULT VALUES;");
            } else {
                sqlList.add(SQLiteRecordSqlGenerator.insert(tableName, insertColumns,
                        normalize(columns, record)));
            }
        }
        return sqlList;
    }

    /**
     * 转换为更新SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param record 记录
     * @param primaryKey primary键
     * @return 结果字符串
     */
    public static String toUpdateSql(String tableName, List<SQLiteColumn> columns,
                                     Map<String, Object> record, Map<String, Object> primaryKey) {
        if (columns == null || columns.isEmpty()) {
            throw new IllegalArgumentException("SQLite update columns are empty");
        }
        if (record == null) {
            throw new IllegalArgumentException("SQLite update record is null");
        }
        if (primaryKey == null || primaryKey.isEmpty()) {
            throw new IllegalArgumentException("SQLite update primary key is empty");
        }
        List<String> assignments = new ArrayList<>();
        Map<String, Object> values = normalize(columns, record);
        for (SQLiteColumn column : columns) {
            if (!column.isGenerated() && !primaryKey.containsKey(column.getName())) {
                assignments.add(SQLiteGeneratorUtil.quote(column.getName()) + " = "
                        + SQLiteGeneratorUtil.literal(values.get(column.getName())));
            }
        }
        List<String> conditions = new ArrayList<>();
        for (Map.Entry<String, Object> entry : primaryKey.entrySet()) {
            conditions.add(SQLiteGeneratorUtil.quote(entry.getKey()) + " = "
                    + SQLiteGeneratorUtil.literal(entry.getValue()));
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("SQLite update has no writable columns");
        }
        return "UPDATE " + SQLiteGeneratorUtil.quote(tableName) + " SET "
                + String.join(", ", assignments) + " WHERE " + String.join(" AND ", conditions) + ";";
    }

    /**
     * 转换为更新SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param record 记录
     * @param original 原始值
     * @param keyColumns 键Columns
     * @return 结果字符串
     */
    public static String toUpdateSql(String tableName, List<SQLiteColumn> columns,
                                     Map<String, Object> record, Map<String, Object> original,
                                     List<String> keyColumns) {
        Map<String, Object> values = normalize(columns, record);
        List<String> assignments = new ArrayList<>();
        for (SQLiteColumn column : columns) {
            boolean keyUnchanged = keyColumns != null && keyColumns.contains(column.getName())
                    && java.util.Objects.equals(values.get(column.getName()), original.get(column.getName()));
            if (!column.isGenerated() && !keyUnchanged && values.containsKey(column.getName())) {
                assignments.add(SQLiteGeneratorUtil.quote(column.getName()) + " = "
                        + SQLiteGeneratorUtil.literal(values.get(column.getName())));
            }
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("SQLite update has no writable columns");
        }
        return "UPDATE " + SQLiteGeneratorUtil.quote(tableName) + " SET "
                + String.join(", ", assignments) + whereSql(columns, original, keyColumns) + ";";
    }

    /**
     * 转换为删除SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param original 原始值
     * @param keyColumns 键Columns
     * @return 结果字符串
     */
    public static String toDeleteSql(String tableName, List<SQLiteColumn> columns,
                                     Map<String, Object> original, List<String> keyColumns) {
        return "DELETE FROM " + SQLiteGeneratorUtil.quote(tableName)
                + whereSql(columns, original, keyColumns) + ";";
    }

    /**
     * 获取whereSQL
     *
     * @param columns 参数
     * @param original 原始值
     * @param keyColumns 键Columns
     * @return 结果字符串
     */
    private static String whereSql(List<SQLiteColumn> columns, Map<String, Object> original,
                                   List<String> keyColumns) {
        List<String> conditions = new ArrayList<>();
        boolean useKeys = keyColumns != null && !keyColumns.isEmpty();
        for (SQLiteColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (useKeys && !keyColumns.contains(column.getName())) {
                continue;
            }
            Object value = original.get(column.getName());
            conditions.add(SQLiteGeneratorUtil.quote(column.getName())
                    + (value == null ? " IS NULL" : " = " + SQLiteGeneratorUtil.literal(value)));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("SQLite record condition is empty");
        }
        return " WHERE " + String.join(" AND ", conditions);
    }

    /**
     * 规范化
     *
     * @param columns 参数
     * @param record 记录
     * @return 结果字符串
     */
    public static Map<String, Object> normalize(List<SQLiteColumn> columns, Map<String, Object> record) {
        Map<String, Object> values = new HashMap<>(record);
        for (SQLiteColumn column : columns) {
            if (column.isGenerated()) {
                values.remove(column.getName());
                continue;
            }
            if (values.containsKey(column.getName())) {
                values.put(column.getName(), normalizeValue(column, values.get(column.getName())));
            }
        }
        return values;
    }

    /**
     * 规范化值
     *
     * @param column 列
     * @param value 值
     * @return 处理结果
     */
    private static Object normalizeValue(SQLiteColumn column, Object value) {
        value = valueStandardization(column, value);
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof CharSequence text && text.isEmpty()) {
            return "";
        }
        value = DBUtil.unwrapData(value, DBDialect.SQLITE);
        if (value == null) {
            return null;
        }
        if (ShellSqliteColumnUtil.isBlobType(column.getType())
                && value instanceof CharSequence text) {
            byte[] bytes = parseBlobLiteral(text.toString());
            if (bytes != null) {
                return bytes;
            }
        }
        String text = String.valueOf(value);
        if (text.isEmpty()) {
            return "";
        }
        if (ShellSqliteColumnUtil.isIntegerType(column.getType())) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellSqliteColumnUtil.isFloatingType(column.getType())) {
            try {
                return Double.parseDouble(text.trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellSqliteColumnUtil.isDecimalType(column.getType())) {
            try {
                return new BigDecimal(text.trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        return value;
    }

    /**
     * 解析BlobLiteral
     *
     * @param value 值
     * @return 结果集合
     */
    private static byte[] parseBlobLiteral(String value) {
        String text = value.trim();
        String hex = null;
        if (text.length() >= 3
                && (text.startsWith("X'") || text.startsWith("x'"))
                && text.endsWith("'")) {
            hex = text.substring(2, text.length() - 1);
        } else if (text.length() > 2
                && (text.startsWith("0x") || text.startsWith("0X"))) {
            hex = text.substring(2);
        }
        if (hex == null || (hex.length() & 1) != 0
                || !hex.matches("[0-9a-fA-F]*")) {
            return null;
        }
        try {
            return HexFormat.of().parseHex(hex);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /**
     * 格式化值
     *
     * @param value 值
     * @param column 列
     * @return 结果字符串
     */
    public static String formatValue(Object value, SQLiteColumn column) {
        value = valueStandardization(column, value);
        if (value == null) {
            return null;
        }
        if (ShellSqliteColumnUtil.isBlobType(column == null ? null : column.getType()) && value instanceof byte[] bytes) {
            return SQLiteGeneratorUtil.literal(bytes);
        }
        return String.valueOf(value);
    }

    /**
     * 值规整化
     *
     * @param column 字段
     * @param value  值
     * @return 规整后的值
     */
    public static Object valueStandardization(SQLiteColumn column, Object value) {
        return valueStandardization(value);
    }

    /**
     * 值规整化，处理SQLite JDBC返回的LOB、XML等标准JDBC扩展类型。
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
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
        if (value instanceof Array || value instanceof Struct || value instanceof Ref || value instanceof RowId) {
            return value.toString();
        }
        return value;
    }

    /**
     * 插入Columns
     *
     * @param columns 参数
     * @param record 记录
     * @return 结果字符串
     */
    private static List<String> insertColumns(List<SQLiteColumn> columns, Map<String, Object> record) {
        return columns.stream()
                .filter(column -> !column.isGenerated())
                .filter(column -> record != null && record.containsKey(column.getName()))
                .map(SQLiteColumn::getName)
                .toList();
    }
}
