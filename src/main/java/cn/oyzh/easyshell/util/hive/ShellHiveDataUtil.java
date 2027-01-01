package cn.oyzh.easyshell.util.hive;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

/**
 * Hive 数据值规整与 DML 生成工具。
 * <p>
 * Hive 的字面量语法与常见数据库差异较大：字符串使用反斜杠转义（相邻单引号会被当作拼接而非转义），
 * 日期/时间戳使用 {@code DATE '..'} / {@code TIMESTAMP '..'}，二进制使用 {@code unhex('..')}，
 * 小数使用 {@code CAST('..' AS DECIMAL(p,s))}，复杂类型使用 {@code array(..)} / {@code map(..)} /
 * {@code named_struct(..)}。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellHiveDataUtil {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter TIMESTAMP_SECONDS_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final DateTimeFormatter TIMESTAMP_MILLIS_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private ShellHiveDataUtil() {
    }

    /**
     * 值规整化，处理 JDBC 返回的 LOB、XML 等扩展类型。
     *
     * @param value 值
     * @return 规整后的值
     */
    public static Object valueStandardization(Object value) {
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
        if (value instanceof Array || value instanceof Struct || value instanceof Ref || value instanceof RowId) {
            return value.toString();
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
            return "0x" + HexFormat.of().withUpperCase().formatHex(bytes);
        }
        return String.valueOf(value);
    }

    /**
     * 生成按字段类型的 SQL 字面量
     *
     * @param value  值
     * @param column 列
     * @return SQL 字面量
     */
    public static String literal(Object value, DBColumn column) {
        value = valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        String fullType = column instanceof HiveColumn hiveColumn
                ? hiveColumn.getFullType() : null;
        if (StringUtil.isBlank(fullType)) {
            fullType = column == null ? null : column.getType();
        }
        String base = column == null ? "" : ShellHiveColumnUtil.normalizeType(column.getType());
        if (StringUtil.isNotBlank(base) && !"STRING".equals(base) && !"VARCHAR".equals(base)
                && !"CHAR".equals(base) && value instanceof CharSequence text && StringUtil.isBlank(text.toString())) {
            return "NULL";
        }
        switch (base) {
            case "ARRAY":
                return arrayLiteral(String.valueOf(value), fullType);
            case "MAP":
                return mapLiteral(String.valueOf(value), fullType);
            case "STRUCT":
                return structLiteral(String.valueOf(value), fullType);
            case "UNIONTYPE":
                throw new ShellException("UNIONTYPE values are not supported by Hive JDBC");
            case "BOOLEAN":
                return booleanLiteral(value);
            case "TINYINT":
            case "SMALLINT":
            case "INT":
            case "BIGINT":
            case "FLOAT":
            case "DOUBLE":
                return numberLiteral(value, base);
            case "DECIMAL":
                return decimalLiteral(value, column);
            case "DATE":
                return dateLiteral(value);
            case "TIMESTAMP":
                return timestampLiteral(value);
            case "BINARY":
                return binaryLiteral(value);
            default:
                return stringLiteral(value);
        }
    }

    /**
     * 是否为空值的复杂类型字段。
     * <p>
     * Hive 4 的 {@code INSERT ... VALUES} 不接受 ARRAY/MAP/STRUCT 列显式写入 {@code NULL}
     * （会报 {@code Expected N columns ... select produces 1 columns}），因此生成插入语句时
     * 应省略这类列，让 Hive 按默认 NULL 填充。
     *
     * @param value  原始值
     * @param column 字段
     * @return 结果
     */
    public static boolean isNullComplexValue(Object value, DBColumn column) {
        Object standardized = valueStandardization(value);
        boolean empty = standardized == null
                || standardized instanceof CharSequence text && StringUtil.isBlank(text.toString());
        return empty && column != null
                && ShellHiveColumnUtil.isComplexType(column.getType());
    }

    /**
     * 生成带类型的复杂列 NULL 表达式（用于必须显式写入 NULL 复杂列的 SELECT 插入）。
     *
     * @param column 字段
     * @return SQL 表达式
     */
    public static String nullComplexSelectExpression(DBColumn column) {
        return "CAST(NULL AS " + ShellHiveColumnUtil.toDdlType(column) + ")";
    }

    /**
     * 生成仅写入复杂列 NULL 的 INSERT ... SELECT 语句（表只有复杂列且值全为空时使用）。
     *
     * @param qualifiedTable  完整表名
     * @param column          字段
     * @param partitionClause 分区子句，可为空
     * @return INSERT SQL
     */
    public static String nullComplexSelectInsert(String qualifiedTable, DBColumn column, String partitionClause) {
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualifiedTable);
        if (StringUtil.isNotBlank(partitionClause)) {
            sql.append(' ').append(partitionClause);
        }
        sql.append(" (").append(ShellHiveHelper.quote(column.getName())).append(") SELECT ")
                .append(nullComplexSelectExpression(column))
                .append(" FROM (SELECT 1) t");
        return sql.toString();
    }

    /**
     * 生成 SQL 字面量（不依赖字段类型）
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String literal(Object value) {
        value = valueStandardization(value);
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Boolean bool) {
            return bool ? "TRUE" : "FALSE";
        }
        if (value instanceof Number) {
            return String.valueOf(value);
        }
        if (value instanceof Timestamp timestamp) {
            return timestampLiteral(timestamp);
        }
        if (value instanceof Date date) {
            return dateLiteral(date);
        }
        if (value instanceof LocalDateTime dateTime) {
            return timestampLiteral(dateTime);
        }
        if (value instanceof Instant instant) {
            return timestampLiteral(instant);
        }
        if (value instanceof byte[] bytes) {
            return binaryLiteral(bytes);
        }
        return stringLiteral(value);
    }

    /**
     * 字符串字面量（反斜杠转义）
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String stringLiteral(Object value) {
        return ShellHiveHelper.stringLiteral(value == null ? null : String.valueOf(value));
    }

    private static String booleanLiteral(Object value) {
        if (value instanceof Boolean bool) {
            return bool ? "TRUE" : "FALSE";
        }
        if (value instanceof Number number) {
            return number.intValue() != 0 ? "TRUE" : "FALSE";
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return "NULL";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if ("true".equals(lower) || "t".equals(lower) || "1".equals(lower) || "yes".equals(lower) || "y".equals(lower)) {
            return "TRUE";
        }
        if ("false".equals(lower) || "f".equals(lower) || "0".equals(lower) || "no".equals(lower) || "n".equals(lower)) {
            return "FALSE";
        }
        throw new ShellException("Invalid boolean value: " + text);
    }

    private static String numberLiteral(Object value, String base) {
        if (value instanceof Number number) {
            return number instanceof BigDecimal decimal ? decimal.toPlainString() : String.valueOf(number);
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return "NULL";
        }
        try {
            if ("TINYINT".equals(base) || "SMALLINT".equals(base) || "INT".equals(base) || "BIGINT".equals(base)) {
                new BigDecimal(text).toBigIntegerExact();
            } else {
                new BigDecimal(text);
            }
            return text;
        } catch (Exception ex) {
            throw new ShellException("Invalid numeric value: " + text);
        }
    }

    private static String decimalLiteral(Object value, DBColumn column) {
        String text;
        if (value instanceof BigDecimal decimal) {
            text = decimal.toPlainString();
        } else if (value instanceof Number number) {
            text = new BigDecimal(number.toString()).toPlainString();
        } else {
            text = String.valueOf(value).trim();
            if (text.isEmpty()) {
                return "NULL";
            }
            try {
                new BigDecimal(text);
            } catch (Exception ex) {
                throw new ShellException("Invalid decimal value: " + text);
            }
        }
        return "CAST(" + stringLiteral(text) + " AS " + decimalType(column) + ")";
    }

    private static String decimalType(DBColumn column) {
        if (column == null) {
            return "DECIMAL";
        }
        Integer size = column.getSize();
        Integer digits = column.getDigits();
        if (size != null && digits != null) {
            return "DECIMAL(" + size + "," + digits + ")";
        }
        if (size != null) {
            return "DECIMAL(" + size + ",0)";
        }
        return "DECIMAL";
    }

    private static String dateLiteral(Object value) {
        String text;
        if (value instanceof Date date) {
            text = date.toLocalDate().format(DATE_FORMATTER);
        } else if (value instanceof LocalDate localDate) {
            text = localDate.format(DATE_FORMATTER);
        } else if (value instanceof java.util.Date date) {
            text = new Date(date.getTime()).toLocalDate().format(DATE_FORMATTER);
        } else if (value instanceof LocalDateTime dateTime) {
            text = dateTime.toLocalDate().format(DATE_FORMATTER);
        } else {
            text = String.valueOf(value).trim();
            if (text.length() > 10 && text.charAt(10) == ' ') {
                text = text.substring(0, 10);
            }
        }
        return "DATE '" + ShellHiveHelper.escapeLiteral(text) + "'";
    }

    private static String timestampLiteral(Object value) {
        LocalDateTime dateTime;
        if (value instanceof Timestamp timestamp) {
            dateTime = timestamp.toLocalDateTime();
        } else if (value instanceof LocalDateTime localDateTime) {
            dateTime = localDateTime;
        } else if (value instanceof Instant instant) {
            dateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
        } else if (value instanceof java.util.Date date) {
            dateTime = new Timestamp(date.getTime()).toLocalDateTime();
        } else {
            String text = String.valueOf(value).trim().replace('T', ' ');
            return "TIMESTAMP '" + ShellHiveHelper.escapeLiteral(text) + "'";
        }
        String formatted = dateTime.getNano() == 0
                ? dateTime.format(TIMESTAMP_SECONDS_FORMATTER)
                : dateTime.format(TIMESTAMP_MILLIS_FORMATTER);
        return "TIMESTAMP '" + ShellHiveHelper.escapeLiteral(formatted) + "'";
    }

    private static String binaryLiteral(Object value) {
        byte[] bytes;
        if (value instanceof byte[] data) {
            bytes = data;
        } else {
            String text = String.valueOf(value).trim();
            if (text.startsWith("0x") || text.startsWith("0X")) {
                text = text.substring(2);
            }
            if (isHex(text) && text.length() % 2 == 0) {
                bytes = HexFormat.of().parseHex(text);
            } else {
                bytes = text.getBytes(StandardCharsets.UTF_8);
            }
        }
        return "unhex(" + stringLiteral(HexFormat.of().withUpperCase().formatHex(bytes)) + ")";
    }

    private static boolean isHex(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            boolean hex = (ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'f') || (ch >= 'A' && ch <= 'F');
            if (!hex) {
                return false;
            }
        }
        return true;
    }

    private static String arrayLiteral(String text, String fullType) {
        String body = stripWrapper(text, '[', ']');
        if (StringUtil.isBlank(body)) {
            return emptyComplexLiteral("array", fullType);
        }
        String elementType = typeArgument(fullType);
        List<String> tokens = splitTopLevel(body, ',');
        StringBuilder sql = new StringBuilder("array(");
        for (String token : tokens) {
            sql.append(literalToken(token, elementType)).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length());
        return sql.append(")").toString();
    }

    private static String mapLiteral(String text, String fullType) {
        String body = stripWrapper(text, '{', '}');
        if (StringUtil.isBlank(body)) {
            return emptyComplexLiteral("map", fullType);
        }
        String args = typeArgument(fullType);
        String keyType = null;
        String valueType = null;
        if (args != null) {
            List<String> types = splitTopLevel(args, ',');
            if (types.size() == 2) {
                keyType = types.get(0).trim();
                valueType = types.get(1).trim();
            }
        }
        List<String> entries = splitTopLevel(body, ',');
        StringBuilder sql = new StringBuilder("map(");
        for (String entry : entries) {
            int split = indexOfTopLevel(entry, ':');
            if (split < 0) {
                throw new ShellException("Invalid map value: " + text);
            }
            String key = entry.substring(0, split);
            String value = entry.substring(split + 1);
            sql.append(literalToken(key, keyType)).append(", ")
                    .append(literalToken(value, valueType)).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length());
        return sql.append(")").toString();
    }

    private static String structLiteral(String text, String fullType) {
        String body = stripWrapper(text, '{', '}');
        if (StringUtil.isBlank(body)) {
            throw new ShellException("Empty struct value is not supported");
        }
        String args = typeArgument(fullType);
        String[] fieldNames = null;
        String[] fieldTypes = null;
        if (args != null) {
            List<String> fields = splitTopLevel(args, ',');
            fieldNames = new String[fields.size()];
            fieldTypes = new String[fields.size()];
            for (int i = 0; i < fields.size(); i++) {
                String field = fields.get(i).trim();
                int split = indexOfTopLevel(field, ':');
                if (split > 0) {
                    fieldNames[i] = field.substring(0, split).trim();
                    fieldTypes[i] = field.substring(split + 1).trim();
                } else {
                    fieldNames[i] = field;
                    fieldTypes[i] = null;
                }
            }
        }
        List<String> entries = splitTopLevel(body, ',');
        StringBuilder sql = new StringBuilder("named_struct(");
        for (int i = 0; i < entries.size(); i++) {
            String entry = entries.get(i);
            int split = indexOfTopLevel(entry, ':');
            if (split < 0) {
                throw new ShellException("Invalid struct value: " + text);
            }
            String name = unquote(entry.substring(0, split).trim());
            String value = entry.substring(split + 1);
            String fieldType = null;
            if (fieldTypes != null) {
                if (i < fieldTypes.length) {
                    fieldType = fieldTypes[i];
                }
                for (int j = 0; j < fieldNames.length; j++) {
                    if (name.equalsIgnoreCase(fieldNames[j])) {
                        fieldType = fieldTypes[j];
                        break;
                    }
                }
            }
            sql.append(stringLiteral(name)).append(", ")
                    .append(literalToken(value, fieldType)).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length());
        return sql.append(")").toString();
    }

    private static String literalToken(String token, String type) {
        String text = token == null ? "" : token.trim();
        if ("null".equalsIgnoreCase(text) || text.isEmpty()) {
            return "NULL";
        }
        String base = StringUtil.isBlank(type) ? null : ShellHiveColumnUtil.normalizeType(type);
        if (base != null && ShellHiveColumnUtil.isComplexType(base)) {
            if (text.startsWith("[") && "ARRAY".equals(base)) {
                return arrayLiteral(text, type);
            }
            if (text.startsWith("{") && "MAP".equals(base)) {
                return mapLiteral(text, type);
            }
            if (text.startsWith("{") && "STRUCT".equals(base)) {
                return structLiteral(text, type);
            }
        }
        if (base != null && ShellHiveColumnUtil.isTextType(base)) {
            return stringLiteral(unquote(text));
        }
        if (text.startsWith("\"") || text.startsWith("'")) {
            return stringLiteral(unquote(text));
        }
        if ("true".equalsIgnoreCase(text)) {
            return "TRUE";
        }
        if ("false".equalsIgnoreCase(text)) {
            return "FALSE";
        }
        if (base != null && "DATE".equals(base)) {
            return dateLiteral(unquote(text));
        }
        if (base != null && "TIMESTAMP".equals(base)) {
            return timestampLiteral(unquote(text));
        }
        if (base != null && "BINARY".equals(base)) {
            return binaryLiteral(unquote(text));
        }
        if (base != null && "DECIMAL".equals(base)) {
            String value = unquote(text);
            return "CAST(" + stringLiteral(value) + " AS " + normalizeDecimalType(type) + ")";
        }
        if (base != null && ("TINYINT".equals(base) || "SMALLINT".equals(base) || "INT".equals(base)
                || "BIGINT".equals(base))) {
            return numberLiteral(unquote(text), base);
        }
        if (base != null && ("FLOAT".equals(base) || "DOUBLE".equals(base))) {
            return "CAST(" + numberLiteral(unquote(text), base) + " AS " + base + ")";
        }
        return stringLiteral(unquote(text));
    }

    private static String emptyComplexLiteral(String function, String fullType) {
        String resolved = ShellHiveColumnUtil.resolveFullType(fullType);
        if (StringUtil.isBlank(resolved)) {
            return function + "()";
        }
        return "CAST(" + function + "() AS " + resolved + ")";
    }

    private static String normalizeDecimalType(String type) {
        String normalized = ShellHiveColumnUtil.resolveFullType(type);
        return StringUtil.isBlank(normalized) ? "DECIMAL" : normalized;
    }

    /**
     * 去掉外层括号（[ ] 或 { }）
     */
    private static String stripWrapper(String text, char left, char right) {
        String value = text == null ? "" : text.trim();
        if (value.length() >= 2 && value.charAt(0) == left && value.charAt(value.length() - 1) == right) {
            return value.substring(1, value.length() - 1).trim();
        }
        return value;
    }

    /**
     * 提取复杂类型尖括号内参数
     */
    private static String typeArgument(String fullType) {
        if (StringUtil.isBlank(fullType)) {
            return null;
        }
        int open = fullType.indexOf('<');
        int close = fullType.lastIndexOf('>');
        if (open < 0 || close <= open) {
            return null;
        }
        return fullType.substring(open + 1, close).trim();
    }

    /**
     * 去掉 token 两侧引号并还原转义
     */
    private static String unquote(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                String inner = value.substring(1, value.length() - 1);
                StringBuilder result = new StringBuilder(inner.length());
                for (int i = 0; i < inner.length(); i++) {
                    char ch = inner.charAt(i);
                    if (ch == '\\' && i + 1 < inner.length()) {
                        char next = inner.charAt(++i);
                        switch (next) {
                            case 'n' -> result.append('\n');
                            case 'r' -> result.append('\r');
                            case 't' -> result.append('\t');
                            case '\\' -> result.append('\\');
                            case '"' -> result.append('"');
                            case '\'' -> result.append('\'');
                            default -> result.append(next);
                        }
                    } else {
                        result.append(ch);
                    }
                }
                return result.toString();
            }
        }
        return value;
    }

    /**
     * 按顶层分隔符拆分文本（忽略括号/引号内的分隔符）
     */
    private static List<String> splitTopLevel(String text, char delimiter) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quote != 0) {
                current.append(ch);
                if (ch == '\\' && i + 1 < text.length()) {
                    current.append(text.charAt(++i));
                } else if (ch == quote) {
                    quote = 0;
                }
                continue;
            }
            if (ch == '"' || ch == '\'') {
                quote = ch;
                current.append(ch);
            } else if (ch == '[' || ch == '{' || ch == '(' || ch == '<') {
                depth++;
                current.append(ch);
            } else if (ch == ']' || ch == '}' || ch == ')' || ch == '>') {
                depth--;
                current.append(ch);
            } else if (ch == delimiter && depth == 0) {
                parts.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        parts.add(current.toString().trim());
        return parts;
    }

    /**
     * 查找顶层指定字符位置
     */
    private static int indexOfTopLevel(String text, char target) {
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quote != 0) {
                if (ch == '\\' && i + 1 < text.length()) {
                    i++;
                } else if (ch == quote) {
                    quote = 0;
                }
                continue;
            }
            if (ch == '"' || ch == '\'') {
                quote = ch;
            } else if (ch == '[' || ch == '{' || ch == '(' || ch == '<') {
                depth++;
            } else if (ch == ']' || ch == '}' || ch == ')' || ch == '>') {
                depth--;
            } else if (ch == target && depth == 0) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 转换为插入 SQL
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 是否包含字段名
     * @return 插入 SQL
     */
    public static String toInsertSql(DBColumns<DBColumn> columns, HiveRecord record, boolean includeFields) {
        if (columns == null || record == null) {
            return null;
        }
        String tableName = columns.tableName();
        List<DBColumn> columnList = new ArrayList<>();
        List<DBColumn> nullComplexColumns = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            if (isNullComplexValue(record.getValue(column.getName()), column)) {
                nullComplexColumns.add(column);
                continue;
            }
            columnList.add(column);
        }
        String qualifiedTable = DBUtil.wrap(tableName, DBDialect.HIVE);
        if (columnList.isEmpty()) {
            if (!nullComplexColumns.isEmpty()) {
                StringBuilder insert = new StringBuilder("INSERT INTO ").append(qualifiedTable);
                if (includeFields) {
                    DBColumn first = nullComplexColumns.getFirst();
                    insert.append(" (").append(DBUtil.wrap(first.getName(), DBDialect.HIVE)).append(')').append(" SELECT ")
                            .append(nullComplexSelectExpression(first));
                } else {
                    insert.append(" SELECT ");
                    for (int i = 0; i < nullComplexColumns.size(); i++) {
                        if (i > 0) {
                            insert.append(", ");
                        }
                        insert.append(nullComplexSelectExpression(nullComplexColumns.get(i)));
                    }
                }
                return insert.append(" FROM (SELECT 1) t;").toString();
            }
            StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualifiedTable);
            sql.append(" DEFAULT VALUES;");
            return sql.toString();
        }
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualifiedTable);
        if (includeFields) {
            sql.append(" (");
            for (DBColumn column : columnList) {
                sql.append(DBUtil.wrap(column.getName(), DBDialect.HIVE)).append(", ");
            }
            sql.delete(sql.length() - 2, sql.length());
            sql.append(")");
        }
        sql.append(" VALUES (");
        for (DBColumn column : columnList) {
            Object value = valueStandardization(record.getValue(column.getName()));
            sql.append(literal(value, column)).append(", ");
        }
        sql.delete(sql.length() - 2, sql.length());
        sql.append(");");
        return sql.toString();
    }
}
