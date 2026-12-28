package cn.oyzh.easyshell.util.clickhouse;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ClickHouse 字段类型工具。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ShellClickhouseColumnUtil {

    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    private static boolean initialized;

    private ShellClickhouseColumnUtil() {
    }

    /**
     * 注册 ClickHouse 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.CLICKHOUSE);
    }

    private static void register(DBDialect dialect) {
        DBColumnField string = textType("String");
        string.alias = "VARCHAR";
        DBColumnField fixedString = textType("FixedString");
        fixedString.supportSize = true;
        DBColumnField uuid = textType("UUID");

        String[] intTypes = {"Int8", "Int16", "Int32", "Int64", "UInt8", "UInt16", "UInt32", "UInt64", "Int128", "Int256", "UInt128", "UInt256"};
        for (String name : intTypes) {
            DBColumnField field = new DBColumnField(name);
            field.supportInteger = true;
            field.supportDefaultValue = true;
            if (name.endsWith("64") || name.endsWith("128") || name.endsWith("256")) {
                field.supportBigInteger = true;
            }
            DBColumnFieldManager.putFiled(dialect, field);
        }
        DBColumnField float32 = new DBColumnField("Float32");
        float32.supportDigits = true;
        float32.supportDefaultValue = true;
        float32.alias = "FLOAT";
        DBColumnField float64 = new DBColumnField("Float64");
        float64.supportDigits = true;
        float64.supportDefaultValue = true;
        float64.alias = "DOUBLE";
        DBColumnField decimal = new DBColumnField("Decimal");
        decimal.supportDigits = true;
        decimal.supportDefaultValue = true;
        decimal.alias = "DECIMAL";
        DBColumnField bool = new DBColumnField("Bool");
        bool.supportBoolean = true;
        bool.supportDefaultValue = true;
        bool.alias = "BOOLEAN";
        DBColumnField date = temporalType("Date");
        DBColumnField date32 = temporalType("Date32");
        DBColumnField dateTime = temporalType("DateTime");
        dateTime.alias = "TIMESTAMP";
        DBColumnField dateTime64 = temporalType("DateTime64");
        DBColumnField array = new DBColumnField("Array");
        array.supportJsonArray = true;
        array.supportDefaultValue = true;
        DBColumnField map = new DBColumnField("Map");
        map.supportJson = true;
        map.supportDefaultValue = true;
        DBColumnField enum8 = textType("Enum8");
        DBColumnField enum16 = textType("Enum16");
        DBColumnField tuple = new DBColumnField("Tuple");
        tuple.supportDefaultValue = true;

        DBColumnFieldManager.putFiled(dialect, string);
        DBColumnFieldManager.putFiled(dialect, fixedString);
        DBColumnFieldManager.putFiled(dialect, uuid);
        DBColumnFieldManager.putFiled(dialect, float32);
        DBColumnFieldManager.putFiled(dialect, float64);
        DBColumnFieldManager.putFiled(dialect, decimal);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, date32);
        DBColumnFieldManager.putFiled(dialect, dateTime);
        DBColumnFieldManager.putFiled(dialect, dateTime64);
        DBColumnFieldManager.putFiled(dialect, array);
        DBColumnFieldManager.putFiled(dialect, map);
        DBColumnFieldManager.putFiled(dialect, enum8);
        DBColumnFieldManager.putFiled(dialect, enum16);
        DBColumnFieldManager.putFiled(dialect, tuple);
    }

    private static DBColumnField textType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportText = true;
        field.supportString = true;
        field.supportDefaultValue = true;
        return field;
    }

    private static DBColumnField temporalType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportTimestamp = true;
        field.supportDefaultValue = true;
        return field;
    }

    /**
     * 规范化类型名：解开 Nullable/LowCardinality 包装
     *
     * @param type 类型名
     * @return 规范化后的类型名
     */
    public static String normalizeType(String type) {
        String value = StringUtil.blankToDefault(type, "String").trim();
        value = unwrap(value, "Nullable");
        value = unwrap(value, "LowCardinality");
        return value.isEmpty() ? "String" : value;
    }

    private static String unwrap(String value, String wrapper) {
        if (value.regionMatches(true, 0, wrapper + "(", 0, wrapper.length() + 1) && value.endsWith(")")) {
            return value.substring(wrapper.length() + 1, value.length() - 1).trim();
        }
        return value;
    }

    /**
     * 是否 Nullable 包装
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isNullableType(String type) {
        String value = StringUtil.blankToDefault(type, "").trim();
        return value.regionMatches(true, 0, "Nullable(", 0, 9) && value.endsWith(")")
                || value.regionMatches(true, 0, "LowCardinality(Nullable(", 0, 23) && value.endsWith("))");
    }

    /**
     * 将 JDBC Types 常量映射为标准类型名
     *
     * @param jdbcType JDBC 类型
     * @return 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BIT, Types.BOOLEAN -> "Bool";
            case Types.TINYINT -> "Int8";
            case Types.SMALLINT -> "Int16";
            case Types.INTEGER -> "Int32";
            case Types.BIGINT -> "Int64";
            case Types.FLOAT, Types.REAL -> "Float32";
            case Types.DOUBLE -> "Float64";
            case Types.NUMERIC, Types.DECIMAL -> "Decimal";
            case Types.CHAR, Types.VARCHAR, Types.LONGVARCHAR, Types.NCHAR, Types.NVARCHAR, Types.LONGNVARCHAR, Types.CLOB, Types.NCLOB -> "String";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "String";
            case Types.DATE -> "Date";
            case Types.TIME, Types.TIME_WITH_TIMEZONE -> "String";
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> "DateTime";
            case Types.ARRAY -> "Array";
            default -> "String";
        };
    }

    /**
     * 解析类型长度
     *
     * @param type 类型名
     * @return 长度，无法解析返回 null
     */
    public static Integer parseSize(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        Matcher matcher = SIZE_PATTERN.matcher(type);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 规范化为 ClickHouse 字段类型名
     *
     * @param type 类型名
     * @return 结果
     */
    public static String standardType(String type) {
        String value = normalizeType(type);
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.startsWith("decimal")) {
            return "Decimal";
        }
        if (lower.startsWith("datetime64")) {
            return "DateTime64";
        }
        if (lower.startsWith("datetime")) {
            return "DateTime";
        }
        if (lower.startsWith("date32")) {
            return "Date32";
        }
        if (lower.equals("date")) {
            return "Date";
        }
        if (lower.startsWith("fixedstring")) {
            return "FixedString";
        }
        if (lower.startsWith("array")) {
            return "Array";
        }
        if (lower.startsWith("map")) {
            return "Map";
        }
        if (lower.startsWith("tuple")) {
            return "Tuple";
        }
        return value;
    }
}