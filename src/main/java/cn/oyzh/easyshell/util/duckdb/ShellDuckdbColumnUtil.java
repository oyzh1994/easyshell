package cn.oyzh.easyshell.util.duckdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DuckDB 字段类型工具。
 * <p>
 * 复用 JDBC 标准类型名的规整与长度解析，由 Duckdb 原生客户端使用。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public final class ShellDuckdbColumnUtil {

    /**
     * 类型长度匹配
     */
    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    /**
     * 构造ShellDuckdbColumnUtil实例
     */
    private ShellDuckdbColumnUtil() {
    }

    /**
     * Duckdb 方言是否已初始化
     */
    private static boolean initialized;

    /**
     * 注册 Duckdb 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.DUCKDB);
    }

    /**
     * 注册 Duckdb 方言的标准类型能力
     * <p>
     * Duckdb 是强类型数据库，类型能力必须按真实类型登记：
     * 数值、布尔、日期时间等类型不能标记 supportText/supportString，
     * 否则记录页会优先按「文本/字符串」渲染（全部退化成文本节点与文本背景色），
     * 列样式与编辑器都会与真实类型不符。
     *
     * @param dialect 方言
     */
    private static void register(DBDialect dialect) {

        DBColumnField integer = integerType("INTEGER");
        integer.alias = "INT";
        DBColumnField smallint = integerType("SMALLINT");
        DBColumnField tinyint = integerType("TINYINT");
        DBColumnField bigint = integerType("BIGINT");
        bigint.supportBigInteger = true;

        // DuckDB 扩展整数族（含 128 位与无符号类型），未登记会被当成未知类型退化为文本输入框
        DBColumnField hugeint = integerType("HUGEINT");
        hugeint.supportBigInteger = true;
        DBColumnField utinyint = integerType("UTINYINT");
        DBColumnField usmallint = integerType("USMALLINT");
        DBColumnField uinteger = integerType("UINTEGER");
        DBColumnField ubigint = integerType("UBIGINT");
        DBColumnField uhugeint = integerType("UHUGEINT");
        uhugeint.supportBigInteger = true;

        DBColumnField decimal = decimalType("DECIMAL");
        decimal.alias = "NUMERIC";
        DBColumnField floatType = decimalType("FLOAT");
        DBColumnField real = decimalType("REAL");
        real.alias = "DOUBLE";

        DBColumnField varchar = textType("VARCHAR");
        varchar.supportSize = true;
        DBColumnField nvarchar = textType("NVARCHAR");
        nvarchar.supportSize = true;
        DBColumnField charType = textType("CHAR");
        charType.supportSize = true;
        DBColumnField nchar = textType("NCHAR");
        nchar.supportSize = true;
        DBColumnField textType = textType("TEXT");
        textType.alias = "CLOB";
        DBColumnField longvarchar = textType("LONGVARCHAR");
        longvarchar.alias = "LONGNVARCHAR";

        DBColumnField bool = new DBColumnField("BOOLEAN");
        bool.alias = "BOOL";
        bool.supportBoolean = true;
        bool.supportDefaultValue = true;

        DBColumnField bit = new DBColumnField("BIT");
        bit.supportBit = true;
        bit.supportDefaultValue = true;

        DBColumnField date = temporalType("DATE", false);
        DBColumnField time = temporalType("TIME", false);
        DBColumnField timestamp = temporalType("TIMESTAMP", true);
        timestamp.alias = "DATETIME";

        DBColumnField binary = binaryType("BINARY");
        DBColumnField varbinary = binaryType("VARBINARY");
        DBColumnField blob = binaryType("BLOB");
        blob.alias = "LONGVARBINARY";

        DBColumnField json = new DBColumnField("JSON");
        json.supportJson = true;
        json.supportDefaultValue = true;

        DBColumnFieldManager.putFiled(dialect, integer);
        DBColumnFieldManager.putFiled(dialect, smallint);
        DBColumnFieldManager.putFiled(dialect, tinyint);
        DBColumnFieldManager.putFiled(dialect, bigint);
        DBColumnFieldManager.putFiled(dialect, hugeint);
        DBColumnFieldManager.putFiled(dialect, utinyint);
        DBColumnFieldManager.putFiled(dialect, usmallint);
        DBColumnFieldManager.putFiled(dialect, uinteger);
        DBColumnFieldManager.putFiled(dialect, ubigint);
        DBColumnFieldManager.putFiled(dialect, uhugeint);
        DBColumnFieldManager.putFiled(dialect, decimal);
        DBColumnFieldManager.putFiled(dialect, floatType);
        DBColumnFieldManager.putFiled(dialect, real);
        DBColumnFieldManager.putFiled(dialect, varchar);
        DBColumnFieldManager.putFiled(dialect, nvarchar);
        DBColumnFieldManager.putFiled(dialect, charType);
        DBColumnFieldManager.putFiled(dialect, nchar);
        DBColumnFieldManager.putFiled(dialect, textType);
        DBColumnFieldManager.putFiled(dialect, longvarchar);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, bit);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, time);
        DBColumnFieldManager.putFiled(dialect, timestamp);
        DBColumnFieldManager.putFiled(dialect, binary);
        DBColumnFieldManager.putFiled(dialect, varbinary);
        DBColumnFieldManager.putFiled(dialect, blob);
        DBColumnFieldManager.putFiled(dialect, json);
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

    private static DBColumnField binaryType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportBinary = true;
        field.supportDefaultValue = true;
        return field;
    }

    private static DBColumnField temporalType(String name, boolean dateTime) {
        DBColumnField field = new DBColumnField(name);
        field.supportTimestamp = dateTime;
        field.supportDefaultValue = true;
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
     * 将 JDBC {@link Types} 常量映射为标准类型名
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
            case Types.FLOAT -> "FLOAT";
            case Types.REAL -> "REAL";
            case Types.DOUBLE -> "DOUBLE";
            case Types.NUMERIC -> "NUMERIC";
            case Types.DECIMAL -> "DECIMAL";
            case Types.CHAR -> "CHAR";
            case Types.VARCHAR -> "VARCHAR";
            case Types.LONGVARCHAR -> "LONGVARCHAR";
            case Types.NCHAR -> "NCHAR";
            case Types.NVARCHAR -> "NVARCHAR";
            case Types.LONGNVARCHAR -> "LONGNVARCHAR";
            case Types.CLOB -> "CLOB";
            case Types.NCLOB -> "NCLOB";
            case Types.SQLXML -> "SQLXML";
            case Types.BINARY -> "BINARY";
            case Types.VARBINARY -> "VARBINARY";
            case Types.LONGVARBINARY -> "LONGVARBINARY";
            case Types.BLOB -> "BLOB";
            case Types.DATE -> "DATE";
            case Types.TIME, Types.TIME_WITH_TIMEZONE -> "TIME";
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> "TIMESTAMP";
            case Types.ARRAY -> "ARRAY";
            case Types.STRUCT -> "STRUCT";
            case Types.REF -> "REF";
            case Types.ROWID -> "ROWID";
            case Types.OTHER -> "OTHER";
            case Types.NULL -> "NULL";
            default -> "UNKNOWN";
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
     * 是否二进制类型
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isBinaryType(String type) {
        String value = normalizeType(type);
        return value.contains("BINARY") || value.contains("BLOB") || value.equals("RAW") || value.equals("BYTEA");
    }
}
