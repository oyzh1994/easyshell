package cn.oyzh.easyshell.util.jdbc;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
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
