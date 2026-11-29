package cn.oyzh.easyshell.util.db2;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.util.driver.DriverReflectionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.common.util.HexUtil;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.ResultSet;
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
public class ShellDb2DataUtil {

    /**
     * 在结果集仍打开时物化字段值。
     * <p>
     * DB2 JCC 的 CLOB/BLOB/XML 对象依赖所在结果集的生命周期；结果集关闭后再读取
     * 会抛出“已关闭 Lob”。因此记录查询必须在当前行读取期间完成物化。
     *
     * @param resultSet 结果集
     * @param column    字段
     * @return 已物化的字段值
     * @throws SQLException SQL异常
     */
    public static Object materialize(ResultSet resultSet, Db2Column column) throws SQLException {
        Object value = column.isXmlType()
                ? resultSet.getString(column.getName())
                : resultSet.getObject(column.getName());
        return materialize(value);
    }

    /**
     * 将依赖结果集生命周期的 JDBC 大字段转换为普通 Java 值。
     *
     * @param value 字段值
     * @return 物化后的字段值
     * @throws SQLException SQL异常
     */
    public static Object materialize(Object value) throws SQLException {
        if (value instanceof Clob clob) {
            return readClob(clob);
        }
        if (value instanceof Blob blob) {
            return readBlob(blob);
        }
        return value;
    }

    /**
     * 转换为插入sql
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static String toInsertSql(Db2Columns columns, Db2Record record, boolean includeFields) {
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
    public static List<String> toInsertSql(Db2Columns columns, List<Db2Record> records) {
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
    public static List<String> toInsertSql(Db2Columns columns, List<Db2Record> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        for (Db2Record record : records) {
            list.add(Db2InsertSqlBuilder.build(columns, record.toMap(), includeFields));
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
    public static String toUpdateSql(Db2Columns columns, Db2Record record) {
        Db2RecordPrimaryKey primaryKey = ShellDb2Util.initPrimaryKey(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder();
        builder.append("UPDATE ")
                .append(DBUtil.wrap(columns.schema(), tableName, DBDialect.DB2))
                .append(" SET ");
        boolean doSet = false;
        for (Db2Column column : columns) {
            if (!column.isDmlWritable()) {
                continue;
            }
            if (primaryKey != null && column == primaryKey.getColumn()) {
                continue;
            }
            Object value = record.getValue(column.getName());
            value = valueStandardization(value);
            value = parameterizedForSql(column, value);
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2));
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
            for (Db2Column column : columns) {
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2));
                builder.append(" = ");
                Object value = record.getValue(column.getName());
                value = valueStandardization(value);
                value = parameterizedForSql(column, value);
                builder.append(value);
            }
        } else {
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.DB2));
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
        if (DriverReflectionUtil.isType(value, "db2.sql.TIMESTAMP")) {
            try {
                return DriverReflectionUtil.invoke(value, "timestampValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.TIMESTAMPTZ")) {
            try {
                Object dateTime = DriverReflectionUtil.invoke(value, "offsetDateTimeValue");
                return ((OffsetDateTime) dateTime).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                try {
                    Object dateTime = DriverReflectionUtil.invoke(value, "zonedDateTimeValue");
                    return ((java.time.ZonedDateTime) dateTime).toOffsetDateTime()
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return value.toString();
                }
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.INTERVALYM", "db2.sql.INTERVALDS")) {
            return value.toString();
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.ROWID")) {
            try {
                return DriverReflectionUtil.invoke(value, "stringValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.xdb.XMLType")) {
            try {
                return DriverReflectionUtil.invoke(value, "getStringVal");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.DATE")) {
            try {
                return DriverReflectionUtil.invoke(value, "timestampValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value.toString();
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.NUMBER")) {
            try {
                return DriverReflectionUtil.invoke(value, "bigDecimalValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.BINARY_FLOAT")) {
            try {
                return DriverReflectionUtil.invoke(value, "floatValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.BINARY_DOUBLE")) {
            try {
                return DriverReflectionUtil.invoke(value, "doubleValue");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.RAW")) {
            try {
                return DriverReflectionUtil.invoke(value, "toJdbc");
            } catch (ReflectiveOperationException | RuntimeException ex) {
                return value;
            }
        }
        try {
            return materialize(value);
        } catch (SQLException ex) {
            String type = value instanceof Clob ? "CLOB" : "BLOB";
            throw new IllegalArgumentException("Unable to read Db2 " + type + " value", ex);
        }
    }

    /**
     * 值规整化，处理需要连接上下文的TIMESTAMP WITH LOCAL TIME ZONE等类型。
     *
     * @param connection 连接
     * @param value      值
     * @return 规整后的值
     */
    public static Object valueStandardization(Connection connection, Object value) {
        if (DriverReflectionUtil.isType(value, "db2.sql.TIMESTAMPTZ")) {
            try {
                Object dateTime = DriverReflectionUtil.invoke(value, "offsetDateTimeValue", connection);
                return ((OffsetDateTime) dateTime).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                try {
                    Object dateTime = DriverReflectionUtil.invoke(value, "zonedDateTimeValue");
                    return ((java.time.ZonedDateTime) dateTime).toOffsetDateTime()
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    try {
                        return DriverReflectionUtil.invoke(value, "stringValue", connection);
                    } catch (ReflectiveOperationException | RuntimeException ignoredAgain) {
                        return value.toString();
                    }
                }
            }
        }
        if (DriverReflectionUtil.isType(value, "db2.sql.TIMESTAMPLTZ")) {
            try {
                return DriverReflectionUtil.invoke(value, "localDateTimeValue", connection);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                try {
                    return DriverReflectionUtil.invoke(value, "timestampValue", connection);
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return value;
                }
            }
        }
        return valueStandardization(value);
    }

