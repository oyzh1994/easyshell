package cn.oyzh.easyshell.util.tdengine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TDengine 字段类型工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellTdengineColumnUtil {

    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    /**
     * TDengine 类型别名规范映射
     */
    private static final Map<String, String> CANONICAL_TYPES = Map.ofEntries(
            Map.entry("TIMESTAMP", "TIMESTAMP"),
            Map.entry("DATETIME", "TIMESTAMP"),
            Map.entry("TINYINT", "TINYINT"),
            Map.entry("SMALLINT", "SMALLINT"),
            Map.entry("MEDIUMINT", "MEDIUMINT"),
            Map.entry("INT", "INT"),
            Map.entry("INTEGER", "INT"),
            Map.entry("BIGINT", "BIGINT"),
            Map.entry("UTINYINT", "TINYINT UNSIGNED"),
            Map.entry("USMALLINT", "SMALLINT UNSIGNED"),
            Map.entry("UMEDIUMINT", "MEDIUMINT UNSIGNED"),
            Map.entry("UINT", "INT UNSIGNED"),
            Map.entry("UBIGINT", "BIGINT UNSIGNED"),
            Map.entry("FLOAT", "FLOAT"),
            Map.entry("DOUBLE", "DOUBLE"),
            Map.entry("BOOL", "BOOL"),
            Map.entry("BOOLEAN", "BOOL"),
            Map.entry("VARCHAR", "VARCHAR"),
            Map.entry("NCHAR", "NCHAR"),
            Map.entry("BINARY", "BINARY"),
            Map.entry("VARBINARY", "VARBINARY"),
            Map.entry("JSON", "JSON"),
            Map.entry("GEOMETRY", "GEOMETRY")
    );

    private static boolean initialized;

    private ShellTdengineColumnUtil() {
    }

    /**
     * 注册 TDengine 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.TDENGINE);
    }

    private static void register(DBDialect dialect) {
        DBColumnField timestamp = new DBColumnField("TIMESTAMP");
        timestamp.supportTimestamp = true;
        timestamp.alias = "DATETIME";
        DBColumnFieldManager.putFiled(dialect, timestamp);

        String[] signedInts = {"TINYINT", "SMALLINT", "MEDIUMINT", "INT"};
        String[] unsignedInts = {"TINYINT UNSIGNED", "SMALLINT UNSIGNED", "MEDIUMINT UNSIGNED", "INT UNSIGNED"};
        for (String name : signedInts) {
            DBColumnField field = integerType(name);
            DBColumnFieldManager.putFiled(dialect, field);
        }
        for (String name : unsignedInts) {
            DBColumnField field = integerType(name);
            DBColumnFieldManager.putFiled(dialect, field);
        }
        DBColumnField bigint = integerType("BIGINT");
        bigint.supportBigInteger = true;
        DBColumnFieldManager.putFiled(dialect, bigint);
        DBColumnField ubigint = integerType("BIGINT UNSIGNED");
        ubigint.supportBigInteger = true;
        DBColumnFieldManager.putFiled(dialect, ubigint);

        DBColumnField floatType = new DBColumnField("FLOAT");
        floatType.supportDigits = true;
        floatType.exampleValue = "0";
        DBColumnFieldManager.putFiled(dialect, floatType);
        DBColumnField doubleType = new DBColumnField("DOUBLE");
        doubleType.supportDigits = true;
        doubleType.exampleValue = "0";
        DBColumnFieldManager.putFiled(dialect, doubleType);

        DBColumnField bool = new DBColumnField("BOOL");
        bool.supportBoolean = true;
        bool.exampleValue = "false";
        DBColumnFieldManager.putFiled(dialect, bool);

        DBColumnField varchar = textType("VARCHAR");
        varchar.supportSize = true;
        varchar.suggestSize = 100;
        varchar.exampleValue = "''";
        DBColumnFieldManager.putFiled(dialect, varchar);
        DBColumnField nchar = textType("NCHAR");
        nchar.supportSize = true;
        nchar.suggestSize = 32;
        nchar.exampleValue = "''";
        DBColumnFieldManager.putFiled(dialect, nchar);
        DBColumnField binary = textType("BINARY");
        binary.supportSize = true;
        binary.supportBinary = true;
        binary.suggestSize = 32;
        DBColumnFieldManager.putFiled(dialect, binary);
        DBColumnField varbinary = textType("VARBINARY");
        varbinary.supportSize = true;
        varbinary.supportBinary = true;
        varbinary.suggestSize = 32;
        DBColumnFieldManager.putFiled(dialect, varbinary);

        DBColumnField json = new DBColumnField("JSON");
        json.supportJson = true;
        json.supportText = true;
        DBColumnFieldManager.putFiled(dialect, json);
    }

    private static DBColumnField integerType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportInteger = true;
        field.exampleValue = "0";
        return field;
    }

    private static DBColumnField textType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportText = true;
        field.supportString = true;
        return field;
    }

    /**
     * 规范化类型名：转大写并合并多余空白
     *
     * @param type 类型名
     * @return 规范化后的类型名
     */
    public static String normalizeType(String type) {
        String value = StringUtil.blankToDefault(type, "VARCHAR").trim().toUpperCase(Locale.ROOT);
        value = value.replaceAll("\\s+", " ");
        int index = value.indexOf('(');
        if (index > 0) {
            value = value.substring(0, index).trim();
        }
        return value.isEmpty() ? "VARCHAR" : value;
    }

    /**
     * 规范化为 TDengine 标准类型名
     *
     * @param type 类型名
     * @return 标准类型名
     */
    public static String canonicalType(String type) {
        String normalized = normalizeType(type);
        return CANONICAL_TYPES.getOrDefault(normalized, normalized);
    }

    /**
     * 规范化 JDBC 类型编码对应的类型名
     *
     * @param jdbcType JDBC 类型编码
     * @return 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP";
            case Types.TINYINT -> "TINYINT";
            case Types.SMALLINT -> "SMALLINT";
            case Types.INTEGER -> "INT";
            case Types.BIGINT -> "BIGINT";
            case Types.FLOAT, Types.REAL -> "FLOAT";
            case Types.DOUBLE -> "DOUBLE";
            case Types.BOOLEAN, Types.BIT -> "BOOL";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "BINARY";
            case Types.NCHAR, Types.NVARCHAR, Types.LONGNVARCHAR -> "NCHAR";
            case Types.VARCHAR, Types.CHAR, Types.LONGVARCHAR, Types.CLOB -> "VARCHAR";
            case Types.DECIMAL, Types.NUMERIC -> "INT";
            default -> "VARCHAR";
        };
    }

    /**
     * 解析类型中的长度
     *
     * @param type 类型
     * @return 长度，未指定返回 null
     */
    public static Integer parseSize(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        Matcher matcher = SIZE_PATTERN.matcher(type);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * 获取类型缺省长度（TDengine 变长类型必须显式带长度）
     *
     * @param type 类型
     * @return 缺省长度，无缺省值返回 null
     */
    public static Integer defaultSize(String type) {
        init();
        String canonical = canonicalType(type);
        Integer size = DBColumnFieldManager.suggestSize(DBDialect.TDENGINE, canonical);
        if (size == null && "GEOMETRY".equals(canonical)) {
            return 512;
        }
        return size;
    }

    /**
     * 判断类型是否可为空（TDengine 除主键列外默认可为空）
     *
     * @param type 类型
     * @return 结果
     */
    public static boolean isNullableType(String type) {
        return true;
    }

    /**
     * 标准类型名（去除说明与修饰）
     *
     * @param rawType 原始类型
     * @return 标准类型
     */
    public static String standardType(String rawType) {
        return canonicalType(rawType);
    }
}
