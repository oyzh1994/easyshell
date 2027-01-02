package cn.oyzh.easyshell.util.trino;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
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
 * Trino 字段类型工具。
 * <p>
 * Trino 类型语法与 Hive/MySQL 差异明显：整数为 {@code integer}/{@code bigint}，浮点为
 * {@code real}/{@code double}，定长/变长文本为 {@code char(n)}/{@code varchar(n)}（varchar 可不带长度），
 * 二进制为 {@code varbinary}，时间类型为 {@code time(p)}/{@code timestamp(p)}/
 * {@code timestamp(p) with time zone}，复杂类型为 {@code array(T)}/{@code map(K,V)}/
 * {@code row(field T, ...)}。基础类型按统一大写展示，复杂类型完整定义保存在 {@code fullType}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellTrinoColumnUtil {

    private static final Pattern SIZE_PATTERN = Pattern.compile("(?i)^\\s*(?:varchar|char|decimal|numeric)\\s*\\(\\s*(\\d+)");

    private static final Pattern DIGITS_PATTERN = Pattern.compile("(?i)^\\s*(?:decimal|numeric)\\s*\\(\\s*\\d+\\s*,\\s*(\\d+)\\s*\\)");

    private static final Pattern PRECISION_PATTERN = Pattern.compile("(?i)^\\s*(?:time|timestamp)\\s*\\(\\s*(\\d+)\\s*\\)");

    private static final Map<String, String> TYPE_ALIASES = Map.ofEntries(
            Map.entry("INT", "INTEGER"),
            Map.entry("INT4", "INTEGER"),
            Map.entry("INTEGER", "INTEGER"),
            Map.entry("INT2", "SMALLINT"),
            Map.entry("SMALLINT", "SMALLINT"),
            Map.entry("INT1", "TINYINT"),
            Map.entry("TINYINT", "TINYINT"),
            Map.entry("INT8", "BIGINT"),
            Map.entry("BIGINT", "BIGINT"),
            Map.entry("FLOAT", "REAL"),
            Map.entry("REAL", "REAL"),
            Map.entry("DOUBLE", "DOUBLE"),
            Map.entry("DOUBLE PRECISION", "DOUBLE"),
            Map.entry("NUMERIC", "DECIMAL"),
            Map.entry("DEC", "DECIMAL"),
            Map.entry("DECIMAL", "DECIMAL"),
            Map.entry("BOOL", "BOOLEAN"),
            Map.entry("BOOLEAN", "BOOLEAN"),
            Map.entry("VARCHAR", "VARCHAR"),
            Map.entry("CHARACTER VARYING", "VARCHAR"),
            Map.entry("NVARCHAR", "VARCHAR"),
            Map.entry("CHAR", "CHAR"),
            Map.entry("CHARACTER", "CHAR"),
            Map.entry("NCHAR", "CHAR"),
            Map.entry("BINARY", "VARBINARY"),
            Map.entry("VARBINARY", "VARBINARY"),
            Map.entry("DATE", "DATE"),
            Map.entry("TIME", "TIME"),
            Map.entry("TIME WITH TIME ZONE", "TIME WITH TIME ZONE"),
            Map.entry("TIMESTAMP", "TIMESTAMP"),
            Map.entry("TIMESTAMP WITH TIME ZONE", "TIMESTAMP WITH TIME ZONE"),
            Map.entry("ARRAY", "ARRAY"),
            Map.entry("MAP", "MAP"),
            Map.entry("ROW", "ROW"),
            Map.entry("STRUCT", "ROW"),
            Map.entry("JSON", "JSON"),
            Map.entry("UUID", "UUID"),
            Map.entry("IPADDRESS", "IPADDRESS"),
            Map.entry("INTERVAL", "INTERVAL")
    );

    private static volatile boolean initialized;

    private ShellTrinoColumnUtil() {
    }

    /**
     * 注册 Trino 方言字段类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.TRINO);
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

        DBColumnField integer = integerType("INTEGER");
        integer.alias = "INT";
        integer.supportDefaultValue = true;

        DBColumnField bigint = integerType("BIGINT");
        bigint.supportBigInteger = true;
        bigint.supportDefaultValue = true;

        DBColumnField real = floatingType("REAL");
        real.alias = "FLOAT";
        real.supportDefaultValue = true;

        DBColumnField doubleType = floatingType("DOUBLE");
        doubleType.supportDigits = false;
        doubleType.supportDefaultValue = true;

        DBColumnField decimal = new DBColumnField("DECIMAL");
        decimal.alias = "NUMERIC";
        decimal.supportDigits = true;
        decimal.supportSize = true;
        decimal.suggestSize = 10;
        decimal.supportDefaultValue = true;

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

        DBColumnField time = new DBColumnField("TIME");
        time.supportTimestamp = true;
        time.supportDefaultValue = true;
        DBColumnField timeWithZone = new DBColumnField("TIME WITH TIME ZONE");
        timeWithZone.supportTimestamp = true;
        DBColumnField timestamp = new DBColumnField("TIMESTAMP");
        timestamp.supportTimestamp = true;
        timestamp.supportDefaultValue = true;
        DBColumnField timestampWithZone = new DBColumnField("TIMESTAMP WITH TIME ZONE");
        timestampWithZone.supportTimestamp = true;

        DBColumnField binary = new DBColumnField("VARBINARY");
        binary.alias = "BINARY";
        binary.supportBinary = true;
        binary.supportDefaultValue = true;

        DBColumnField array = new DBColumnField("ARRAY");
        array.supportJsonArray = true;
        DBColumnField map = new DBColumnField("MAP");
        map.supportJson = true;
        DBColumnField row = new DBColumnField("ROW");
        row.supportJson = true;
        DBColumnField json = new DBColumnField("JSON");
        json.supportJson = true;
        DBColumnField uuid = textType("UUID");
        DBColumnField ipaddress = textType("IPADDRESS");
        DBColumnField interval = textType("INTERVAL");

        DBColumnFieldManager.putFiled(dialect, tinyint);
        DBColumnFieldManager.putFiled(dialect, smallint);
        DBColumnFieldManager.putFiled(dialect, integer);
        DBColumnFieldManager.putFiled(dialect, bigint);
        DBColumnFieldManager.putFiled(dialect, real);
        DBColumnFieldManager.putFiled(dialect, doubleType);
        DBColumnFieldManager.putFiled(dialect, decimal);
        DBColumnFieldManager.putFiled(dialect, varchar);
        DBColumnFieldManager.putFiled(dialect, charType);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, time);
        DBColumnFieldManager.putFiled(dialect, timeWithZone);
        DBColumnFieldManager.putFiled(dialect, timestamp);
        DBColumnFieldManager.putFiled(dialect, timestampWithZone);
        DBColumnFieldManager.putFiled(dialect, binary);
        DBColumnFieldManager.putFiled(dialect, array);
        DBColumnFieldManager.putFiled(dialect, map);
        DBColumnFieldManager.putFiled(dialect, row);
        DBColumnFieldManager.putFiled(dialect, json);
        DBColumnFieldManager.putFiled(dialect, uuid);
        DBColumnFieldManager.putFiled(dialect, ipaddress);
        DBColumnFieldManager.putFiled(dialect, interval);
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
     * 规范化为基础类型名（大写，如 {@code decimal(18,4)} -> {@code DECIMAL}，{@code array(integer)} -> {@code ARRAY}）
     *
     * @param type 类型文本
     * @return 基础类型名
     */
    public static String normalizeType(String type) {
        if (StringUtil.isBlank(type)) {
            return "VARCHAR";
        }
        String value = type.trim();
        String lower = value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        if (lower.startsWith("array") && (lower.contains("(") || lower.contains("<"))) {
            return "ARRAY";
        }
        if (lower.startsWith("map") && (lower.contains("(") || lower.contains("<"))) {
            return "MAP";
        }
        if ((lower.startsWith("row") || lower.startsWith("struct")) && (lower.contains("(") || lower.contains("<"))) {
            return "ROW";
        }
        if (lower.startsWith("timestamp")) {
            return lower.contains("with time zone") ? "TIMESTAMP WITH TIME ZONE" : "TIMESTAMP";
        }
        if (lower.startsWith("time")) {
            return lower.contains("with time zone") ? "TIME WITH TIME ZONE" : "TIME";
        }
        if (lower.startsWith("interval")) {
            return "INTERVAL";
        }
        if (lower.startsWith("double")) {
            return "DOUBLE";
        }
        if (lower.startsWith("decimal") || lower.startsWith("numeric")) {
            return "DECIMAL";
        }
        if (lower.startsWith("varchar") || lower.startsWith("character varying")) {
            return "VARCHAR";
        }
        if (lower.startsWith("char")) {
            return "CHAR";
        }
        if (lower.startsWith("varbinary") || lower.startsWith("binary")) {
            return "VARBINARY";
        }
        if (lower.startsWith("array")) {
            return "ARRAY";
        }
        if (lower.startsWith("map")) {
            return "MAP";
        }
        if (lower.startsWith("row") || lower.startsWith("struct")) {
            return "ROW";
        }
        int cut = -1;
        for (char ch : new char[]{'(', '<'}) {
            int index = value.indexOf(ch);
            if (index >= 0 && (cut < 0 || index < cut)) {
                cut = index;
            }
        }
        String base = (cut >= 0 ? value.substring(0, cut) : value).trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        return TYPE_ALIASES.getOrDefault(base, base.isEmpty() ? "VARCHAR" : base);
    }

    /**
     * 将 JDBC Types 常量映射为 Trino 类型名
     *
     * @param jdbcType JDBC 类型
     * @return Trino 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BIT, Types.BOOLEAN -> "BOOLEAN";
            case Types.TINYINT -> "TINYINT";
            case Types.SMALLINT -> "SMALLINT";
            case Types.INTEGER -> "INTEGER";
            case Types.BIGINT -> "BIGINT";
            case Types.FLOAT, Types.REAL -> "REAL";
            case Types.DOUBLE -> "DOUBLE";
            case Types.NUMERIC, Types.DECIMAL -> "DECIMAL";
            case Types.CHAR, Types.NCHAR -> "CHAR";
            case Types.VARCHAR, Types.NVARCHAR -> "VARCHAR";
            case Types.LONGVARCHAR, Types.CLOB, Types.NCLOB, Types.LONGNVARCHAR, Types.SQLXML -> "VARCHAR";
            case Types.DATE -> "DATE";
            case Types.TIME, Types.TIME_WITH_TIMEZONE -> "TIME";
            case Types.TIMESTAMP -> "TIMESTAMP";
            case Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP WITH TIME ZONE";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "VARBINARY";
            case Types.ARRAY -> "ARRAY";
            case Types.OTHER, Types.STRUCT, Types.JAVA_OBJECT -> "ROW";
            default -> "VARCHAR";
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
        if ("TIMESTAMP WITH TIME ZONE".equals(base)) {
            return "timestamp with time zone";
        }
        if ("TIME WITH TIME ZONE".equals(base)) {
            return "time with time zone";
        }
        return base.toLowerCase(Locale.ROOT);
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
        return "ARRAY".equals(base) || "MAP".equals(base) || "ROW".equals(base);
    }

    /**
     * 是否字符串类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isTextType(String type) {
        String base = normalizeType(type);
        return "VARCHAR".equals(base) || "CHAR".equals(base) || "JSON".equals(base)
                || "UUID".equals(base) || "IPADDRESS".equals(base);
    }

    /**
     * 是否数值类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isNumericType(String type) {
        return switch (normalizeType(type)) {
            case "TINYINT", "SMALLINT", "INTEGER", "BIGINT", "REAL", "DOUBLE", "DECIMAL" -> true;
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
            case "TINYINT", "SMALLINT", "INTEGER", "BIGINT" -> true;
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
        String base = normalizeType(type);
        return "TIMESTAMP".equals(base) || "TIMESTAMP WITH TIME ZONE".equals(base);
    }

    /**
     * 是否二进制类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isBinaryType(String type) {
        return "VARBINARY".equals(normalizeType(type));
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
     * 是否 ROW 类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isRowType(String type) {
        return "ROW".equals(normalizeType(type));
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
        Matcher matcher = SIZE_PATTERN.matcher(type.trim());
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
        Matcher matcher = DIGITS_PATTERN.matcher(type.trim());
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
     * 解析时间类型精度
     *
     * @param type 类型文本
     * @return 精度，无法解析返回 null
     */
    public static Integer parsePrecision(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        Matcher matcher = PRECISION_PATTERN.matcher(type.trim());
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
    public static void applyType(TrinoColumn column, String typeName) {
        if (column == null) {
            return;
        }
        String base = normalizeType(typeName);
        column.setType(base);
        column.setFullType(resolveFullType(typeName));
        if ("DECIMAL".equals(base)) {
            column.setSize(parseSize(typeName));
            column.setDigits(parseDigits(typeName));
        } else if ("VARCHAR".equals(base) || "CHAR".equals(base)) {
            column.setSize(parseSize(typeName));
            column.setDigits(null);
        } else if ("TIME".equals(base) || "TIME WITH TIME ZONE".equals(base)
                || "TIMESTAMP".equals(base) || "TIMESTAMP WITH TIME ZONE".equals(base)) {
            column.setSize(parsePrecision(typeName));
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
    public static String toDdlType(TrinoColumn column) {
        if (column == null) {
            return "VARCHAR";
        }
        String base = normalizeType(column.getType());
        if (isComplexType(base)) {
            String fullType = column.getFullType();
            return StringUtil.isBlank(fullType) ? defaultComplexType(base) : fullType.trim();
        }
        if ("DECIMAL".equals(base)) {
            Integer size = column.getSize();
            Integer digits = column.getDigits();
            if (size != null && digits != null) {
                return "DECIMAL(" + size + ", " + digits + ")";
            }
            if (size != null) {
                return "DECIMAL(" + size + ", 0)";
            }
            return "DECIMAL";
        }
        if ("VARCHAR".equals(base) || "CHAR".equals(base)) {
            Integer size = column.getSize();
            return size == null ? base : base + "(" + size + ")";
        }
        if ("TIME".equals(base) || "TIMESTAMP".equals(base)) {
            Integer precision = column.getSize();
            return precision == null ? base : base + "(" + precision + ")";
        }
        if ("TIME WITH TIME ZONE".equals(base) || "TIMESTAMP WITH TIME ZONE".equals(base)) {
            Integer precision = column.getSize();
            if (precision == null) {
                return base;
            }
            return base.replace(" WITH TIME ZONE", "") + "(" + precision + ") WITH TIME ZONE";
        }
        return base;
    }

    private static String defaultComplexType(String base) {
        return switch (base) {
            case "ARRAY" -> "array(varchar)";
            case "MAP" -> "map(varchar, varchar)";
            case "ROW" -> "row(value varchar)";
            default -> base.toLowerCase(Locale.ROOT);
        };
    }

    /**
     * 获取字段的 DDL 类型名
     *
     * @param column 字段
     * @return 类型名
     */
    public static String toDdlType(DBColumn column) {
        if (column instanceof TrinoColumn trinoColumn) {
            return toDdlType(trinoColumn);
        }
        return column == null ? "VARCHAR" : toDdlType(column.getType());
    }

    /**
     * 仅按类型名计算完整类型文本
     *
     * @param type 基础类型
     * @return 类型名
     */
    public static String toDdlType(String type) {
        return normalizeType(type).toLowerCase(Locale.ROOT);
    }
}
