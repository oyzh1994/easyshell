package cn.oyzh.easyshell.util.oracle;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.oracle.record.OracleRecord;
import cn.oyzh.easyshell.oracle.record.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.util.driver.ShellDriverReflectionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.common.util.HexUtil;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleDataUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellOracleDataUtil() {
    }

    /**
     * 转换为插入sql
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static String toInsertSql(DBColumns<OracleColumn> columns, OracleRecord record, boolean includeFields) {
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
    public static List<String> toInsertSql(DBColumns<OracleColumn> columns, List<OracleRecord> records) {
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
    public static List<String> toInsertSql(DBColumns<OracleColumn> columns, List<OracleRecord> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        for (OracleRecord record : records) {
            list.add(ShellOracleInsertSqlBuilder.build(columns, record.toMap(), includeFields));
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
    public static String toUpdateSql(DBColumns<OracleColumn> columns, OracleRecord record) {
        OracleRecordPrimaryKey primaryKey = ShellOracleUtil.initPrimaryKey(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder();
        builder.append("UPDATE ")
                .append(DBUtil.wrap(columns.schema(), tableName, DBDialect.ORACLE))
                .append(" SET ");
        boolean doSet = false;
        for (OracleColumn column : columns) {
            if (!column.isDmlWritable()) {
                continue;
            }
            if (primaryKey != null && column == primaryKey.getColumn()) {
                continue;
            }
            Object value = record.getValue(column.getName());
            value = valueStandardization(value);
            value = parameterizedForSql(column, value);
            builder.append(DBUtil.wrap(column.getName(), DBDialect.ORACLE));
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
            for (OracleColumn column : columns) {
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                builder.append(DBUtil.wrap(column.getName(), DBDialect.ORACLE));
                builder.append(" = ");
                Object value = record.getValue(column.getName());
                value = valueStandardization(value);
                value = parameterizedForSql(column, value);
                builder.append(value);
            }
        } else {
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.ORACLE));
            builder.append(" = ");
            Object value = parameterizedForSql(primaryKey.getColumn(), primaryKey.getData());
            builder.append(value);
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 值规整化
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.TIMESTAMP")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "timestampValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.TIMESTAMPTZ")) {
            try {
                Object dateTime = ShellDriverReflectionUtil.invoke(value, "offsetDateTimeValue");
                return ((OffsetDateTime) dateTime).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                try {
                    Object dateTime = ShellDriverReflectionUtil.invoke(value, "zonedDateTimeValue");
                    return ((java.time.ZonedDateTime) dateTime).toOffsetDateTime()
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return value.toString();
                }
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.INTERVALYM", "oracle.sql.INTERVALDS")) {
            return value.toString();
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.ROWID")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "stringValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.xdb.XMLType")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "getStringVal");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.DATE")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "timestampValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.NUMBER")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "bigDecimalValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.BINARY_FLOAT")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "floatValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.BINARY_DOUBLE")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "doubleValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.RAW")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "toJdbc");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (value instanceof Clob clob) {
            try {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            } catch (SQLException ex) {
                throw new IllegalArgumentException("Unable to read Oracle CLOB value", ex);
            }
        }
        if (value instanceof Blob blob) {
            try {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            } catch (SQLException ex) {
                throw new IllegalArgumentException("Unable to read Oracle BLOB value", ex);
            }
        }
        return value;
    }

    /**
     * 值规整化，处理需要连接上下文的TIMESTAMP WITH LOCAL TIME ZONE等类型。
     *
     * @param connection 连接
     * @param value      值
     * @return 规整后的值
     */
    public static Object valueStandardization(Connection connection, Object value) {
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.TIMESTAMPTZ")) {
            try {
                Object dateTime = ShellDriverReflectionUtil.invoke(value, "offsetDateTimeValue", connection);
                return ((OffsetDateTime) dateTime).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                try {
                    Object dateTime = ShellDriverReflectionUtil.invoke(value, "zonedDateTimeValue");
                    return ((java.time.ZonedDateTime) dateTime).toOffsetDateTime()
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    try {
                        return ShellDriverReflectionUtil.invoke(value, "stringValue", connection);
                    } catch (ReflectiveOperationException | RuntimeException ignoredAgain) {
                        return value.toString();
                    }
                }
            }
        }
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.TIMESTAMPLTZ")) {
            try {
                return ShellDriverReflectionUtil.invoke(value, "localDateTimeValue", connection);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                try {
                    return ShellDriverReflectionUtil.invoke(value, "timestampValue", connection);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return value;
                }
            }
        }
        return valueStandardization(value);
    }

    /**
     * 生成Oracle SQL值，日期和二进制使用Oracle原生函数，避免依赖NLS_DATE_FORMAT。
     *
     * @param column 列
     * @param value 值
     */
    public static Object parameterizedForSql(OracleColumn column, Object value) {
        if (value == null) {
            return "NULL";
        }
        if (column.isObjectType() || column.isCollectionType()) {
            // 类型名不带所有者：生成的 SQL 既用于同模式编辑，也用于跨模式传输/导入，
            // 带上源模式前缀会在目标模式执行时报 ORA-00904（标识符无效）。
            return ShellOracleComplexValueUtil.toSqlLiteral(column, value, false);
        }
        if (value instanceof Boolean bool) {
            return bool ? "TRUE" : "FALSE";
        }
        String type = sqlType(column);
        if (ShellDriverReflectionUtil.isType(value, "oracle.sql.INTERVALYM", "oracle.sql.INTERVALDS")) {
            return intervalLiteral(type, value.toString());
        }
        if (isIntervalYm(type) || isIntervalDs(type)) {
            return intervalLiteral(type, value.toString());
        }
        if (isRowId(type)) {
            if (ShellDriverReflectionUtil.isType(value, "oracle.sql.ROWID")) {
                try {
                    return quote(String.valueOf(ShellDriverReflectionUtil.invoke(value, "stringValue")));
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return quote(value.toString());
                }
            }
            return quote(value.toString());
        }
        if (isXmlType(type)) {
            String xml = ShellDriverReflectionUtil.isType(value, "oracle.xdb.XMLType")
                    ? xmlValue(value) : value.toString();
            return "XMLTYPE(" + quote(xml) + ")";
        }
        if (isJson(type)) {
            String json = value instanceof CharSequence sequence ? sequence.toString() : JSONUtil.toJson(value);
            return "JSON(" + quote(json) + ")";
        }
        if (isVector(type)) {
            return "TO_VECTOR(" + quote(value.toString()) + ")";
        }
        if (column.supportBinary()) {
            byte[] bytes = value instanceof byte[] array ? array : HexUtil.decodeHexStr(value.toString());
            return "HEXTORAW('" + HexUtil.encodeHexStr(bytes, false) + "')";
        }
        if (column.isDateType()) {
            if (value instanceof Date date) {
                return "TO_DATE('" + DateUtil.format(date, "yyyy-MM-dd HH:mm:ss") + "','YYYY-MM-DD HH24:MI:SS')";
            }
            if (value instanceof LocalDateTime date) {
                return "TO_DATE('" + date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT))
                        + "','YYYY-MM-DD HH24:MI:SS')";
            }
            if (value instanceof CharSequence) {
                return "TO_DATE('" + value + "','YYYY-MM-DD HH24:MI:SS')";
            }
        }
        if (column.supportTimestamp()) {
            if (ShellDriverReflectionUtil.isType(value, "oracle.sql.TIMESTAMPTZ")) {
                try {
                    Object dateTime = ShellDriverReflectionUtil.invoke(value, "offsetDateTimeValue");
                    return timestampTzLiteral((OffsetDateTime) dateTime);
                } catch (ReflectiveOperationException | RuntimeException ex) {
                    return timestampTzLiteral(value.toString());
                }
            }
            if (value instanceof OffsetDateTime date) {
                return timestampTzLiteral(date);
            }
            if (value instanceof Instant date) {
                return timestampLiteral(date.atOffset(ZoneOffset.UTC).toLocalDateTime());
            }
            if (value instanceof Date date) {
                return timestampLiteral(new java.sql.Timestamp(date.getTime()).toLocalDateTime());
            }
            if (value instanceof LocalDateTime date) {
                return timestampLiteral(date);
            }
            if (value instanceof CharSequence sequence) {
                String text = sequence.toString().trim();
                if (isTimestampTz(type)) {
                    return timestampTzLiteral(text);
                }
                return timestampLiteral(text);
            }
        }
        if (value instanceof CharSequence sequence) {
            return quote(sequence.toString());
        }
        return DBUtil.wrapData(value, DBDialect.ORACLE);
    }

    /**
     * 获取SQL类型
     *
     * @param column 列
     * @return 结果字符串
     */
    private static String sqlType(OracleColumn column) {
        return column.getType() == null ? "" : column.getType().toUpperCase(Locale.ROOT);
    }

    /**
     * 判断是否为间隔Ym
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isIntervalYm(String type) {
        return StringUtil.contains(type, "INTERVAL YEAR");
    }

    /**
     * 判断是否为间隔Ds
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isIntervalDs(String type) {
        return StringUtil.contains(type, "INTERVAL DAY");
    }

    /**
     * 判断是否为行标识
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isRowId(String type) {
        return StringUtil.equalsAnyIgnoreCase(type, "ROWID", "UROWID");
    }

    /**
     * 判断是否为XML类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isXmlType(String type) {
        return StringUtil.contains(type, "XMLTYPE");
    }

    /**
     * 判断是否为JSON
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isJson(String type) {
        return StringUtil.equalsIgnoreCase(type, "JSON");
    }

    /**
     * 判断是否为Vector
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isVector(String type) {
        return StringUtil.equalsIgnoreCase(type, "VECTOR");
    }

    /**
     * 判断是否为TimestampTz
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isTimestampTz(String type) {
        return StringUtil.contains(type, "TIMESTAMP")
                && StringUtil.contains(type, "WITH TIME ZONE")
                && !StringUtil.contains(type, "LOCAL TIME ZONE");
    }

    /**
     * 获取间隔Literal
     *
     * @param type 类型
     * @param value 值
     * @return 结果字符串
     */
    private static String intervalLiteral(String type, String value) {
        if (isIntervalYm(type)) {
            return "INTERVAL " + quote(value) + " YEAR TO MONTH";
        }
        return "INTERVAL " + quote(value) + " DAY TO SECOND(6)";
    }

    /**
     * 获取XML值
     *
     * @param xmlType XML类型
     * @return 结果字符串
     */
    private static String xmlValue(Object xmlType) {
        try {
            return String.valueOf(ShellDriverReflectionUtil.invoke(xmlType, "getStringVal"));
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return xmlType.toString();
        }
    }

    /**
     * 引用
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String quote(String value) {
        return DBUtil.wrapString(value, DBDialect.ORACLE);
    }

    /**
     * 获取timestampTzLiteral
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String timestampTzLiteral(OffsetDateTime value) {
        return "TO_TIMESTAMP_TZ('" + value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSSXXX", Locale.ROOT))
                + "','YYYY-MM-DD HH24:MI:SS.FF6TZH:TZM')";
    }

    /**
     * 获取timestampTzLiteral
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String timestampTzLiteral(String value) {
        try {
            return timestampTzLiteral(OffsetDateTime.parse(value));
        } catch (Exception ignored) {
            return "TO_TIMESTAMP_TZ('" + value.replaceFirst("T", " ").replace("'", "''")
                    + "','YYYY-MM-DD HH24:MI:SS.FF6TZH:TZM')";
        }
    }

    /**
     * 获取timestampLiteral
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String timestampLiteral(LocalDateTime value) {
        return "TO_TIMESTAMP('" + value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS", Locale.ROOT))
                + "','YYYY-MM-DD HH24:MI:SS.FF6')";
    }

    /**
     * 获取timestampLiteral
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String timestampLiteral(String value) {
        return "TO_TIMESTAMP('" + value.replaceFirst("T", " ").replace("'", "''")
                + "','YYYY-MM-DD HH24:MI:SS.FF6')";
    }
}
