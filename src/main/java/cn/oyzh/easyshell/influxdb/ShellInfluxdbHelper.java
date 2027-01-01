package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.fx.db.column.DBColumn;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * InfluxDB 连接辅助工具。
 * <p>
 * InfluxDB 通过 HTTP API 访问（{@code /ping}、{@code /query}、{@code /write}），
 * 这里统一处理连接地址、InfluxQL 标识符/字符串转义、行协议编解码与时间换算。
 * InfluxQL 与标准 SQL 存在明显差异：标识符用双引号、字符串字面量用单引号、
 * 不支持 INSERT/UPDATE，写入只能通过行协议（line protocol）。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellInfluxdbHelper {

    /**
     * 默认端口
     */
    public static final int DEFAULT_PORT = 8086;

    /**
     * 默认数据库名称（未填数据库时使用）
     */
    public static final String DEFAULT_DATABASE = "demo";

    /**
     * 默认用户
     */
    public static final String DEFAULT_USER = "admin";

    /**
     * 默认密码
     */
    public static final String DEFAULT_PASSWORD = "";

    /**
     * 时间列名称
     */
    public static final String TIME_COLUMN = "time";

    /**
     * 标识符最大长度
     */
    public static final int MAX_IDENTIFIER_LENGTH = 255;

    /**
     * 私有构造，禁止实例化
     */
    private ShellInfluxdbHelper() {
    }

    /**
     * 构造 InfluxDB 连接配置
     *
     * @param connect 连接对象
     * @return 连接配置
     */
    public static ShellInfluxdbConnConfig connConfig(ShellConnect connect) {
        ShellInfluxdbConnConfig config = new ShellInfluxdbConnConfig();
        config.setType(connect.getType());
        config.setHost(connect.hostIp());
        config.setPort(connect.hostPort());
        config.setUser(connect.getUser());
        config.setPassword(connect.getPassword());
        config.setDatabase(connect.getDatabase());
        config.setEnv(connect.getEnvironment());
        config.setUseSSL(connect.isSSLMode());
        config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
        return config;
    }

    /**
     * 构造 HTTP 基础地址
     *
     * @param connect 连接对象
     * @return 基础地址，例如 http://127.0.0.1:8086
     */
    public static String baseUrl(ShellConnect connect) {
        if (connect == null) {
            return null;
        }
        String host = StringUtil.blankToDefault(connect.hostIp(), "127.0.0.1").trim();
        int port = connect.hostPort() <= 0 ? DEFAULT_PORT : connect.hostPort();
        String scheme = connect.isSSLMode() ? "https" : "http";
        return scheme + "://" + host + ":" + port;
    }

    /**
     * 构造 HTTP 基础地址
     *
     * @param config 连接配置
     * @return 基础地址
     */
    public static String baseUrl(ShellInfluxdbConnConfig config) {
        if (config == null) {
            return null;
        }
        if (StringUtil.isNotBlank(config.getUrl())) {
            return config.getUrl();
        }
        String host = StringUtil.blankToDefault(config.getHost(), "127.0.0.1").trim();
        int port = config.getPort() == null || config.getPort() <= 0 ? DEFAULT_PORT : config.getPort();
        String scheme = config.isUseSSL() ? "https" : "http";
        return scheme + "://" + host + ":" + port;
    }

    /**
     * 构造连接展示地址
     *
     * @param config 连接配置
     * @return 连接地址
     */
    public static String connectionUrl(ShellInfluxdbConnConfig config) {
        return baseUrl(config);
    }

    /**
     * 默认环境参数
     *
     * @return 空字符串
     */
    public static String defaultEnvironment() {
        return "";
    }
    /**
     * 引用 InfluxQL 标识符（双引号，内部双引号用反斜杠转义）
     *
     * @param identifier 标识符
     * @return 引用后的标识符
     */
    public static String quote(String identifier) {
        if (identifier == null) {
            return "\"\"";
        }
        return "\"" + identifier.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * 转义 InfluxQL 字符串字面量（单引号，返回带引号的字面量）
     *
     * @param value 字符串
     * @return 字符串字面量
     */
    public static String quoteString(String value) {
        if (value == null) {
            return "''";
        }
        return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'";
    }

    /**
     * 转义行协议中的 measurement 名称
     *
     * @param value 名称
     * @return 转义后的名称
     */
    public static String escapeMeasurement(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace(",", "\\,").replace(" ", "\\ ");
    }

    /**
     * 转义行协议中的 tag 或 field key
     *
     * @param value 名称
     * @return 转义后的名称
     */
    public static String escapeKey(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace(",", "\\,").replace("=", "\\=")
                .replace(" ", "\\ ").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r");
    }

    /**
     * 转义行协议中的 tag 值
     *
     * @param value 名称
     * @return 转义后的值
     */
    public static String escapeTagValue(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace(",", "\\,").replace("=", "\\=")
                .replace(" ", "\\ ").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r");
    }

    /**
     * 转义行协议中的字符串字段值
     *
     * @param value 值
     * @return 转义后的值
     */
    public static String escapeFieldString(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    /**
     * 构造行协议数据点
     * <p>
     * 标签按 key 排序保证同一序列顺序稳定，字段按 key 排序；空值字段会被跳过。
     * InfluxDB 要求每个写入点至少包含一个字段，无有效字段时抛出异常。
     *
     * @param measurement 表（measurement）名称
     * @param columns     列定义（用于区分 TAG 与字段类型）
     * @param values      记录值
     * @param timestamp   时间戳（纳秒），为空时由服务端取当前时间
     * @return 行协议文本
     */
    public static String lineProtocol(String measurement, List<? extends DBColumn> columns,
                                      Map<String, Object> values, Long timestamp) {
        if (StringUtil.isBlank(measurement)) {
            throw new ShellException("InfluxDB measurement name is required");
        }
        if (values == null || values.isEmpty()) {
            throw new ShellException("InfluxDB point requires at least one field");
        }
        Map<String, String> tags = new LinkedHashMap<>();
        Map<String, String> fields = new LinkedHashMap<>();
        List<String> keyOrder = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && StringUtil.isNotBlank(column.getName())) {
                    keyOrder.add(column.getName());
                }
            }
        }
        for (String key : values.keySet()) {
            if (!keyOrder.contains(key)) {
                keyOrder.add(key);
            }
        }
        keyOrder.sort(String::compareTo);
        String timeColumn = null;
        Object timeValue = null;
        for (String key : keyOrder) {
            if (TIME_COLUMN.equalsIgnoreCase(key)) {
                timeColumn = key;
                timeValue = values.get(key);
                continue;
            }
            Object value = values.get(key);
            if (value == null) {
                continue;
            }
            DBColumn column = columnOf(columns, key);
            if (column instanceof InfluxdbColumn influxdbColumn && influxdbColumn.isTag()) {
                String text = String.valueOf(value);
                if (!text.isEmpty()) {
                    tags.put(key, text);
                }
                continue;
            }
            String field = fieldValue(value);
            if (field != null) {
                fields.put(key, field);
            }
        }
        if (fields.isEmpty()) {
            throw new ShellException("InfluxDB point requires at least one field");
        }
        StringBuilder builder = new StringBuilder(escapeMeasurement(measurement));
        if (!tags.isEmpty()) {
            for (Map.Entry<String, String> entry : tags.entrySet()) {
                builder.append(',').append(escapeKey(entry.getKey())).append('=')
                        .append(escapeTagValue(entry.getValue()));
            }
        }
        builder.append(' ');
        boolean first = true;
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            if (!first) {
                builder.append(',');
            }
            first = false;
            builder.append(escapeKey(entry.getKey())).append('=').append(entry.getValue());
        }
        Long nanos = timestamp;
        if (nanos == null && timeColumn != null) {
            nanos = timestampNanos(timeValue);
        }
        if (nanos != null) {
            builder.append(' ').append(nanos);
        }
        return builder.toString();
    }

    /**
     * 获取列定义
     *
     * @param columns 列集合
     * @param name    列名
     * @return 列定义
     */
    private static DBColumn columnOf(List<? extends DBColumn> columns, String name) {
        if (columns == null) {
            return null;
        }
        for (DBColumn column : columns) {
            if (column != null && name.equalsIgnoreCase(column.getName())) {
                return column;
            }
        }
        return null;
    }

    /**
     * 格式化行协议字段值
     *
     * @param value 值
     * @return 字段值文本，不支持类型返回 null
     */
    public static String fieldValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean bool) {
            return bool ? "true" : "false";
        }
        if (value instanceof Float || value instanceof Double) {
            double number = ((Number) value).doubleValue();
            if (Double.isNaN(number) || Double.isInfinite(number)) {
                return null;
            }
            return new BigDecimal(String.valueOf(value)).stripTrailingZeros().toPlainString();
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        if (value instanceof Byte || value instanceof Short || value instanceof Integer
                || value instanceof Long || value instanceof BigInteger) {
            return value + "i";
        }
        if (value instanceof String text) {
            return escapeFieldString(text);
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString()).stripTrailingZeros().toPlainString();
        }
        return escapeFieldString(String.valueOf(value));
    }

    /**
     * 将各种时间表示转换为纳秒时间戳
     *
     * @param value 时间值
     * @return 纳秒时间戳，无法解析返回 null
     */
    public static Long timestampNanos(Object value) {
        if (value == null) {
            return null;
        }
        Instant instant = instantOf(value);
        if (instant == null) {
            return null;
        }
        return instant.getEpochSecond() * 1_000_000_000L + instant.getNano();
    }

    /**
     * 转换时间值为 Instant
     *
     * @param value 时间值
     * @return Instant，无法解析返回 null
     */
    public static Instant instantOf(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof Date date) {
            return date.toInstant();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.toInstant(ZoneOffset.UTC);
        }
        if (value instanceof LocalDate date) {
            return date.atStartOfDay().toInstant(ZoneOffset.UTC);
        }
        if (value instanceof OffsetDateTime dateTime) {
            return dateTime.toInstant();
        }
        if (value instanceof ZonedDateTime dateTime) {
            return dateTime.toInstant();
        }
        if (value instanceof Number number) {
            long raw = number.longValue();
            if (Math.abs(raw) >= 1_000_000_000_000_000L) {
                return Instant.ofEpochSecond(raw / 1_000_000_000L, raw % 1_000_000_000L);
            }
            return Instant.ofEpochMilli(raw);
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Instant.parse(text);
        } catch (Exception ignored) {
        }
        try {
            return Timestamp.valueOf(text).toInstant();
        } catch (Exception ignored) {
        }
        try {
            return OffsetDateTime.parse(text).toInstant();
        } catch (Exception ignored) {
        }
        try {
            return Instant.ofEpochMilli(Long.parseLong(text));
        } catch (Exception ignored) {
        }
        return null;
    }

    /**
     * 将时间值转换为 Timestamp
     *
     * @param value 时间值
     * @return Timestamp，无法解析返回 null
     */
    public static Timestamp parseTime(Object value) {
        Instant instant = instantOf(value);
        if (instant == null) {
            return null;
        }
        Timestamp timestamp = new Timestamp(instant.getEpochSecond() * 1000L);
        timestamp.setNanos(instant.getNano());
        return timestamp;
    }

    /**
     * 规范化 InfluxDB 字段类型
     *
     * @param type 原始类型名
     * @return 规范化类型名
     */
    public static String normalizeType(String type) {
        String value = StringUtil.blankToDefault(type, "STRING").trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "float", "double", "real" -> "FLOAT";
            case "integer", "int", "long" -> "INTEGER";
            case "unsigned", "uint" -> "UNSIGNED";
            case "boolean", "bool" -> "BOOLEAN";
            case "string", "text" -> "STRING";
            case "tag" -> "TAG";
            case "time", "timestamp", "date" -> "TIMESTAMP";
            default -> value.toUpperCase(Locale.ROOT);
        };
    }

    /**
     * 是否标签列
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isTagType(String type) {
        return "TAG".equals(normalizeType(type));
    }

    /**
     * 是否时间类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isDateTimeType(String type) {
        return "TIMESTAMP".equals(normalizeType(type));
    }

    /**
     * 是否数值类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isNumberType(String type) {
        String value = normalizeType(type);
        return "FLOAT".equals(value) || "INTEGER".equals(value) || "UNSIGNED".equals(value);
    }

    /**
     * 将字符串值按列类型转换为合适 Java 类型
     *
     * @param type  列类型
     * @param value 原始值
     * @return 转换后的值
     */
    public static Object convertValue(String type, Object value) {
        if (value == null) {
            return null;
        }
        String normalized = normalizeType(type);
        if (value instanceof String text) {
            if (text.isEmpty() && !"STRING".equals(normalized) && !"TAG".equals(normalized)) {
                return null;
            }
            try {
                return switch (normalized) {
                    case "FLOAT" -> Double.parseDouble(text);
                    case "INTEGER" -> Long.parseLong(text);
                    case "UNSIGNED" -> new BigInteger(text);
                    case "BOOLEAN" -> Boolean.parseBoolean(text) || "1".equals(text);
                    case "TIMESTAMP" -> parseTime(text);
                    default -> text;
                };
            } catch (Exception ex) {
                return text;
            }
        }
        if ("INTEGER".equals(normalized) && value instanceof Number number) {
            return number.longValue();
        }
        if ("FLOAT".equals(normalized) && value instanceof Number number) {
            return number.doubleValue();
        }
        if ("TIMESTAMP".equals(normalized)) {
            Timestamp timestamp = parseTime(value);
            return timestamp == null ? value : timestamp;
        }
        return value;
    }
}
