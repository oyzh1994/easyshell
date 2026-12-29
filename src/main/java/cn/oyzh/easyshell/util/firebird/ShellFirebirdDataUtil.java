package cn.oyzh.easyshell.util.firebird;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.ReflectUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.util.driver.ShellDriverReflectionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBColumnUtil;
import cn.oyzh.fx.db.util.DBDataUtil;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.PreparedStatement;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdDataUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellFirebirdDataUtil() {
    }

    //    /**
    //     * 转义符号
    //     *
    //     * @param str 内容
    //     * @return 转义后的内容
    //     */
    //    public static String escapeQuotes(String str) {
    //        if (str != null && (str.contains("'") ||
    //                str.contains("\"") ||
    //                str.contains("\\") ||
    //                str.contains("\r") ||
    //                str.contains("\n"))) {
    //            StringBuilder sb = new StringBuilder();
    //            for (char c : str.toCharArray()) {
    //                if (c == '\'') {
    //                    //                    sb.append("\\'");
    //                    sb.append(c);
    //                } else if (c == '"') {
    //                    sb.append("\\\"");
    //                } else if (c == '\\') {
    //                    sb.append("\\\\");
    //                } else if (c == '\r') {
    //                    sb.append("\\r");
    //                } else if (c == '\n') {
    //                    sb.append("\\n");
    //                } else {
    //                    sb.append(c);
    //                }
    //            }
    //            return sb.toString();
    //        }
    //        return str;
    //    }

    //    /**
    //     * 参数化，json
    //     *
    //     * @param column 字段
    //     * @param value  值
    //     * @return 参数化后的值
    //     */
    //    public static Object parameterizedForJson(FirebirdColumn column, Object value) {
    //        if (value == null) {
    //            return null;
    //        }
    //        value = valueStandardization(value);
    //        //        if (column.supportGeometry()) {
    //        //            return "ST_GeomFromText('" + value + "')";
    //        //        }
    //        if (column.isDateType()) {
    //            Date date = (Date) value;
    //            return DateHelper.formatDate(date);
    //        }
    //        if (column.supportTimestamp()) {
    //            if (value instanceof LocalDateTime date) {
    //                return DateUtil.format(date, "d/M/yyyy HH:mm:ss");
    //            }
    //            if (value instanceof Date date) {
    //                return DateUtil.format(date, "d/M/yyyy HH:mm:ss");
    //            }
    //        }
    //        if (column.supportJson()) {
    //            return value.toString();
    //        }
    //        if (column.supportBinary()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "X'" + HexUtil.encodeHexStr(bytes, false) + "'";
    //        }
    //        if (column.supportBoolean()) {
    //            if (value instanceof Boolean b) {
    //                return b ? "1" : "0";
    //            }
    //        }
    //        if (column.supportBit()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
    //        }
    //        //        if (column.supportEnum()) {
    //        //            return value.toString();
    //        //        }
    //        if (column.supportString()) {
    //            return TextUtil.escape((String) value);
    //        }
    //        if (column.supportInteger() || column.supportDigits()) {
    //            return value;
    //        }
    //        return value.toString();
    //    }
    //
    //    /**
    //     * 参数化，xml
    //     *
    //     * @param column 字段
    //     * @param value  值
    //     * @return 参数化后的值
    //     */
    //    public static Object parameterizedForXml(FirebirdColumn column, Object value) {
    //        if (value == null) {
    //            return null;
    //        }
    //        value = valueStandardization(value);
    //        //        if (column.supportGeometry()) {
    //        //            return "ST_GeomFromText('" + value + "')";
    //        //        }
    //        if (column.isDateType()) {
    //            Date date = (Date) value;
    //            return DateHelper.formatDate(date);
    //        }
    //        if (column.supportTimestamp()) {
    //            if (value instanceof LocalDateTime date) {
    //                return DateUtil.format(date, "d/M/yyyy HH:mm:ss");
    //            }
    //            if (value instanceof Date date) {
    //                return DateUtil.format(date, "d/M/yyyy HH:mm:ss");
    //            }
    //        }
    //        if (column.supportJson()) {
    //            return value.toString();
    //        }
    //        if (column.supportBinary()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "X'" + HexUtil.encodeHexStr(bytes, false) + "'";
    //        }
    //        if (column.supportBoolean()) {
    //            if (value instanceof Boolean b) {
    //                return b ? "1" : "0";
    //            }
    //        }
    //        if (column.supportBit()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
    //        }
    //        //        if (column.supportEnum()) {
    //        //            return value.toString();
    //        //        }
    //        if (column.supportString()) {
    //            return TextUtil.escape((String) value);
    //        }
    //        if (column.supportInteger() || column.supportDigits()) {
    //            return value;
    //        }
    //        return value.toString();
    //    }
    //
    //    /**
    //     * 参数化，csv
    //     *
    //     * @param column 字段
    //     * @param value  值
    //     * @return 参数化后的值
    //     */
    //    public static Object parameterizedForCsv(FirebirdColumn column, Object value) {
    //        if (value == null) {
    //            return "";
    //        }
    //        value = valueStandardization(value);
    //        //        if (column.supportGeometry()) {
    //        //            return "\"ST_GeomFromText('" + value + "')\"";
    //        //        }
    //        if (column.isDateType()) {
    //            Date date = (Date) value;
    //            return "\"" + DateHelper.formatDate(date) + "\"";
    //        }
    //        if (column.supportTimestamp()) {
    //            if (value instanceof LocalDateTime date) {
    //                return "\"" + DateUtil.format(date, "yyyy-MM-dd HH:mm:ss") + "\"";
    //            }
    //            if (value instanceof Date date) {
    //                return "\"" + DateUtil.format(date, "yyyy-MM-dd HH:mm:ss") + "\"";
    //            }
    //        }
    //        if (column.supportBinary()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "X'" + HexUtil.encodeHexStr(bytes, false) + "'";
    //        }
    //        if (column.supportBoolean()) {
    //            if (value instanceof Boolean b) {
    //                return b ? "1" : "0";
    //            }
    //        }
    //        if (column.supportBit()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "\"b'" + TextUtil.byteToBitStr(bytes) + "'\"";
    //        }
    //        if (column.supportString()) {
    //            return "\"" + TextUtil.escape((String) value) + "\"";
    //        }
    //        return "\"" + value + "\"";
    //    }
    //
    //    /**
    //     * 参数化，sql
    //     *
    //     * @param column 字段
    //     * @param value  值
    //     * @return 参数化后的值
    //     */
    //    public static Object parameterizedForSql(FirebirdColumn column, Object value) {
    //        if (value == null) {
    //            return "NULL";
    //        }
    //        value = valueStandardization(value);
    //        //        if (column.supportGeometry()) {
    //        //            return "ST_GeomFromText('" + value + "')";
    //        //        }
    //        if (column.isDateType()) {
    //            Date date = (Date) value;
    //            return "'" + DateHelper.formatDate(date) + "'";
    //        }
    //        if (column.supportTimestamp()) {
    //            return "'" + value + "'";
    //        }
    //        if (column.supportJson()) {
    //            return "'" + value + "'";
    //        }
    //        if (column.supportBinary()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "NULL";
    //            }
    //            return "X'" + HexUtil.encodeHexStr(bytes, false) + "'";
    //        }
    //        if (column.supportBoolean()) {
    //            if (value instanceof Boolean b) {
    //                return b ? "1" : "0";
    //            }
    //        }
    //        if (column.supportBit()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "NULL";
    //            }
    //            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
    //        }
    //        //        if (column.supportEnum()) {
    //        //            return "'" + value + "'";
    //        //        }
    //        if (column.supportString()) {
    //            String str = TextUtil.escape((String) value);
    //            return "'" + str + "'";
    //        }
    //        return value;
    //    }
    //
    //    /**
    //     * 参数化，html
    //     *
    //     * @param column 字段
    //     * @param value  值
    //     * @return 参数化后的值
    //     */
    //    public static Object parameterizedForHtml(FirebirdColumn column, Object value) {
    //        if (value == null) {
    //            return "";
    //        }
    //        //        if (column.supportGeometry()) {
    //        //            return "ST_GeomFromText('" + value + "')";
    //        //        }
    //        value = valueStandardization(value);
    //        if (column.isDateType()) {
    //            Date date = (Date) value;
    //            return DateHelper.formatDate(date);
    //        }
    //        if (column.supportTimestamp()) {
    //            if (value instanceof LocalDateTime date) {
    //                return DateUtil.format(date, "d/M/yyyy HH:mm:ss");
    //            }
    //            if (value instanceof Date date) {
    //                return DateUtil.format(date, "d/M/yyyy HH:mm:ss");
    //            }
    //        }
    //        if (column.supportJson()) {
    //            return value.toString();
    //        }
    //        if (column.supportBinary()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "X'" + HexUtil.encodeHexStr(bytes, false) + "'";
    //        }
    //        if (column.supportBoolean()) {
    //            if (value instanceof Boolean b) {
    //                return b ? "1" : "0";
    //            }
    //        }
    //        if (column.supportBit()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
    //        }
    //        //        if (column.supportEnum()) {
    //        //            return value.toString();
    //        //        }
    //        if (column.supportString()) {
    //            return TextUtil.escape((String) value);
    //        }
    //        if (column.supportInteger() || column.supportDigits()) {
    //            return value;
    //        }
    //        return value.toString();
    //    }
    //
    //    /**
    //     * 参数化，xls
    //     *
    //     * @param column 字段
    //     * @param value  值
    //     * @return 参数化后的值
    //     */
    //    public static Object parameterizedForXls(FirebirdColumn column, Object value) {
    //        if (value == null) {
    //            return null;
    //        }
    //        //        if (column.supportGeometry()) {
    //        //            return "ST_GeomFromText('" + value + "')";
    //        //        }
    //        value = valueStandardization(value);
    //        if (column.isDateType()) {
    //            if (value instanceof Date date) {
    //                return DateHelper.formatDate(date);
    //            }
    //        }
    //        if (column.supportTimestamp()) {
    //            if (value instanceof LocalDateTime date) {
    //                return DateUtil.format(date, "yyyy/M/dd HH:mm:ss");
    //            }
    //            if (value instanceof Date date) {
    //                return DateUtil.format(date, "yyyy/M/dd HH:mm:ss");
    //            }
    //        }
    //        if (column.supportJson()) {
    //            return value.toString();
    //        }
    //        if (column.supportBinary()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "X'" + HexUtil.encodeHexStr(bytes, false) + "'";
    //        }
    //        if (column.supportBoolean()) {
    //            if (value instanceof Boolean b) {
    //                return b ? "1" : "0";
    //            }
    //        }
    //        if (column.supportBit()) {
    //            byte[] bytes = (byte[]) value;
    //            if (bytes.length == 0) {
    //                return "";
    //            }
    //            return "b'" + TextUtil.byteToBitStr(bytes) + "'";
    //        }
    //        //        if (column.supportEnum()) {
    //        //            return value.toString();
    //        //        }
    //        if (column.supportString()) {
    //            return TextUtil.escape((String) value);
    //        }
    //        return value;
    //    }

    private static final DateTimeFormatter FIREBIRD_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter FIREBIRD_TIME_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("HH:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 4, true)
            .toFormatter(Locale.ROOT);

    private static final DateTimeFormatter FIREBIRD_TIMESTAMP_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 4, true)
            .toFormatter(Locale.ROOT);

    private static final DateTimeFormatter FIREBIRD_TIME_TZ_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("HH:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 4, true)
            .appendLiteral(' ')
            .appendOffset("+HH:MM", "+00:00")
            .toFormatter(Locale.ROOT);

    private static final DateTimeFormatter FIREBIRD_TIMESTAMP_TZ_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 4, true)
            .appendLiteral(' ')
            .appendOffset("+HH:MM", "+00:00")
            .toFormatter(Locale.ROOT);

    /**
     * 根据 Firebird 字段类型生成时间日期字面量；非时间类型返回 null。
     *
     * @param column 字段
     * @param value  值
     * @return 字面量
     */
    private static String temporalLiteral(FirebirdColumn column, Object value) {
        if (column == null || value == null) {
            return null;
        }
        String type = column.getType() == null ? "" : column.getType().trim().toUpperCase(Locale.ROOT);
        if ("DATE".equals(type)) {
            LocalDate date = toLocalDate(value);
            return date == null ? null : "DATE '" + FIREBIRD_DATE_FORMATTER.format(date) + "'";
        }
        if (type.startsWith("TIMESTAMP")) {
            if (type.contains("TIME ZONE")) {
                OffsetDateTime dateTime = toOffsetDateTime(value);
                return dateTime == null ? null : "CAST('" + FIREBIRD_TIMESTAMP_TZ_FORMATTER.format(dateTime)
                        + "' AS TIMESTAMP WITH TIME ZONE)";
            }
            LocalDateTime dateTime = toLocalDateTime(value);
            return dateTime == null ? null : "TIMESTAMP '" + FIREBIRD_TIMESTAMP_FORMATTER.format(dateTime) + "'";
        }
        if (type.startsWith("TIME")) {
            if (type.contains("TIME ZONE")) {
                OffsetTime time = toOffsetTime(value);
                return time == null ? null : "CAST('" + FIREBIRD_TIME_TZ_FORMATTER.format(time)
                        + "' AS TIME WITH TIME ZONE)";
            }
            LocalTime time = toLocalTime(value);
            return time == null ? null : "TIME '" + FIREBIRD_TIME_FORMATTER.format(time) + "'";
        }
        return null;
    }

    /**
     * 转换为插入sql
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static String toInsertSql(DBColumns<FirebirdColumn> columns, FirebirdRecord record, boolean includeFields) {
        List<String> list = toInsertSql(columns, List.of(record), includeFields);
        return CollectionUtil.getFirst(list);
    }

    /**
     * 转换为插入sql
     *
     * @param columns 字段列表
     * @param records 记录
     * @return 插入sql
     */
    public static List<String> toInsertSql(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records) {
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
    public static List<String> toInsertSql(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        String tableName = columns.tableName();
        List<FirebirdColumn> columnList = columns.sortOfPosition();
        boolean includeColumnNames = includeFields
                || columnList.stream().anyMatch(FirebirdColumn::isGenerated);
        final String sqlBase = "INSERT INTO " + DBUtil.wrap(tableName, DBDialect.FIREBIRD);
        for (FirebirdRecord record : records) {
            StringBuilder sql = new StringBuilder(sqlBase);
            if (includeColumnNames) {
                sql.append(" (");
                for (FirebirdColumn dbColumn : columnList) {
                    if (dbColumn.isGenerated()) {
                        continue;
                    }
                    sql.append(DBUtil.wrap(dbColumn.getName(), DBDialect.FIREBIRD)).append(", ");
                }
                if (sql.toString().endsWith(", ")) {
                    sql.delete(sql.length() - 2, sql.length());
                }
                sql.append(")");
            }
            sql.append(" VALUES (");
            for (FirebirdColumn dbColumn : columnList) {
                if (dbColumn.isGenerated()) {
                    continue;
                }
                Object value = record.getValue(dbColumn.getName());
                String complexLiteral = complexLiteral(dbColumn, value);
                if (complexLiteral != null) {
                    sql.append(complexLiteral).append(", ");
                    continue;
                }
                String temporalLiteral = temporalLiteral(dbColumn, value);
                if (temporalLiteral != null) {
                    sql.append(temporalLiteral).append(", ");
                    continue;
                }
                value = valueStandardization(dbColumn, value);
                value = DBDataUtil.parameterizedForSql(dbColumn, value, DBDialect.FIREBIRD);
                sql.append(value).append(", ");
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
    public static String toUpdateSql(DBColumns<FirebirdColumn> columns, FirebirdRecord record) {
        FirebirdRecordPrimaryKey primaryKey = ShellFirebirdUtil.initPrimaryKey(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder();
        builder.append("UPDATE ")
                .append(DBUtil.wrap(tableName, DBDialect.FIREBIRD))
                .append(" SET ");
        boolean doSet = false;
        for (FirebirdColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (primaryKey != null && column == primaryKey.getColumn()) {
                continue;
            }
            Object value = record.getValue(column.getName());
            String complexLiteral = complexLiteral(column, value);
            if (complexLiteral != null) {
                builder.append(DBUtil.wrap(column.getName(), DBDialect.FIREBIRD));
                builder.append(" = ").append(complexLiteral).append(", ");
                doSet = true;
                continue;
            }
            String temporalLiteral = temporalLiteral(column, value);
            if (temporalLiteral != null) {
                builder.append(DBUtil.wrap(column.getName(), DBDialect.FIREBIRD));
                builder.append(" = ").append(temporalLiteral).append(", ");
                doSet = true;
                continue;
            }
            value = valueStandardization(column, value);
            value = DBDataUtil.parameterizedForSql(column, value, DBDialect.FIREBIRD);
            builder.append(DBUtil.wrap(column.getName(), DBDialect.FIREBIRD));
            builder.append(" = ");
            builder.append(value);
            builder.append(", ");
            doSet = true;
        }
        if (doSet) {
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append(" WHERE ");
        if (primaryKey == null) {
            // 参数
            boolean first = true;
            for (FirebirdColumn column : columns) {
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                builder.append(DBUtil.wrap(column.getName(), DBDialect.FIREBIRD));
                builder.append(" = ");
                Object value = record.getValue(column.getName());
                String complexLiteral = complexLiteral(column, value);
                if (complexLiteral != null) {
                    builder.append(complexLiteral);
                    continue;
                }
                value = valueStandardization(column, value);
                value = DBDataUtil.parameterizedForSql(column, value, DBDialect.FIREBIRD);
                builder.append(value);
            }
            // Firebird UPDATE 不支持 LIMIT/RESTRICT 子句，按条件直接更新
        } else {
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.FIREBIRD));
            builder.append(" = ");
            Object value = valueStandardization(primaryKey.getColumn(), primaryKey.getData());
            value = DBDataUtil.parameterizedForSql(primaryKey.getColumn(), value, DBDialect.FIREBIRD);
            builder.append(value);
        }
        builder.append(";");
        return builder.toString();
    }

    //    /**
    //     * 转换为插入json
    //     *
    //     * @param columns 字段列表
    //     * @param records 记录
    //     * @return 插入json
    //     */
    //    public static List<Map<String, Object>> toInsertJson(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records) {
    //        List<Map<String, Object>> list = new ArrayList<>();
    //        List<FirebirdColumn> columnList = columns.sortOfPosition();
    //        for (FirebirdRecord record : records) {
    //            Map<String, Object> object = new HashMap<>();
    //            for (FirebirdColumn dbColumn : columnList) {
    //                Object value = record.getValue(dbColumn.getName());
    //                value = DBDataUtil.parameterizedForJson(dbColumn, value);
    //                object.put(dbColumn.getName(), value);
    //            }
    //            list.add(object);
    //        }
    //        return list;
    //    }

    //    /**
    //     * 转换为插入xml
    //     *
    //     * @param columns 字段列表
    //     * @param records 记录
    //     * @return 插入xml
    //     */
    //    public static List<Map<String, Object>> toInsertXml(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records) {
    //        List<Map<String, Object>> list = new ArrayList<>();
    //        List<FirebirdColumn> columnList = columns.sortOfPosition();
    //        for (FirebirdRecord record : records) {
    //            Map<String, Object> object = new HashMap<>();
    //            for (FirebirdColumn dbColumn : columnList) {
    //                Object value = record.getValue(dbColumn.getName());
    //                value = parameterizedForXml(dbColumn, value);
    //                object.put(dbColumn.getName(), value);
    //            }
    //            list.add(object);
    //        }
    //        return list;
    //    }
    //
    //    /**
    //     * 转换为插入csv
    //     *
    //     * @param columns 字段列表
    //     * @param records 记录
    //     * @return 插入csv
    //     */
    //    public static List<List<Object>> toInsertCsv(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records) {
    //        List<List<Object>> list = new ArrayList<>();
    //        List<FirebirdColumn> columnList = columns.sortOfPosition();
    //        for (FirebirdRecord record : records) {
    //            List<Object> object = new ArrayList<>();
    //            for (FirebirdColumn dbColumn : columnList) {
    //                Object value = record.getValue(dbColumn.getName());
    //                value = parameterizedForCsv(dbColumn, value);
    //                object.add(value);
    //            }
    //            list.add(object);
    //        }
    //        return list;
    //    }
    //
    //    /**
    //     * 转换为插入html
    //     *
    //     * @param columns 字段列表
    //     * @param records 记录
    //     * @return 插入html
    //     */
    //    public static List<List<Object>> toInsertHtml(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records) {
    //        List<List<Object>> list = new ArrayList<>();
    //        List<FirebirdColumn> columnList = columns.sortOfPosition();
    //        for (FirebirdRecord record : records) {
    //            List<Object> object = new ArrayList<>();
    //            for (FirebirdColumn dbColumn : columnList) {
    //                Object value = record.getValue(dbColumn.getName());
    //                value = parameterizedForHtml(dbColumn, value);
    //                object.add(value);
    //            }
    //            list.add(object);
    //        }
    //        return list;
    //    }
    //
    //    /**
    //     * 转换为插入xls
    //     *
    //     * @param columns 字段列表
    //     * @param records 记录
    //     * @return 插入xls
    //     */
    //    public static List<List<Object>> toInsertXls(DBColumns<FirebirdColumn> columns, List<FirebirdRecord> records) {
    //        List<List<Object>> list = new ArrayList<>();
    //        List<FirebirdColumn> columnList = columns.sortOfPosition();
    //        for (FirebirdRecord record : records) {
    //            List<Object> object = new ArrayList<>();
    //            for (FirebirdColumn dbColumn : columnList) {
    //                Object value = record.getValue(dbColumn.getName());
    //                value = parameterizedForXls(dbColumn, value);
    //                object.add(value);
    //            }
    //            list.add(object);
    //        }
    //        return list;
    //    }

    /**
     * 值规整化
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        if (value == null) {
            return null;
        }
        if (ShellDriverReflectionUtil.isType(value,
                "dm.jdbc.driver.DmdbIntervalYM", "dm.jdbc.driver.DmdbIntervalDT")) {
            return value.toString();
        }
        if (ShellDriverReflectionUtil.isType(value, "dm.jdbc.driver.DmdbNumeric")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "toBigDecimal", false);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "dm.jdbc.driver.DmdbBFile")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "getFullName");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (value instanceof RowId) {
            return value.toString();
        }
        if (value instanceof SQLXML sqlXml) {
            try {
                return sqlXml.getString();
            } catch (SQLException ex) {
                return sqlXml;
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "dm.jdbc.driver.DmdbArray")
                && value instanceof Array array) {
            return arrayLiteral(array);
        }
        if (ShellDriverReflectionUtil.isType(value, "dm.jdbc.driver.DmdbStruct")
                && value instanceof Struct struct) {
            return structLiteral(struct);
        }
        if (value instanceof Ref) {
            return value.toString();
        }
        if (value instanceof Clob clob) {
            return readClob(clob);
        }
        if (value instanceof Blob blob) {
            return readBlob(blob);
        }
        if (value instanceof Array || value instanceof Struct) {
            return value.toString();
        }
        return value;
    }

    /**
     * 值规整化
     *
     * @param column 字段
     * @param value  值
     * @return 规整后的值
     */
    public static Object valueStandardization(FirebirdColumn column, Object value) {
        value = valueStandardization(value);
        if (column != null && column.supportBit() && value instanceof Boolean bool) {
            return new byte[]{(byte) (bool ? 1 : 0)};
        }
        return value;
    }

    /**
     * 绑定记录值到预编译语句。
     * <p>
     * 达梦对 {@code RAW/BINARY/VARBINARY} 列不接受长度为 0 的字节数组，
     * {@code setBytes(index, new byte[0])} 会抛「数据类型不匹配」（非空数组不受影响）；
     * 而 SQL 字面量路径 {@code parameterizedForSql} 早已把空 byte[] 归一化为 {@code NULL}。
     * 这里对预编译绑定路径做同样的归一化，避免数据页清空二进制单元格后保存失败，
     * 并保持两条路径的语义一致。
     *
     * @param statement 预编译语句
     * @param val       值
     * @param index     参数下标
     * @throws SQLException 异常
     */
    public static void setVal(PreparedStatement statement, Object val, int index) throws SQLException {
        if (val instanceof byte[] bytes && bytes.length == 0) {
            DBUtil.setVal(statement, null, index);
        } else {
            DBUtil.setVal(statement, val, index);
        }
    }

    /**
     * 按 Firebird 字段类型绑定记录值到预编译语句。
     *
     * @param statement 预编译语句
     * @param column    字段
     * @param val       值
     * @param index     参数下标
     * @throws SQLException 异常
     */
    public static void setVal(PreparedStatement statement, DBColumn column, Object val, int index) throws SQLException {
        String type = column == null ? null : DBColumnUtil.normalizeType(column.getType());
        if (type != null && (type.startsWith("TIME") || "DATE".equals(type))) {
            if (val instanceof CharSequence text && StringUtil.isBlank(text.toString())) {
                statement.setNull(index, Types.NULL);
                return;
            }
            if ("DATE".equals(type)) {
                LocalDate date = toLocalDate(val);
                if (date != null) {
                    statement.setObject(index, date);
                    return;
                }
            } else if (type.startsWith("TIMESTAMP")) {
                if (type.contains("WITH TIME ZONE")) {
                    OffsetDateTime dateTime = toOffsetDateTime(val);
                    if (dateTime != null) {
                        statement.setObject(index, dateTime);
                        return;
                    }
                } else {
                    LocalDateTime dateTime = toLocalDateTime(val);
                    if (dateTime != null) {
                        statement.setObject(index, dateTime);
                        return;
                    }
                }
            } else if (type.contains("WITH TIME ZONE")) {
                OffsetTime time = toOffsetTime(val);
                if (time != null) {
                    statement.setObject(index, time);
                    return;
                }
            } else {
                LocalTime time = toLocalTime(val);
                if (time != null) {
                    statement.setObject(index, time);
                    return;
                }
            }
        }
        setVal(statement, val, index);
    }

    /**
     * 转换为本地日期。
     *
     * @param val 值
     * @return 本地日期
     */
    private static LocalDate toLocalDate(Object val) {
        if (val instanceof LocalDate date) {
            return date;
        }
        if (val instanceof LocalDateTime dateTime) {
            return dateTime.toLocalDate();
        }
        if (val instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().toLocalDate();
        }
        if (val instanceof java.sql.Date date) {
            return date.toLocalDate();
        }
        if (val instanceof Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (val instanceof CharSequence text) {
            try {
                return LocalDate.parse(text.toString().strip());
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    /**
     * 转换为本地时间。
     *
     * @param val 值
     * @return 本地时间
     */
    private static LocalTime toLocalTime(Object val) {
        if (val instanceof LocalTime time) {
            return time;
        }
        if (val instanceof OffsetTime time) {
            return time.toLocalTime();
        }
        if (val instanceof LocalDateTime dateTime) {
            return dateTime.toLocalTime();
        }
        if (val instanceof Time time) {
            return time.toLocalTime();
        }
        if (val instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().toLocalTime();
        }
        if (val instanceof Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        }
        if (val instanceof CharSequence text) {
            String value = text.toString().strip();
            try {
                return OffsetTime.parse(value).toLocalTime();
            } catch (Exception ignored) {
                try {
                    return LocalTime.parse(value);
                } catch (Exception ex) {
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * 转换为带时区时间。
     *
     * @param val 值
     * @return 带时区时间
     */
    private static OffsetTime toOffsetTime(Object val) {
        if (val instanceof OffsetTime time) {
            return time;
        }
        if (val instanceof CharSequence text) {
            try {
                return OffsetTime.parse(text.toString().strip());
            } catch (Exception ignored) {
                return null;
            }
        }
        LocalTime time = toLocalTime(val);
        if (time != null) {
            return OffsetTime.of(time, OffsetDateTime.now().getOffset());
        }
        return null;
    }

    /**
     * 转换为本地日期时间。
     *
     * @param val 值
     * @return 本地日期时间
     */
    private static LocalDateTime toLocalDateTime(Object val) {
        if (val instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (val instanceof OffsetDateTime dateTime) {
            return dateTime.toLocalDateTime();
        }
        if (val instanceof LocalDate date) {
            return date.atStartOfDay();
        }
        if (val instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (val instanceof java.sql.Date date) {
            return date.toLocalDate().atStartOfDay();
        }
        if (val instanceof Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        if (val instanceof CharSequence text) {
            String value = text.toString().strip().replace(' ', 'T');
            try {
                return LocalDateTime.parse(value);
            } catch (Exception ignored) {
                try {
                    return OffsetDateTime.parse(value).toLocalDateTime();
                } catch (Exception ex) {
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * 转换为带时区日期时间。
     *
     * @param val 值
     * @return 带时区日期时间
     */
    private static OffsetDateTime toOffsetDateTime(Object val) {
        if (val instanceof OffsetDateTime dateTime) {
            return dateTime;
        }
        if (val instanceof CharSequence text) {
            String value = text.toString().strip().replace(' ', 'T');
            try {
                return OffsetDateTime.parse(value);
            } catch (Exception ignored) {
                try {
                    return LocalDateTime.parse(value).atZone(ZoneId.systemDefault()).toOffsetDateTime();
                } catch (Exception ex) {
                    return null;
                }
            }
        }
        LocalDateTime dateTime = toLocalDateTime(val);
        return dateTime == null ? null : dateTime.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }

    /**
     * 判断值是否可以直接作为达梦用户自定义类型构造表达式。
     *
     * @param column 字段
     * @param value  值
     * @return 结果
     */
    public static boolean isComplexLiteral(FirebirdColumn column, Object value) {
        return complexLiteral(column, value) != null;
    }

    /**
     * 获取可直接嵌入 SQL 的达梦复杂类型构造表达式。
     *
     * @param column 字段
     * @param value  值
     * @return 构造表达式，不匹配时返回 null
     */
    public static String complexLiteral(FirebirdColumn column, Object value) {
        if (column == null || !column.isUserDefinedType()
                || !(value instanceof CharSequence sequence)) {
            return null;
        }
        String text = sequence.toString().trim();
        String type = column.getType() == null ? "" : column.getType().toUpperCase(Locale.ROOT);
        String upper = text.toUpperCase(Locale.ROOT);
        if (type.isEmpty() || !text.endsWith(")")
                || (!upper.startsWith(type + "(") && !upper.contains("." + type + "("))) {
            return null;
        }
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            if (quote != 0) {
                if (current == quote) {
                    if (i + 1 < text.length() && text.charAt(i + 1) == quote) {
                        i++;
                    } else {
                        quote = 0;
                    }
                }
            } else if (current == '\'' || current == '"') {
                quote = current;
            } else if (current == '(') {
                depth++;
            } else if (current == ')' && --depth < 0) {
                return null;
            }
        }
        if (depth != 0 || quote != 0) {
            return null;
        }
        int qualifiedType = upper.indexOf("." + type + "(");
        if (qualifiedType >= 0) {
            text = text.substring(qualifiedType + 1);
        }
        return text;
    }

    /**
     * 获取structLiteral
     *
     * @param struct 参数
     * @return 结果字符串
     */
    private static String structLiteral(Struct struct) {
        try {
            Object[] attributes = struct.getAttributes();
            StringBuilder builder = new StringBuilder(struct.getSQLTypeName()).append("(");
            for (int i = 0; i < attributes.length; i++) {
                if (i > 0) {
                    builder.append(",");
                }
                builder.append(complexAttributeLiteral(
                        attributes[i], FirebirdAttributeTypeName(struct, i)));
            }
            return builder.append(")").toString();
        } catch (SQLException ex) {
            return struct.toString();
        }
    }

    /**
     * 获取数组Literal
     *
     * @param array 数组
     * @return 结果字符串
     */
    private static String arrayLiteral(Array array) {
        try {
            Object values = array.getArray();
            Object descriptor = field(array, "m_arrDesc");
            Object arrayObject = field(descriptor, "m_arrObj");
            Object itemColumn = field(arrayObject, "column");
            String itemTypeName = stringField(itemColumn, "typeName");
            String arrayTypeName = descriptor == null
                    ? array.getBaseTypeName() : invokeString(descriptor, "getFulName");
            if (StringUtil.isBlank(arrayTypeName)) {
                arrayTypeName = array.getBaseTypeName();
            }
            StringBuilder builder = new StringBuilder(arrayTypeName).append("(");
            int length = values == null ? 0 : java.lang.reflect.Array.getLength(values);
            for (int i = 0; i < length; i++) {
                if (i > 0) {
                    builder.append(",");
                }
                builder.append(complexAttributeLiteral(
                        java.lang.reflect.Array.get(values, i), itemTypeName));
            }
            return builder.append(")").toString();
        } catch (SQLException ex) {
            return array.toString();
        }
    }

    /**
     * 转换复杂类型属性为可嵌入 SQL 的字面量
     * <p>
     * 达梦驱动把结构体属性交给调用方时只保留 Java 值，字符串属性必须按字符类型判定
     * 加引号；仅靠类型的描述信息（可能反射不到）会漏掉引号，导出的构造表达式在导入时
     * 报「第 1 行, 第 N 列[xxx]附近出现错误」。
     *
     * @param value    属性值
     * @param typeName 属性类型名称，可为空
     * @return 字面量
     */
    private static String complexAttributeLiteral(Object value, String typeName) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof CharSequence || value instanceof Character) {
            return DBUtil.wrapString(value.toString(), DBDialect.FIREBIRD);
        }
        if (value instanceof java.util.Date || value instanceof java.time.temporal.Temporal) {
            return DBUtil.wrapString(value.toString(), DBDialect.FIREBIRD);
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexUtil.encodeHexStr(bytes, false) + "'";
        }
        if (value instanceof Struct || value instanceof Array) {
            Object nested = valueStandardization(value);
            return nested == null ? "NULL" : nested.toString();
        }
        if (typeName != null && StringUtil.containsAnyIgnoreCase(typeName,
                "CHAR", "CLOB", "TEXT")) {
            return DBUtil.wrapString(value.toString(), DBDialect.FIREBIRD);
        }
        return value.toString();
    }

    /**
     * 获取Firebird属性类型名称
     *
     * @param struct 参数
     * @param index  索引
     * @return 结果字符串
     */
    private static String FirebirdAttributeTypeName(Struct struct, int index) {
        Object descriptor = field(struct, "m_strctDesc");
        Object fields = field(descriptor, "m_fieldsObj");
        if (fields == null || index >= java.lang.reflect.Array.getLength(fields)) {
            return null;
        }
        Object field = java.lang.reflect.Array.get(fields, index);
        return stringField(field(field, "column"), "typeName");
    }

    /**
     * 获取字段
     *
     * @param target 目标
     * @param name   名称
     * @return 处理结果
     */
    // 反射说明： 达梦 JDBC 的 Struct 描述符字段没有公开 API，兼容不同驱动版本只能按字段名读取；
    //     读不到时返回 null 并由上层降级，勿把此处改成编译期强依赖驱动类型。
    private static Object field(Object target, String name) {
        if (target == null) {
            return null;
        }
        return ReflectUtil.getFieldValue(target, name);
        // try {
        //     Field field = target.getClass().getField(name);
        //     return field.get(target);
        // } catch (ReflectiveOperationException | RuntimeException ignored) {
        //     return null;
        // }
    }

    /**
     * 获取字符串字段
     *
     * @param target 目标
     * @param name   名称
     * @return 结果字符串
     */
    private static String stringField(Object target, String name) {
        Object value = field(target, name);
        return value == null ? null : value.toString();
    }

    /**
     * 获取invoke字符串
     *
     * @param target 目标
     * @param method 方法
     * @return 结果字符串
     */
    private static String invokeString(Object target, String method) {
        try {
            Object value = ShellDriverReflectionUtil.invoke(target, method);
            return value == null ? null : value.toString();
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            return null;
        }
    }

    /**
     * 读取Clob
     *
     * @param clob 参数
     * @return 结果字符串
     */
    private static String readClob(Clob clob) {
        try {
            return clob.getSubString(1, Math.toIntExact(clob.length()));
        } catch (SQLException ex) {
            throw new IllegalArgumentException("Unable to read Firebird CLOB value", ex);
        }
    }

    /**
     * 读取Blob
     *
     * @param blob 参数
     * @return 结果集合
     */
    private static byte[] readBlob(Blob blob) {
        try {
            return blob.getBytes(1, Math.toIntExact(blob.length()));
        } catch (SQLException ex) {
            throw new IllegalArgumentException("Unable to read Firebird BLOB value", ex);
        }
    }
}