    /**
     * 读取 CLOB 内容，优先使用字符流，避免大字段长度超出 int 范围。
     *
     * @param clob CLOB
     * @return 字符内容
     * @throws SQLException SQL异常
     */
    private static String readClob(Clob clob) throws SQLException {
        try (Reader reader = clob.getCharacterStream()) {
            if (reader == null) {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            }
            StringBuilder builder = new StringBuilder();
            char[] buffer = new char[8192];
            int length;
            while ((length = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, length);
            }
            return builder.toString();
        } catch (IOException ex) {
            throw new SQLException("Unable to read Db2 CLOB stream", ex);
        }
    }

    /**
     * 读取 BLOB 内容。
     *
     * @param blob BLOB
     * @return 二进制内容
     * @throws SQLException SQL异常
     */
    private static byte[] readBlob(Blob blob) throws SQLException {
        try (InputStream inputStream = blob.getBinaryStream()) {
            if (inputStream == null) {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            }
            return inputStream.readAllBytes();
        } catch (IOException ex) {
            throw new SQLException("Unable to read Db2 BLOB stream", ex);
        }
    }

    /** 生成Db2 SQL值，日期和二进制使用Db2原生函数，避免依赖NLS_DATE_FORMAT。 */
    public static Object parameterizedForSql(Db2Column column, Object value) {
        if (value == null) {
            return "NULL";
        }
        if (column.isObjectType() || column.isCollectionType()) {
            return Db2ComplexValueUtil.toSqlLiteral(column, value);
        }
        if (value instanceof Boolean bool) {
            return bool ? "TRUE" : "FALSE";
        }
        String type = sqlType(column);
        if (DriverReflectionUtil.isType(value, "db2.sql.INTERVALYM", "db2.sql.INTERVALDS")) {
            return intervalLiteral(type, value.toString());
        }
        if (isIntervalYm(type) || isIntervalDs(type)) {
            return intervalLiteral(type, value.toString());
        }
        if (isRowId(type)) {
            if (DriverReflectionUtil.isType(value, "db2.sql.ROWID")) {
                try {
                    return quote(String.valueOf(DriverReflectionUtil.invoke(value, "stringValue")));
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    return quote(value.toString());
                }
            }
            return quote(value.toString());
        }
        if (isXmlType(type)) {
            String xml = DriverReflectionUtil.isType(value, "db2.xdb.XMLType")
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
                return "TO_DATE('" + date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                        + "','YYYY-MM-DD HH24:MI:SS')";
            }
            if (value instanceof CharSequence) {
                return "TO_DATE('" + value + "','YYYY-MM-DD HH24:MI:SS')";
            }
        }
        if (column.supportTimestamp()) {
            if (DriverReflectionUtil.isType(value, "db2.sql.TIMESTAMPTZ")) {
                try {
                    Object dateTime = DriverReflectionUtil.invoke(value, "offsetDateTimeValue");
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
        return DBUtil.wrapData(value, DBDialect.DB2);
    }

    private static String sqlType(Db2Column column) {
        return column.getType() == null ? "" : column.getType().toUpperCase(Locale.ROOT);
    }

    private static boolean isIntervalYm(String type) {
        return StringUtil.contains(type, "INTERVAL YEAR");
    }

    private static boolean isIntervalDs(String type) {
        return StringUtil.contains(type, "INTERVAL DAY");
    }

    private static boolean isRowId(String type) {
        return StringUtil.equalsAnyIgnoreCase(type, "ROWID", "UROWID");
    }

    private static boolean isXmlType(String type) {
        return StringUtil.contains(type, "XMLTYPE");
    }

    private static boolean isJson(String type) {
        return StringUtil.equalsIgnoreCase(type, "JSON");
    }

    private static boolean isVector(String type) {
        return StringUtil.equalsIgnoreCase(type, "VECTOR");
    }

    private static boolean isTimestampTz(String type) {
        return StringUtil.contains(type, "TIMESTAMP")
                && StringUtil.contains(type, "WITH TIME ZONE")
                && !StringUtil.contains(type, "LOCAL TIME ZONE");
    }

    private static String intervalLiteral(String type, String value) {
        if (isIntervalYm(type)) {
            return "INTERVAL " + quote(value) + " YEAR TO MONTH";
        }
        return "INTERVAL " + quote(value) + " DAY TO SECOND(6)";
    }

    private static String xmlValue(Object xmlType) {
        try {
            return String.valueOf(DriverReflectionUtil.invoke(xmlType, "getStringVal"));
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return xmlType.toString();
        }
    }

    private static String quote(String value) {
        return DBUtil.wrapString(value, DBDialect.DB2);
    }

    private static String timestampTzLiteral(OffsetDateTime value) {
        return "TO_TIMESTAMP_TZ('" + value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSSXXX"))
                + "','YYYY-MM-DD HH24:MI:SS.FF6TZH:TZM')";
    }

    private static String timestampTzLiteral(String value) {
        try {
            return timestampTzLiteral(OffsetDateTime.parse(value));
        } catch (Exception ignored) {
            return "TO_TIMESTAMP_TZ('" + value.replaceFirst("T", " ").replace("'", "''")
                    + "','YYYY-MM-DD HH24:MI:SS.FF6TZH:TZM')";
        }
    }

    private static String timestampLiteral(LocalDateTime value) {
        return "TO_TIMESTAMP('" + value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS"))
                + "','YYYY-MM-DD HH24:MI:SS.FF6')";
    }

    private static String timestampLiteral(String value) {
        return "TO_TIMESTAMP('" + value.replaceFirst("T", " ").replace("'", "''")
                + "','YYYY-MM-DD HH24:MI:SS.FF6')";
    }
}
