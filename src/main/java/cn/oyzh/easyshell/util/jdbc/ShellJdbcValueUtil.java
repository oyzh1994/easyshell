package cn.oyzh.easyshell.util.jdbc;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.Year;
import java.time.ZoneId;
import java.util.Locale;

/**
 * 通用 JDBC 参数值规整与绑定工具。
 * <p>
 * 记录页的编辑控件读取值时返回的是控件文本（例如数值输入框取到的是 {@link String}），
 * 若原样交给 {@code setObject}，PostgreSQL 系等强类型驱动会按 character varying 发送参数，
 * 写入 numeric/boolean/timestamp 等列时报
 * {@code column "x" is of type numeric but expression is of type character varying}。
 * 这里按字段动态能力把文本还原为对应的 Java 类型，再走标准 JDBC 绑定；
 * 文本无法解析时保留原文，交给数据库（或 PostgreSQL 系的显式类型转换占位符）报出原始错误。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellJdbcValueUtil {

    /**
     * 构造ShellJdbcValueUtil实例
     */
    private ShellJdbcValueUtil() {
    }

    /**
     * 按字段能力把编辑文本规整为对应的 Java 值。
     * <p>
     * 非文本值（Number、Timestamp、byte[] 等）原样返回；文本字段原样返回。
     * 数值/布尔/日期时间字段的空白文本按 null 处理，避免把空字符串写入强类型列。
     *
     * @param column 字段
     * @param value  原始值
     * @return 规整后的值
     */
    public static Object normalizeValue(DBColumn column, Object value) {
        if (column == null || value == null) {
            return value;
        }
        // 年份列（MySQL/MariaDB YEAR）：驱动按日期读取（如 2026-01-01），但写回时只接受年份值，
        // 传日期文本或 java.sql.Date 会报 Data truncated for column ... at row 1。
        if (isYearColumn(column)) {
            return normalizeYear(value);
        }
        // JSON 列：记录页/查询页的 JSON 编辑控件取值为 fastjson2 的 JSONObject/JSONArray 对象，
        // 原样 setObject 时 MySQL 驱动会按 binary 字符串发送，报
        // Cannot create a JSON value from a string with CHARACTER SET 'binary'。
        // 统一序列化为 JSON 文本后按字符串绑定。
        if (column.supportJson()) {
            return normalizeJson(value);
        }
        // money 类型（PostgreSQL money、SQL Server money/smallmoney）：驱动按 double 读取、且不接受
        // numeric/double 参数写入，统一转为纯数字文本，由数据库（如 PG 占位符 CAST）按钱币格式解析。
        if (isMoneyColumn(column)) {
            if (value instanceof Number number) {
                return new BigDecimal(number.toString()).toPlainString();
            }
            return value;
        }
        if (!(value instanceof CharSequence sequence)) {
            return value;
        }
        String text = sequence.toString();
        if (column.supportInteger()) {
            return parseInteger(text);
        }
        if (column.supportDigits()) {
            return parseDecimal(text);
        }
        if (column.supportBoolean()) {
            return parseBoolean(text);
        }
        if (column.isDateTimeType()) {
            return parseTimestamp(text);
        }
        if (column.isDateType()) {
            return parseDate(text);
        }
        if (column.isTimeType()) {
            return parseTime(text);
        }
        return value;
    }

    /**
     * 绑定预处理语句参数。
     *
     * @param statement 预处理语句
     * @param column    字段元数据，可为 null
     * @param value     原始值
     * @param index     参数索引
     * @throws SQLException 异常
     */
    public static void bind(PreparedStatement statement, DBColumn column, Object value, int index) throws SQLException {
        DBUtil.setVal(statement, normalizeValue(column, value), index);
    }

    /**
     * 判断字段是否为钱币类型（MONEY / SMALLMONEY）。
     *
     * @param column 字段
     * @return 钱币类型返回 true
     */
    public static boolean isMoneyColumn(DBColumn column) {
        if (column == null) {
            return false;
        }
        String type = ShellJdbcColumnUtil.normalizeType(column.getType());
        return "MONEY".equals(type) || "SMALLMONEY".equals(type);
    }

    /**
     * 判断字段是否为年份类型（YEAR）。
     *
     * @param column 字段
     * @return 年份类型返回 true
     */
    public static boolean isYearColumn(DBColumn column) {
        if (column == null) {
            return false;
        }
        return column.isYearType()
                || "YEAR".equals(ShellJdbcColumnUtil.normalizeType(column.getType()));
    }

    /**
     * 将年份值转换为整数年份，便于显示与绑定。
     * <p>
     * 兼容编辑控件文本（{@code "2026"}）、日期形式（{@code "2026-01-01"}）、
     * 驱动读取出的日期对象（{@code java.sql.Date}/{@code LocalDate} 等）以及数值。
     *
     * @param value 原始值
     * @return 年份，无法解析返回 null
     */
    public static Integer yearValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().getYear();
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime().getYear();
        }
        if (value instanceof java.util.Date date) {
            // java.sql.Time 等子类的 toInstant() 会抛 UnsupportedOperationException，按毫秒时间戳换算
            return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).getYear();
        }
        if (value instanceof LocalDate date) {
            return date.getYear();
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime.getYear();
        }
        if (value instanceof Year year) {
            return year.getValue();
        }
        if (value instanceof CharSequence sequence) {
            return parseYear(sequence.toString());
        }
        return null;
    }

    /**
     * 规整年份值：能解析为年份的转为整数，空白转为 null，无法解析保留原文交给数据库报错。
     *
     * @param value 原始值
     * @return 规整后的值
     */
    private static Object normalizeYear(Object value) {
        if (value instanceof CharSequence sequence && sequence.toString().trim().isEmpty()) {
            return null;
        }
        Integer year = yearValue(value);
        return year == null ? value : year;
    }

    /**
     * 规整 JSON 列值。
     * <p>
     * 文本原样保留（空白按 null 处理，空串不是合法 JSON 且 MySQL/PostgreSQL 均拒绝）；
     * JSON 对象/数组（编辑控件返回的 fastjson2 {@code JSONObject}/{@code JSONArray}）及其他结构
     * 序列化为 JSON 文本；二进制按 UTF-8 解码为文本，避免驱动按 binary 字符串发送而报错。
     *
     * @param value 原始值
     * @return JSON 文本或 null
     */
    private static Object normalizeJson(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof CharSequence sequence) {
            String text = sequence.toString();
            return text.trim().isEmpty() ? null : text;
        }
        if (value instanceof byte[] bytes) {
            return bytes.length == 0 ? null : new String(bytes, StandardCharsets.UTF_8);
        }
        String json = JSONUtil.toJson(value);
        return json == null ? value : json;
    }

    /**
     * 解析年份文本（支持 {@code 2026} 与日期形式 {@code 2026-01-01}）。
     *
     * @param text 文本
     * @return 年份，无法解析返回 null
     */
    private static Integer parseYear(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String candidate = trimmed;
        if (candidate.length() > 4 && candidate.substring(0, 4).chars().allMatch(Character::isDigit)
                && !Character.isDigit(candidate.charAt(4))) {
            candidate = candidate.substring(0, 4);
        }
        try {
            return Integer.valueOf(candidate);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    /**
     * 解析整数文本
     *
     * @param text 文本
     * @return Long/BigInteger，空白返回 null，解析失败返回原文
     */
    private static Object parseInteger(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(trimmed);
        } catch (NumberFormatException ignored) {
        }
        try {
            return new BigInteger(trimmed);
        } catch (NumberFormatException ignored) {
            return text;
        }
    }

    /**
     * 解析小数文本
     *
     * @param text 文本
     * @return BigDecimal，空白返回 null，解析失败返回原文
     */
    private static Object parseDecimal(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(trimmed);
        } catch (NumberFormatException ignored) {
            return text;
        }
    }

    /**
     * 解析布尔文本
     *
     * @param text 文本
     * @return Boolean，空白返回 null，解析失败返回原文
     */
    private static Object parseBoolean(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        switch (trimmed.toLowerCase(Locale.ROOT)) {
            case "true", "1", "t", "yes", "y", "是" -> {
                return Boolean.TRUE;
            }
            case "false", "0", "f", "no", "n", "否" -> {
                return Boolean.FALSE;
            }
            default -> {
                return text;
            }
        }
    }

    /**
     * 解析日期文本
     *
     * @param text 文本
     * @return java.sql.Date，空白返回 null，解析失败返回原文
     */
    private static Object parseDate(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return java.sql.Date.valueOf(trimmed);
        } catch (IllegalArgumentException ignored) {
        }
        try {
            return java.sql.Date.valueOf(LocalDate.parse(trimmed));
        } catch (Exception ignored) {
            return text;
        }
    }

    /**
     * 解析时间文本
     *
     * @param text 文本
     * @return java.sql.Time，空白返回 null，解析失败返回原文
     */
    private static Object parseTime(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Time.valueOf(trimmed);
        } catch (IllegalArgumentException ignored) {
        }
        try {
            LocalTime time = LocalTime.parse(trimmed);
            // java.sql.Time 会丢失小数秒，带小数秒的文本保留原文交给数据库精确解析
            return time.getNano() == 0 ? Time.valueOf(time) : text;
        } catch (Exception ignored) {
            return text;
        }
    }

    /**
     * 解析日期时间文本
     *
     * @param text 文本
     * @return java.sql.Timestamp，空白返回 null，解析失败返回原文
     */
    private static Object parseTimestamp(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return Timestamp.valueOf(trimmed);
        } catch (IllegalArgumentException ignored) {
        }
        try {
            return Timestamp.valueOf(LocalDateTime.parse(trimmed));
        } catch (Exception ignored) {
        }
        String iso = trimmed.replace(' ', 'T');
        try {
            return Timestamp.valueOf(LocalDateTime.parse(iso));
        } catch (Exception ignored) {
        }
        try {
            return Timestamp.from(OffsetDateTime.parse(iso).toInstant());
        } catch (Exception ignored) {
        }
        try {
            return Timestamp.valueOf(LocalDate.parse(trimmed).atStartOfDay());
        } catch (Exception ignored) {
            return text;
        }
    }
}
