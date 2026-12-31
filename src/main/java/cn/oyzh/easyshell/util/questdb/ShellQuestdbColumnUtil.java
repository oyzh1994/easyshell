package cn.oyzh.easyshell.util.questdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * QuestDB 字段类型工具。
 * <p>
 * QuestDB 的类型集合固定：BYTE / SHORT / INT / LONG / FLOAT / DOUBLE / STRING(VARCHAR) /
 * CHAR / SYMBOL / BOOLEAN / TIMESTAMP / DATE / UUID / LONG256 / BINARY / IPV4 / DECIMAL(p,s)。
 * 类型能力按真实类型登记，数值、布尔、时间等不能被标记为文本类型，否则记录页会退化成文本控件。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbColumnUtil {

    /**
     * 类型长度/精度匹配
     */
    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    /**
     * DECIMAL 精度与标度匹配
     */
    private static final Pattern DECIMAL_PATTERN = Pattern.compile("\\(\\s*(\\d+)\\s*,\\s*(\\d+)\\s*\\)");

    /**
     * QuestDB 方言是否已初始化
     */
    private static boolean initialized;

    /**
     * 构造ShellQuestdbColumnUtil实例
     */
    private ShellQuestdbColumnUtil() {
    }

    /**
     * 注册 QuestDB 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.QUESTDB);
    }

    /**
     * 注册 QuestDB 方言的标准类型能力
     *
     * @param dialect 方言
     */
    private static void register(DBDialect dialect) {
        DBColumnField byteType = integerType("BYTE");
        byteType.alias = "TINYINT";
        byteType.maxValue = 127L;
        byteType.minValue = -128L;
        DBColumnField shortType = integerType("SHORT");
        shortType.alias = "SMALLINT";
        shortType.maxValue = 32767L;
        shortType.minValue = -32768L;
        DBColumnField intType = integerType("INT");
        intType.alias = "INTEGER";
        DBColumnField longType = integerType("LONG");
        longType.alias = "BIGINT";
        longType.supportBigInteger = true;

        DBColumnField floatType = decimalType("FLOAT");
        floatType.alias = "REAL";
        DBColumnField doubleType = decimalType("DOUBLE");
        doubleType.alias = "DOUBLE PRECISION";
        DBColumnField decimalType = decimalType("DECIMAL");
        decimalType.alias = "NUMERIC";

        DBColumnField varchar = textType("VARCHAR");
        varchar.alias = "STRING";
        DBColumnField textType = textType("TEXT");
        DBColumnField symbol = textType("SYMBOL");
        DBColumnField charType = textType("CHAR");
        charType.alias = "CHARACTER";

        DBColumnField bool = new DBColumnField("BOOLEAN");
        bool.alias = "BOOL";
        bool.supportBoolean = true;
        bool.supportDefaultValue = true;

        DBColumnField timestamp = new DBColumnField("TIMESTAMP");
        timestamp.supportTimestamp = true;
        timestamp.supportDefaultValue = true;
        DBColumnField date = new DBColumnField("DATE");
        date.supportTimestamp = true;
        date.supportDefaultValue = true;

        DBColumnField uuid = new DBColumnField("UUID");
        uuid.supportString = true;
        uuid.supportDefaultValue = true;
        DBColumnField long256 = new DBColumnField("LONG256");
        long256.supportString = true;
        long256.supportDefaultValue = true;
        DBColumnField ipv4 = new DBColumnField("IPV4");
        ipv4.supportString = true;
        ipv4.supportDefaultValue = true;
        DBColumnField binary = new DBColumnField("BINARY");
        binary.supportBinary = true;

        DBColumnFieldManager.putFiled(dialect, byteType);
        DBColumnFieldManager.putFiled(dialect, shortType);
        DBColumnFieldManager.putFiled(dialect, intType);
        DBColumnFieldManager.putFiled(dialect, longType);
        DBColumnFieldManager.putFiled(dialect, floatType);
        DBColumnFieldManager.putFiled(dialect, doubleType);
        DBColumnFieldManager.putFiled(dialect, decimalType);
        DBColumnFieldManager.putFiled(dialect, varchar);
        DBColumnFieldManager.putFiled(dialect, textType);
        DBColumnFieldManager.putFiled(dialect, symbol);
        DBColumnFieldManager.putFiled(dialect, charType);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, timestamp);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, uuid);
        DBColumnFieldManager.putFiled(dialect, long256);
        DBColumnFieldManager.putFiled(dialect, ipv4);
        DBColumnFieldManager.putFiled(dialect, binary);
    }

    private static DBColumnField integerType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportInteger = true;
        return field;
    }

    private static DBColumnField decimalType(String name) {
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
     * 规范化类型名（去掉长度限定）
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
     * 解析类型长度（VARCHAR/STRING 的字符长度）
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
     * 解析 DECIMAL 的标度（小数点后位数）
     *
     * @param type 类型名
     * @return 标度，无法解析返回 null
     */
    public static Integer parseDigits(String type) {
        if (StringUtil.isBlank(type)) {
            return null;
        }
        Matcher matcher = DECIMAL_PATTERN.matcher(type);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Integer.parseInt(matcher.group(2));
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
        return "BINARY".equals(normalizeType(type));
    }

    /**
     * 是否时间类型（TIMESTAMP/DATE）
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isDateTimeType(String type) {
        String value = normalizeType(type);
        return "TIMESTAMP".equals(value) || "DATE".equals(value);
    }

    /**
     * 是否文本类型（仅这些类型允许保存空字符串；UUID/LONG256/IPV4 等空白输入按 NULL 处理）
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isTextType(String type) {
        String value = normalizeType(type);
        return "VARCHAR".equals(value) || "STRING".equals(value) || "TEXT".equals(value)
                || "SYMBOL".equals(value) || "CHAR".equals(value);
    }

    /**
     * 是否 LONG256 类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isLong256Type(String type) {
        return "LONG256".equals(normalizeType(type));
    }

    /**
     * 是否字符串类型（含 SYMBOL/CHAR/UUID/LONG256/IPV4）
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isStringType(String type) {
        String value = normalizeType(type);
        return "VARCHAR".equals(value) || "STRING".equals(value) || "TEXT".equals(value)
                || "SYMBOL".equals(value) || "CHAR".equals(value) || "UUID".equals(value)
                || "LONG256".equals(value) || "IPV4".equals(value);
    }

    /**
     * 将 pgjdbc 返回的 PostgreSQL 类型名映射为 QuestDB 类型名。
     * <p>
     * QuestDB 经 PostgreSQL 线协议返回的类型名是 PG 类型（int2/int4/int8/float4/float8/bpchar/varchar 等），
     * 与 QuestDB 自身类型名不一致，且无法区分 BYTE/SHORT、STRING/SYMBOL/VARCHAR 等；
     * 这里仅作为无法读取来源表/视图真实字段元数据时的兜底映射。
     *
     * @param typeName PostgreSQL 类型名
     * @param jdbcType JDBC 类型
     * @return QuestDB 类型名
     */
    public static String normalizePgTypeName(String typeName, int jdbcType) {
        String value = StringUtil.blankToDefault(typeName, "").trim().toLowerCase(Locale.ROOT);
        int index = value.indexOf('(');
        if (index >= 0) {
            value = value.substring(0, index).trim();
        }
        return switch (value) {
            case "" -> normalizeJdbcType(jdbcType);
            case "bool", "boolean" -> "BOOLEAN";
            case "int2", "smallint" -> "SHORT";
            case "int4", "integer" -> "INT";
            case "int8", "bigint" -> "LONG";
            case "float4", "real" -> "FLOAT";
            case "float8", "double precision" -> "DOUBLE";
            case "numeric", "decimal" -> "DECIMAL";
            case "bpchar", "char", "character" -> "CHAR";
            case "varchar", "character varying", "text", "name" -> "STRING";
            case "timestamp", "timestamptz", "timestamp without time zone", "timestamp with time zone" -> "TIMESTAMP";
            case "date" -> "DATE";
            case "uuid" -> "UUID";
            case "bytea" -> "BINARY";
            case "long256" -> "LONG256";
            case "ipv4" -> "IPV4";
            default -> normalizeType(value);
        };
    }

    /**
     * 将 JDBC {@link Types} 常量映射为 QuestDB 类型名
     *
     * @param jdbcType JDBC 类型
     * @return 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BIT, Types.BOOLEAN -> "BOOLEAN";
            case Types.TINYINT -> "BYTE";
            case Types.SMALLINT -> "SHORT";
            case Types.INTEGER -> "INT";
            case Types.BIGINT -> "LONG";
            case Types.REAL, Types.FLOAT -> "FLOAT";
            case Types.DOUBLE -> "DOUBLE";
            case Types.NUMERIC, Types.DECIMAL -> "DECIMAL";
            case Types.CHAR, Types.NCHAR -> "CHAR";
            case Types.VARCHAR, Types.NVARCHAR, Types.LONGVARCHAR, Types.LONGNVARCHAR, Types.CLOB, Types.NCLOB -> "VARCHAR";
            case Types.DATE -> "DATE";
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "BINARY";
            case Types.OTHER -> "VARCHAR";
            default -> "UNKNOWN";
        };
    }
}
