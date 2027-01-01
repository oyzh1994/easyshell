package cn.oyzh.easyshell.util.influxdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * InfluxDB 数据工具。
 * <p>
 * 负责结果值规整、InfluxQL 字面量生成与行协议相关格式化。
 * InfluxQL 没有 INSERT 语句，记录写入使用行协议；这里的 SQL 字面量仅用于 SELECT/DELETE 条件。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellInfluxdbDataUtil {

    /**
     * 构造ShellInfluxdbDataUtil实例
     */
    private ShellInfluxdbDataUtil() {
    }

    /**
     * 值规整
     *
     * @param value 原始值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        if (value instanceof byte[] bytes) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        return value;
    }

    /**
     * 格式化展示值
     *
     * @param value  值
     * @param column 字段
     * @return 格式化后的值
     */
    public static Object formatValue(Object value, DBColumn column) {
        Object standardized = valueStandardization(value);
        if (standardized == null) {
            return null;
        }
        if (standardized instanceof Timestamp timestamp) {
            return timestamp.toString();
        }
        if (column != null && ShellInfluxdbHelper.isDateTimeType(column.getType())) {
            Timestamp timestamp = ShellInfluxdbHelper.parseTime(standardized);
            if (timestamp != null) {
                return timestamp.toString();
            }
        }
        return standardized;
    }

    /**
     * 生成 InfluxQL 字面量
     *
     * @param value  值
     * @param column 字段
     * @return 字面量文本
     */
    public static String literal(Object value, DBColumn column) {
        if (value == null) {
            return "NULL";
        }
        Object standardized = valueStandardization(value);
        String type = column == null ? null : ShellInfluxdbHelper.normalizeType(column.getType());
        if ("TAG".equals(type) || "STRING".equals(type)) {
            return ShellInfluxdbHelper.quoteString(String.valueOf(standardized));
        }
        if ("BOOLEAN".equals(type)) {
            if (standardized instanceof Boolean bool) {
                return bool ? "true" : "false";
            }
            return Boolean.parseBoolean(String.valueOf(standardized)) ? "true" : "false";
        }
        if ("TIMESTAMP".equals(type)) {
            Timestamp timestamp = standardized instanceof Timestamp ts ? ts : ShellInfluxdbHelper.parseTime(standardized);
            if (timestamp != null) {
                Long nanos = ShellInfluxdbHelper.timestampNanos(timestamp);
                return nanos == null ? "0" : String.valueOf(nanos);
            }
        }
        if (standardized instanceof Boolean bool) {
            return bool ? "true" : "false";
        }
        if (standardized instanceof Number number) {
            return numberLiteral(number);
        }
        if (standardized instanceof Date date) {
            Long nanos = ShellInfluxdbHelper.timestampNanos(date);
            return nanos == null ? "0" : String.valueOf(nanos);
        }
        if (standardized instanceof Instant instant) {
            Long nanos = ShellInfluxdbHelper.timestampNanos(instant);
            return nanos == null ? "0" : String.valueOf(nanos);
        }
        return ShellInfluxdbHelper.quoteString(String.valueOf(standardized));
    }

    /**
     * 数值字面量
     *
     * @param number 数值
     * @return 字面量文本
     */
    public static String numberLiteral(Number number) {
        if (number instanceof BigDecimal decimal) {
            return decimal.toPlainString();
        }
        if (number instanceof BigInteger integer) {
            return integer.toString() + "i";
        }
        if (number instanceof Double || number instanceof Float) {
            double value = number.doubleValue();
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return "0";
            }
            return new BigDecimal(String.valueOf(number)).toPlainString();
        }
        if (number instanceof Byte || number instanceof Short || number instanceof Integer || number instanceof Long) {
            return number.longValue() + "i";
        }
        return number.toString();
    }

    /**
     * 生成记录条件（SELECT/DELETE 的 WHERE 片段）
     *
     * @param columns 字段列表
     * @param values  条件值
     * @return 条件文本
     */
    public static String toCondition(List<? extends DBColumn> columns, Map<String, Object> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(" AND ");
            }
            DBColumn column = null;
            if (columns != null) {
                for (DBColumn item : columns) {
                    if (item != null && entry.getKey().equalsIgnoreCase(item.getName())) {
                        column = item;
                        break;
                    }
                }
            }
            String name = ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(entry.getKey())
                    ? ShellInfluxdbHelper.TIME_COLUMN : ShellInfluxdbHelper.quote(entry.getKey());
            builder.append(name).append(" = ").append(literal(entry.getValue(), column));
        }
        return builder.toString();
    }

    /**
     * 复制记录值
     *
     * @param columns 字段列表
     * @param values  值集合
     * @return 按字段顺序组织的值集合
     */
    public static Map<String, Object> orderedValues(DBColumns<? extends DBColumn> columns, Map<String, Object> values) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && values != null && values.containsKey(column.getName())) {
                    result.put(column.getName(), values.get(column.getName()));
                }
            }
        }
        if (values != null) {
            for (Map.Entry<String, Object> entry : values.entrySet()) {
                result.putIfAbsent(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }

    /**
     * 格式化文本
     *
     * @param value 值
     * @return 文本
     */
    public static String formatText(Object value) {
        Object standardized = valueStandardization(value);
        if (standardized == null) {
            return "";
        }
        if (standardized instanceof Timestamp timestamp) {
            return timestamp.toString();
        }
        if (standardized instanceof Instant instant) {
            return ShellInfluxdbHelper.parseTime(instant).toString();
        }
        return String.valueOf(standardized);
    }

    /**
     * 生成记录插入文本（InfluxDB 使用行协议写入）
     *
     * @param columns   字段列表
     * @param record    记录
     * @param timestamp 是否包含时间戳
     * @return 行协议文本
     */
    public static String toInsertSql(DBColumns<DBColumn> columns, InfluxdbRecord record,
                                     boolean timestamp) {
        if (record == null) {
            return "";
        }
        Map<String, Object> values = record.getValues();
        String tableName = null;
        if (columns != null && !columns.isEmpty()) {
            tableName = columns.get(0).getTableName();
        }
        if (StringUtil.isBlank(tableName)) {
            return "";
        }
        Object timeValue = timestamp ? values.get(ShellInfluxdbHelper.TIME_COLUMN) : null;
        return ShellInfluxdbHelper.lineProtocol(tableName, columns, values,
                ShellInfluxdbHelper.timestampNanos(timeValue));
    }

    /**
     * 生成记录更新文本（InfluxDB 通过同时间戳/标签覆盖写入或删除后重写）
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 行协议文本
     */
    public static String toUpdateSql(DBColumns<DBColumn> columns, InfluxdbRecord record) {
        return toInsertSql(columns, record, true);
    }

    /**
     * 是否需要引号的列名
     *
     * @param name 列名
     * @return 结果
     */
    public static boolean needQuote(String name) {
        return StringUtil.isBlank(name) || !name.matches("[a-zA-Z_][a-zA-Z0-9_]*")
                || ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(name);
    }
}
