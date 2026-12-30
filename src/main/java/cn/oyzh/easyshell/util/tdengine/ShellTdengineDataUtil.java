package cn.oyzh.easyshell.util.tdengine;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.editor.incubator.control.JsonTextFiled;

import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * TDengine 数据值规整与 DML 生成工具。
 * <p>
 * TDengine 标识符使用反引号，字符串使用单引号；TDengine 不支持 UPDATE，
 * 记录写入通过 INSERT 完成（同一时间戳写入即覆盖），删除需要带主键时间条件。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellTdengineDataUtil {

    private ShellTdengineDataUtil() {
    }

    /**
     * 规整值
     *
     * @param value 原始值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        value = lobStandardization(value);
        if (value instanceof java.sql.Array array) {
            try {
                return array.getArray();
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        return value;
    }

    /**
     * 规整值
     *
     * @param column 列
     * @param value  原始值
     * @return 规整后的值
     */
    public static Object valueStandardization(DBColumn column, Object value) {
        Object normalized = valueStandardization(value);
        if (normalized instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        return normalized;
    }

    /**
     * 大字段规整
     *
     * @param value 原始值
     * @return 规整后的值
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
     * 格式化值用于显示或 SQL
     *
     * @param value  值
     * @param column 列
     * @return 格式化的文本
     */
    public static String formatValue(Object value, DBColumn column) {
        Object normalized = valueStandardization(value);
        if (column != null && column.supportJson() && normalized != null) {
            return JsonTextFiled.format(normalized);
        }
        if (normalized == null) {
            return "NULL";
        }
        if (normalized instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        return String.valueOf(normalized);
    }

    /**
     * 值字面量
     *
     * @param value 值
     * @return SQL 字面量
     */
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
            return DBUtil.wrapString(new String(bytes, StandardCharsets.UTF_8), DBDialect.TDENGINE);
        }
        if (value instanceof Date date) {
            return DBUtil.wrapString(date.toString(), DBDialect.TDENGINE);
        }
        if (value instanceof Timestamp timestamp) {
            return DBUtil.wrapString(timestamp.toString(), DBDialect.TDENGINE);
        }
        return DBUtil.wrapString(String.valueOf(value), DBDialect.TDENGINE);
    }

    /**
     * 生成单条 INSERT 语句
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 是否包含字段名
     * @return INSERT 语句
     */
    public static String toInsertSql(DBColumns<? extends DBColumn> columns, TdengineRecord record, boolean includeFields) {
        String values = thisValues(columns, record);
        String tableName = columns.tableName();
        String database = columns.dbName();
        String table = StringUtil.isBlank(database) ? DBUtil.wrap(tableName, DBDialect.TDENGINE)
                : DBUtil.wrap(database, DBDialect.TDENGINE) + "." + DBUtil.wrap(tableName, DBDialect.TDENGINE);
        if (includeFields) {
            List<String> fields = new ArrayList<>();
            for (DBColumn column : columns) {
                if (isInsertable(column)) {
                    fields.add(DBUtil.wrap(column.getName(), DBDialect.TDENGINE));
                }
            }
            return "INSERT INTO " + table + " (" + String.join(", ", fields) + ") VALUES (" + values + ");";
        }
        return "INSERT INTO " + table + " VALUES (" + values + ");";
    }

    /**
     * 生成批量 INSERT 语句
     *
     * @param columns       字段列表
     * @param records       记录列表
     * @return INSERT 语句列表
     */
    public static List<String> toInsertSql(DBColumns<? extends DBColumn> columns, List<? extends TdengineRecord> records) {
        return toInsertSql(columns, records, true);
    }

    /**
     * 生成批量 INSERT 语句
     *
     * @param columns       字段列表
     * @param records       记录列表
     * @param includeFields 是否包含字段名
     * @return INSERT 语句列表
     */
    public static List<String> toInsertSql(DBColumns<? extends DBColumn> columns, List<? extends TdengineRecord> records, boolean includeFields) {
        return toInsertSql(columns, records, includeFields, true);
    }

    /**
     * 生成批量 INSERT 语句
     *
     * @param columns         字段列表
     * @param records         记录列表
     * @param includeFields   是否包含字段名
     * @param includeDatabase 是否包含库名
     * @return INSERT 语句列表
     */
    public static List<String> toInsertSql(DBColumns<? extends DBColumn> columns, List<? extends TdengineRecord> records,
                                           boolean includeFields, boolean includeDatabase) {
        List<String> sqlList = new ArrayList<>();
        if (CollectionUtil.isEmpty(records)) {
            return sqlList;
        }
        String tableName = columns.tableName();
        String database = columns.dbName();
        String table = StringUtil.isBlank(database) || !includeDatabase ? DBUtil.wrap(tableName, DBDialect.TDENGINE)
                : DBUtil.wrap(database, DBDialect.TDENGINE) + "." + DBUtil.wrap(tableName, DBDialect.TDENGINE);
        List<String> fields = new ArrayList<>();
        for (DBColumn column : columns) {
            if (isInsertable(column)) {
                fields.add(DBUtil.wrap(column.getName(), DBDialect.TDENGINE));
            }
        }
        List<String> rows = new ArrayList<>();
        for (TdengineRecord record : records) {
            rows.add("(" + thisValues(columns, record) + ")");
        }
        // TDengine 多行 VALUES 以空格分隔
        String values = String.join(" ", rows);
        if (includeFields) {
            sqlList.add("INSERT INTO " + table + " (" + String.join(", ", fields) + ") VALUES " + values + ";");
        } else {
            sqlList.add("INSERT INTO " + table + " VALUES " + values + ";");
        }
        return sqlList;
    }

    private static String thisValues(DBColumns<? extends DBColumn> columns, TdengineRecord record) {
        List<String> values = new ArrayList<>();
        for (DBColumn column : columns) {
            if (isInsertable(column)) {
                values.add(literal(record.getValues().get(column.getName())));
            }
        }
        return String.join(", ", values);
    }

    private static boolean isInsertable(DBColumn column) {
        if (column == null || column.isDeleted()) {
            return false;
        }
        return !(column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag());
    }

    /**
     * 生成 UPDATE 语句（TDengine 不支持 UPDATE）
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 始终返回 null
     */
    public static String toUpdateSql(DBColumns<? extends DBColumn> columns, TdengineRecord record) {
        String insertSql = toInsertSql(columns, record, true);
        return "-- TDengine does not support UPDATE; insert the record with the same timestamp to overwrite it.\n" + insertSql;
    }

    /**
     * 生成 DELETE 语句
     *
     * @param columns 字段列表
     * @param record  记录
     * @return DELETE 语句
     */
    public static String toDeleteSql(DBColumns<? extends DBColumn> columns, TdengineRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        List<String> conditions = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column != null && column.isPrimaryKey()) {
                conditions.add(DBUtil.wrap(column.getName(), DBDialect.TDENGINE) + " = "
                        + literal(record.getValues().get(column.getName())));
            }
        }
        if (conditions.isEmpty()) {
            for (DBColumn column : columns) {
                if (column != null && column.getType() != null && "TIMESTAMP".equalsIgnoreCase(column.getType())) {
                    conditions.add(DBUtil.wrap(column.getName(), DBDialect.TDENGINE) + " = "
                            + literal(record.getValues().get(column.getName())));
                    break;
                }
            }
        }
        if (conditions.isEmpty()) {
            return null;
        }
        String table = StringUtil.isBlank(columns.dbName())
                ? DBUtil.wrap(columns.tableName(), DBDialect.TDENGINE)
                : DBUtil.wrap(columns.dbName(), DBDialect.TDENGINE) + "." + DBUtil.wrap(columns.tableName(), DBDialect.TDENGINE);
        return "DELETE FROM " + table + " WHERE " + String.join(" AND ", conditions) + ";";
    }

    /**
     * 是否为空
     *
     * @param values 值列表
     * @return 是否为空
     */
    public static boolean isEmpty(List<?> values) {
        return CollectionUtil.isEmpty(values);
    }

    /**
     * 构造列表
     *
     * @param values 值
     * @return 列表
     */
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
