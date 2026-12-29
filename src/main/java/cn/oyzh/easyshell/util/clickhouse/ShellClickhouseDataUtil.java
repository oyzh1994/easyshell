package cn.oyzh.easyshell.util.clickhouse;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.editor.incubator.control.JsonTextFiled;

import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ClickHouse 数据值规整与 DML 生成工具。
 * <p>
 * ClickHouse 标识符使用反引号，字符串使用单引号并转义反斜杠与单引号；数组/元组复合类型按字面量输出。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ShellClickhouseDataUtil {

    private ShellClickhouseDataUtil() {
    }

    public static Object valueStandardization(Object value) {
        value = lobStandardization(value);
        if (value instanceof Struct || value instanceof Ref || value instanceof RowId) {
            return value.toString();
        }
        return normalizeComplexValue(value);
    }

    /**
     * 将 JDBC 数组、Java 原生数组、Map、List 递归规整为可展示和可回写的集合结构。
     * <p>
     * ClickHouse JDBC 的 java.sql.Array 默认 toString 是对象标识（如 com.clickhouse.jdbc.types.Array@...），
     * 不能直接用于单元格展示或 SQL 字面量生成，这里通过 getArray() 展开并释放资源。
     *
     * @param value 原始值
     * @return 规整后的值
     */
    private static Object normalizeComplexValue(Object value) {
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof java.sql.Array array) {
            try {
                return normalizeArray(array.getArray());
            } catch (SQLException ex) {
                throw new ShellException(ex);
            } finally {
                try {
                    array.free();
                } catch (SQLException ignored) {
                }
            }
        }
        if (value.getClass().isArray()) {
            return normalizeArray(value);
        }
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> normalized = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                normalized.put(normalizeComplexValue(entry.getKey()), normalizeComplexValue(entry.getValue()));
            }
            return normalized;
        }
        if (value instanceof List<?> list) {
            List<Object> normalized = new ArrayList<>(list.size());
            for (Object item : list) {
                normalized.add(normalizeComplexValue(item));
            }
            return normalized;
        }
        return value;
    }

    private static List<Object> normalizeArray(Object array) {
        int length = Array.getLength(array);
        List<Object> list = new ArrayList<>(length);
        for (int index = 0; index < length; index++) {
            list.add(normalizeComplexValue(Array.get(array, index)));
        }
        return list;
    }

    public static Object valueStandardization(DBColumn column, Object value) {
        return valueStandardization(value);
    }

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

    public static String formatValue(Object value, DBColumn column) {
        Object normalized = valueStandardization(value);
        if (column != null && (column.supportJson() || column.supportJsonArray())) {
            return JsonTextFiled.format(normalized);
        }
        return literal(normalized);
    }

    public static String literal(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Boolean bool) {
            return bool ? "true" : "false";
        }
        if (value instanceof Number) {
            return value.toString();
        }
        if (value instanceof byte[] bytes) {
            return "unhex('" + HexFormat.of().formatHex(bytes) + "')";
        }
        if (value instanceof Date date) {
            return DBUtil.wrapString(date.toString(), DBDialect.CLICKHOUSE);
        }
        if (value instanceof Timestamp timestamp) {
            return DBUtil.wrapString(timestamp.toString(), DBDialect.CLICKHOUSE);
        }
        if (value instanceof java.sql.Array || value.getClass().isArray()) {
            return literal(normalizeComplexValue(value));
        }
        if (value instanceof List<?> list) {
            List<String> items = new ArrayList<>();
            for (Object item : list) {
                items.add(literal(item));
            }
            return "[" + String.join(", ", items) + "]";
        }
        if (value instanceof Map<?, ?> map) {
            List<String> items = new ArrayList<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                items.add(literal(entry.getKey()) + ", " + literal(entry.getValue()));
            }
            return "map(" + String.join(", ", items) + ")";
        }
        return DBUtil.wrapString(String.valueOf(value), DBDialect.CLICKHOUSE);
    }

    public static String toInsertSql(DBColumns<? extends DBColumn> columns, ClickhouseRecord record, boolean includeFields) {
        String values = thisValues(columns, record);
        String tableName = columns.tableName();
        String database = columns.dbName();
        String table = StringUtil.isBlank(database) ? DBUtil.wrap(tableName, DBDialect.CLICKHOUSE)
                : DBUtil.wrap(database, DBDialect.CLICKHOUSE) + "." + DBUtil.wrap(tableName, DBDialect.CLICKHOUSE);
        if (includeFields) {
            List<String> fields = new ArrayList<>();
            for (DBColumn column : columns) {
                if (column != null && !column.isDeleted()) {
                    fields.add(DBUtil.wrap(column.getName(), DBDialect.CLICKHOUSE));
                }
            }
            return "INSERT INTO " + table + " (" + String.join(", ", fields) + ") VALUES (" + values + ");";
        }
        return "INSERT INTO " + table + " VALUES (" + values + ");";
    }

    public static List<String> toInsertSql(DBColumns<? extends DBColumn> columns, List<? extends ClickhouseRecord> records) {
        return toInsertSql(columns, records, true);
    }

    public static List<String> toInsertSql(DBColumns<? extends DBColumn> columns, List<? extends ClickhouseRecord> records, boolean includeFields) {
        return toInsertSql(columns, records, includeFields, true);
    }

    public static List<String> toInsertSql(DBColumns<? extends DBColumn> columns, List<? extends ClickhouseRecord> records,
                                           boolean includeFields, boolean includeDatabase) {
        List<String> sqlList = new ArrayList<>();
        if (CollectionUtil.isEmpty(records)) {
            return sqlList;
        }
        String tableName = columns.tableName();
        String database = columns.dbName();
        String table = StringUtil.isBlank(database) || !includeDatabase ? DBUtil.wrap(tableName, DBDialect.CLICKHOUSE)
                : DBUtil.wrap(database, DBDialect.CLICKHOUSE) + "." + DBUtil.wrap(tableName, DBDialect.CLICKHOUSE);
        List<String> fields = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column != null && !column.isDeleted()) {
                fields.add(DBUtil.wrap(column.getName(), DBDialect.CLICKHOUSE));
            }
        }
        List<String> rows = new ArrayList<>();
        for (ClickhouseRecord record : records) {
            rows.add("(" + thisValues(columns, record) + ")");
        }
        if (includeFields) {
            sqlList.add("INSERT INTO " + table + " (" + String.join(", ", fields) + ") VALUES "
                    + String.join(", ", rows) + ";");
        } else {
            sqlList.add("INSERT INTO " + table + " VALUES " + String.join(", ", rows) + ";");
        }
        return sqlList;
    }

    private static String thisValues(DBColumns<? extends DBColumn> columns, ClickhouseRecord record) {
        List<String> values = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column != null && !column.isDeleted()) {
                values.add(literal(record.getValues().get(column.getName())));
            }
        }
        return String.join(", ", values);
    }

    public static String toUpdateSql(DBColumns<? extends DBColumn> columns, ClickhouseRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        String table = DBUtil.wrap(columns.tableName(), DBDialect.CLICKHOUSE);
        List<String> sets = new ArrayList<>();

        for (DBColumn column : columns) {
            if (column == null || column.isDeleted() || !column.isChanged() || column.isPrimaryKey()) {
                continue;
            }
            sets.add(DBUtil.wrap(column.getName(), DBDialect.CLICKHOUSE) + " = "
                    + literal(record.getValues().get(column.getName())));
        }
        if (sets.isEmpty()) {
            return null;
        }
        StringBuilder sql = new StringBuilder("ALTER TABLE ").append(table).append(" UPDATE ")
                .append(String.join(", ", sets)).append(" WHERE ");
        List<String> conditions = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column != null && column.isPrimaryKey()) {
                conditions.add(DBUtil.wrap(column.getName(), DBDialect.CLICKHOUSE) + " = "
                        + literal(record.getValues().get(column.getName())));
            }
        }
        if (conditions.isEmpty()) {
            return null;
        }
        return sql.append(String.join(" AND ", conditions)).toString();
    }

    public static String toDeleteSql(DBColumns<? extends DBColumn> columns, ClickhouseRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        String table = DBUtil.wrap(columns.tableName(), DBDialect.CLICKHOUSE);

        List<String> conditions = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column != null && column.isPrimaryKey()) {
                conditions.add(DBUtil.wrap(column.getName(), DBDialect.CLICKHOUSE) + " = "
                        + literal(record.getValues().get(column.getName())));
            }
        }
        if (conditions.isEmpty()) {
            return null;
        }
        return "ALTER TABLE " + table + " DELETE WHERE " + String.join(" AND ", conditions);
    }

    public static boolean isEmpty(List<?> values) {
        return CollectionUtil.isEmpty(values);
    }

    public static List<String> asList(String... values) {
        List<String> list = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                if (value != null) {
                    list.add(value);
                }
            }
        }
        return list;
    }
}
