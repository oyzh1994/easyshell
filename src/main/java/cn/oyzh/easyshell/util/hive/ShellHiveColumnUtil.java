package cn.oyzh.easyshell.util.hive;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hive 字段类型工具。
 * <p>
 * Hive 类型名不区分大小写，项目统一以大写基础类型展示与保存（如 {@code INT}、{@code STRING}、
 * {@code DECIMAL}、{@code ARRAY}）；复杂类型的完整定义（如 {@code array<string>}、
 * {@code struct<x:int,y:string>}）保存在字段的 {@code fullType} 中。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellHiveColumnUtil {

    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    private static final Pattern DIGITS_PATTERN = Pattern.compile("\\(\\s*\\d+\\s*,\\s*(\\d+)\\s*\\)");

    private static final Map<String, String> TYPE_ALIASES = Map.ofEntries(
            Map.entry("INTEGER", "INT"),
            Map.entry("INT4", "INT"),
            Map.entry("SMALLINT", "SMALLINT"),
            Map.entry("INT2", "SMALLINT"),
            Map.entry("TINYINT", "TINYINT"),
            Map.entry("INT1", "TINYINT"),
            Map.entry("BIGINT", "BIGINT"),
            Map.entry("INT8", "BIGINT"),
            Map.entry("FLOAT", "FLOAT"),
            Map.entry("REAL", "FLOAT"),
            Map.entry("DOUBLE", "DOUBLE"),
            Map.entry("DOUBLE PRECISION", "DOUBLE"),
            Map.entry("NUMERIC", "DECIMAL"),
            Map.entry("DEC", "DECIMAL"),
            Map.entry("BOOL", "BOOLEAN"),
            Map.entry("CHARACTER", "CHAR"),
            Map.entry("CHARACTER VARYING", "VARCHAR"),
            Map.entry("TEXT", "STRING"),
            Map.entry("NVARCHAR", "VARCHAR"),
            Map.entry("NCHAR", "CHAR"),
            Map.entry("TIMESTAMP WITH LOCAL TIME ZONE", "TIMESTAMP"),
            Map.entry("DATETIME", "TIMESTAMP"),
            Map.entry("ARRAY", "ARRAY"),
            Map.entry("MAP", "MAP"),
            Map.entry("STRUCT", "STRUCT"),
            Map.entry("UNIONTYPE", "UNIONTYPE")
    );

    private static volatile boolean initialized;

    private ShellHiveColumnUtil() {
    }

    /**
     * 注册 Hive 方言字段类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.HIVE);
    }

    private static void register(DBDialect dialect) {
        DBColumnField tinyint = integerType("TINYINT");
        tinyint.maxValue = 127L;
        tinyint.minValue = -128L;
        tinyint.supportDefaultValue = true;

        DBColumnField smallint = integerType("SMALLINT");
        smallint.maxValue = 32767L;
        smallint.minValue = -32768L;
        smallint.supportDefaultValue = true;

        DBColumnField intType = integerType("INT");
        intType.alias = "INTEGER";
        intType.supportDefaultValue = true;

        DBColumnField bigint = integerType("BIGINT");
        bigint.supportBigInteger = true;
        bigint.supportDefaultValue = true;

        DBColumnField floatType = floatingType("FLOAT");
        floatType.alias = "REAL";
        floatType.supportDefaultValue = true;

        DBColumnField doubleType = floatingType("DOUBLE");
        doubleType.supportDigits = false;
        doubleType.supportDefaultValue = true;

        DBColumnField decimal = new DBColumnField("DECIMAL");
        decimal.alias = "NUMERIC";
        decimal.supportDigits = true;
        decimal.supportSize = true;
        decimal.suggestSize = 10;
        decimal.supportDefaultValue = true;

        DBColumnField string = textType("STRING");
        string.supportSize = false;
        string.supportDefaultValue = true;
        DBColumnField varchar = textType("VARCHAR");
        varchar.supportSize = true;
        varchar.supportDefaultValue = true;
        DBColumnField charType = textType("CHAR");
        charType.supportSize = true;
        charType.supportDefaultValue = true;

        DBColumnField bool = new DBColumnField("BOOLEAN");
        bool.alias = "BOOL";
        bool.supportBoolean = true;
        bool.supportDefaultValue = true;

        DBColumnField date = new DBColumnField("DATE");
        date.supportTimestamp = true;
        date.supportDefaultValue = true;

        DBColumnField timestamp = new DBColumnField("TIMESTAMP");
        timestamp.supportTimestamp = true;
        timestamp.supportDefaultValue = true;

        DBColumnField binary = new DBColumnField("BINARY");
        binary.supportBinary = true;
        binary.supportDefaultValue = true;

        DBColumnField array = new DBColumnField("ARRAY");
        array.supportJsonArray = true;
        array.supportDefaultValue = true;
        DBColumnField map = new DBColumnField("MAP");
        map.supportJson = true;
        map.supportDefaultValue = true;
        DBColumnField struct = new DBColumnField("STRUCT");
        struct.supportJson = true;
        struct.supportDefaultValue = true;
        DBColumnField uniontype = new DBColumnField("UNIONTYPE");
        uniontype.supportString = true;

        DBColumnFieldManager.putFiled(dialect, tinyint);
        DBColumnFieldManager.putFiled(dialect, smallint);
        DBColumnFieldManager.putFiled(dialect, intType);
        DBColumnFieldManager.putFiled(dialect, bigint);
        DBColumnFieldManager.putFiled(dialect, floatType);
        DBColumnFieldManager.putFiled(dialect, doubleType);
        DBColumnFieldManager.putFiled(dialect, decimal);
        DBColumnFieldManager.putFiled(dialect, string);
        DBColumnFieldManager.putFiled(dialect, varchar);
        DBColumnFieldManager.putFiled(dialect, charType);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, timestamp);
        DBColumnFieldManager.putFiled(dialect, binary);
        DBColumnFieldManager.putFiled(dialect, array);
        DBColumnFieldManager.putFiled(dialect, map);
        DBColumnFieldManager.putFiled(dialect, struct);
        DBColumnFieldManager.putFiled(dialect, uniontype);
    }

    private static DBColumnField integerType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportInteger = true;
        return field;
    }

    private static DBColumnField floatingType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportDigits = true;
        return field;
    }

    private static DBColumnField textType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportText = true;
        field.supportString = true;
        return field;
    }

    /**
     * 规范化为基础类型名（大写，如 {@code decimal(18,4)} -> {@code DECIMAL}，{@code array<int>} -> {@code ARRAY}）
     *
     * @param type 类型文本
     * @return 基础类型名
     */
    public static String normalizeType(String type) {
        if (StringUtil.isBlank(type)) {
            return "STRING";
        }
        String value = type.trim();
        int open = value.indexOf('(');
        int angle = value.indexOf('<');
        int cut = -1;
        if (open >= 0 && angle >= 0) {
            cut = Math.min(open, angle);
        } else if (open >= 0) {
            cut = open;
        } else if (angle >= 0) {
            cut = angle;
        }
        String base = (cut >= 0 ? value.substring(0, cut) : value).trim();
        base = base.replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        return TYPE_ALIASES.getOrDefault(base, base.isEmpty() ? "STRING" : base);
    }

    /**
     * 将 JDBC Types 常量映射为 Hive 类型名
     *
     * @param jdbcType JDBC 类型
     * @return Hive 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BIT, Types.BOOLEAN -> "BOOLEAN";
            case Types.TINYINT -> "TINYINT";
            case Types.SMALLINT -> "SMALLINT";
            case Types.INTEGER -> "INT";
            case Types.BIGINT -> "BIGINT";
            case Types.FLOAT, Types.REAL -> "FLOAT";
            case Types.DOUBLE -> "DOUBLE";
            case Types.NUMERIC, Types.DECIMAL -> "DECIMAL";
            case Types.CHAR, Types.NCHAR -> "CHAR";
            case Types.VARCHAR, Types.NVARCHAR -> "VARCHAR";
            case Types.LONGVARCHAR, Types.CLOB, Types.NCLOB, Types.LONGNVARCHAR, Types.SQLXML -> "STRING";
            case Types.DATE -> "DATE";
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "BINARY";
            case Types.ARRAY -> "ARRAY";
            case Types.OTHER, Types.STRUCT -> "STRUCT";
            default -> "STRING";
        };
    }

    /**
     * 根据元数据类型名与 JDBC 类型推导基础类型
     *
     * @param typeName 元数据类型名
     * @param jdbcType JDBC 类型
     * @return 基础类型
     */
    public static String resolveType(String typeName, int jdbcType) {
        if (StringUtil.isBlank(typeName)) {
            return normalizeJdbcType(jdbcType);
        }
        return normalizeType(typeName);
    }

    /**
     * 规范化完整类型定义（保存到 fullType）
     *
     * @param typeName 类型文本
     * @return 完整类型定义
     */
    public static String resolveFullType(String typeName) {
        if (StringUtil.isBlank(typeName)) {
            return null;
        }
        String value = typeName.trim();
        String base = normalizeType(value);
        if (isComplexType(base)) {
            return value;
        }
        if (value.contains("(")) {
            return base + value.substring(value.indexOf('(')).trim();
        }
        return base;
    }

    /**
     * 类型名是否与给定基础类型匹配
     *
     * @param type 类型名
     * @param base 基础类型
     * @return 结果
     */
    public static boolean equalsType(String type, String base) {
        return base.equals(normalizeType(type));
    }

    /**
     * 是否复杂类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isComplexType(String type) {
        String base = normalizeType(type);
        return "ARRAY".equals(base) || "MAP".equals(base) || "STRUCT".equals(base) || "UNIONTYPE".equals(base);
    }

    /**
     * 是否字符串类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isTextType(String type) {
        String base = normalizeType(type);
        return "STRING".equals(base) || "VARCHAR".equals(base) || "CHAR".equals(base);
    }

    /**
     * 是否数值类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isNumericType(String type) {
        return switch (normalizeType(type)) {
            case "TINYINT", "SMALLINT", "INT", "BIGINT", "FLOAT", "DOUBLE", "DECIMAL" -> true;
            default -> false;
        };
    }

    /**
     * 是否整数类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isIntegerType(String type) {
        return switch (normalizeType(type)) {
            case "TINYINT", "SMALLINT", "INT", "BIGINT" -> true;
            default -> false;
        };
    }

    /**
     * 是否布尔类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isBooleanType(String type) {
        return "BOOLEAN".equals(normalizeType(type));
    }

    /**
     * 是否日期类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isDateType(String type) {
        return "DATE".equals(normalizeType(type));
    }

    /**
     * 是否时间戳类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isDateTimeType(String type) {
        return "TIMESTAMP".equals(normalizeType(type));
    }

    /**
     * 是否二进制类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isBinaryType(String type) {
        return "BINARY".equals(normalizeType(type));
    }

    /**
     * 是否 DECIMAL 类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isDecimalType(String type) {
        return "DECIMAL".equals(normalizeType(type));
    }

    /**
     * 是否 UNIONTYPE 类型（JDBC 驱动无法读取其列值）
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isUnionType(String type) {
        return "UNIONTYPE".equals(normalizeType(type));
    }

    /**
     * 是否支持作为分区列（Hive 分区列必须是基础类型，复杂类型不允许参与分区）
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean supportPartitionType(String type) {
        return StringUtil.isNotBlank(type) && !isComplexType(type) && !isUnionType(type);
    }

    /**
     * 解析类型长度
     *
     * @param type 类型文本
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
     * 解析 DECIMAL 小数位
     *
     * @param type 类型文本
     * @return 小数位，无法解析返回 null
     */
    public static Integer parseDigits(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        Matcher matcher = DIGITS_PATTERN.matcher(type);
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
     * 将类型文本回填到字段对象的 type/size/digits/fullType
     *
     * @param column   字段
     * @param typeName 类型文本
     */
    public static void applyType(HiveColumn column, String typeName) {
        if (column == null) {
            return;
        }
        String base = normalizeType(typeName);
        column.setType(base);
        column.setFullType(resolveFullType(typeName));
        if ("DECIMAL".equals(base) || "NUMERIC".equals(base)) {
            column.setSize(parseSize(typeName));
            column.setDigits(parseDigits(typeName));
        } else if ("VARCHAR".equals(base) || "CHAR".equals(base)) {
            column.setSize(parseSize(typeName));
            column.setDigits(null);
        } else {
            column.setSize(null);
            column.setDigits(null);
        }
    }

    /**
     * 获取字段的 DDL 类型名
     *
     * @param column 字段
     * @return 类型名
     */
    public static String toDdlType(HiveColumn column) {
        if (column == null) {
            return "STRING";
        }
        String base = normalizeType(column.getType());
        if (isComplexType(base)) {
            String fullType = column.getFullType();
            return StringUtil.isBlank(fullType) ? base : fullType.trim();
        }
        if ("DECIMAL".equals(base)) {
            Integer size = column.getSize();
            Integer digits = column.getDigits();
            if (size != null && digits != null) {
                return "DECIMAL(" + size + "," + digits + ")";
            }
            if (size != null) {
                return "DECIMAL(" + size + ",0)";
            }
            return "DECIMAL";
        }
        if ("VARCHAR".equals(base) || "CHAR".equals(base)) {
            Integer size = column.getSize();
            return size == null ? base : base + "(" + size + ")";
        }
        return base;
    }

    /**
     * 获取字段的 DDL 类型名
     *
     * @param column 字段
     * @return 类型名
     */
    public static String toDdlType(DBColumn column) {
        if (column instanceof HiveColumn hiveColumn) {
            return toDdlType(hiveColumn);
        }
        return column == null ? "STRING" : toDdlType(column.getType());
    }

    /**
     * 仅按类型名计算完整类型文本
     *
     * @param type 基础类型
     * @return 类型名
     */
    public static String toDdlType(String type) {
        return normalizeType(type);
    }
}
