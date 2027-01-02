package cn.oyzh.easyshell.util.trino;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Date;
import java.sql.Ref;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.sql.Struct;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Trino 数据值规整与 DML 生成工具。
 * <p>
 * Trino 使用标准 SQL 字面量语法：字符串单引号通过双写转义（反斜杠为普通字符），日期/时间分别为
 * {@code DATE '..'}、{@code TIME '..'}、{@code TIMESTAMP '..'}，二进制为 {@code X'..'}，
 * 小数为 {@code CAST('..' AS decimal(p,s))}，复杂类型为 {@code ARRAY[..]} / {@code MAP(ARRAY[..], ARRAY[..])} /
 * {@code CAST(ROW(..) AS row(..))}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellTrinoDataUtil {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private static final DateTimeFormatter TIME_MILLIS_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private static final DateTimeFormatter TIMESTAMP_SECONDS_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final DateTimeFormatter TIMESTAMP_MILLIS_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private static final DateTimeFormatter OFFSET_TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss xxx");

    private ShellTrinoDataUtil() {
    }

    /**
     * 值规整化，处理 JDBC 返回的 LOB、复杂类型等。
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
        if (value instanceof Object[] array) {
            return valueStandardization(Arrays.asList(array));
        }
        if (value instanceof Array array) {
            try {
                return valueStandardization(array.getArray());
            } catch (SQLException ex) {
                return array.toString();
            }
        }
        if (value instanceof Struct struct) {
            try {
                Object[] attributes = struct.getAttributes();
                return List.of(attributes == null ? new Object[0] : attributes);
            } catch (SQLException ex) {
                return struct.toString();
            }
        }
        if (value instanceof Ref || value instanceof RowId) {
            return value.toString();
        }
        return value;
    }

    /**
     * 格式化值用于表格展示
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
        if (value instanceof Map<?, ?> map) {
            StringBuilder builder = new StringBuilder("{");
            int index = 0;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (index++ > 0) {
                    builder.append(", ");
                }
                builder.append(entry.getKey()).append("=").append(entry.getValue());
            }
            return builder.append('}').toString();
        }
        if (value instanceof Collection<?> collection) {
            StringBuilder builder = new StringBuilder("[");
            int index = 0;
            for (Object item : collection) {
                if (index++ > 0) {
                    builder.append(", ");
                }
                builder.append(item == null ? "NULL" : formatValue(item, null));
            }
            return builder.append(']').toString();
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
        String fullType = column instanceof TrinoColumn trinoColumn ? trinoColumn.getFullType() : null;
        if (StringUtil.isBlank(fullType)) {
            fullType = column == null ? null : column.getType();
        }
        String base = column == null ? "" : ShellTrinoColumnUtil.normalizeType(column.getType());
        if (StringUtil.isNotBlank(base) && !ShellTrinoColumnUtil.isTextType(base)
                && value instanceof CharSequence text && StringUtil.isBlank(text.toString())) {
            return "NULL";
        }
        switch (base) {
            case "ARRAY":
                return arrayLiteral(value, fullType);
            case "MAP":
                return mapLiteral(value, fullType);
            case "ROW":
                return rowLiteral(value, fullType);
            case "BOOLEAN":
                return booleanLiteral(value);
            case "TINYINT":
            case "SMALLINT":
            case "INTEGER":
            case "BIGINT":
            case "REAL":
            case "DOUBLE":
                return numberLiteral(value, base);
            case "DECIMAL":
                return decimalLiteral(value, column);
            case "DATE":
                return dateLiteral(value);
            case "TIME":
                return timeLiteral(value);
            case "TIME WITH TIME ZONE":
                return timeWithZoneLiteral(value);
            case "TIMESTAMP":
                return timestampLiteral(value);
            case "TIMESTAMP WITH TIME ZONE":
                return timestampWithZoneLiteral(value);
            case "VARBINARY":
                return binaryLiteral(value);
            case "JSON":
                return "CAST(" + stringLiteral(value) + " AS json)";
            case "UUID":
                return "CAST(" + stringLiteral(value) + " AS uuid)";
            case "IPADDRESS":
                return "CAST(" + stringLiteral(value) + " AS ipaddress)";
            default:
                return stringLiteral(value);
        }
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
        if (value instanceof OffsetDateTime offsetDateTime) {
            return timestampWithZoneLiteral(offsetDateTime);
        }
        if (value instanceof Time time) {
            return timeLiteral(time);
        }
        if (value instanceof Date date) {
            return dateLiteral(date);
        }
        if (value instanceof LocalDateTime dateTime) {
            return timestampLiteral(dateTime);
        }
        if (value instanceof LocalTime localTime) {
            return timeLiteral(localTime);
        }
        if (value instanceof Instant instant) {
            return timestampWithZoneLiteral(instant);
        }
        if (value instanceof byte[] bytes) {
            return binaryLiteral(bytes);
        }
        if (value instanceof Map<?, ?> map) {
            return mapLiteral(map, null);
        }
        if (value instanceof Collection<?> collection) {
            return arrayLiteral(collection, null);
        }
        return stringLiteral(value);
    }

    /**
     * 字符串字面量（标准单引号双写转义）
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String stringLiteral(Object value) {
        return ShellTrinoHelper.stringLiteral(value == null ? null : String.valueOf(value));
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
            if ("TINYINT".equals(base) || "SMALLINT".equals(base)
                    || "INTEGER".equals(base) || "BIGINT".equals(base)) {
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
            return "decimal";
        }
        Integer size = column.getSize();
        Integer digits = column.getDigits();
        if (size != null && digits != null) {
            return "decimal(" + size + "," + digits + ")";
        }
        if (size != null) {
            return "decimal(" + size + ",0)";
        }
        return "decimal";
    }

    private static String dateLiteral(Object value) {
        String text;
        if (value instanceof Date date) {
            text = date.toLocalDate().format(DATE_FORMATTER);
        } else if (value instanceof LocalDate localDate) {
            text = localDate.format(DATE_FORMATTER);
        } else if (value instanceof LocalDateTime dateTime) {
            text = dateTime.toLocalDate().format(DATE_FORMATTER);
        } else if (value instanceof java.util.Date date) {
            text = new Date(date.getTime()).toLocalDate().format(DATE_FORMATTER);
        } else {
            text = String.valueOf(value).trim();
            if (text.length() > 10 && (text.charAt(10) == ' ' || text.charAt(10) == 'T')) {
                text = text.substring(0, 10);
            }
        }
        return "DATE '" + ShellTrinoHelper.escapeLiteral(text) + "'";
    }

    private static String timeLiteral(Object value) {
        String text;
        if (value instanceof Time time) {
            text = time.toLocalTime().format(TIME_FORMATTER);
        } else if (value instanceof LocalTime localTime) {
            text = localTime.getNano() > 0 ? localTime.format(TIME_MILLIS_FORMATTER) : localTime.format(TIME_FORMATTER);
        } else if (value instanceof LocalDateTime dateTime) {
            LocalTime localTime = dateTime.toLocalTime();
            text = localTime.getNano() > 0 ? localTime.format(TIME_MILLIS_FORMATTER) : localTime.format(TIME_FORMATTER);
        } else {
            text = stripTimeZone(String.valueOf(value).trim());
        }
        return "TIME '" + ShellTrinoHelper.escapeLiteral(text) + "'";
    }

    private static String timeWithZoneLiteral(Object value) {
        String text;
        if (value instanceof OffsetDateTime offsetDateTime) {
            text = offsetDateTime.format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS xxx"));
        } else {
            text = String.valueOf(value).trim();
        }
        if (!text.contains("+") && !text.contains("-") && !text.endsWith("Z")) {
            text = text + " +00:00";
        }
        return "CAST('" + ShellTrinoHelper.escapeLiteral(text) + "' AS time(3) with time zone)";
    }

    private static String stripTimeZone(String text) {
        int plus = text.lastIndexOf('+');
        if (plus > 0) {
            return text.substring(0, plus).trim();
        }
        if (text.endsWith("Z")) {
            return text.substring(0, text.length() - 1).trim();
        }
        int minus = text.lastIndexOf('-');
        if (minus > 0) {
            int firstDash = text.indexOf('-');
            boolean hasDatePrefix = firstDash > 0 && firstDash <= 4;
            // yyyy-MM-dd 中的 '-' 属于日期，仅当 '-' 位于时间之后（如 2026-01-02 03:04:05-08:00）才视为时区
            if ((hasDatePrefix && minus > 10) || (!hasDatePrefix && text.indexOf(':') > 0)) {
                return text.substring(0, minus).trim();
            }
        }
        return text;
    }

    private static String timestampLiteral(Object value) {
        LocalDateTime dateTime;
        if (value instanceof Timestamp timestamp) {
            dateTime = timestamp.toLocalDateTime();
        } else if (value instanceof LocalDateTime localDateTime) {
            dateTime = localDateTime;
        } else if (value instanceof Instant instant) {
            dateTime = LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
        } else if (value instanceof OffsetDateTime offsetDateTime) {
            dateTime = offsetDateTime.toLocalDateTime();
        } else if (value instanceof java.util.Date date) {
            dateTime = new Timestamp(date.getTime()).toLocalDateTime();
        } else {
            String text = String.valueOf(value).trim();
            text = stripTimeZone(text.replace('T', ' '));
            return "TIMESTAMP '" + ShellTrinoHelper.escapeLiteral(text) + "'";
        }
        String text = dateTime.getNano() > 0 ? dateTime.format(TIMESTAMP_MILLIS_FORMATTER) : dateTime.format(TIMESTAMP_SECONDS_FORMATTER);
        return "TIMESTAMP '" + ShellTrinoHelper.escapeLiteral(text) + "'";
    }

    private static String timestampWithZoneLiteral(Object value) {
        String text;
        if (value instanceof OffsetDateTime offsetDateTime) {
            text = offsetDateTime.format(OFFSET_TIMESTAMP_FORMATTER);
        } else if (value instanceof Instant instant) {
            text = instant.atZone(ZoneId.systemDefault()).format(OFFSET_TIMESTAMP_FORMATTER);
        } else if (value instanceof Timestamp timestamp) {
            text = timestamp.toInstant().atZone(ZoneId.systemDefault()).format(OFFSET_TIMESTAMP_FORMATTER);
        } else {
            text = String.valueOf(value).trim().replace('T', ' ');
        }
        return "CAST('" + ShellTrinoHelper.escapeLiteral(text) + "' AS timestamp(3) with time zone)";
    }

    private static String binaryLiteral(Object value) {
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().withUpperCase().formatHex(bytes) + "'";
        }
        String text = String.valueOf(value).trim();
        if (text.startsWith("0x") || text.startsWith("0X")) {
            text = text.substring(2);
        } else if (text.startsWith("X'") || text.startsWith("x'")) {
            text = text.substring(2, Math.max(2, text.length() - 1));
        }
        text = text.replaceAll("\\s+", "");
        if (!text.matches("(?i)[0-9a-f]*")) {
            throw new ShellException("Invalid binary value: " + value);
        }
        if ((text.length() & 1) == 1) {
            text = "0" + text;
        }
        return "X'" + text.toUpperCase(Locale.ROOT) + "'";
    }

    private static List<String> splitTopLevel(String text, char separator) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        char quote = 0;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quote != 0) {
                current.append(ch);
                if (ch == quote) {
                    if (i + 1 < text.length() && text.charAt(i + 1) == quote) {
                        current.append(text.charAt(++i));
                    } else {
                        quote = 0;
                    }
                } else if (ch == '\\' && quote == '\'' && i + 1 < text.length()) {
                    current.append(text.charAt(++i));
                }
                continue;
            }
            if (ch == '\'' || ch == '"') {
                quote = ch;
                current.append(ch);
            } else if (ch == '[' || ch == '{' || ch == '(' || ch == '<') {
                depth++;
                current.append(ch);
            } else if (ch == ']' || ch == '}' || ch == ')' || ch == '>') {
                depth--;
                current.append(ch);
            } else if (ch == separator && depth == 0) {
                result.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            result.add(tail);
        }
        return result;
    }

    private static String unquoteText(String text) {
        String value = text.trim();
        if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) {
            return value.substring(1, value.length() - 1).replace("''", "'");
        }
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value;
    }

    private static String innerType(String fullType, int argIndex) {
        if (StringUtil.isBlank(fullType)) {
            return null;
        }
        int open = fullType.indexOf('(');
        int close = fullType.lastIndexOf(')');
        if (open < 0 || close <= open) {
            open = fullType.indexOf('<');
            close = fullType.lastIndexOf('>');
        }
        if (open < 0 || close <= open) {
            return null;
        }
        String inner = fullType.substring(open + 1, close).trim();
        List<String> parts = splitTopLevel(inner, ',');
        if (argIndex >= 0 && argIndex < parts.size()) {
            return parts.get(argIndex).trim();
        }
        return parts.isEmpty() ? null : parts.getFirst().trim();
    }

    private static String elementLiteral(String text, String elementType, Object rawValue) {
        String trimmed = text.trim();
        if (trimmed.isEmpty() || "NULL".equalsIgnoreCase(trimmed) || "null".equals(trimmed)) {
            return "NULL";
        }
        String base = elementType == null ? "" : ShellTrinoColumnUtil.normalizeType(elementType);
        if (StringUtil.isNotBlank(base)) {
            switch (base) {
                case "ARRAY":
                    return arrayLiteral(rawValue != null ? rawValue : trimmed, elementType);
                case "MAP":
                    return mapLiteral(rawValue != null ? rawValue : trimmed, elementType);
                case "ROW":
                    return rowLiteral(rawValue != null ? rawValue : trimmed, elementType);
                case "BOOLEAN":
                    return booleanLiteral(trimmed);
                case "TINYINT":
                case "SMALLINT":
                case "INTEGER":
                case "BIGINT":
                case "REAL":
                case "DOUBLE":
                    return numberLiteral(trimmed, base);
                case "DECIMAL":
                    return "CAST('" + ShellTrinoHelper.escapeLiteral(trimmed) + "' AS " + elementType + ")";
                case "DATE":
                    return dateLiteral(trimmed);
                case "TIME":
                    return timeLiteral(trimmed);
                case "TIMESTAMP":
                    return timestampLiteral(trimmed);
                case "VARBINARY":
                    return binaryLiteral(trimmed);
                case "JSON":
                    return "CAST(" + stringLiteral(unquoteText(trimmed)) + " AS json)";
                default:
                    return stringLiteral(unquoteText(trimmed));
            }
        }
        if (rawValue instanceof Boolean bool) {
            return bool ? "TRUE" : "FALSE";
        }
        if (rawValue instanceof Number) {
            return String.valueOf(rawValue);
        }
        if (rawValue instanceof String) {
            return stringLiteral(unquoteText(trimmed));
        }
        if (trimmed.matches("-?\\d+(\\.\\d+)?")) {
            return trimmed;
        }
        if ("true".equalsIgnoreCase(trimmed) || "false".equalsIgnoreCase(trimmed)) {
            return trimmed.toUpperCase(Locale.ROOT);
        }
        if (trimmed.startsWith("'") && trimmed.endsWith("'")) {
            return trimmed;
        }
        return stringLiteral(trimmed);
    }

    private static String arrayLiteral(Object value, String fullType) {
        value = valueStandardization(value);
        String elementType = innerType(fullType, 0);
        List<String> items = new ArrayList<>();
        if (value instanceof Collection<?> collection) {
            for (Object item : collection) {
                Object standardized = valueStandardization(item);
                if (standardized == null) {
                    items.add("NULL");
                } else {
                    String text = formatValue(standardized, null);
                    items.add(elementLiteral(text, elementType, standardized));
                }
            }
        } else {
            String text = String.valueOf(value).trim();
            if (text.startsWith("[") && text.endsWith("]")) {
                text = text.substring(1, text.length() - 1).trim();
            }
            if (!text.isEmpty()) {
                for (String part : splitTopLevel(text, ',')) {
                    items.add(elementLiteral(part, elementType, null));
                }
            }
        }
        if (items.isEmpty()) {
            String type = StringUtil.isBlank(elementType) ? "varchar" : elementType.trim();
            return "CAST(ARRAY[] AS array(" + type + "))";
        }
        return "ARRAY[" + String.join(", ", items) + "]";
    }

    private static String mapLiteral(Object value, String fullType) {
        value = valueStandardization(value);
        String keyType = innerType(fullType, 0);
        String valueType = innerType(fullType, 1);
        List<String> keys = new ArrayList<>();
        List<String> values = new ArrayList<>();
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                Object key = valueStandardization(entry.getKey());
                Object val = valueStandardization(entry.getValue());
                keys.add(key == null ? "NULL" : elementLiteral(formatValue(key, null), keyType, key));
                values.add(val == null ? "NULL" : elementLiteral(formatValue(val, null), valueType, val));
            }
        } else {
            String text = String.valueOf(value).trim();
            if (text.startsWith("{") && text.endsWith("}")) {
                text = text.substring(1, text.length() - 1).trim();
            }
            if (!text.isEmpty()) {
                for (String part : splitTopLevel(text, ',')) {
                    String[] pair = splitMapEntry(part);
                    keys.add(elementLiteral(pair[0], keyType, null));
                    values.add(elementLiteral(pair[1], valueType, null));
                }
            }
        }
        if (keys.isEmpty()) {
            String kt = StringUtil.isBlank(keyType) ? "varchar" : keyType.trim();
            String vt = StringUtil.isBlank(valueType) ? "varchar" : valueType.trim();
            return "CAST(MAP(ARRAY[], ARRAY[]) AS map(" + kt + ", " + vt + "))";
        }
        return "MAP(ARRAY[" + String.join(", ", keys) + "], ARRAY[" + String.join(", ", values) + "])";
    }

    private static String[] splitMapEntry(String part) {
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < part.length(); i++) {
            char ch = part.charAt(i);
            if (quote != 0) {
                if (ch == quote) {
                    quote = 0;
                }
            } else if (ch == '\'' || ch == '"') {
                quote = ch;
            } else if (ch == '(' || ch == '[' || ch == '{' || ch == '<') {
                depth++;
            } else if (ch == ')' || ch == ']' || ch == '}' || ch == '>') {
                depth--;
            } else if (ch == '=' && depth == 0) {
                return new String[]{part.substring(0, i).trim(), part.substring(i + 1).trim()};
            } else if (ch == ':' && depth == 0) {
                return new String[]{part.substring(0, i).trim(), part.substring(i + 1).trim()};
            }
        }
        return new String[]{part.trim(), "NULL"};
    }

    private static String rowLiteral(Object value, String fullType) {
        value = valueStandardization(value);
        List<String> fieldTypes = new ArrayList<>();
        if (StringUtil.isNotBlank(fullType)) {
            String inner = innerType(fullType, -1);
            if (StringUtil.isNotBlank(inner)) {
                for (String field : splitTopLevel(inner, ',')) {
                    String[] parts = field.trim().split("\\s+", 2);
                    if (parts.length == 2) {
                        String fieldName = parts[0].replace("\"", "").trim();
                        String fieldType = parts[1].trim();
                        fieldTypes.add(fieldType);
                    } else {
                        fieldTypes.add(field);
                    }
                }
            }
        }
        List<String> items = new ArrayList<>();
        List<?> values = null;
        if (value instanceof Collection<?> collection) {
            values = new ArrayList<>(collection);
        } else if (value instanceof Object[] array) {
            values = List.of(array);
        } else {
            String text = String.valueOf(value).trim();
            if (text.startsWith("(") && text.endsWith(")")) {
                text = text.substring(1, text.length() - 1).trim();
            }
            if (!text.isEmpty()) {
                values = splitTopLevel(text, ',');
            }
        }
        if (values != null) {
            for (int i = 0; i < values.size(); i++) {
                Object item = valueStandardization(values.get(i));
                String fieldType = i < fieldTypes.size() ? fieldTypes.get(i) : null;
                if (item == null) {
                    items.add("NULL");
                } else {
                    items.add(elementLiteral(formatValue(item, null), fieldType, item));
                }
            }
        }
        if (items.isEmpty()) {
            return "CAST(NULL AS " + (StringUtil.isBlank(fullType) ? "row(value varchar)" : fullType) + ")";
        }
        String rowSql = "ROW(" + String.join(", ", items) + ")";
        if (StringUtil.isNotBlank(fullType) && ShellTrinoColumnUtil.normalizeType(fullType).equals("ROW")) {
            return "CAST(" + rowSql + " AS " + fullType + ")";
        }
        return rowSql;
    }

    /**
     * 转换为插入 SQL
     *
     * @param columns       字段列表
     * @param record        记录
     * @param includeFields 是否包含字段名
     * @return 插入 SQL
     */
    public static String toInsertSql(DBColumns<DBColumn> columns, TrinoRecord record, boolean includeFields) {
        if (columns == null || record == null) {
            return null;
        }
        String tableName = columns.tableName();
        List<DBColumn> columnList = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column.isGenerated()) {
                continue;
            }
            columnList.add(column);
        }
        String qualifiedTable = DBUtil.wrap(tableName, DBDialect.TRINO);
        StringBuilder sql = new StringBuilder("INSERT INTO ").append(qualifiedTable);
        if (includeFields) {
            sql.append(" (");
            for (DBColumn column : columnList) {
                sql.append(DBUtil.wrap(column.getName(), DBDialect.TRINO)).append(", ");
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
