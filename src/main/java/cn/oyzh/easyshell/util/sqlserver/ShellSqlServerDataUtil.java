package cn.oyzh.easyshell.util.sqlserver;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordPrimaryKey;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;
import com.alibaba.fastjson2.JSON;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * SqlServer数据工具类
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellSqlServerDataUtil {
    /**
     * 数值字面量
     */
    private static final Pattern NUMERIC_LITERAL = Pattern.compile(
            "[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?");

    /**
     * 私有构造，禁止实例化
     */
    private ShellSqlServerDataUtil() {
    }

    /**
     * 解析SqlServer数据字典中的默认值定义为新建行可绑定入库的数据值。
     * <p>sys.default_constraints.definition 保存的是完整 SQL 表达式，
     * 例如 {@code ((0))}、{@code (N'NEW')}、{@code (SYSUTCDATETIME())}。
     * 直接填入单元格并作为参数绑定，会把括号/前缀/N 当作数据写入，
     * 数值或日期列还会报“Error converting data type nvarchar to numeric”。
     * 这里剥离规范化的外层括号并还原常见字面量；无法在客户端求值的
     * 函数/表达式默认值返回 {@code null}，插入时省略该列交由数据库计算。</p>
     *
     * @param definition 默认值定义
     * @return 可直接绑定的数据值；表达式默认值返回 {@code null}
     */
    public static Object defaultValueData(Object definition) {
        if (definition == null) {
            return null;
        }
        if (!(definition instanceof CharSequence)) {
            return definition;
        }
        String text = stripOuterParentheses(definition.toString().trim());
        if (text.isEmpty()) {
            return null;
        }
        if (StringUtil.equalsIgnoreCase(text, "NULL")) {
            return null;
        }
        // Unicode 字符串字面量 N'...'
        if (text.length() >= 3
                && (text.charAt(0) == 'N' || text.charAt(0) == 'n')
                && text.charAt(1) == '\''
                && text.endsWith("'")) {
            return text.substring(2, text.length() - 1).replace("''", "'");
        }
        // 普通字符串字面量 '...'
        if (text.length() >= 2 && text.charAt(0) == '\''
                && text.endsWith("'")) {
            return text.substring(1, text.length() - 1).replace("''", "'");
        }
        // 二进制字面量 0x...
        if (text.length() >= 2
                && (text.startsWith("0x") || text.startsWith("0X"))) {
            String hex = text.substring(2);
            if (hex.isEmpty()) {
                return new byte[0];
            }
            if ((hex.length() & 1) == 0 && hex.matches("[0-9a-fA-F]+")) {
                byte[] bytes = new byte[hex.length() / 2];
                for (int i = 0; i < bytes.length; i++) {
                    bytes[i] = (byte) Integer.parseInt(
                            hex.substring(i * 2, i * 2 + 2), 16);
                }
                return bytes;
            }
        }
        // 数值字面量
        if (NUMERIC_LITERAL.matcher(text).matches()) {
            try {
                if (text.indexOf('.') >= 0
                        || text.indexOf('e') >= 0
                        || text.indexOf('E') >= 0) {
                    return new BigDecimal(text);
                }
                return Long.parseLong(text);
            } catch (NumberFormatException ex) {
                return new BigDecimal(text);
            }
        }
        // 函数、序列、算术表达式等无法在客户端求值
        return null;
    }

    /**
     * 判断默认值定义是否为无法在客户端求值的函数/表达式。
     *
     * @param definition 默认值定义
     * @return 需要交由数据库计算返回 {@code true}
     */
    public static boolean isUnresolvedDefault(Object definition) {
        return definition != null && defaultValueData(definition) == null;
    }

    /**
     * 剥离SqlServer规范化默认值时包裹的平衡圆括号。
     *
     * @param text 文本
     * @return 剥离后的文本
     */
    private static String stripOuterParentheses(String text) {
        while (text.length() >= 2
                && text.charAt(0) == '('
                && text.charAt(text.length() - 1) == ')') {
            int depth = 0;
            boolean wraps = true;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\'') {
                    // 跳过字符串字面量内部的括号，避免误判平衡
                    i++;
                    while (i < text.length()) {
                        if (text.charAt(i) == '\'') {
                            if (i + 1 < text.length()
                                    && text.charAt(i + 1) == '\'') {
                                i += 2;
                                continue;
                            }
                            break;
                        }
                        i++;
                    }
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                    if (depth == 0 && i < text.length() - 1) {
                        wraps = false;
                        break;
                    }
                    if (depth < 0) {
                        wraps = false;
                        break;
                    }
                }
            }
            if (!wraps || depth != 0) {
                break;
            }
            text = text.substring(1, text.length() - 1).trim();
        }
        return text;
    }

    /**
     * 转义单引号，SqlServer使用两个单引号进行转义
     *
     * @param str 内容
     * @return 转义后的内容
     */
    public static String escapeQuotes(String str) {
        if (str == null) {
            return null;
        }
        return str.replace("'", "''");
    }

    /**
     * 转换为插入sql
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static String toInsertSql(DBColumns<SqlServerColumn>  columns, SqlServerRecord record, boolean includeFields) {
        List<String> list = toInsertSql(columns, List.of(record), includeFields);
        return CollectionUtil.getFirst(list);
    }

    /**
     * 转换为插入sql
     *
     * @param columns 字段列表
     * @param records 记录
     * @return 插入sql
     */
    public static List<String> toInsertSql(DBColumns<SqlServerColumn>  columns, List<SqlServerRecord> records) {
        return toInsertSql(columns, records, false);
    }

    /**
     * 转换为插入sql，生成形如 INSERT INTO "schema"."table" ("c1",...) VALUES (...); 的语句
     *
     * @param columns       字段列表
     * @param records       记录
     * @param includeFields 包含字段
     * @return 插入sql
     */
    public static List<String> toInsertSql(DBColumns<SqlServerColumn> columns, List<SqlServerRecord> records, boolean includeFields) {
        List<String> list = new ArrayList<>();
        List<SqlServerColumn> columnList = columns.sortOfPosition();
        final String sqlBase = "INSERT INTO " + tableFullName(columns);
        for (SqlServerRecord record : records) {
            StringBuilder sql = new StringBuilder(sqlBase);
            if (includeFields) {
                sql.append(" (");
                for (SqlServerColumn dbColumn : columnList) {
                    sql.append(DBUtil.wrap(dbColumn.getName(), DBDialect.SQLSERVER)).append(", ");
                }
                if (sql.toString().endsWith(", ")) {
                    sql.delete(sql.length() - 2, sql.length());
                }
                sql.append(")");
            }
            sql.append(" VALUES (");
            for (SqlServerColumn dbColumn : columnList) {
                Object value = record.getValue(dbColumn.getName());
                value = valueStandardization(value);
                value = parameterizedForSql(dbColumn, value);
                sql.append(value).append(", ");
            }
            if (sql.toString().endsWith(", ")) {
                sql.delete(sql.length() - 2, sql.length());
            }
            sql.append(");");
            list.add(sql.toString());
        }
        return list;
    }

    /**
     * 转换为修改sql
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 修改sql
     */
    public static String toUpdateSql(DBColumns<SqlServerColumn> columns, SqlServerRecord record) {
        SqlServerRecordPrimaryKey primaryKey = ShellSqlServerUtil.initPrimaryKey(columns, record);
        StringBuilder builder = new StringBuilder();
        builder.append("UPDATE ")
                .append(tableFullName(columns))
                .append(" SET ");
        boolean doSet = false;
        for (SqlServerColumn column : columns) {
            if (primaryKey != null && column == primaryKey.getColumn()) {
                continue;
            }
            Object value = record.getValue(column.getName());
            value = valueStandardization(value);
            value = parameterizedForSql(column, value);
            builder.append(DBUtil.wrap(column.getName(), DBDialect.SQLSERVER));
            builder.append(" = ");
            builder.append(value);
            builder.append(", ");
            doSet = true;
        }
        if (doSet) {
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append(" WHERE ");
        if (primaryKey == null) {
            // 参数
            boolean first = true;
            for (SqlServerColumn column : columns) {
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                builder.append(DBUtil.wrap(column.getName(), DBDialect.SQLSERVER));
                Object value = record.getValue(column.getName());
                value = valueStandardization(value);
                value = parameterizedForSql(column, value);
                // NULL值需要使用IS NULL，= NULL在SqlServer中不成立
                if ("NULL".equals(value)) {
                    builder.append(" IS NULL");
                } else {
                    builder.append(" = ").append(value);
                }
            }
            // SqlServer不支持UPDATE ... LIMIT，此处仅保留条件
            builder.append(";");
        } else {
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.SQLSERVER));
            builder.append(" = ");
            Object value = parameterizedForSql(primaryKey.getColumn(), primaryKey.getData());
            builder.append(value).append(";");
        }
        return builder.toString();
    }

    /**
     * 获取表全名，形如"schema"."table"
     *
     * @param columns 字段列表
     * @return 表全名
     */
    public static String tableFullName(DBColumns<SqlServerColumn>  columns) {
        String tableName = columns.tableName();
        String schema = columns.schema();
        if (StringUtil.isBlank(schema)) {
            return DBUtil.wrap(tableName, DBDialect.SQLSERVER);
        }
        return DBUtil.wrap(schema, tableName, DBDialect.SQLSERVER);
    }

    /**
     * 参数化，sql
     *
     * @param column 字段
     * @param value  值
     * @return 参数化后的值
     */
    public static Object parameterizedForSql(SqlServerColumn column, Object value) {
        if (value == null) {
            return "NULL";
        }
        value = valueStandardization(value);
        // SqlServer中空字符串不能转换为数值、布尔、日期等类型
        if (value instanceof CharSequence sequence && StringUtil.isEmpty(sequence)
                && !column.supportString() && !column.supportText() && !column.supportJson()) {
            return "NULL";
        }
        // 几何类型，SqlServer内置几何类型可以直接使用文本字面量
        if (column.supportGeometry()) {
            return quote(value);
        }
        // SQL Server二进制类型使用0x十六进制字面量
        if (column.supportBinary()) {
            byte[] bytes;
            if (value instanceof byte[] data) {
                bytes = data;
            } else {
                bytes = value.toString().getBytes(StandardCharsets.UTF_8);
            }
            if (ArrayUtil.isEmpty(bytes)) {
                return "0x";
            }
            return "0x" + HexUtil.encodeHexStr(bytes, false);
        }
        // 布尔类型，使用TRUE/FALSE
        if (column.supportBoolean()) {
            String bool = formatBoolean(value);
            return bool == null ? quote(value) : bool;
        }
        // 位串类型，使用B'...'字面量
        if (column.supportBit()) {
            String str = toBitText(column, value);
            if (StringUtil.startWithAnyIgnoreCase(str, "B'", "X'")) {
                return str;
            }
            return "B'" + str + "'";
        }
        // 日期时间类型
        if (column.isDateType() || column.isTimeType() || column.supportTimestamp()) {
            return parameterizedForDateTime(column, value);
        }
        if (column.supportJson()) {
            return quote(toJsonText(value));
        }
        // XML、uniqueidentifier等按字符串处理
        if (column.supportText() || column.supportString()) {
            return quote(value);
        }
        // 数值类型
        if (column.supportInteger() || column.supportDigits() || value instanceof Number) {
            return value;
        }
        return quote(value);
    }

    /**
     * 将JSON值转换为SqlServer JSON函数可接受的文本。
     *
     * @param value JSON 值
     * @return JSON 文本
     */
    public static String toJsonText(Object value) {
        value = valueStandardization(value);
        if (value == null) {
            return null;
        }
        if (value instanceof CharSequence sequence) {
            return sequence.toString();
        }
        return JSON.toJSONString(value);
    }

    /**
     * 将位串值转换为 SqlServer 参数需要的 0/1 文本。
     *
     * @param column 字段
     * @param value  位串值
     * @return 位串文本
     */
    public static String toBitText(DBColumn column, Object value) {
        value = valueStandardization(value);
        if (value == null) {
            return null;
        }
        String bits;
        if (value instanceof Boolean bool) {
            bits = bool ? "1" : "0";
        } else if (value instanceof byte[] bytes) {
            bits = TextUtil.byteToBitStr(bytes);
        } else {
            bits = value.toString().trim();
            if (bits.length() >= 3 && bits.charAt(1) == '\'' && bits.endsWith("'")) {
                bits = bits.substring(2, bits.length() - 1);
            }
        }
        if (column != null
                && column.getSize() != null
                && bits != null
                && bits.length() > column.getSize()
                && (value instanceof byte[]
                || StringUtil.equalsAnyIgnoreCase(column.getType(), "BIT", "BIT WITHOUT LENGTH"))) {
            return bits.substring(bits.length() - column.getSize());
        }
        return bits;
    }

    /**
     * 参数化日期时间值
     *
     * @param column 字段
     * @param value  值
     * @return 参数化后的值
     */
    private static String parameterizedForDateTime(SqlServerColumn column, Object value) {
        // 日期
        if (column.isDateType()) {
            if (value instanceof Timestamp timestamp) {
                return "'" + DateUtil.format(timestamp, "yyyy-MM-dd") + "'";
            }
            if (value instanceof java.sql.Date date) {
                return "'" + DateUtil.format(date, "yyyy-MM-dd") + "'";
            }
            if (value instanceof Date date) {
                return "'" + DateUtil.format(date, "yyyy-MM-dd") + "'";
            }
        } else if (column.isTimeType()) {
            // 时间
            if (value instanceof Time time) {
                return "'" + DateUtil.format(time, "HH:mm:ss") + "'";
            }
            if (value instanceof Date date) {
                return "'" + DateUtil.format(date, "HH:mm:ss") + "'";
            }
        } else {
            // 时间戳，包含TIMESTAMP WITH TIME ZONE
            if (value instanceof Timestamp timestamp) {
                return "'" + DateUtil.format(timestamp, "yyyy-MM-dd HH:mm:ss.SSS") + "'";
            }
            if (value instanceof Date date) {
                return "'" + DateUtil.format(date, "yyyy-MM-dd HH:mm:ss") + "'";
            }
        }
        // java.time类型（如LocalDate、LocalDateTime）及字符串形式的日期时间值，直接使用ISO格式
        return quote(value);
    }

    /**
     * 包装字符串值
     *
     * @param value 值
     * @return 包装后的值
     */
    private static String quote(Object value) {
        return "N'" + escapeQuotes(value.toString()) + "'";
    }

    /**
     * 格式化布尔值，SqlServer支持true/false、t/f、yes/no、on/off、1/0等形式
     *
     * @param value 值
     * @return 格式化后的布尔值
     */
    public static String formatBoolean(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean bool) {
            return bool ? "1" : "0";
        }
        if (value instanceof Number number) {
            return number.intValue() == 0 ? "0" : "1";
        }
        if (value instanceof CharSequence sequence) {
            String str = sequence.toString().trim();
            if (StringUtil.equalsAnyIgnoreCase(str, "TRUE", "T", "1", "YES", "Y", "ON")) {
                return "1";
            }
            if (StringUtil.equalsAnyIgnoreCase(str, "FALSE", "F", "0", "NO", "N", "OFF")) {
                return "0";
            }
        }
        return null;
    }

    /**
     * 值规整化
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        if (value == null) {
            return null;
        }
        // 大文本
        if (value instanceof Clob clob) {
            try {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        // 大二进制
        if (value instanceof Blob blob) {
            try {
                return blob.getBytes(1, Math.toIntExact(blob.length()));
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        if (value instanceof SQLXML sqlXml) {
            try {
                return sqlXml.getString();
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
        // 复合类型、引用和行标识按数据库驱动提供的文本表示处理
        if (value instanceof Struct || value instanceof Ref || value instanceof RowId) {
            return value.toString();
        }
        // UUID
        if (value instanceof UUID uuid) {
            return uuid.toString();
        }
        return value;
    }

    /**
     * 值规整化
     *
     * @param column 字段
     * @param value  值
     * @return 规整后的值
     */
    public static Object valueStandardization(SqlServerColumn column, Object value) {
        value = valueStandardization(value);
        if (column != null && column.supportBoolean() && value instanceof Number number) {
            return number.intValue() != 0;
        }
        return value;
    }
}
