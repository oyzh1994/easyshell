package cn.oyzh.easyshell.util.cratedb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecord;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecordPrimaryKey;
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
import java.sql.Timestamp;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HexFormat;
import java.util.List;

/**
 * CrateDB 数据值规整与 DML 生成工具。
 * <p>
 * 标识符按 CrateDB 反引号规则包装，字面量统一单引号转义。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellCrateDBDataUtil {

    /**
     * 构造ShellCrateDBDataUtil实例
     */
    private ShellCrateDBDataUtil() {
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
     * 转换为 JDBC 参数值（对象/Map 转为 JSON 文本，数组/字面量解析为元素数组，由客户端按数组绑定）
     *
     * @param value 值
     * @return JDBC 参数值
     */
    public static Object toJdbcValue(Object value) {
        return toJdbcValue(value, null);
    }

    /**
     * 转换为 JDBC 参数值（对象/Map 转为 JSON 文本，数组/字面量解析为元素数组，由客户端按数组绑定）
     * <p>
     * crate-jdbc 无法从 {@link Date} 推断 SQL 类型，且不同类型列对时间参数的要求不同：
     * DATE 需绑定 LocalDate，TIMESTAMP WITHOUT TIME ZONE 需绑定 LocalDateTime 以保留墙上时间，
     * TIMESTAMP WITH TIME ZONE 绑定 Timestamp 以保留时间点。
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
        value = toJdbcDateValue(value, columnType);
        value = toJdbcGeoPointValue(value, columnType);
        if (value instanceof Object[] array) {
            List<Object> list = new ArrayList<>();
            for (Object item : array) {
                list.add(toJdbcElement(item));
            }
            return list.toArray();
        }
        if (value instanceof Collection<?> collection) {
            List<Object> list = new ArrayList<>();
            for (Object item : collection) {
                list.add(toJdbcElement(item));
            }
            return list.toArray();
        }
        if (value instanceof Map<?, ?> map) {
            return toJson(map);
        }
        if (value instanceof String text) {
            String trimmed = text.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                Object parsed = parseLiteral(trimmed);
                if (parsed instanceof List<?> list) {
                    List<Object> result = new ArrayList<>();
                    for (Object item : list) {
                        result.add(toJdbcElement(item));
                    }
                    return result.toArray();
                }
                return new Object[]{toJdbcElement(parsed)};
            }
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                Object parsed = parseLiteral(trimmed);
                if (parsed instanceof Map<?, ?> map) {
                    return toJson(map);
                }
            }
        }
        return value;
    }

    /**
     * 转换日期值为 crate-jdbc 可绑定的时间类型
     *
     * @param value      值
     * @param columnType 字段类型，可为空
     * @return 转换后的值
     */
    private static Object toJdbcDateValue(Object value, String columnType) {
        String type = ShellCrateDBColumnUtil.normalizeType(columnType);
        boolean dateType = "DATE".equals(type);
        boolean timestampType = type.startsWith("TIMESTAMP") && !type.contains("WITH TIME ZONE");
        if (value instanceof Date date && !value.getClass().getName().startsWith("java.sql.")) {
            if (dateType) {
                return LocalDate.ofInstant(date.toInstant(), ZoneId.systemDefault());
            }
            if (timestampType) {
                return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
            }
            return new Timestamp(date.getTime());
        }
        if (value instanceof Timestamp timestamp) {
            if (dateType) {
                return timestamp.toLocalDateTime().toLocalDate();
            }
            if (timestampType) {
                return timestamp.toLocalDateTime();
            }
        }
        return value;
    }

    /**
     * 转换 geo_point 文本为 CrateDB 可解析的 WKT 格式
     * <p>
     * pgjdbc 读取 geo_point 返回 PGpoint，文本形式为 (x,y)；CrateDB 不接受该格式，
     * 需转换为 POINT (x y)，同时兼容数组文本 [x,y]。
     *
     * @param value      值
     * @param columnType 字段类型，可为空
     * @return 转换后的值
     */
    public static Object toJdbcGeoPointValue(Object value, String columnType) {
        if (!(value instanceof CharSequence text) || !ShellCrateDBColumnUtil.isGeoPointType(columnType)) {
            return value;
        }
        String point = text.toString().trim();
        String body = null;
        if (point.startsWith("(") && point.endsWith(")")) {
            body = point.substring(1, point.length() - 1);
        } else if (point.startsWith("[") && point.endsWith("]")) {
            body = point.substring(1, point.length() - 1);
        }
        if (body != null) {
            String[] parts = body.split(",");
            if (parts.length == 2) {
                String x = parts[0].trim();
                String y = parts[1].trim();
                if (!x.isEmpty() && !y.isEmpty()) {
                    return "POINT (" + x + " " + y + ")";
                }
            }
        }
        return value;
    }

    /**
     * 转换数组元素为可绑定值
     *
     * @param value 值
     * @return 绑定值
     */
    private static Object toJdbcElement(Object value) {
        value = valueStandardization(value);
        value = toJdbcDateValue(value, null);
        if (value instanceof Map<?, ?> map) {
            return toJson(map);
        }
        if (value instanceof Collection<?> collection) {
            List<Object> list = new ArrayList<>();
            for (Object item : collection) {
                list.add(toJdbcElement(item));
            }
            return list.toArray();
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
     * 解析 CrateDB 数组/对象字面量或 JSON 文本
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
     * 轻量数组/对象字面量解析器（兼容 CrateDB 的 ['a']/{k = 'v'} 与 JSON 的 ["a"]/{"k":"v"}）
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
        return DBUtil.wrapString(String.valueOf(value), DBDialect.CRATEDB);
    }

    /**
     * 转换为插入 SQL
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 是否包含字段名
     * @return 插入 SQL
     */
    public static String toInsertSql(DBColumns<DBColumn> columns, CrateDBRecord record, boolean includeFields) {
        if (columns == null || record == null) {
            return null;
        }
        String tableName = columns.tableName();
        List<DBColumn> columnList = columns.sortOfPosition().stream()
                .filter(column -> !column.isGenerated())
                .toList();
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(DBUtil.wrap(tableName, DBDialect.CRATEDB));
        if (columnList.isEmpty()) {
            sql.append(" DEFAULT VALUES;");
            return sql.toString();
        }
        if (includeFields) {
            sql.append(" (");
            for (DBColumn column : columnList) {
                sql.append(DBUtil.wrap(column.getName(), DBDialect.CRATEDB)).append(", ");
            }
            sql.delete(sql.length() - 2, sql.length());
            sql.append(")");
        }
        sql.append(" VALUES (");
        for (DBColumn column : columnList) {
            Object value = valueStandardization(record.getValue(column.getName()));
            sql.append(literal(value)).append(", ");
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
    public static String toUpdateSql(DBColumns<DBColumn> columns, CrateDBRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        CrateDBRecordPrimaryKey primaryKey = CrateDBRecordPrimaryKeyUtil.init(columns, record);
        String tableName = columns.tableName();
        StringBuilder builder = new StringBuilder("UPDATE ")
                .append(DBUtil.wrap(tableName, DBDialect.CRATEDB))
                .append(" SET ");
        boolean doSet = false;
        for (DBColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (primaryKey != null && primaryKey.getColumn() == column) {
                continue;
            }
            Object value = valueStandardization(record.getValue(column.getName()));
            builder.append(DBUtil.wrap(column.getName(), DBDialect.CRATEDB))
                    .append(" = ")
                    .append(literal(value))
                    .append(", ");
            doSet = true;
        }
        if (doSet) {
            builder.delete(builder.length() - 2, builder.length());
        }
        builder.append(" WHERE ");
        if (primaryKey == null) {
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
                builder.append(DBUtil.wrap(column.getName(), DBDialect.CRATEDB))
                        .append(value == null ? " IS NULL" : " = " + literal(value));
            }
        } else {
            Object value = valueStandardization(primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.CRATEDB))
                    .append(value == null ? " IS NULL" : " = " + literal(value));
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 转换为删除 SQL
     *
     * @param columns 字段列表
     * @param record  记录
     * @return 删除 SQL
     */
    public static String toDeleteSql(DBColumns<DBColumn> columns, CrateDBRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        CrateDBRecordPrimaryKey primaryKey = CrateDBRecordPrimaryKeyUtil.init(columns, record);
        StringBuilder builder = new StringBuilder("DELETE FROM ")
                .append(DBUtil.wrap(columns.tableName(), DBDialect.CRATEDB))
                .append(" WHERE ");
        if (primaryKey != null) {
            Object value = valueStandardization(primaryKey.getData());
            builder.append(DBUtil.wrap(primaryKey.getColumnName(), DBDialect.CRATEDB))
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
                builder.append(DBUtil.wrap(column.getName(), DBDialect.CRATEDB))
                        .append(value == null ? " IS NULL" : " = " + literal(value));
            }
        }
        builder.append(";");
        return builder.toString();
    }

    /**
     * 主键推导工具（避免与本类循环依赖单独收纳）。
     */
    private static final class CrateDBRecordPrimaryKeyUtil {

        /**
         * 推导主键
         *
         * @param columns 字段列表
         * @param record  记录
         * @return 主键
         */
        private static CrateDBRecordPrimaryKey init(DBColumns<DBColumn> columns, CrateDBRecord record) {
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
            CrateDBRecordPrimaryKey key = new CrateDBRecordPrimaryKey();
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
