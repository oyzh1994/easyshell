package cn.oyzh.easyshell.util.phoenix;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phoenix 字段类型工具。
 * <p>
 * 按 Phoenix 真实类型登记列能力：整数、浮点、DECIMAL、布尔、日期时间、字符、二进制与数组，
 * 同时提供类型名规整、长度解析与 JDBC 类型映射。Phoenix Thin 驱动返回标准类型名
 * （INTEGER、VARCHAR、DECIMAL、TIMESTAMP、INTEGER ARRAY 等），不做 PostgreSQL 类型名转换。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellPhoenixColumnUtil {

    /**
     * 类型长度匹配
     */
    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    /**
     * 小数位匹配
     */
    private static final Pattern DIGITS_PATTERN = Pattern.compile("\\(\\s*\\d+\\s*,\\s*(\\d+)\\s*\\)");

    private ShellPhoenixColumnUtil() {
    }

    /**
     * Phoenix 方言是否已初始化
     */
    private static boolean initialized;

    /**
     * 注册 Phoenix 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.PHOENIX);
    }

    private static void register(DBDialect dialect) {
        DBColumnField smallint = integerType("SMALLINT");
        DBColumnField integer = integerType("INTEGER");
        integer.alias = "INT";
        DBColumnField bigint = integerType("BIGINT");
        bigint.supportBigInteger = true;
        DBColumnField tinyint = integerType("TINYINT");
        tinyint.alias = "BYTE";

        DBColumnField real = decimalType("REAL");
        DBColumnField floatType = decimalType("FLOAT");
        DBColumnField doubleType = decimalType("DOUBLE");
        doubleType.alias = "DOUBLE PRECISION";
        DBColumnField decimal = decimalType("DECIMAL");
        decimal.alias = "NUMERIC";

        DBColumnField varchar = textType("VARCHAR");
        varchar.supportSize = true;
        DBColumnField character = textType("CHARACTER");
        character.supportSize = true;
        character.alias = "CHAR";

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
        DBColumnField timestamptz = new DBColumnField("TIMESTAMP WITH TIME ZONE");
        timestamptz.supportTimestamp = true;
        timestamptz.supportDefaultValue = true;

        DBColumnField binary = new DBColumnField("VARBINARY");
        binary.supportBinary = true;
        binary.supportDefaultValue = true;
        DBColumnField binaryObject = new DBColumnField("BINARY");
        binaryObject.supportBinary = true;
        binaryObject.supportDefaultValue = true;

        DBColumnField array = new DBColumnField("ARRAY");
        array.supportJsonArray = true;
        array.supportDefaultValue = true;

        DBColumnFieldManager.putFiled(dialect, tinyint);
        DBColumnFieldManager.putFiled(dialect, smallint);
        DBColumnFieldManager.putFiled(dialect, integer);
        DBColumnFieldManager.putFiled(dialect, bigint);
        DBColumnFieldManager.putFiled(dialect, floatType);
        DBColumnFieldManager.putFiled(dialect, real);
        DBColumnFieldManager.putFiled(dialect, doubleType);
        DBColumnFieldManager.putFiled(dialect, decimal);
        DBColumnFieldManager.putFiled(dialect, varchar);
        DBColumnFieldManager.putFiled(dialect, character);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, timestamp);
        DBColumnFieldManager.putFiled(dialect, timestamptz);
        DBColumnFieldManager.putFiled(dialect, binary);
        DBColumnFieldManager.putFiled(dialect, binaryObject);
        DBColumnFieldManager.putFiled(dialect, array);
    }

    private static DBColumnField integerType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportInteger = true;
        field.supportDefaultValue = true;
        return field;
    }

    private static DBColumnField decimalType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportDigits = true;
        field.supportDefaultValue = true;
        return field;
    }

    private static DBColumnField textType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportText = true;
        field.supportString = true;
        field.supportDefaultValue = true;
        return field;
    }

    /**
     * 规范化类型名（去掉长度限定并转大写）
     *
     * @param type 类型名
     * @return 规范化后的类型名
     */
    public static String normalizeType(String type) {
        String value = StringUtil.blankToDefault(type, "UNKNOWN").trim();
        if (value.endsWith("[]")) {
            return normalizeType(value.substring(0, value.length() - 2)) + " ARRAY";
        }
        int index = value.indexOf('(');
        String base = (index < 0 ? value : value.substring(0, index).trim()).toUpperCase(Locale.ROOT);
        return base.replaceAll("\\s+", " ").trim();
    }

    /**
     * 规范化 Phoenix 结果集元数据返回的类型名
     * <p>
     * Phoenix Thin 驱动返回标准类型名，数组返回 {@code <TYPE> ARRAY}。
     *
     * @param typeName 驱动返回的类型名
     * @return Phoenix 标准类型名
     */
    public static String normalizeDriverType(String typeName) {
        String value = normalizeType(typeName);
        if (value.equals("BOOL")) {
            return "BOOLEAN";
        }
        if (value.equals("INT")) {
            return "INTEGER";
        }
        if (value.equals("BYTE")) {
            return "TINYINT";
        }
        if (value.equals("DOUBLE PRECISION")) {
            return "DOUBLE";
        }
        if (value.equals("CHAR")) {
            return "CHARACTER";
        }
        return value;
    }

    /**
     * 将 JDBC {@link Types} 常量映射为 Phoenix 类型名
     *
     * @param jdbcType JDBC 类型
     * @return 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BIT, Types.BOOLEAN -> "BOOLEAN";
            case Types.TINYINT -> "TINYINT";
            case Types.SMALLINT -> "SMALLINT";
            case Types.INTEGER -> "INTEGER";
            case Types.BIGINT -> "BIGINT";
            case Types.FLOAT, Types.REAL -> "FLOAT";
            case Types.DOUBLE -> "DOUBLE";
            case Types.NUMERIC, Types.DECIMAL -> "DECIMAL";
            case Types.CHAR, Types.NCHAR -> "CHARACTER";
            case Types.VARCHAR, Types.NVARCHAR, Types.LONGVARCHAR, Types.LONGNVARCHAR -> "VARCHAR";
            case Types.DATE -> "DATE";
            case Types.TIME -> "TIME";
            case Types.TIMESTAMP -> "TIMESTAMP";
            case Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP WITH TIME ZONE";
            case Types.ARRAY -> "ARRAY";
            case Types.BINARY -> "BINARY";
            case Types.VARBINARY, Types.LONGVARBINARY -> "VARBINARY";
            default -> "UNKNOWN";
        };
    }

    /**
     * 解析类型长度/精度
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
     * 解析 NUMERIC(p,s) 的小数位
     *
     * @param type 类型名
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
     * 是否二进制类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isBinaryType(String type) {
        String value = normalizeType(type);
        return value.contains("BINARY");
    }

    /**
     * 提取数组元素的基础类型名
     *
     * @param type 列类型
     * @return 基础类型名，非数组返回空字符串
     */
    public static String arrayBaseType(String type) {
        String value = normalizeType(type);
        if (value.endsWith(" ARRAY")) {
            return normalizeDriverType(value.substring(0, value.length() - " ARRAY".length()).trim());
        }
        if (value.equals("ARRAY")) {
            return "";
        }
        return "";
    }
}
