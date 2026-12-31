package cn.oyzh.easyshell.util.cratedb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CrateDB 字段类型工具。
 * <p>
 * 按 CrateDB 真实类型登记列能力：数值、布尔、日期时间不标记文本/字符串，
 * 避免记录页退化为文本节点；同时提供类型名规整、长度解析与 JDBC 类型映射。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellCrateDBColumnUtil {

    /**
     * 类型长度匹配
     */
    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    private ShellCrateDBColumnUtil() {
    }

    /**
     * CrateDB 方言是否已初始化
     */
    private static boolean initialized;

    /**
     * 注册 CrateDB 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.CRATEDB);
    }

    private static void register(DBDialect dialect) {
        DBColumnField smallint = integerType("SMALLINT");
        DBColumnField integer = integerType("INTEGER");
        integer.alias = "INT";
        DBColumnField bigint = integerType("BIGINT");
        bigint.supportBigInteger = true;
        DBColumnField byteType = integerType("BYTE");

        DBColumnField real = decimalType("REAL");
        DBColumnField doubleType = decimalType("DOUBLE PRECISION");
        doubleType.alias = "DOUBLE";
        DBColumnField numeric = decimalType("NUMERIC");
        numeric.alias = "DECIMAL";

        DBColumnField text = textType("TEXT");
        DBColumnField varchar = textType("VARCHAR");
        varchar.supportSize = true;
        DBColumnField character = textType("CHARACTER");
        character.supportSize = true;
        character.alias = "CHAR";
        DBColumnField ip = textType("IP");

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
        timestamp.alias = "TIMESTAMP WITHOUT TIME ZONE";
        DBColumnField timestamptz = new DBColumnField("TIMESTAMP WITH TIME ZONE");
        timestamptz.supportTimestamp = true;
        timestamptz.supportDefaultValue = true;

        DBColumnField geoPoint = new DBColumnField("GEO_POINT");
        geoPoint.supportGeometry = true;
        geoPoint.supportDefaultValue = true;
        DBColumnField geoShape = new DBColumnField("GEO_SHAPE");
        geoShape.supportGeometry = true;
        geoShape.supportDefaultValue = true;
        DBColumnField object = new DBColumnField("OBJECT");
        object.supportJson = true;
        object.supportDefaultValue = true;
        DBColumnField array = new DBColumnField("ARRAY");
        array.supportJsonArray = true;
        array.supportDefaultValue = true;

        DBColumnFieldManager.putFiled(dialect, smallint);
        DBColumnFieldManager.putFiled(dialect, integer);
        DBColumnFieldManager.putFiled(dialect, bigint);
        DBColumnFieldManager.putFiled(dialect, byteType);
        DBColumnFieldManager.putFiled(dialect, real);
        DBColumnFieldManager.putFiled(dialect, doubleType);
        DBColumnFieldManager.putFiled(dialect, numeric);
        DBColumnFieldManager.putFiled(dialect, text);
        DBColumnFieldManager.putFiled(dialect, varchar);
        DBColumnFieldManager.putFiled(dialect, character);
        DBColumnFieldManager.putFiled(dialect, ip);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, timestamp);
        DBColumnFieldManager.putFiled(dialect, timestamptz);
        DBColumnFieldManager.putFiled(dialect, geoPoint);
        DBColumnFieldManager.putFiled(dialect, geoShape);
        DBColumnFieldManager.putFiled(dialect, object);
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
        int index = value.indexOf('(');
        return (index < 0 ? value : value.substring(0, index).trim()).toUpperCase(Locale.ROOT);
    }

    /**
     * 判断是否为 geo_point 类型（类型文本可能携带 INDEX 选项）
     *
     * @param type 类型
     * @return 结果
     */
    public static boolean isGeoPointType(String type) {
        return normalizeType(type).startsWith("GEO_POINT");
    }

    /**
     * 判断是否为 geo_shape 类型（类型文本可能携带 INDEX USING ... 选项）
     *
     * @param type 类型
     * @return 结果
     */
    public static boolean isGeoShapeType(String type) {
        return normalizeType(type).startsWith("GEO_SHAPE");
    }

    /**
     * 规范化 CrateDB 结果集元数据返回的类型名
     * <p>
     * crate-jdbc 基于 PostgreSQL 线协议，{@link ResultSetMetaData#getColumnTypeName(int)}
     * 返回的是 PostgreSQL 内部类型名（如 int4、float8、bpchar、_int4、json），
     * 需还原为 CrateDB 标准类型名，字段类型展示与能力着色才能与真实类型一致。
     *
     * @param typeName 驱动返回的类型名
     * @return CrateDB 标准类型名
     */
    public static String normalizeDriverType(String typeName) {
        String value = normalizeType(typeName);
        if (value.startsWith("_")) {
            return "ARRAY(" + normalizeDriverType(value.substring(1)) + ")";
        }
        return switch (value) {
            case "INT2" -> "SMALLINT";
            case "INT4" -> "INTEGER";
            case "INT8" -> "BIGINT";
            case "FLOAT4" -> "REAL";
            case "FLOAT8" -> "DOUBLE PRECISION";
            case "BPCHAR" -> "CHARACTER";
            case "BOOL" -> "BOOLEAN";
            case "TIMESTAMP" -> "TIMESTAMP WITHOUT TIME ZONE";
            case "TIMESTAMPTZ" -> "TIMESTAMP WITH TIME ZONE";
            case "JSON" -> "OBJECT";
            case "POINT" -> "GEO_POINT";
            default -> value;
        };
    }

    /**
     * 将 JDBC {@link Types} 常量映射为标准类型名
     *
     * @param jdbcType JDBC 类型
     * @return 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BIT, Types.BOOLEAN -> "BOOLEAN";
            case Types.TINYINT, Types.SMALLINT -> "SMALLINT";
            case Types.INTEGER -> "INTEGER";
            case Types.BIGINT -> "BIGINT";
            case Types.FLOAT, Types.REAL -> "REAL";
            case Types.DOUBLE -> "DOUBLE PRECISION";
            case Types.NUMERIC, Types.DECIMAL -> "NUMERIC";
            case Types.CHAR, Types.NCHAR -> "CHARACTER";
            case Types.VARCHAR, Types.NVARCHAR, Types.LONGVARCHAR, Types.LONGNVARCHAR, Types.CLOB, Types.NCLOB -> "TEXT";
            case Types.DATE -> "DATE";
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP WITH TIME ZONE";
            case Types.TIME, Types.TIME_WITH_TIMEZONE -> "TIME";
            case Types.ARRAY -> "ARRAY";
            case Types.STRUCT -> "OBJECT";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "BYTEA";
            case Types.OTHER -> "TEXT";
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
        Matcher matcher = Pattern.compile("\\(\\s*\\d+\\s*,\\s*(\\d+)\\s*\\)").matcher(type);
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
        return value.contains("BINARY") || value.contains("BLOB") || value.equals("BYTEA");
    }
}
