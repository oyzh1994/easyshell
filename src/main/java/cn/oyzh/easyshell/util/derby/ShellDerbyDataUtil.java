package cn.oyzh.easyshell.util.derby;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.derby.object.DerbyRecord;
import cn.oyzh.easyshell.derby.object.DerbyRecordPrimaryKey;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.record.DerbyRecordSqlGenerator;
import com.alibaba.fastjson2.JSON;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBColumnUtil;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Derby 数据值和 DML 转换工具。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public final class ShellDerbyDataUtil {

    private static final DateTimeFormatter TIME_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("HH:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
            .toFormatter();

    private static final DateTimeFormatter OFFSET_TIME_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("HH:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
            .appendOffsetId()
            .toFormatter();

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true)
            .toFormatter();

    /**
     * 构造ShellDerbyDataUtil实例
     */
    private ShellDerbyDataUtil() {
    }

    /**
     * 转换为插入sql
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static String toInsertSql(DBColumns<DerbyColumn> columns, DerbyRecord record, boolean includeFields) {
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
    public static List<String> toInsertSql(DBColumns<DerbyColumn> columns, List<DerbyRecord> records) {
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
    public static List<String> toInsertSql(DBColumns<DerbyColumn> columns, List<DerbyRecord> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        String tableName = columns.tableName();
        List<DerbyColumn> columnList = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        final String sqlBase = "INSERT INTO " + DBUtil.wrap(tableName, DBDialect.DERBY);
        for (DerbyRecord record : records) {
            StringBuilder sql = new StringBuilder(sqlBase);
            if (columnList.isEmpty()) {
                sql.append(" DEFAULT VALUES;");
                list.add(sql.toString());
                continue;
            }
            if (includeFields) {
                sql.append(" (");
                for (DerbyColumn column : columnList) {
                    sql.append(DBUtil.wrap(column.getName(), DBDialect.DERBY)).append(", ");
                }
                if (sql.toString().endsWith(", ")) {
                    sql.delete(sql.length() - 2, sql.length());
                }
                sql.append(")");
            }
            sql.append(" VALUES (");
            for (DerbyColumn column : columnList) {
                Object value = normalizeValue(column, record.getValue(column.getName()));
                sql.append(DerbyGeneratorUtil.literal(value)).append(", ");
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
    public static String toUpdateSql(DBColumns<DerbyColumn> columns, DerbyRecord record) {
        DerbyRecordPrimaryKey primaryKey = ShellDerbyUtil.initPrimaryKey(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder();
        builder.append("UPDATE ")
                .append(DBUtil.wrap(tableName, DBDialect.DERBY))
                .append(" SET ");
        boolean doSet = false;
        for (DerbyColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (primaryKey != null && column == primaryKey.getColumn()) {
                continue;
            }
            Object value = normalizeValue(column, record.getValue(column.getName()));
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DERBY));
            builder.append(" = ");
            builder.append(DerbyGeneratorUtil.literal(value));
            builder.append(", ");
            doSet = true;
        }
        if (doSet) {
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append(" WHERE ");
        if (primaryKey == null) {
            boolean first = true;
            for (DerbyColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                Object value = normalizeValue(column, record.getValue(column.getName()));
                builder.append(DBUtil.wrap(column.getName(), DBDialect.DERBY));
                builder.append(value == null ? " IS NULL" : " = " + DerbyGeneratorUtil.literal(value));
            }
        } else {
            Object value = normalizeValue(primaryKey.getColumn(), primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DERBY));
            builder.append(value == null ? " IS NULL" : " = " + DerbyGeneratorUtil.literal(value));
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
    public static List<String> toInsertSql(String tableName, List<DerbyColumn> columns,
                                           List<Map<String, Object>> records) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Derby insert columns are empty");
        }
        if (records == null) {
            throw new IllegalArgumentException("Derby insert records are null");
        }
        List<String> sqlList = new ArrayList<>();
        for (Map<String, Object> record : records) {
            List<String> insertColumns = insertColumns(columns, record);
            if (insertColumns.isEmpty()) {
                sqlList.add("INSERT INTO " + DerbyGeneratorUtil.quote(tableName) + " DEFAULT VALUES;");
            } else {
                sqlList.add(DerbyRecordSqlGenerator.insertWithTypes(tableName,
                        columns.stream()
                                .filter(column -> insertColumns.contains(column.getName()))
                                .toList(),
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
    public static String toUpdateSql(String tableName, List<DerbyColumn> columns,
                                     Map<String, Object> record, Map<String, Object> primaryKey) {
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Derby update columns are empty");
        }
        if (record == null) {
            throw new IllegalArgumentException("Derby update record is null");
        }
        if (CollectionUtil.isEmpty(primaryKey)) {
            throw new IllegalArgumentException("Derby update primary key is empty");
        }
        List<String> assignments = new ArrayList<>();
        Map<String, Object> values = normalize(columns, record);
        for (DerbyColumn column : columns) {
            if (!column.isGenerated() && !primaryKey.containsKey(column.getName())) {
                assignments.add(DerbyGeneratorUtil.quote(column.getName()) + " = "
                        + DerbyGeneratorUtil.literal(values.get(column.getName())));
            }
        }
        List<String> conditions = new ArrayList<>();
        for (Map.Entry<String, Object> entry : primaryKey.entrySet()) {
            conditions.add(DerbyGeneratorUtil.quote(entry.getKey()) + " = "
                    + DerbyGeneratorUtil.literal(entry.getValue()));
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("Derby update has no writable columns");
        }
        return "UPDATE " + DerbyGeneratorUtil.quote(tableName) + " SET "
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
    public static String toUpdateSql(String tableName, List<DerbyColumn> columns,
                                     Map<String, Object> record, Map<String, Object> original,
                                     List<String> keyColumns) {
        Map<String, Object> values = normalize(columns, record);
        List<String> assignments = new ArrayList<>();
        for (DerbyColumn column : columns) {
            boolean keyUnchanged = keyColumns != null && keyColumns.contains(column.getName())
                    && java.util.Objects.equals(values.get(column.getName()), original.get(column.getName()));
            if (!column.isGenerated() && !keyUnchanged && values.containsKey(column.getName())) {
                assignments.add(DerbyGeneratorUtil.quote(column.getName()) + " = "
                        + DerbyGeneratorUtil.literal(values.get(column.getName())));
            }
        }
        if (assignments.isEmpty()) {
            throw new IllegalArgumentException("Derby update has no writable columns");
        }
        return "UPDATE " + DerbyGeneratorUtil.quote(tableName) + " SET "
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
    public static String toDeleteSql(String tableName, List<DerbyColumn> columns,
                                     Map<String, Object> original, List<String> keyColumns) {
        return "DELETE FROM " + DerbyGeneratorUtil.quote(tableName)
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
    private static String whereSql(List<DerbyColumn> columns, Map<String, Object> original,
                                   List<String> keyColumns) {
        List<String> conditions = new ArrayList<>();
        boolean useKeys = CollectionUtil.isNotEmpty(keyColumns);
        for (DerbyColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (useKeys && !keyColumns.contains(column.getName())) {
                continue;
            }
            Object value = original.get(column.getName());
            conditions.add(DerbyGeneratorUtil.quote(column.getName())
                    + (value == null ? " IS NULL" : " = " + DerbyGeneratorUtil.literal(value)));
        }
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("Derby record condition is empty");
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
    public static Map<String, Object> normalize(List<DerbyColumn> columns, Map<String, Object> record) {
        // 外部文件表头（如 CSV）与实际列名可能存在大小写差异，按大小写不敏感匹配
        Map<String, Object> lookup = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (record != null) {
            lookup.putAll(record);
        }
        Map<String, Object> values = new HashMap<>();
        for (DerbyColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (lookup.containsKey(column.getName())) {
                values.put(column.getName(), normalizeValue(column, lookup.get(column.getName())));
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
    private static Object normalizeValue(DerbyColumn column, Object value) {
        value = valueStandardization(column, value);
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (DBColumnUtil.isDateType(DBDialect.DERBY, column.getType())
                || DBColumnUtil.isTimeType(DBDialect.DERBY, column.getType())) {
            value = normalizeTemporalValue(column, value);
        }
        if (value instanceof CharSequence text
                && (text.isEmpty() || (ShellDerbyColumnUtil.isJsonType(column.getType())
                && text.toString().isBlank()))) {
            return ShellDerbyColumnUtil.isTextType(column.getType()) ? text.toString() : null;
        }
        value = DBUtil.unwrapData(value, DBDialect.DERBY);
        if (value == null) {
            return null;
        }
        if (ShellDerbyColumnUtil.isBlobType(column.getType())
                && value instanceof CharSequence text) {
            byte[] bytes = parseBlobLiteral(text.toString());
            if (bytes != null) {
                return bytes;
            }
        }
        String text = String.valueOf(value);
        if (text.isBlank() && !ShellDerbyColumnUtil.isTextType(column.getType())) {
            return null;
        }
        if (ShellDerbyColumnUtil.isBooleanType(column.getType())) {
            if (value instanceof Boolean) {
                return value;
            }
            String bool = text.trim();
            if ("true".equalsIgnoreCase(bool) || "1".equals(bool)) {
                return true;
            }
            if ("false".equalsIgnoreCase(bool) || "0".equals(bool)) {
                return false;
            }
            return value;
        }
        if (ShellDerbyColumnUtil.isIntegerType(column.getType())) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellDerbyColumnUtil.isFloatingType(column.getType())) {
            try {
                return Double.parseDouble(text.trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        if (ShellDerbyColumnUtil.isDecimalType(column.getType())) {
            try {
                return new BigDecimal(text.trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        return value;
    }

    /**
     * 按 Derby 字段类型归一化日期与时间文本。
     *
     * <p>JSON/CSV 等文件通常把 DATE 和 TIME 导出成完整的日期时间字符串，
     * Derby 强类型解析不接受这种格式，这里按列类型裁剪并校验。</p>
     *
     * @param column 字段
     * @param value  值
     * @return 归一化后的值
     */
    public static Object normalizeTemporalValue(DerbyColumn column, Object value) {
        if (column == null || value == null) {
            return value;
        }
        if (DBColumnUtil.isDateType(DBDialect.DERBY, column.getType())) {
            LocalDate date = toLocalDate(value);
            return date == null ? value : date.toString();
        }
        if (DBColumnUtil.isTimeType(DBDialect.DERBY, column.getType())) {
            String time = toTimeText(value);
            return time == null ? value : time;
        }
        if (DBColumnUtil.isDateTimeType(DBDialect.DERBY, column.getType())) {
            LocalDateTime dateTime = toLocalDateTime(value);
            return dateTime == null ? value : dateTime.format(TIMESTAMP_FORMATTER);
        }
        return value;
    }

    /**
     * 转换为Local日期时间
     *
     * @param value 值
     * @return 处理结果
     */
    private static LocalDateTime toLocalDateTime(Object value) {
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof OffsetDateTime dateTime) {
            return dateTime.toLocalDateTime();
        }
        if (value instanceof ZonedDateTime dateTime) {
            return dateTime.toLocalDateTime();
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        if (value instanceof LocalDate date) {
            return date.atStartOfDay();
        }
        if (value instanceof java.util.Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
        }
        if (value instanceof CharSequence text) {
            String dateTime = text.toString().trim();
            if (dateTime.isEmpty()) {
                return null;
            }
            String normalized = dateTime.replace('T', ' ');
            try {
                // 带时区偏移的 ISO 文本先按偏移解析，再取本地时间部分
                if (normalized.endsWith("Z") || normalized.matches(".*[+-]\\d{2}:?\\d{2}$")) {
                    return OffsetDateTime.parse(dateTime.trim().replace(' ', 'T')).toLocalDateTime();
                }
                if (normalized.length() == 10) {
                    return LocalDate.parse(normalized).atStartOfDay();
                }
                return LocalDateTime.parse(normalized, TIMESTAMP_FORMATTER);
            } catch (DateTimeParseException ignored) {
                try {
                    // 兼容省略秒的 yyyy-MM-dd HH:mm 以及 Derby 原生的 -/. 分隔格式
                    if (normalized.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
                        return LocalDateTime.parse(normalized + ":00", TIMESTAMP_FORMATTER);
                    }
                    if (normalized.matches("\\d{4}-\\d{2}-\\d{2}-\\d{2}\\.\\d{2}\\.\\d{2}(\\.\\d+)?")) {
                        String standard = normalized.replaceFirst(
                                "^(\\d{4}-\\d{2}-\\d{2})-(\\d{2})\\.(\\d{2})\\.(\\d{2})(\\.\\d+)?$",
                                "$1 $2:$3:$4$5");
                        return LocalDateTime.parse(standard, TIMESTAMP_FORMATTER);
                    }
                } catch (DateTimeParseException ignoredAgain) {
                    return null;
                }
            }
        }
        return null;
    }

    /**
     * 转换为Local日期
     *
     * @param value 值
     * @return 处理结果
     */
    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate date) {
            return date;
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toLocalDate();
        }
        if (value instanceof OffsetDateTime dateTime) {
            return dateTime.toLocalDate();
        }
        if (value instanceof ZonedDateTime dateTime) {
            return dateTime.toLocalDate();
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate();
        }
        if (value instanceof java.util.Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        }
        if (value instanceof CharSequence text) {
            String date = text.toString().trim();
            if (date.length() >= 10) {
                date = date.substring(0, 10);
            }
            try {
                return LocalDate.parse(date);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
        return null;
    }

    /**
     * 转换为时间文本
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String toTimeText(Object value) {
        if (value instanceof LocalTime time) {
            return time.format(TIME_FORMATTER);
        }
        if (value instanceof OffsetTime time) {
            return time.format(OFFSET_TIME_FORMATTER);
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toLocalTime().format(TIME_FORMATTER);
        }
        if (value instanceof OffsetDateTime dateTime) {
            return dateTime.toOffsetTime().format(OFFSET_TIME_FORMATTER);
        }
        if (value instanceof ZonedDateTime dateTime) {
            return dateTime.toOffsetDateTime().toOffsetTime().format(OFFSET_TIME_FORMATTER);
        }
        if (value instanceof java.sql.Time time) {
            return time.toLocalTime().format(TIME_FORMATTER);
        }
        if (value instanceof java.util.Date date) {
            return date.toInstant().atZone(ZoneId.systemDefault())
                    .toLocalTime().format(TIME_FORMATTER);
        }
        if (value instanceof CharSequence text) {
            String time = text.toString().trim();
            int separator = Math.max(time.indexOf('T'), time.indexOf(' '));
            if (separator >= 0 && separator + 1 < time.length()) {
                time = time.substring(separator + 1).trim();
            }
            try {
                return time.indexOf('+') >= 0 || time.lastIndexOf('-') > 0
                        ? OffsetTime.parse(time).format(OFFSET_TIME_FORMATTER)
                        : LocalTime.parse(time).format(TIME_FORMATTER);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
        return null;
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
    public static String formatValue(Object value, DerbyColumn column) {
        value = valueStandardization(column, value);
        if (value == null) {
            return null;
        }
        if (ShellDerbyColumnUtil.isBlobType(column == null ? null : column.getType()) && value instanceof byte[] bytes) {
            return DerbyGeneratorUtil.literal(bytes);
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
    public static Object valueStandardization(DerbyColumn column, Object value) {
        return jdbcValue(column, value);
    }

    /**
     * 转换为适合通过 PreparedStatement 绑定的 Derby 值。
     *
     * <p>Derby 的 JSON 是强类型列。Fastjson 对象直接交给 JDBC 会被绑定成
     * {@code JAVA_OBJECT}，无法转换为 JSON，因此这里统一序列化为 JSON 文本。</p>
     *
     * @param column 字段
     * @param value  原始值
     * @return JDBC 绑定值
     */
    public static Object jdbcValue(DBColumn column, Object value) {
        if (column != null) {
            if (ShellDerbyColumnUtil.isJsonType(column.getType())) {
                if (value instanceof byte[] bytes) {
                    return new String(bytes, StandardCharsets.UTF_8);
                }
                if (value != null && !(value instanceof CharSequence)) {
                    return JSON.toJSONString(value);
                }
            }
            if (value != null) {
                String type = column.getType();
                // Derby 的强类型时间列直接把字符串交给 setObject 时会按字符串字面量解析，
                // ISO 的 T 分隔、省略秒或带时区的输入都会报 22007；统一解析后按 JDBC 时间类型绑定。
                if (DBColumnUtil.isDateType(DBDialect.DERBY, type)) {
                    LocalDate date = toLocalDate(value);
                    if (date != null) {
                        return java.sql.Date.valueOf(date);
                    }
                } else if (DBColumnUtil.isTimeType(DBDialect.DERBY, type)) {
                    String timeText = toTimeText(value);
                    if (timeText != null) {
                        try {
                            LocalTime time = timeText.indexOf('+') >= 0 || timeText.lastIndexOf('-') > 0
                                    ? OffsetTime.parse(timeText, OFFSET_TIME_FORMATTER).toLocalTime()
                                    : LocalTime.parse(timeText, TIME_FORMATTER);
                            return java.sql.Time.valueOf(time);
                        } catch (DateTimeParseException ignored) {
                        }
                    }
                } else if (DBColumnUtil.isDateTimeType(DBDialect.DERBY, type)) {
                    LocalDateTime dateTime = toLocalDateTime(value);
                    if (dateTime != null) {
                        return java.sql.Timestamp.valueOf(dateTime);
                    }
                }
            }
        }
        return valueStandardization(value);
    }

    /**
     * 值规整化，处理Derby JDBC返回的LOB、XML等标准JDBC扩展类型。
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
    private static List<String> insertColumns(List<DerbyColumn> columns, Map<String, Object> record) {
        // 记录键来自外部文件表头，与实际列名可能存在大小写差异，按大小写不敏感匹配
        Map<String, Object> lookup = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (record != null) {
            lookup.putAll(record);
        }
        return columns.stream()
                .filter(column -> !column.isGenerated())
                .filter(column -> lookup.containsKey(column.getName()))
                .map(DerbyColumn::getName)
                .toList();
    }
}
