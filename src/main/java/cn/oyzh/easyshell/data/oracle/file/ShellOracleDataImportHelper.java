package cn.oyzh.easyshell.data.oracle.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.util.oracle.ShellOracleComplexValueUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.util.DBDataUtil;
import cn.oyzh.fx.db.util.DBUtil;

import java.text.ParseException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Oracle数据导入助手
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class ShellOracleDataImportHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellOracleDataImportHelper() {
    }

    /**
     * 参数化
     *
     * @param column 字段
     * @param value  值
     * @param config 导入配置
     * @return 参数化后的值
     * @throws ParseException 解析异常
     */
    public static Object parameterized(OracleColumn column, Object value, DBDataImportConfig config) throws ParseException {
        if (value == null) {
            return null;
        }
        if (value.toString().isEmpty() && !column.supportString() && !column.supportText()) {
            return null;
        }
        if (column.isObjectType() || column.isCollectionType()) {
            String json = value instanceof CharSequence sequence
                    ? DBDataUtil.normalizeJson(sequence.toString()) : JSONUtil.toJson(value);
            return ShellOracleComplexValueUtil.toSqlLiteral(column, json);
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean bool) {
                return bool ? "TRUE" : "FALSE";
            }
            if (value instanceof Number number) {
                return number.intValue() != 0 ? "TRUE" : "FALSE";
            }
            String text = value.toString().trim();
            if ("1".equals(text) || "true".equalsIgnoreCase(text)) {
                return "TRUE";
            }
            if ("0".equals(text) || "false".equalsIgnoreCase(text)) {
                return "FALSE";
            }
        }
        String type = column.getType() == null ? "" : column.getType().toUpperCase(Locale.ROOT);
        if (isIntervalYm(type)) {
            return "INTERVAL " + DBUtil.wrapString(value.toString(), DBDialect.ORACLE) + " YEAR TO MONTH";
        }
        if (isIntervalDs(type)) {
            return "INTERVAL " + DBUtil.wrapString(value.toString(), DBDialect.ORACLE) + " DAY TO SECOND(6)";
        }
        if (isRowId(type)) {
            return DBUtil.wrapString(value.toString(), DBDialect.ORACLE);
        }
        if (isXmlType(type)) {
            String xml = value instanceof CharSequence sequence
                    ? TextUtil.unescape(sequence.toString()) : value.toString();
            return "XMLTYPE(" + DBUtil.wrapString(xml, DBDialect.ORACLE) + ")";
        }
        if (isVector(type)) {
            return "TO_VECTOR(" + DBUtil.wrapString(value.toString(), DBDialect.ORACLE) + ")";
        }
        if (column.supportJson()) {
            String json = value instanceof CharSequence sequence
                    ? DBDataUtil.normalizeJson(sequence.toString()) : JSONUtil.toJson(value);
            return "JSON(" + DBUtil.wrapString(json, DBDialect.ORACLE) + ")";
        }
        if (column.isDateType()) {
            if (value instanceof CharSequence date) {
                Date date1 = DateUtil.parse(date, config.getDateFormat());
                return "TO_DATE('" + DateUtil.format(date1, "yyyy-MM-dd HH:mm:ss") + "','YYYY-MM-DD HH24:MI:SS')";
            }
            if (value instanceof Date date) {
                return "TO_DATE('" + DateUtil.format(date, "yyyy-MM-dd HH:mm:ss") + "','YYYY-MM-DD HH24:MI:SS')";
            }
        }
        if (column.supportTimestamp()) {
            if (value instanceof CharSequence date) {
                OffsetDateTime offsetDateTime = parseOffsetDateTime(date.toString(), config.getDateFormat());
                if (offsetDateTime != null) {
                    if (isTimestampTz(column)) {
                        return timestampTzLiteral(offsetDateTime);
                    }
                    return timestampLiteral(offsetDateTime.toLocalDateTime());
                }
                LocalDateTime date1 = parseLocalDateTime(date.toString(), config.getDateFormat());
                return timestampLiteral(date1);
            }
            if (value instanceof Date date) {
                return timestampLiteral(new java.sql.Timestamp(date.getTime()).toLocalDateTime());
            }
            if (value instanceof OffsetDateTime date) {
                if (isTimestampTz(column)) {
                    return timestampTzLiteral(date);
                }
                return timestampLiteral(date.toLocalDateTime());
            }
            if (value instanceof Instant date) {
                return timestampLiteral(date.atOffset(ZoneOffset.UTC).toLocalDateTime());
            }
        }
        if (column.supportBinary()) {
            byte[] bytes = value instanceof byte[] array ? array
                    : HexUtil.decodeHexStr(value.toString().replaceFirst("^(?i)0x", ""));
            return "HEXTORAW('" + HexUtil.encodeHexStr(bytes, false) + "')";
        }
        if (column.supportString()) {
            // 导出端不再写入 \n / \" 等可见转义，这里不能再反转义，否则会破坏原始反斜杠。
            return DBUtil.wrapString(value.toString(), DBDialect.ORACLE);
        }
        if (value instanceof CharSequence sequence) {
            return DBUtil.wrapString(sequence.toString(), DBDialect.ORACLE);
        }
        return DBUtil.wrapData(value, DBDialect.ORACLE);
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
     * 判断是否为TimestampTz
     *
     * @param column 列
     * @return 是否满足条件
     */
    private static boolean isTimestampTz(OracleColumn column) {
        String type = column.getType();
        return type != null && type.toUpperCase(Locale.ROOT).contains("WITH TIME ZONE");
    }

    /**
     * 判断是否为间隔Ym
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isIntervalYm(String type) {
        return type.contains("INTERVAL YEAR");
    }

    /**
     * 判断是否为间隔Ds
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isIntervalDs(String type) {
        return type.contains("INTERVAL DAY");
    }

    /**
     * 判断是否为行标识
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isRowId(String type) {
        return "ROWID".equals(type) || "UROWID".equals(type);
    }

    /**
     * 判断是否为XML类型
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isXmlType(String type) {
        return type.contains("XMLTYPE");
    }

    /**
     * 判断是否为Vector
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isVector(String type) {
        return "VECTOR".equals(type);
    }

    /**
     * 解析偏移量日期时间
     *
     * @param value 值
     * @param dateFormat 日期格式
     * @return 处理结果
     */
    private static OffsetDateTime parseOffsetDateTime(String value, String dateFormat) {
        List<DateTimeFormatter> formatters = new ArrayList<>();
        formatters.add(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS XXX", Locale.ROOT));
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS XXX", Locale.ROOT));
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss XXX", Locale.ROOT));
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSSXXX", Locale.ROOT));
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSXXX", Locale.ROOT));
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ssXXX", Locale.ROOT));
        if (StringUtil.isNotBlank(dateFormat)
                && !dateFormat.contains("X") && !dateFormat.contains("Z")) {
            formatters.add(DateTimeFormatter.ofPattern(dateFormat + " XXX", Locale.ROOT));
        }
        for (DateTimeFormatter formatter : formatters) {
            try {
                return OffsetDateTime.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return null;
    }

    /**
     * 解析Local日期时间
     *
     * @param value 值
     * @param dateFormat 日期格式
     * @return 处理结果
     * @throws ParseException 异常
     */
    private static LocalDateTime parseLocalDateTime(String value, String dateFormat) throws ParseException {
        List<DateTimeFormatter> formatters = new ArrayList<>();
        formatters.add(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS", Locale.ROOT));
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT));
        formatters.add(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT));
        for (DateTimeFormatter formatter : formatters) {
            try {
                return LocalDateTime.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        try {
            return DateUtil.parseLocalDateTime(value, dateFormat);
        } catch (Exception ex) {
            throw new ParseException("Unable to parse Oracle timestamp value: " + value, 0);
        }
    }

    /**
     * 转换为插入sql
     *
     * @param columns 字段列表
     * @param records 记录
     * @param config  配置
     * @return 插入sql
     * @throws Exception 异常
     */
    public static List<String> toInsertSql(DBColumns<OracleColumn> columns, List<OracleRecord> records, DBDataImportConfig config) throws Exception {
        List<String> insertSql = new ArrayList<>();
        List<OracleColumn> columnList = columns.stream()
                .filter(OracleColumn::isDmlWritable)
                .toList();
        if (columnList.isEmpty()) {
            return insertSql;
        }
        for (OracleRecord record : records) {
            StringBuilder sql = new StringBuilder("INSERT INTO ");
            sql.append(DBUtil.wrap(columns.tableName(), DBDialect.ORACLE));
            sql.append("(");
            for (OracleColumn column : columnList) {
                sql.append(DBUtil.wrap(column.getName(), DBDialect.ORACLE)).append(", ");
            }
            sql.deleteCharAt(sql.length() - 2);
            sql.append(") VALUES (");
            for (OracleColumn column : columnList) {
                Object val = record.getValue(column.getName());
                if (!(val instanceof CharSequence text && text.isEmpty()
                        && (column.supportString() || column.supportText()))) {
                    val = DBUtil.unwrapData(val, DBDialect.ORACLE);
                }
                val = parameterized(column, val, config);
                sql.append(val == null ? "NULL" : val).append(", ");
            }
            sql.deleteCharAt(sql.length() - 2);
            sql.append(")");
            insertSql.add(sql.toString());
        }
        return insertSql;
    }
}
