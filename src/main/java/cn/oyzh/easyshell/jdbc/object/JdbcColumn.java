package cn.oyzh.easyshell.jdbc.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnBase;

import java.sql.Types;
import java.util.Locale;
import java.util.Set;

/**
 * 通用 JDBC 字段。
 * <p>
 * 字段能力（是否整数、小数、文本、二进制、日期等）不再按数据库方言枚举类型名，
 * 而是在运行时由 JDBC 标准类型码（{@link java.sql.Types}，来自
 * {@code DatabaseMetaData.getColumns} / {@code ResultSetMetaData.getColumnType}）
 * 动态推导；驱动只给出 {@code Types.OTHER} 等粗粒度类型码时，再用类型名做兜底归类。
 * 这样任何 JDBC 兼容数据库（Kingbase、Trino、ClickHouse 等）都不需要单独维护类型表。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class JdbcColumn extends DBColumnBase {

    /**
     * 整数类型名兜底集合（驱动返回 Types.OTHER 时用）
     */
    private static final Set<String> INTEGER_NAMES = Set.of(
            "INT", "INTEGER", "INT2", "INT4", "INT8", "TINYINT", "SMALLINT", "MEDIUMINT", "BIGINT",
            "SERIAL", "SMALLSERIAL", "BIGSERIAL", "SERIAL2", "SERIAL4", "SERIAL8", "BYTEINT");

    /**
     * 小数类型名兜底集合（驱动返回 Types.OTHER 时用）
     */
    private static final Set<String> DECIMAL_NAMES = Set.of(
            "DECIMAL", "NUMERIC", "NUMBER", "DEC", "FIXED", "MONEY", "SMALLMONEY",
            "FLOAT", "FLOAT4", "FLOAT8", "REAL", "DOUBLE", "DOUBLE PRECISION",
            "BINARY_FLOAT", "BINARY_DOUBLE");

    /**
     * 二进制类型名兜底集合（驱动返回 Types.OTHER 时用）
     */
    private static final Set<String> BINARY_NAMES = Set.of(
            "BINARY", "VARBINARY", "LONGVARBINARY", "BINARY VARYING",
            "BLOB", "TINYBLOB", "MEDIUMBLOB", "LONGBLOB", "BYTEA", "RAW", "IMAGE", "OLEOBJECT");

    /**
     * JDBC 类型码（{@link Types}），未提供时为 null
     */
    private Integer jdbcType;

    /**
     * 构造 JdbcColumn 实例
     */
    public JdbcColumn() {
        super(DBDialect.JDBC);
    }

    /**
     * 构造 JdbcColumn 实例
     *
     * @param jdbcType JDBC 类型码
     */
    public JdbcColumn(int jdbcType) {
        super(DBDialect.JDBC);
        this.setJdbcType(jdbcType);
    }

    /**
     * 获取 JDBC 类型码
     *
     * @return JDBC 类型码，未知返回 null
     */
    public Integer getJdbcType() {
        if (this.jdbcType == null) {
            String code = this.getTypeCode();
            if (StringUtil.isNotBlank(code)) {
                try {
                    return Integer.parseInt(code.trim());
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return this.jdbcType;
    }

    /**
     * 设置 JDBC 类型码
     *
     * @param jdbcType JDBC 类型码
     */
    public void setJdbcType(Integer jdbcType) {
        this.jdbcType = jdbcType;
        if (jdbcType != null) {
            this.setTypeCode(String.valueOf(jdbcType));
        }
    }

    /**
     * 动态推断字段分类
     *
     * @return 字段分类
     */
    private Kind kind() {
        String normalized = ShellJdbcColumnUtil.normalizeType(this.getType()).replaceAll("\\s+", " ").trim();
        // JSON 没有对应的 java.sql.Types 常量，驱动常返回 VARCHAR/OTHER，按类型名优先识别
        if (normalized.contains("JSON")) {
            return Kind.JSON;
        }
        // 年份列按类型名优先识别：MySQL/MariaDB 的 YEAR 驱动返回 Types.DATE，
        // 不区分会导致记录页显示为日期（2026-01-01），写回时数据库报 Data truncated
        if ("YEAR".equals(normalized)) {
            return Kind.YEAR;
        }
        Integer type = this.getJdbcType();
        if (type == null) {
            return classifyByName(normalized);
        }
        return switch (type) {
            case Types.TINYINT, Types.SMALLINT, Types.INTEGER, Types.BIGINT -> Kind.INTEGER;
            case Types.DECIMAL, Types.NUMERIC, Types.FLOAT, Types.REAL, Types.DOUBLE -> Kind.DECIMAL;
            case Types.CHAR, Types.VARCHAR, Types.NCHAR, Types.NVARCHAR -> Kind.STRING;
            case Types.LONGVARCHAR, Types.LONGNVARCHAR, Types.CLOB, Types.NCLOB, Types.SQLXML -> Kind.TEXT;
            case Types.BOOLEAN -> Kind.BOOLEAN;
            case Types.BIT -> normalized.contains("BOOL") ? Kind.BOOLEAN : Kind.BIT;
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> Kind.BINARY;
            case Types.DATE -> Kind.DATE;
            case Types.TIME, Types.TIME_WITH_TIMEZONE -> Kind.TIME;
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> Kind.DATETIME;
            case Types.ARRAY -> Kind.JSON_ARRAY;
            default -> classifyByName(normalized);
        };
    }

    /**
     * 按类型名兜底分类（仅当 JDBC 类型码缺失或为 OTHER 等粗粒度类型时使用）
     *
     * @param normalized 规范化后的类型名
     * @return 字段分类
     */
    private static Kind classifyByName(String normalized) {
        if (StringUtil.isBlank(normalized) || "UNKNOWN".equals(normalized)) {
            return Kind.UNKNOWN;
        }
        String name = normalized.toUpperCase(Locale.ROOT);
        if (name.equals("BOOL") || name.equals("BOOLEAN")) {
            return Kind.BOOLEAN;
        }
        if (name.equals("BIT") || name.equals("VARBIT") || name.equals("BIT VARYING")) {
            return Kind.BIT;
        }
        if (name.contains("TIMESTAMP") || name.contains("DATETIME")) {
            return Kind.DATETIME;
        }
        if (name.equals("DATE")) {
            return Kind.DATE;
        }
        if (name.equals("TIME") || name.startsWith("TIME ") || name.equals("TIMETZ")) {
            return Kind.TIME;
        }
        if (INTEGER_NAMES.contains(name)) {
            return Kind.INTEGER;
        }
        if (DECIMAL_NAMES.contains(name)) {
            return Kind.DECIMAL;
        }
        if (BINARY_NAMES.contains(name)) {
            return Kind.BINARY;
        }
        if (name.contains("TEXT") || name.contains("CLOB") || name.contains("XML")) {
            return Kind.TEXT;
        }
        if (name.contains("CHAR") || name.equals("STRING") || name.equals("UUID")
                || name.equals("UNIQUEIDENTIFIER") || name.equals("ENUM") || name.equals("SET")
                || name.equals("NAME") || name.equals("CITEXT") || name.equals("INET")
                || name.equals("CIDR") || name.equals("MACADDR") || name.equals("INTERVAL")
                || name.startsWith("GEOMETRY") || name.startsWith("GEOGRAPHY")) {
            return Kind.STRING;
        }
        return Kind.UNKNOWN;
    }

    @Override
    public boolean supportJson() {
        return this.kind() == Kind.JSON;
    }

    @Override
    public boolean supportJsonArray() {
        return this.kind() == Kind.JSON_ARRAY;
    }

    @Override
    public boolean supportText() {
        return this.kind() == Kind.TEXT;
    }

    @Override
    public boolean supportBinary() {
        return this.kind() == Kind.BINARY;
    }

    @Override
    public boolean supportBoolean() {
        return this.kind() == Kind.BOOLEAN;
    }

    @Override
    public boolean supportInteger() {
        return this.kind() == Kind.INTEGER;
    }

    @Override
    public boolean supportBigInteger() {
        return false;
    }

    @Override
    public boolean supportDigits() {
        return this.kind() == Kind.DECIMAL;
    }

    @Override
    public boolean supportBit() {
        return this.kind() == Kind.BIT;
    }

    @Override
    public boolean supportTimestamp() {
        return this.kind() == Kind.DATETIME;
    }

    @Override
    public boolean supportString() {
        Kind kind = this.kind();
        return kind == Kind.STRING || kind == Kind.TEXT;
    }

    @Override
    public boolean supportSize() {
        Kind kind = this.kind();
        return kind == Kind.STRING || kind == Kind.BINARY;
    }

    @Override
    public boolean isDateType() {
        return this.kind() == Kind.DATE;
    }

    @Override
    public boolean isTimeType() {
        return this.kind() == Kind.TIME;
    }

    @Override
    public boolean isDateTimeType() {
        return this.kind() == Kind.DATETIME;
    }

    @Override
    public boolean isYearType() {
        return this.kind() == Kind.YEAR;
    }

    /**
     * 字段分类
     */
    private enum Kind {
        /**
         * JSON
         */
        JSON,
        /**
         * JSON 数组
         */
        JSON_ARRAY,
        /**
         * 大文本
         */
        TEXT,
        /**
         * 字符串
         */
        STRING,
        /**
         * 整数
         */
        INTEGER,
        /**
         * 小数
         */
        DECIMAL,
        /**
         * 布尔
         */
        BOOLEAN,
        /**
         * 位
         */
        BIT,
        /**
         * 二进制
         */
        BINARY,
        /**
         * 日期
         */
        DATE,
        /**
         * 年份
         */
        YEAR,
        /**
         * 时间
         */
        TIME,
        /**
         * 日期时间
         */
        DATETIME,
        /**
         * 未知
         */
        UNKNOWN
    }
}
