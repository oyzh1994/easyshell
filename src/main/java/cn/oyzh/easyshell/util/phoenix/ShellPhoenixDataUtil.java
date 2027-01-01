package cn.oyzh.easyshell.util.phoenix;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecordPrimaryKey;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.sql.Time;
import java.sql.Timestamp;
import static java.sql.Date.valueOf;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HexFormat;
import java.util.List;

/**
 * Phoenix 数据值规整与 DML 生成工具。
 * <p>
 * 标识符按 Phoenix 反引号规则包装，字面量统一单引号转义。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellPhoenixDataUtil {

    /**
     * 构造ShellPhoenixDataUtil实例
     */
    private ShellPhoenixDataUtil() {
    }

    /**
     * 值规整化，处理 JDBC 返回的 LOB、XML 等扩展类型。
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
        value = lobStandardization(value);
        if (value instanceof Array sqlArray) {
            try {
                Object array = sqlArray.getArray();
                if (array instanceof Object[] objects) {
                    List<Object> list = new ArrayList<>();
                    for (Object item : objects) {
                        list.add(valueStandardization(item));
                    }
                    return list;
                }
                return valueStandardization(array);
            } catch (SQLException ex) {
                return sqlArray.toString();
            }
        }
        if (value instanceof Struct || value instanceof Ref || value instanceof RowId) {
            return value.toString();
        }
        return value;
    }

    /**
     * 转换 LOB/XML 类型，但保留数组、结构等复合对象，供 SQL 字面量生成递归处理。
     *
     * @param value JDBC 值
     * @return 转换后的值
     */
    public static Object lobStandardization(Object value) {
        if (value == null || value instanceof byte[]) {
            return value;
        }
        if (value instanceof Clob clob) {
            try {
                return clob.getSubString(1, Math.toIntExact(clob.length()));
            } catch (SQLException ex) {
                throw new ShellException(ex);
            }
        }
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
        return value;
    }

    /**
     * 格式化值
     *
     * @param value  值
     * @param column 列
     * @return 结果字符串
     */
    public static String formatValue(Object value, DBColumn column) {
        value = valueStandardization(value);
        if (value == null) {
            return null;
        }
        if (value instanceof byte[] bytes) {
            return HexFormat.of().formatHex(bytes);
        }
        if (value instanceof Collection<?> || value instanceof Map<?, ?> || value instanceof Object[]) {
            return literal(value);
        }
        return String.valueOf(value);
    }

    /**
     * 转换为 JDBC 参数值（数组解析为元素数组，由客户端按列类型转换元素并绑定）
     *
     * @param value 值
     * @return JDBC 参数值
     */
    public static Object toJdbcValue(Object value) {
        return toJdbcValue(value, null);
    }

    /**
     * 转换为 JDBC 参数值
     * <p>
     * Phoenix Thin 驱动基于 Avatica：时间参数必须绑定 java.sql.Date/Timestamp/Time，
     * 不支持 LocalDateTime/LocalDate；数值、布尔、二进制列在记录页可能收到字符串输入，需按列类型转换。
     *
     * @param value      值
     * @param columnType 字段类型，可为空
     * @return JDBC 参数值
     */
    public static Object toJdbcValue(Object value, String columnType) {
        value = valueStandardization(value);
        if (value == null) {
            return null;
        }
        String type = ShellPhoenixColumnUtil.normalizeType(columnType);
        if (value instanceof Object[] array) {
            return array;
        }
        if (value instanceof Collection<?> collection) {
            return collection.toArray();
        }
        if (value instanceof Map<?, ?> map) {
            return toJson(map);
        }
        if (type.endsWith(" ARRAY")) {
            if (value instanceof String text) {
                String raw = text.trim();
                if (raw.regionMatches(true, 0, "ARRAY", 0, 5)) {
                    raw = raw.substring(5).trim();
                }
                if (raw.startsWith("[") && raw.endsWith("]")) {
                    Object parsed = parseLiteral(raw);
                    if (parsed instanceof List<?> list) {
                        return list.toArray();
                    }
                }
            }
            return new Object[]{value};
        }
        return coerceScalar(value, type);
    }

    /**
     * 按目标列类型转换单个值
     *
     * @param value 值
     * @param type  规范化类型，可为空
     * @return 转换后的值
     */
    public static Object coerceScalar(Object value, String type) {
        if (value == null) {
            return null;
        }
        String normalized = ShellPhoenixColumnUtil.normalizeType(type);
        if (value instanceof String text) {
            String trimmed = text.trim();
            boolean stringType = normalized.equals("VARCHAR") || normalized.equals("CHARACTER")
                    || normalized.equals("TEXT") || normalized.equals("STRING") || normalized.equals("UNKNOWN");
            if (!stringType && trimmed.isEmpty()) {
                return null;
            }
            if (normalized.equals("DATE")) {
                return toSqlDate(text);
            }
            if (normalized.startsWith("TIMESTAMP")) {
                return toSqlTimestamp(text);
            }
            if (normalized.equals("TIME")) {
                return toSqlTime(text);
            }
            if (normalized.equals("BOOLEAN") || normalized.equals("BOOL")) {
                if (trimmed.equalsIgnoreCase("true") || trimmed.equals("1")) {
                    return Boolean.TRUE;
                }
                if (trimmed.equalsIgnoreCase("false") || trimmed.equals("0")) {
                    return Boolean.FALSE;
                }
            }
            if (normalized.contains("BINARY")) {
                String hex = trimmed;
                if (hex.startsWith("0x") || hex.startsWith("0X")) {
                    hex = hex.substring(2);
                } else if (hex.regionMatches(true, 0, "X'", 0, 2) && hex.endsWith("'")) {
                    hex = hex.substring(2, hex.length() - 1);
                }
                try {
                    return HexFormat.of().parseHex(hex.replaceAll("\\s+", ""));
                } catch (Exception ex) {
                    return value;
                }
            }
            if (isIntegerType(normalized)) {
                try {
                    BigDecimal number = new BigDecimal(trimmed);
                    return toIntegerValue(number, normalized);
                } catch (NumberFormatException ex) {
                    return value;
                }
            }
            if (normalized.equals("FLOAT") || normalized.equals("REAL") || normalized.equals("FLOAT4")) {
                try {
                    return new BigDecimal(trimmed).floatValue();
                } catch (NumberFormatException ex) {
                    return value;
                }
            }
            if (normalized.equals("DOUBLE") || normalized.equals("DOUBLE PRECISION") || normalized.equals("FLOAT8")) {
                try {
                    return new BigDecimal(trimmed).doubleValue();
                } catch (NumberFormatException ex) {
                    return value;
                }
            }
            if (normalized.equals("DECIMAL") || normalized.equals("NUMERIC")) {
                try {
                    return new BigDecimal(trimmed);
                } catch (NumberFormatException ex) {
                    return value;
                }
            }
        }
        if (normalized.equals("DATE")) {
            return toSqlDate(value);
        }
        if (normalized.startsWith("TIMESTAMP")) {
            return toSqlTimestamp(value);
        }
        if (normalized.equals("TIME")) {
            return toSqlTime(value);
        }
        if (normalized.equals("BOOLEAN") || normalized.equals("BOOL")) {
            if (value instanceof Number number) {
                return number.intValue() != 0;
            }
            return value;
        }
        if (isIntegerType(normalized) && value instanceof Number number) {
            if (normalized.equals("INTEGER") && value instanceof Integer) {
                return value;
            }
            if (normalized.equals("BIGINT") && value instanceof Long) {
                return value;
            }
            return toIntegerValue(new BigDecimal(number.toString()), normalized);
        }
        if ((normalized.equals("FLOAT") || normalized.equals("REAL")) && value instanceof Number number) {
            return number.floatValue();
        }
        if ((normalized.equals("DOUBLE") || normalized.equals("DOUBLE PRECISION")) && value instanceof Number number) {
            return number.doubleValue();
        }
        if (normalized.equals("DECIMAL") || normalized.equals("NUMERIC")) {
            if (value instanceof BigDecimal) {
                return value;
            }
            if (value instanceof Number number) {
                return new BigDecimal(number.toString());
            }
        }
        return value;
    }

    /**
     * 转换数组元素为驱动可序列化的类型
     *
     * @param value    元素值
     * @param baseType 数组元素基础类型
     * @return 转换后的元素
     */
    public static Object toJdbcElement(Object value, String baseType) {
        value = valueStandardization(value);
        if (value == null) {
            return null;
        }
        String type = ShellPhoenixColumnUtil.normalizeType(baseType);
        if (type.isEmpty() || type.equals("UNKNOWN")) {
            if (value instanceof Boolean) {
                return value;
            }
            if (value instanceof Integer || value instanceof Long || value instanceof String
                    || value instanceof Double || value instanceof Float || value instanceof BigDecimal) {
                return value;
            }
            return value;
        }
        return coerceScalar(value, type);
    }

    private static boolean isIntegerType(String type) {
        return type.equals("TINYINT") || type.equals("BYTE") || type.equals("SMALLINT") || type.equals("SHORT")
                || type.equals("INTEGER") || type.equals("INT") || type.equals("BIGINT") || type.equals("LONG");
    }

    private static Object toIntegerValue(BigDecimal number, String type) {
        return switch (type) {
            case "TINYINT", "BYTE" -> number.byteValue();
            case "SMALLINT", "SHORT" -> number.shortValue();
            case "BIGINT", "LONG" -> number.longValue();
            default -> number.intValue();
        };
    }

    private static Object toSqlDate(Object value) {
        if (value instanceof Timestamp timestamp) {
            return valueOf(timestamp.toLocalDateTime().toLocalDate());
        }
                if (value instanceof LocalDate date) {
            return valueOf(date);
        }
        if (value instanceof LocalDateTime dateTime) {
            return valueOf(dateTime.toLocalDate());
        }
        if (value instanceof OffsetDateTime dateTime) {
            return valueOf(dateTime.toLocalDate());
        }
        if (value instanceof Date date) {
            return valueOf(Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate());
        }
        if (value instanceof CharSequence text) {
            String trimmed = text.toString().trim();
            if (trimmed.length() >= 10) {
                try {
                    return valueOf(LocalDate.parse(trimmed.substring(0, 10)));
                } catch (Exception ex) {
                    return value;
                }
            }
        }
        return value;
    }

    private static Object toSqlTimestamp(Object value) {
        if (value instanceof Timestamp timestamp) {
            return timestamp;
        }
                if (value instanceof LocalDateTime dateTime) {
            return Timestamp.valueOf(dateTime);
        }
        if (value instanceof LocalDate date) {
            return Timestamp.valueOf(date.atStartOfDay());
        }
        if (value instanceof OffsetDateTime dateTime) {
            return Timestamp.from(dateTime.toInstant());
        }
        if (value instanceof Date date) {
            return new Timestamp(date.getTime());
        }
        if (value instanceof CharSequence text) {
            String trimmed = text.toString().trim().replace('T', ' ');
            if (trimmed.endsWith("Z")) {
                trimmed = trimmed.substring(0, trimmed.length() - 1);
            }
            try {
                if (trimmed.length() == 10) {
                    return Timestamp.valueOf(LocalDate.parse(trimmed).atStartOfDay());
                }
                return Timestamp.valueOf(trimmed);
            } catch (Exception ex) {
                return value;
            }
        }
        return value;
    }

    private static Object toSqlTime(Object value) {
        if (value instanceof Time time) {
            return time;
        }
        if (value instanceof LocalTime time) {
            return Time.valueOf(time);
        }
        if (value instanceof LocalDateTime dateTime) {
            return Time.valueOf(dateTime.toLocalTime());
        }
        if (value instanceof OffsetDateTime dateTime) {
            return Time.valueOf(dateTime.toLocalTime());
        }
        if (value instanceof Date date) {
            return new Time(date.getTime());
        }
        if (value instanceof CharSequence text) {
            try {
                String trimmed = text.toString().trim();
                if (trimmed.length() >= 8) {
                    return Time.valueOf(trimmed.substring(0, 8));
                }
            } catch (Exception ex) {
                return value;
            }
        }
        return value;
    }

    /**
     * 转换为 JSON 文本
     *
     * @param value 值
     * @return JSON 文本
     */
    private static String toJson(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder builder = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!first) {
                    builder.append(", ");
                }
                first = false;
                builder.append(jsonString(String.valueOf(entry.getKey()))).append(": ").append(toJson(entry.getValue()));
            }
            return builder.append('}').toString();
        }
        if (value instanceof Collection<?> collection) {
            StringBuilder builder = new StringBuilder("[");
            boolean first = true;
            for (Object item : collection) {
                if (!first) {
                    builder.append(", ");
                }
                first = false;
                builder.append(toJson(item));
            }
            return builder.append(']').toString();
        }
        if (value instanceof Object[] array) {
            StringBuilder builder = new StringBuilder("[");
            for (int i = 0; i < array.length; i++) {
                if (i > 0) {
                    builder.append(", ");
                }
                builder.append(toJson(array[i]));
            }
            return builder.append(']').toString();
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return jsonString(String.valueOf(value));
    }

    /**
     * JSON 字符串转义
     *
     * @param value 原始字符串
     * @return JSON 字符串
     */
    private static String jsonString(String value) {
        StringBuilder builder = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> builder.append("\\\"");
                case '\\' -> builder.append("\\\\");
                case '\n' -> builder.append("\\n");
                case '\r' -> builder.append("\\r");
                case '\t' -> builder.append("\\t");
                default -> builder.append(ch);
            }
        }
        return builder.append('"').toString();
    }

    /**
     * 解析 Phoenix 数组/对象字面量或 JSON 文本
     *
     * @param text 文本
     * @return 解析结果
     */
    public static Object parseLiteral(String text) {
        try {
            LiteralParser parser = new LiteralParser(text);
            return parser.parseValue();
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 轻量数组/对象字面量解析器（兼容 Phoenix 的 ['a']/{k = 'v'} 与 JSON 的 ["a"]/{"k":"v"}）
     */
    private static final class LiteralParser {

        private final String text;

        private int pos;

        private LiteralParser(String text) {
            this.text = text;
        }

        private void skipSpace() {
            while (this.pos < this.text.length() && Character.isWhitespace(this.text.charAt(this.pos))) {
                this.pos++;
            }
        }

        private Object parseValue() {
            this.skipSpace();
            if (this.pos >= this.text.length()) {
                return null;
            }
            char ch = this.text.charAt(this.pos);
            if (ch == '[') {
                return this.parseArray();
            }
            if (ch == '{') {
                return this.parseObject();
            }
            if (ch == '\'' || ch == '"') {
                return this.parseString(ch);
            }
            return this.parseBare();
        }

        private List<Object> parseArray() {
            List<Object> list = new ArrayList<>();
            this.pos++;
            while (true) {
                this.skipSpace();
                if (this.pos >= this.text.length()) {
                    break;
                }
                char ch = this.text.charAt(this.pos);
                if (ch == ']') {
                    this.pos++;
                    break;
                }
                list.add(this.parseValue());
                this.skipSpace();
                if (this.pos < this.text.length() && this.text.charAt(this.pos) == ',') {
                    this.pos++;
                }
            }
            return list;
        }

        private Map<String, Object> parseObject() {
            Map<String, Object> map = new LinkedHashMap<>();
            this.pos++;
            while (true) {
                this.skipSpace();
                if (this.pos >= this.text.length()) {
                    break;
                }
                char ch = this.text.charAt(this.pos);
                if (ch == '}') {
                    this.pos++;
                    break;
                }
                String key;
                if (ch == '\'' || ch == '"') {
                    key = String.valueOf(this.parseString(ch));
                } else {
                    int start = this.pos;
                    while (this.pos < this.text.length() && "=:,}".indexOf(this.text.charAt(this.pos)) < 0) {
                        this.pos++;
                    }
                    key = this.text.substring(start, this.pos).trim();
                }
                this.skipSpace();
                if (this.pos < this.text.length()) {
                    char sep = this.text.charAt(this.pos);
                    if (sep == '=' || sep == ':') {
                        this.pos++;
                    }
                }
                map.put(key, this.parseValue());
                this.skipSpace();
                if (this.pos < this.text.length() && this.text.charAt(this.pos) == ',') {
                    this.pos++;
                }
            }
            return map;
        }

        private String parseString(char quote) {
            StringBuilder builder = new StringBuilder();
            this.pos++;
            while (this.pos < this.text.length()) {
                char ch = this.text.charAt(this.pos++);
                if (ch == quote) {
                    if (this.pos < this.text.length() && this.text.charAt(this.pos) == quote) {
                        builder.append(quote);
                        this.pos++;
                        continue;
                    }
                    break;
                }
                if (ch == '\\' && quote == '"' && this.pos < this.text.length()) {
                    char next = this.text.charAt(this.pos++);
                    switch (next) {
                        case 'n' -> builder.append('\n');
                        case 'r' -> builder.append('\r');
                        case 't' -> builder.append('\t');
                        default -> builder.append(next);
                    }
                    continue;
                }
                builder.append(ch);
            }
            return builder.toString();
        }

        private Object parseBare() {
            int start = this.pos;
            while (this.pos < this.text.length() && ",]}".indexOf(this.text.charAt(this.pos)) < 0) {
                this.pos++;
            }
            String token = this.text.substring(start, this.pos).trim();
            if ("true".equalsIgnoreCase(token) || "false".equalsIgnoreCase(token)) {
                return Boolean.parseBoolean(token);
            }
            if ("null".equalsIgnoreCase(token)) {
                return null;
            }
            try {
                if (token.contains(".") || token.contains("e") || token.contains("E")) {
                    return new BigDecimal(token);
                }
                return Long.parseLong(token);
            } catch (Exception ex) {
                return token;
            }
        }
    }
    /**
     * 生成 SQL 字面量
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String literal(Object value) {
        value = valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (value instanceof LocalDate date) {
            return "DATE '" + date + "'";
        }
        if (value instanceof LocalDateTime dateTime) {
            return "TIMESTAMP '" + dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")) + "'";
        }
        if (value instanceof OffsetDateTime dateTime) {
            return "TIMESTAMP '" + dateTime.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")) + "'";
        }
        if (value instanceof Timestamp timestamp) {
            return "TIMESTAMP '" + timestamp.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")) + "'";
        }
        if (value instanceof Date date) {
            return "TIMESTAMP '" + new Timestamp(date.getTime()).toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")) + "'";
        }
        if (value instanceof Object[] array) {
            StringBuilder builder = new StringBuilder("ARRAY[");
            for (int i = 0; i < array.length; i++) {
                if (i > 0) {
                    builder.append(", ");
                }
                builder.append(literal(array[i]));
            }
            return builder.append(']').toString();
        }
        if (value instanceof Collection<?> collection) {
            return literal(collection.toArray());
        }
        if (value instanceof Map<?, ?> map) {
            return DBUtil.wrapString(toJson(map), DBDialect.PHOENIX);
        }
        return DBUtil.wrapString(String.valueOf(value), DBDialect.PHOENIX);
    }

    /**
     * 转换为插入 SQL
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 是否包含字段名
     * @return 插入 SQL
     */
    public static String toInsertSql(DBColumns<DBColumn> columns, PhoenixRecord record, boolean includeFields) {
        if (columns == null || record == null) {
            return null;
        }
        String tableName = columns.tableName();
        List<DBColumn> columnList = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        StringBuilder sql = new StringBuilder("UPSERT INTO ")
                .append(DBUtil.wrap(tableName, DBDialect.PHOENIX));
        if (columnList.isEmpty()) {
            return null;
        }
        if (includeFields) {
            sql.append(" (");
            for (DBColumn column : columnList) {
                sql.append(DBUtil.wrap(column.getName(), DBDialect.PHOENIX)).append(", ");
            }
            sql.delete(sql.length() - 2, sql.length());
            sql.append(")");
        }
        sql.append(" VALUES (");
        for (DBColumn column : columnList) {
            Object value = valueStandardization(record.getValue(column.getName()));
            sql.append(literal(coerceScalar(value, column.getType()))).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length());
        sql.append(");");
        return sql.toString();
    }

    /**
     * 转换为修改 SQL
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 修改 SQL
     */
    public static String toUpdateSql(DBColumns<DBColumn> columns, PhoenixRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        List<DBColumn> columnList = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        if (columnList.isEmpty()) {
            return null;
        }
        StringBuilder sql = new StringBuilder("UPSERT INTO ")
                .append(DBUtil.wrap(columns.tableName(), DBDialect.PHOENIX))
                .append(" (");
        for (DBColumn column : columnList) {
            sql.append(DBUtil.wrap(column.getName(), DBDialect.PHOENIX)).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length()).append(") VALUES (");
        for (DBColumn column : columnList) {
            Object value = valueStandardization(record.getValue(column.getName()));
            sql.append(literal(coerceScalar(value, column.getType()))).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length()).append(");");
        return sql.toString();
    }

    /**
     * 转换为删除 SQL
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 删除 SQL
     */
    public static String toDeleteSql(DBColumns<DBColumn> columns, PhoenixRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        PhoenixRecordPrimaryKey primaryKey = PhoenixRecordPrimaryKeyUtil.init(columns, record);
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(DBUtil.wrap(columns.tableName(), DBDialect.PHOENIX))
                .append(" WHERE ");
        if (primaryKey != null) {
            Object value = valueStandardization(primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.PHOENIX))
                    .append(value == null ? " IS NULL" : " = " + literal(value));
        } else {
            boolean first = true;
            for (DBColumn column : columns) {
                if (column.isGenerated()) {
                    continue;
                }
                if (first) {
                    first = false;
                } else {
                    builder.append(" AND ");
                }
                Object value = valueStandardization(record.getValue(column.getName()));
                builder.append(DBUtil.wrap(column.getName(), DBDialect.PHOENIX))
                        .append(value == null ? " IS NULL" : " = " + literal(value));
            }
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 主键推导工具（避免与本类循环依赖单独收纳）。
     */
    private static final class PhoenixRecordPrimaryKeyUtil {

        /**
         * 推导主键
         *
         * @param columns 字段列表
         * @param record  记录
         * @return 主键
         */
        private static PhoenixRecordPrimaryKey init(DBColumns<DBColumn> columns, PhoenixRecord record) {
            if (columns == null || record == null) {
                return null;
            }
            DBColumn pk = null;
            for (DBColumn column : columns) {
                if (column.isPrimaryKey()) {
                    pk = column;
                    break;
                }
            }
            if (pk == null) {
                return null;
            }
            PhoenixRecordPrimaryKey key = new PhoenixRecordPrimaryKey();
            key.init(pk, record);
            return key;
        }
    }

    /**
     * 规整值列表
     *
     * @param values 值列表
     * @return 是否为空
     */
    public static boolean isEmpty(List<?> values) {
        return CollectionUtil.isEmpty(values);
    }

    /**
     * 字符串列表转数组
     *
     * @param values 字符串
     * @return 数组
     */
    public static List<String> asList(String... values) {
        List<String> list = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                list.add(value);
            }
        }
        return list;
    }
}
