package cn.oyzh.easyshell.data.jdbc.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * 通用 JDBC 数据文件格式化器。
 * <p>
 * 不依赖具体数据库方言：值格式化基于 JDBC 字段能力（{@link DBColumn}）与标准类型，
 * 标识符引用使用当前连接驱动返回的引号字符串（{@link ShellJdbcClient#quote(String)}），
 * SQL 字面量使用标准单引号与 ANSI 二进制字面量。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class ShellJdbcDataFormatter extends ShellDBDataFormatter {

    /**
     * 客户端
     */
    private final ShellJdbcClient client;

    /**
     * 作用域库名称
     */
    private final String database;

    /**
     * 作用域模式名称
     */
    private final String schema;

    /**
     * 表名称兜底（结果列不携带表名时使用）
     */
    private final String tableName;

    /**
     * 导出配置，SQL 写入器回调 insertSql 时使用
     */
    private final DBDataExportConfig config;

    /**
     * 构造通用 JDBC 数据格式化器
     *
     * @param client    客户端
     * @param database  作用域库名称
     * @param schema    作用域模式名称
     * @param tableName 表名称兜底
     * @param config    导出配置
     */
    public ShellJdbcDataFormatter(ShellJdbcClient client, String database, String schema,
                                  String tableName, DBDataExportConfig config) {
        this.client = client;
        this.database = database;
        this.schema = schema;
        this.tableName = tableName;
        this.config = config;
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.JDBC;
    }

    @Override
    public Object parameterized(DBColumn column, Object value, DBDataExportConfig config) {
        if (value == null) {
            return null;
        }
        value = ShellJdbcDataUtil.valueStandardization(value);
        if (column == null) {
            return value instanceof byte[] bytes ? "0x" + HexFormat.of().formatHex(bytes) : value.toString();
        }
        if (column.isDateType() || column.isDateTimeType() || column.isTimeType()) {
            String formatted = this.formatTemporal(column, value, config);
            if (formatted != null) {
                return formatted;
            }
        }
        if (column.supportJson()) {
            return value.toString();
        }
        if (column.supportBinary() || value instanceof byte[]) {
            if (value instanceof byte[] bytes) {
                return "0x" + HexFormat.of().formatHex(bytes);
            }
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean bool) {
                return bool;
            }
            return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y");
        }
        if (column.supportInteger() || column.supportDigits()) {
            if (value instanceof Number number) {
                return number;
            }
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value;
        }
        return value.toString();
    }

    @Override
    public Object parameterizedSql(DBColumn column, Object value, DBDataExportConfig config) {
        if (value == null) {
            return "NULL";
        }
        value = ShellJdbcDataUtil.valueStandardization(value);
        if (column != null) {
            if (column.isDateType() || column.isDateTimeType() || column.isTimeType()) {
                String formatted = this.formatTemporal(column, value, config);
                if (formatted != null) {
                    return DBUtil.wrapString(formatted, DBDialect.JDBC);
                }
            }
            if (column.supportBoolean()) {
                if (value instanceof Boolean bool) {
                    return bool ? "TRUE" : "FALSE";
                }
                return StringUtil.equalsAnyIgnoreCase(value.toString(), "true", "t", "1", "yes", "y")
                        ? "TRUE" : "FALSE";
            }
            if (column.supportJson()) {
                return DBUtil.wrapString(value.toString(), DBDialect.JDBC);
            }
            if (column.supportBinary() && value instanceof byte[] bytes) {
                return "X'" + HexFormat.of().formatHex(bytes) + "'";
            }
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        return DBUtil.wrapString(value.toString(), DBDialect.JDBC);
    }

    @Override
    public String tableReference(DBColumns<? extends DBColumn> columns) {
        String name = columns.tableName();
        if (StringUtil.isBlank(name)) {
            name = this.tableName;
        }
        if (StringUtil.isBlank(name)) {
            return this.client.quote("query_result");
        }
        String db = columns.dbName();
        if (StringUtil.isBlank(db)) {
            db = this.database;
        }
        String sc = columns.schema();
        if (StringUtil.isBlank(sc)) {
            sc = this.schema;
        }
        return this.client.qualifiedTableName(db, sc, name);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        List<? extends DBColumn> writable = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(this.tableReference(columns));
        if (writable.isEmpty()) {
            sql.append(" DEFAULT VALUES");
            return sql.toString();
        }
        if (includeTitle) {
            sql.append(" (");
            for (int i = 0; i < writable.size(); i++) {
                if (i > 0) {
                    sql.append(", ");
                }
                sql.append(this.client.quote(writable.get(i).getName()));
            }
            sql.append(')');
        }
        sql.append(" VALUES (");
        for (int i = 0; i < writable.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            DBColumn column = writable.get(i);
            Object value = this.valueIgnoreCase(object, column.getName());
            sql.append(this.parameterizedSql(column, value, this.config));
        }
        sql.append(");");
        return sql.toString();
    }

    /**
     * 忽略大小写从行数据中取值
     *
     * @param object 行数据
     * @param key    字段名称
     * @return 值
     */
    private Object valueIgnoreCase(Map<String, Object> object, String key) {
        if (object == null || key == null) {
            return null;
        }
        if (object.containsKey(key)) {
            return object.get(key);
        }
        for (Map.Entry<String, Object> entry : object.entrySet()) {
            if (StringUtil.equalsIgnoreCase(entry.getKey(), key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 格式化日期时间值
     *
     * @param column 字段
     * @param value  值
     * @param config 导出配置
     * @return 格式化文本，无法格式化时返回 null
     */
    private String formatTemporal(DBColumn column, Object value, DBDataExportConfig config) {
        if (value instanceof CharSequence text) {
            return text.toString();
        }
        String pattern = config == null ? null : config.getDateFormat();
        if (column.isDateType()) {
            pattern = "yyyy-MM-dd";
        } else if (column.isTimeType()) {
            pattern = "HH:mm:ss";
        } else if (StringUtil.isBlank(pattern)) {
            pattern = "yyyy-MM-dd HH:mm:ss";
        }
        if (value instanceof LocalDateTime dateTime) {
            return DateUtil.format(dateTime, pattern);
        }
        if (value instanceof LocalDate date) {
            return DateUtil.format(date.atStartOfDay(), pattern);
        }
        if (value instanceof LocalTime time) {
            return time.toString();
        }
        if (value instanceof Timestamp timestamp) {
            return DateUtil.format(timestamp.toLocalDateTime(), pattern);
        }
        if (value instanceof java.sql.Time time) {
            return time.toLocalTime().toString();
        }
        if (value instanceof java.sql.Date date) {
            return date.toLocalDate().toString();
        }
        if (value instanceof Date date) {
            return DateUtil.format(date, pattern);
        }
        if (value instanceof OffsetDateTime || value instanceof ZonedDateTime) {
            return value.toString();
        }
        return null;
    }
}
