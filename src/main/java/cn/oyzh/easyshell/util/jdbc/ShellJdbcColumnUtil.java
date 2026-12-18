package cn.oyzh.easyshell.util.jdbc;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 通用 JDBC 字段类型工具。
 * <p>
 * 只做 JDBC 标准类型名的规整与长度解析，不映射到任何具体数据库的专有类型。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public final class ShellJdbcColumnUtil {

    /**
     * 类型长度匹配
     */
    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    /**
     * 构造ShellJdbcColumnUtil实例
     */
    private ShellJdbcColumnUtil() {
    }

    /**
     * 通用 JDBC 是否已初始化
     */
    private static boolean initialized;

    /**
     * Access 方言是否已初始化
     */
    private static boolean accessInitialized;

    /**
     * 注册通用 JDBC 的标准类型能力，供记录网格选择编辑控件与配色。
     * <p>
     * 只覆盖 JDBC 标准类型名（驱动 TYPE_NAME 规整后的名字），不做方言语义扩展。
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.JDBC);
    }

    /**
     * 注册 Access 方言的标准类型能力（与通用 JDBC 标准类型一致，由 Access 客户端复用）。
     */
    public static synchronized void initAccess() {
        if (accessInitialized) {
            return;
        }
        accessInitialized = true;
        register(DBDialect.ACCESS);
    }

    /**
     * 按方言注册标准 JDBC 类型能力
     *
     * @param dialect 方言
     */
    private static void register(DBDialect dialect) {

        DBColumnField integer = integerType("INTEGER");
        integer.alias = "INT";
        DBColumnField smallint = integerType("SMALLINT");
        DBColumnField tinyint = integerType("TINYINT");
        DBColumnField bigint = integerType("BIGINT");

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
        bool.supportText = true;
        bool.supportString = true;
        bool.supportDefaultValue = true;

        DBColumnField bit = new DBColumnField("BIT");
        bit.supportBit = true;
        bit.supportText = true;
        bit.supportString = true;
        bit.supportDefaultValue = true;

        DBColumnField date = new DBColumnField("DATE");
        date.supportTimestamp = true;
        date.supportText = true;
        date.supportString = true;
        date.supportDefaultValue = true;
        DBColumnField time = new DBColumnField("TIME");
        time.supportTimestamp = true;
        time.supportText = true;
        time.supportString = true;
        time.supportDefaultValue = true;
        DBColumnField timestamp = new DBColumnField("TIMESTAMP");
        timestamp.alias = "DATETIME";
        timestamp.supportTimestamp = true;
        timestamp.supportText = true;
        timestamp.supportString = true;
        timestamp.supportDefaultValue = true;

        DBColumnField binary = binaryType("BINARY");
        DBColumnField varbinary = binaryType("VARBINARY");
        DBColumnField blob = binaryType("BLOB");
        blob.alias = "LONGVARBINARY";

        DBColumnField json = new DBColumnField("JSON");
        json.supportJson = true;
        json.supportText = true;
        json.supportString = true;
        json.supportDefaultValue = true;

        DBColumnFieldManager.putFiled(dialect, integer);
        DBColumnFieldManager.putFiled(dialect, smallint);
        DBColumnFieldManager.putFiled(dialect, tinyint);
        DBColumnFieldManager.putFiled(dialect, bigint);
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
        field.supportText = true;
        field.supportString = true;
        field.supportDefaultValue = true;
        return field;
    }

    private static DBColumnField decimalType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportDigits = true;
        field.supportText = true;
        field.supportString = true;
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
