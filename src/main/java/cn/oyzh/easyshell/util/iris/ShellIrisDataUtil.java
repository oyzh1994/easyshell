package cn.oyzh.easyshell.util.iris;

import java.sql.Time;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.column.DBColumn;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static java.sql.Date.valueOf;

/**
 * InterSystems IRIS数据值工具
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisDataUtil {

    private static final List<DateTimeFormatter> LOCAL_DATETIME_FORMATTERS = List.of(
            new DateTimeFormatterBuilder().appendPattern("yyyy-M-d H:mm:ss")
                    .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true).optionalEnd()
                    .toFormatter(Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyy-M-d H:mm", Locale.ROOT),
            new DateTimeFormatterBuilder().appendPattern("yyyy/M/d H:mm:ss")
                    .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true).optionalEnd()
                    .toFormatter(Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyy/M/d H:mm", Locale.ROOT),
            new DateTimeFormatterBuilder().appendPattern("yyyy.M.d H:mm:ss")
                    .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true).optionalEnd()
                    .toFormatter(Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyy.M.d H:mm", Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss", Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyyMMddHHmm", Locale.ROOT));

    private static final List<DateTimeFormatter> LOCAL_DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy-M-d", Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyy/M/d", Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyy.M.d", Locale.ROOT),
            DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ROOT));

    private static final DateTimeFormatter LOCAL_TIME_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("H:mm")
            .optionalStart().appendPattern(":ss")
            .optionalStart().appendFraction(ChronoField.NANO_OF_SECOND, 1, 9, true).optionalEnd()
            .optionalEnd().toFormatter(Locale.ROOT);

    private ShellIrisDataUtil() {
    }

    public static Object defaultValueData(Object definition) {
        if (definition == null) {
            return null;
        }
        if (!(definition instanceof CharSequence)) {
            return definition;
        }
        String text = stripOuterParentheses(definition.toString().trim());
        if (text.isEmpty() || text.startsWith("$i(") || StringUtil.equalsIgnoreCase(text, "NULL")) {
            return null;
        }
        if (text.length() >= 2 && text.charAt(0) == '\'' && text.endsWith("'")) {
            return text.substring(1, text.length() - 1).replace("''", "'");
        }
        if (text.matches("-?\\d+(\\.\\d+)?")) {
            try {
                if (text.indexOf('.') >= 0) {
                    return new BigDecimal(text);
                }
                return Long.parseLong(text);
            } catch (NumberFormatException ex) {
                return new BigDecimal(text);
            }
        }
        return text;
    }

    private static String stripOuterParentheses(String s) {
        String r = s;
        while (r.startsWith("(") && r.endsWith(")") && r.length() > 2) {
            r = r.substring(1, r.length() - 1).trim();
        }
        return r;
    }

    public static String escapeQuotes(String str) {
        return str == null ? null : str.replace("'", "''");
    }

    public static String toInsertSql(DBColumns<IrisColumn> columns, IrisRecord record, boolean includeFields) {
        List<String> list = toInsertSql(columns, List.of(record), includeFields);
        return CollectionUtil.getFirst(list);
    }

    public static List<String> toInsertSql(DBColumns<IrisColumn> columns, List<IrisRecord> records) {
        return toInsertSql(columns, records, false);
    }

    public static List<String> toInsertSql(DBColumns<IrisColumn> columns, List<IrisRecord> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        List<IrisColumn> columnList = columns.sortOfPosition();
        String sqlBase = "INSERT INTO " + tableFullName(columns);
        for (IrisRecord record : records) {
            StringBuilder sql = new StringBuilder(sqlBase);
            if (includeFields) {
                List<String> names = new ArrayList<>();
                for (IrisColumn col : columnList) {
                    if (!col.isGenerated()) {
                        names.add(ShellIrisHelper.quote(col.getName()));
                    }
                }
                sql.append(" (").append(String.join(", ", names)).append(")");
            }
            sql.append(" VALUES (");
            List<String> vals = new ArrayList<>();
            for (IrisColumn dbColumn : columnList) {
                if (dbColumn.isGenerated()) {
                    continue;
                }
                Object value = valueStandardization(record.getValue(dbColumn.getName()));
                vals.add(parameterizedForSql(dbColumn, value).toString());
            }
            sql.append(String.join(", ", vals)).append(");");
            list.add(sql.toString());
        }
        return list;
    }

    public static String toUpdateSql(DBColumns<IrisColumn> columns, IrisRecord record) {
        IrisRecordPrimaryKey primaryKey = ShellIrisUtil.initPrimaryKey(columns, record);
        StringBuilder builder = new StringBuilder("UPDATE ").append(tableFullName(columns)).append(" SET ");
        boolean doSet = false;
        for (IrisColumn column : columns) {
            if (column.isGenerated() || (primaryKey != null && column == primaryKey.getColumn())) {
                continue;
            }
            Object value = valueStandardization(record.getValue(column.getName()));
            builder.append(ShellIrisHelper.quote(column.getName())).append(" = ").append(parameterizedForSql(column, value)).append(", ");
            doSet = true;
        }
        if (!doSet) {
            return null;
        }
        builder.delete(builder.length() - 2, builder.length()).append(" WHERE ");
        if (primaryKey == null) {
            List<String> conds = new ArrayList<>();
            for (IrisColumn col : columns) {
                Object v = valueStandardization(record.getValue(col.getName()));
                if (v == null) {
                    conds.add(ShellIrisHelper.quote(col.getName()) + " IS NULL");
                } else {
                    conds.add(ShellIrisHelper.quote(col.getName()) + " = " + parameterizedForSql(col, v));
                }
            }
            builder.append(String.join(" AND ", conds));
        } else {
            builder.append(ShellIrisHelper.quote(primaryKey.getColumnName())).append(" = ")
                    .append(parameterizedForSql(primaryKey.getColumn(), primaryKey.originalData()));
        }
        return builder.toString();
    }

    public static String tableFullName(DBColumns<IrisColumn> columns) {
        return ShellIrisHelper.qualify(columns.schema(), columns.tableName());
    }

    public static Object parameterizedForSql(DBColumn column, Object value) {
        if (value == null) {
            return "NULL";
        }
        Object std = valueStandardization(value);
        if (std instanceof CharSequence seq && seq.isEmpty() && !column.supportString() && !column.supportText()) {
            return "NULL";
        }
        if (column.supportBit()) {
            String bit = formatBoolean(std);
            return bit != null ? bit : "0";
        }
        if (column.supportBinary() || std instanceof byte[]) {
            byte[] bytes = std instanceof byte[] b ? b : std.toString().getBytes(StandardCharsets.ISO_8859_1);
            return ShellIrisHelper.binaryLiteral(bytes);
        }
        if (column.supportBoolean()) {
            String bool = formatBoolean(std);
            return bool != null ? bool : ShellIrisHelper.sqlLiteral(std);
        }
        if (column.isDateType() || column.isTimeType() || column.supportTimestamp()) {
            return ShellIrisHelper.sqlLiteral(std);
        }
        if (column.supportText() || column.supportString()) {
            return "'" + escapeQuotes(std.toString()) + "'";
        }
        if (column.supportInteger() || column.supportDigits() || std instanceof Number) {
            return std;
        }
        return "'" + escapeQuotes(std.toString()) + "'";
    }

    public static String formatBoolean(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean b) {
            return b ? "1" : "0";
        }
        if (value instanceof Number n) {
            return n.intValue() == 0 ? "0" : "1";
        }
        if (value instanceof byte[] bytes) {
            if (bytes.length == 0) {
                return null;
            }
            for (byte b : bytes) {
                if (b != 0) {
                    return "1";
                }
            }
            return "0";
        }
        String str = value.toString().trim();
        if (str.matches("[01]+")) {
            return str.indexOf('1') >= 0 ? "1" : "0";
        }
        if (StringUtil.equalsAnyIgnoreCase(str, "TRUE", "T", "1", "YES", "Y", "ON")) {
            return "1";
        }
        if (StringUtil.equalsAnyIgnoreCase(str, "FALSE", "F", "0", "NO", "N", "OFF")) {
            return "0";
        }
        return null;
    }

    public static Object valueStandardization(Object value) {
        if (value == null) {
            return null;
        }
        try {
            if (value instanceof Clob clob) {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            }
            if (value instanceof Blob blob) {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            }
            if (value instanceof SQLXML sqlXml) {
                return sqlXml.getString();
            }
        } catch (SQLException ex) {
            throw new ShellException(ex);
        }
        return value;
    }

    public static Object valueStandardization(DBColumn column, Object value) {
        Object std = valueStandardization(value);
        if (column != null && column.supportBit()) {
            String bit = formatBoolean(std);
            if (bit != null) {
                return Integer.valueOf(bit);
            }
        }
        return std;
    }

    public static void setVal(PreparedStatement ps, DBColumn column, Object value, int index) throws SQLException {
        Object std = valueStandardization(column, value);
        if (std == null) {
            ps.setObject(index, null);
            return;
        }
        if (column != null && (column.supportBit() || column.supportBoolean())) {
            String bit = formatBoolean(std);
            if (bit != null) {
                ps.setInt(index, Integer.parseInt(bit));
                return;
            }
        }
        if (std instanceof byte[] bytes) {
            ps.setBytes(index, bytes);
            return;
        }
        if (column != null && column.isTimeType()) {
            bindTime(ps, std, index);
            return;
        }
        if (column != null && (column.supportTimestamp() || column.isDateTimeType())) {
            bindTimestamp(ps, std, index);
            return;
        }
        if (column != null && column.isDateType()) {
            bindDate(ps, std, index);
            return;
        }
        if (std instanceof LocalDateTime dt) {
            ps.setTimestamp(index, Timestamp.valueOf(dt));
            return;
        }
        if (std instanceof LocalDate d) {
            ps.setDate(index, valueOf(d));
            return;
        }
        if (std instanceof LocalTime t) {
            ps.setTime(index, Time.valueOf(t));
            return;
        }
        if (std instanceof Timestamp ts) {
            ps.setTimestamp(index, ts);
            return;
        }
        if (std instanceof Date d) {
            ps.setTimestamp(index, new Timestamp(d.getTime()));
            return;
        }
        ps.setObject(index, std);
    }

    private static void bindTimestamp(PreparedStatement ps, Object value, int index) throws SQLException {
        if (value instanceof CharSequence seq && StringUtil.isBlank(seq.toString())) {
            ps.setObject(index, null);
            return;
        }
        Timestamp timestamp = toTimestamp(value);
        if (timestamp != null) {
            ps.setTimestamp(index, timestamp);
        } else if (value instanceof CharSequence) {
            ps.setString(index, cleanTemporalText(value.toString()));
        } else {
            ps.setObject(index, value);
        }
    }

    private static void bindDate(PreparedStatement ps, Object value, int index) throws SQLException {
        if (value instanceof CharSequence seq && StringUtil.isBlank(seq.toString())) {
            ps.setObject(index, null);
            return;
        }
        LocalDate date = toLocalDate(value);
        if (date != null) {
            ps.setDate(index, valueOf(date));
        } else if (value instanceof CharSequence) {
            ps.setString(index, cleanTemporalText(value.toString()));
        } else {
            ps.setObject(index, value);
        }
    }

    private static void bindTime(PreparedStatement ps, Object value, int index) throws SQLException {
        if (value instanceof CharSequence seq && StringUtil.isBlank(seq.toString())) {
            ps.setObject(index, null);
            return;
        }
        String time = toTimeText(value);
        if (time != null) {
            ps.setString(index, time);
        } else if (value instanceof CharSequence) {
            ps.setString(index, cleanTemporalText(value.toString()));
        } else {
            ps.setObject(index, value);
        }
    }

    private static Timestamp toTimestamp(Object value) {
        if (value instanceof Timestamp ts) {
            return ts;
        }
        if (value instanceof Date date) {
            return new Timestamp(date.getTime());
        }
        if (value instanceof LocalDateTime dt) {
            return Timestamp.valueOf(dt);
        }
        if (value instanceof LocalDate date) {
            return Timestamp.valueOf(date.atStartOfDay());
        }
        if (value instanceof LocalTime time) {
            return Timestamp.valueOf(LocalDate.now().atTime(time));
        }
        if (value instanceof CharSequence seq) {
            String text = cleanTemporalText(seq.toString());
            if (text.isEmpty()) {
                return null;
            }
            try {
                return Timestamp.from(Instant.parse(text));
            } catch (DateTimeParseException ignored) {
            }
            try {
                return Timestamp.from(OffsetDateTime.parse(text).toInstant());
            } catch (DateTimeParseException ignored) {
            }
            String localText = text.indexOf('T') >= 0 ? text.replace('T', ' ') : text;
            LocalDateTime dt = parseLocalDateTime(localText);
            if (dt != null) {
                return Timestamp.valueOf(dt);
            }
            LocalDate date = parseLocalDate(localText);
            return date == null ? null : Timestamp.valueOf(date.atStartOfDay());
        }
        return null;
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof Date date) {
            return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime.toLocalDate();
        }
        if (value instanceof Number number) {
            return ShellIrisHelper.horologDate(number.longValue());
        }
        if (value instanceof CharSequence seq) {
            String text = cleanTemporalText(seq.toString());
            if (text.isEmpty()) {
                return null;
            }
            LocalDateTime localDateTime = parseLocalDateTime(text.indexOf('T') >= 0 ? text.replace('T', ' ') : text);
            if (localDateTime != null) {
                return localDateTime.toLocalDate();
            }
            LocalDate localDate = parseLocalDate(text);
            if (localDate != null) {
                return localDate;
            }
            if (text.matches("\\d{5,6}")) {
                return ShellIrisHelper.horologDate(Long.parseLong(text));
            }
        }
        return null;
    }

    private static String toTimeText(Object value) {
        if (value instanceof LocalTime localTime) {
            return localTime.format(DateTimeFormatter.ISO_LOCAL_TIME);
        }
        if (value instanceof LocalDateTime localDateTime) {
            return localDateTime.toLocalTime().format(DateTimeFormatter.ISO_LOCAL_TIME);
        }
        if (value instanceof Date date) {
            return new Time(date.getTime()).toLocalTime().format(DateTimeFormatter.ISO_LOCAL_TIME);
        }
        if (value instanceof CharSequence seq) {
            String text = cleanTemporalText(seq.toString());
            if (text.isEmpty()) {
                return null;
            }
            try {
                return LocalTime.parse(text, LOCAL_TIME_FORMATTER).format(DateTimeFormatter.ISO_LOCAL_TIME);
            } catch (DateTimeParseException ignored) {
            }
            LocalDateTime localDateTime = parseLocalDateTime(text.indexOf('T') >= 0 ? text.replace('T', ' ') : text);
            if (localDateTime != null) {
                return localDateTime.toLocalTime().format(DateTimeFormatter.ISO_LOCAL_TIME);
            }
        }
        return null;
    }

    private static LocalDateTime parseLocalDateTime(String text) {
        for (DateTimeFormatter formatter : LOCAL_DATETIME_FORMATTERS) {
            try {
                return LocalDateTime.parse(text, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        try {
            return LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private static LocalDate parseLocalDate(String text) {
        for (DateTimeFormatter formatter : LOCAL_DATE_FORMATTERS) {
            try {
                return LocalDate.parse(text, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    /**
     * 清理单元格或导入文本中的时间字面量包装（ODBC {ts ...}/{d ...}/{t ...} 转义、首尾引号）
     *
     * @param raw 原始文本
     * @return 清理后的时间文本
     */
    public static String cleanTemporalText(String raw) {
        String text = raw == null ? "" : raw.trim();
        if (text.startsWith("{") && text.endsWith("}") && text.length() > 2) {
            String inner = text.substring(1, text.length() - 1).trim();
            int space = inner.indexOf(' ');
            if (space > 0) {
                String keyword = inner.substring(0, space);
                if (StringUtil.equalsAnyIgnoreCase(keyword, "ts", "d", "t")) {
                    inner = inner.substring(space + 1).trim();
                }
            }
            text = inner.trim();
        }
        if (text.length() >= 2) {
            char first = text.charAt(0);
            char last = text.charAt(text.length() - 1);
            if ((first == '\'' && last == '\'') || (first == '"' && last == '"')) {
                String quote = String.valueOf(first);
                text = text.substring(1, text.length() - 1).replace(quote + quote, quote).trim();
            }
        }
        return text;
    }
}
