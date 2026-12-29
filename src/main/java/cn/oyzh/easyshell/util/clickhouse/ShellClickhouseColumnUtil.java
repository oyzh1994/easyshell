package cn.oyzh.easyshell.util.clickhouse;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnField;
import cn.oyzh.fx.db.column.DBColumnFieldManager;

import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ClickHouse 字段类型工具。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ShellClickhouseColumnUtil {

    private static final Pattern SIZE_PATTERN = Pattern.compile("\\(\\s*(\\d+)");

    /**
     * ClickHouse 内置类型的大小写规范映射
     */
    private static final Map<String, String> CANONICAL_TYPES = Map.ofEntries(
            Map.entry("string", "String"),
            Map.entry("varchar", "String"),
            Map.entry("fixedstring", "FixedString"),
            Map.entry("uuid", "UUID"),
            Map.entry("int8", "Int8"),
            Map.entry("int16", "Int16"),
            Map.entry("int32", "Int32"),
            Map.entry("int64", "Int64"),
            Map.entry("int128", "Int128"),
            Map.entry("int256", "Int256"),
            Map.entry("uint8", "UInt8"),
            Map.entry("uint16", "UInt16"),
            Map.entry("uint32", "UInt32"),
            Map.entry("uint64", "UInt64"),
            Map.entry("uint128", "UInt128"),
            Map.entry("uint256", "UInt256"),
            Map.entry("float32", "Float32"),
            Map.entry("float", "Float32"),
            Map.entry("float64", "Float64"),
            Map.entry("double", "Float64"),
            Map.entry("decimal", "Decimal"),
            Map.entry("decimal32", "Decimal32"),
            Map.entry("decimal64", "Decimal64"),
            Map.entry("decimal128", "Decimal128"),
            Map.entry("decimal256", "Decimal256"),
            Map.entry("bool", "Bool"),
            Map.entry("boolean", "Bool"),
            Map.entry("date", "Date"),
            Map.entry("date32", "Date32"),
            Map.entry("datetime", "DateTime"),
            Map.entry("timestamp", "DateTime"),
            Map.entry("datetime64", "DateTime64"),
            Map.entry("array", "Array"),
            Map.entry("map", "Map"),
            Map.entry("tuple", "Tuple"),
            Map.entry("nested", "Nested"),
            Map.entry("nullable", "Nullable"),
            Map.entry("lowcardinality", "LowCardinality"),
            Map.entry("enum8", "Enum8"),
            Map.entry("enum16", "Enum16"),
            Map.entry("simpleaggregatefunction", "SimpleAggregateFunction"),
            Map.entry("aggregatefunction", "AggregateFunction"),
            Map.entry("ipv4", "IPv4"),
            Map.entry("ipv6", "IPv6"),
            Map.entry("nothing", "Nothing"),
            Map.entry("json", "JSON"),
            Map.entry("dynamic", "Dynamic"),
            Map.entry("variant", "Variant"),
            Map.entry("point", "Point"),
            Map.entry("ring", "Ring"),
            Map.entry("polygon", "Polygon"),
            Map.entry("multipolygon", "MultiPolygon")
    );

    private static boolean initialized;

    private ShellClickhouseColumnUtil() {
    }

    /**
     * 注册 ClickHouse 方言的标准类型能力
     */
    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        register(DBDialect.CLICKHOUSE);
    }

    private static void register(DBDialect dialect) {
        DBColumnField string = textType("String");
        string.alias = "VARCHAR";
        DBColumnField fixedString = textType("FixedString");
        fixedString.supportSize = true;
        DBColumnField uuid = textType("UUID");

        String[] intTypes = {"Int8", "Int16", "Int32", "Int64", "UInt8", "UInt16", "UInt32", "UInt64", "Int128", "Int256", "UInt128", "UInt256"};
        for (String name : intTypes) {
            DBColumnField field = new DBColumnField(name);
            field.supportInteger = true;
            field.supportDefaultValue = true;
            if (name.endsWith("64") || name.endsWith("128") || name.endsWith("256")) {
                field.supportBigInteger = true;
            }
            DBColumnFieldManager.putFiled(dialect, field);
        }
        DBColumnField float32 = new DBColumnField("Float32");
        float32.supportDigits = true;
        float32.supportDefaultValue = true;
        float32.alias = "FLOAT";
        DBColumnField float64 = new DBColumnField("Float64");
        float64.supportDigits = true;
        float64.supportDefaultValue = true;
        float64.alias = "DOUBLE";
        DBColumnField decimal = new DBColumnField("Decimal");
        decimal.supportDigits = true;
        decimal.supportDefaultValue = true;
        decimal.alias = "DECIMAL";
        DBColumnField bool = new DBColumnField("Bool");
        bool.supportBoolean = true;
        bool.supportDefaultValue = true;
        bool.alias = "BOOLEAN";
        DBColumnField date = temporalType("Date");
        DBColumnField date32 = temporalType("Date32");
        DBColumnField dateTime = temporalType("DateTime");
        dateTime.alias = "TIMESTAMP";
        DBColumnField dateTime64 = temporalType("DateTime64");
        DBColumnField array = new DBColumnField("Array");
        array.supportJsonArray = true;
        array.supportDefaultValue = true;
        DBColumnField map = new DBColumnField("Map");
        map.supportJson = true;
        map.supportDefaultValue = true;
        DBColumnField enum8 = textType("Enum8");
        DBColumnField enum16 = textType("Enum16");
        DBColumnField tuple = new DBColumnField("Tuple");
        tuple.supportDefaultValue = true;

        DBColumnFieldManager.putFiled(dialect, string);
        DBColumnFieldManager.putFiled(dialect, fixedString);
        DBColumnFieldManager.putFiled(dialect, uuid);
        DBColumnFieldManager.putFiled(dialect, float32);
        DBColumnFieldManager.putFiled(dialect, float64);
        DBColumnFieldManager.putFiled(dialect, decimal);
        DBColumnFieldManager.putFiled(dialect, bool);
        DBColumnFieldManager.putFiled(dialect, date);
        DBColumnFieldManager.putFiled(dialect, date32);
        DBColumnFieldManager.putFiled(dialect, dateTime);
        DBColumnFieldManager.putFiled(dialect, dateTime64);
        DBColumnFieldManager.putFiled(dialect, array);
        DBColumnFieldManager.putFiled(dialect, map);
        DBColumnFieldManager.putFiled(dialect, enum8);
        DBColumnFieldManager.putFiled(dialect, enum16);
        DBColumnFieldManager.putFiled(dialect, tuple);
    }

    private static DBColumnField textType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportText = true;
        field.supportString = true;
        field.supportDefaultValue = true;
        return field;
    }

    private static DBColumnField temporalType(String name) {
        DBColumnField field = new DBColumnField(name);
        field.supportTimestamp = true;
        field.supportDefaultValue = true;
        return field;
    }

    /**
     * 规范化类型名：解开 Nullable/LowCardinality 包装
     *
     * @param type 类型名
     * @return 规范化后的类型名
     */
    public static String normalizeType(String type) {
        String value = StringUtil.blankToDefault(type, "String").trim();
        value = unwrap(value, "Nullable");
        value = unwrap(value, "LowCardinality");
        return value.isEmpty() ? "String" : value;
    }

    private static String unwrap(String value, String wrapper) {
        if (value.regionMatches(true, 0, wrapper + "(", 0, wrapper.length() + 1) && value.endsWith(")")) {
            return value.substring(wrapper.length() + 1, value.length() - 1).trim();
        }
        return value;
    }

    /**
     * 是否 Nullable 包装
     *
     * @param type 类型名
     * @return 结果
     */
    public static boolean isNullableType(String type) {
        String value = StringUtil.blankToDefault(type, "").trim();
        return value.regionMatches(true, 0, "Nullable(", 0, 9) && value.endsWith(")")
                || value.regionMatches(true, 0, "LowCardinality(Nullable(", 0, 23) && value.endsWith("))");
    }

    /**
     * 将 JDBC Types 常量映射为标准类型名
     *
     * @param jdbcType JDBC 类型
     * @return 类型名
     */
    public static String normalizeJdbcType(int jdbcType) {
        return switch (jdbcType) {
            case Types.BIT, Types.BOOLEAN -> "Bool";
            case Types.TINYINT -> "Int8";
            case Types.SMALLINT -> "Int16";
            case Types.INTEGER -> "Int32";
            case Types.BIGINT -> "Int64";
            case Types.FLOAT, Types.REAL -> "Float32";
            case Types.DOUBLE -> "Float64";
            case Types.NUMERIC, Types.DECIMAL -> "Decimal";
            case Types.CHAR, Types.VARCHAR, Types.LONGVARCHAR, Types.NCHAR, Types.NVARCHAR, Types.LONGNVARCHAR, Types.CLOB, Types.NCLOB -> "String";
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB -> "String";
            case Types.DATE -> "Date";
            case Types.TIME, Types.TIME_WITH_TIMEZONE -> "String";
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> "DateTime";
            case Types.ARRAY -> "Array";
            default -> "String";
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
     * 规范化为 ClickHouse 字段类型名
     *
     * @param type 类型名
     * @return 结果
     */
    public static String standardType(String type) {
        String value = canonicalType(normalizeType(type));
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.startsWith("decimal")) {
            return "Decimal";
        }
        if (lower.startsWith("datetime64")) {
            return "DateTime64";
        }
        if (lower.startsWith("datetime")) {
            return "DateTime";
        }
        if (lower.startsWith("date32")) {
            return "Date32";
        }
        if (lower.equals("date")) {
            return "Date";
        }
        if (lower.startsWith("fixedstring")) {
            return "FixedString";
        }
        if (lower.startsWith("array")) {
            return "Array";
        }
        if (lower.startsWith("map")) {
            return "Map";
        }
        if (lower.startsWith("tuple")) {
            return "Tuple";
        }
        return value;
    }

    /**
     * 规范 ClickHouse 类型名大小写：界面候选统一大写展示，写回模型或生成 DDL 前必须还原为
     * ClickHouse 识别的标准写法（如 STRING -> String、UINT64 -> UInt64），同时递归规范嵌套类型。
     *
     * @param type 类型名
     * @return 规范化后的类型名
     */
    public static String canonicalType(String type) {
        String value = StringUtil.blankToDefault(type, "String").trim();
        if (value.isEmpty()) {
            return "String";
        }
        int open = value.indexOf('(');
        if (open <= 0 || !value.endsWith(")")) {
            return canonicalTypeName(value);
        }
        String name = canonicalTypeName(value.substring(0, open).trim());
        String args = value.substring(open + 1, value.length() - 1).trim();
        String lowerName = name.toLowerCase(Locale.ROOT);
        if ("nullable".equals(lowerName) || "lowcardinality".equals(lowerName) || "array".equals(lowerName)) {
            return name + "(" + canonicalType(args) + ")";
        }
        if ("map".equals(lowerName)) {
            List<String> parts = splitTypeArguments(args);
            if (parts.size() == 2) {
                return name + "(" + canonicalType(parts.get(0)) + ", " + canonicalType(parts.get(1)) + ")";
            }
        }
        if ("tuple".equals(lowerName) || "nested".equals(lowerName)) {
            List<String> parts = splitTypeArguments(args);
            List<String> canonicalParts = new ArrayList<>();
            for (String part : parts) {
                canonicalParts.add(canonicalTupleElement(part));
            }
            return name + "(" + String.join(", ", canonicalParts) + ")";
        }
        if ("simpleaggregatefunction".equals(lowerName) || "aggregatefunction".equals(lowerName)) {
            List<String> parts = splitTypeArguments(args);
            if (parts.size() >= 2) {
                List<String> canonicalParts = new ArrayList<>();
                canonicalParts.add(parts.get(0).trim());
                for (int i = 1; i < parts.size(); i++) {
                    canonicalParts.add(canonicalType(parts.get(i)));
                }
                return name + "(" + String.join(", ", canonicalParts) + ")";
            }
        }
        return name + "(" + args + ")";
    }

    /**
     * 规范单个类型名的大小写
     *
     * @param name 类型名
     * @return 结果
     */
    private static String canonicalTypeName(String name) {
        String value = StringUtil.blankToDefault(name, "String").trim();
        return CANONICAL_TYPES.getOrDefault(value.toLowerCase(Locale.ROOT), value);
    }

    /**
     * 规范元组/Nested 的单个元素（支持命名元素）
     *
     * @param element 元素定义
     * @return 结果
     */
    private static String canonicalTupleElement(String element) {
        String text = StringUtil.blankToDefault(element, "").trim();
        if (text.isEmpty()) {
            return text;
        }
        int split = topLevelWhitespaceIndex(text);
        if (split > 0) {
            String elementName = text.substring(0, split).trim();
            String elementType = text.substring(split + 1).trim();
            return elementName + " " + canonicalType(elementType);
        }
        return canonicalType(text);
    }

    /**
     * 按顶层逗号拆分类型参数
     *
     * @param args 参数文本
     * @return 参数列表
     */
    private static List<String> splitTypeArguments(String args) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < args.length(); i++) {
            char ch = args.charAt(i);
            if (quote != 0) {
                current.append(ch);
                if (ch == '\\' && i + 1 < args.length()) {
                    current.append(args.charAt(++i));
                } else if (ch == quote) {
                    quote = 0;
                }
                continue;
            }
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
                current.append(ch);
            } else if (ch == '(') {
                depth++;
                current.append(ch);
            } else if (ch == ')') {
                depth--;
                current.append(ch);
            } else if (ch == ',' && depth == 0) {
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
     * 查找顶层空白位置
     *
     * @param text 文本
     * @return 位置，不存在返回 -1
     */
    private static int topLevelWhitespaceIndex(String text) {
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
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
            } else if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
            } else if (Character.isWhitespace(ch) && depth == 0) {
                return i;
            }
        }
        return -1;
    }
}
