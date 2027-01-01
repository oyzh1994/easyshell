package cn.oyzh.easyshell.util.cockroachdb;

import cn.oyzh.common.util.StringUtil;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CockroachDB 默认值解析工具。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellCockroachDBDefaultValueUtil {

    /**
     * 数值字面量
     */
    private static final Pattern NUMERIC_LITERAL = Pattern.compile(
            "[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?");

    /**
     * 私有构造，禁止实例化
     */
    private ShellCockroachDBDefaultValueUtil() {
    }

    /**
     * 解析 CockroachDB 数据字典中的默认值定义为新建行可绑定入库的数据值。
     * <p>
     * {@code pg_get_expr} 返回的是完整 SQL 默认表达式，例如
     * {@code 'NEW'::character varying}、{@code '-1'::integer}、
     * {@code '2020-01-01'::date}、{@code now()}、{@code gen_random_uuid()}。
     * 直接把这个原文填入单元格并作为绑定参数，会把 {@code 'NEW'::character varying}
     * 整段字符串写进 varchar(16) 列，触发 value too long for type character varying(16)；
     * 数值/日期/布尔列还会因为把带类型转换的字符串绑定到非字符列而类型不匹配。
     * 这里剥离尾随类型转换并还原字面量；无法在客户端安全求值的函数、表达式或复合类型
     * 默认值返回 {@code null}，插入时省略该列交由数据库按 DEFAULT 计算。</p>
     *
     * @param definition 默认值定义
     * @return 可直接绑定的数据值；表达式或无法安全转换的默认值返回 {@code null}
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
        try {
            return parseDefaultLiteral(text);
        } catch (RuntimeException ex) {
            // 解析失败按不可解析默认值处理，插入时省略该列由数据库计算，避免阻断整行保存。
            return null;
        }
    }

    /**
     * 判断默认值定义是否为无法在客户端求值或安全绑定的函数、表达式、复合类型。
     *
     * @param definition 默认值定义
     * @return 需要交由数据库计算返回 {@code true}
     */
    public static boolean isUnresolvedDefault(Object definition) {
        return definition != null && defaultValueData(definition) == null;
    }

    /**
     * 解析字面量默认值。
     *
     * @param text 已剥离外层括号的默认值文本
     * @return 可绑定值；非纯字面量返回 {@code null}
     */
    private static Object parseDefaultLiteral(String text) {
        int literalEnd;
        int kind;
        char first = text.charAt(0);
        if (first == '\'') {
            literalEnd = endOfQuotedString(text, 1);
            kind = 1;
        } else if ((first == 'E' || first == 'e') && text.length() > 1 && text.charAt(1) == '\'') {
            literalEnd = endOfEscapeString(text, 2);
            kind = 2;
        } else {
            Matcher matcher = NUMERIC_LITERAL.matcher(text);
            if (matcher.lookingAt()) {
                literalEnd = matcher.end();
                kind = 3;
            } else if (startsWithIgnoreCase(text, "TRUE")) {
                literalEnd = 4;
                kind = 3;
            } else if (startsWithIgnoreCase(text, "FALSE")) {
                literalEnd = 5;
                kind = 3;
            } else {
                return null;
            }
            if (literalEnd < text.length()
                    && (Character.isLetterOrDigit(text.charAt(literalEnd))
                    || text.charAt(literalEnd) == '_' || text.charAt(literalEnd) == '$')) {
                return null;
            }
        }
        if (literalEnd < 0) {
            return null;
        }
        String rest = text.substring(literalEnd).trim();
        String castType = null;
        if (!rest.isEmpty()) {
            if (!rest.startsWith("::")) {
                return null;
            }
            castType = parseCastChain(rest);
            if (castType == null) {
                return null;
            }
        }
        Object literal;
        if (kind == 1) {
            literal = text.substring(1, literalEnd - 1).replace("''", "'");
        } else if (kind == 2) {
            literal = unescapeEString(text.substring(2, literalEnd - 1));
        } else {
            String token = text.substring(0, literalEnd);
            if (StringUtil.equalsIgnoreCase(token, "TRUE")) {
                literal = Boolean.TRUE;
            } else if (StringUtil.equalsIgnoreCase(token, "FALSE")) {
                literal = Boolean.FALSE;
            } else {
                literal = parseNumberToken(token);
                if (literal == null) {
                    return null;
                }
            }
        }
        return convertDefaultLiteral(literal, kind != 3, castType);
    }

    /**
     * 按类型转换后缀把字面量转换为 JDBC 可绑定类型。
     *
     * @param literal  字面量值
     * @param quoted   是否为字符串字面量
     * @param castType 转换类型，可为 null
     * @return 可绑定值；无法安全转换返回 {@code null}
     */
    private static Object convertDefaultLiteral(Object literal, boolean quoted, String castType) {
        if (castType == null) {
            return literal;
        }
        String type = normalizeCastType(castType);
        if (type.endsWith("[]")) {
            return null;
        }
        if (quoted) {
            String text = literal.toString();
            if (isStringCastType(type)) {
                return text;
            }
            if (isIntegerCastType(type)) {
                Object number = parseNumberToken(text.trim());
                if (number instanceof Long) {
                    return number;
                }
                if (number instanceof BigDecimal decimal) {
                    try {
                        return decimal.longValueExact();
                    } catch (ArithmeticException ex) {
                        return null;
                    }
                }
                return null;
            }
            if (isNumericCastType(type)) {
                Object number = parseNumberToken(text.trim());
                if (number == null) {
                    return null;
                }
                return number instanceof BigDecimal decimal ? decimal : new BigDecimal(number.toString());
            }
            if (isBooleanCastType(type)) {
                return parseBooleanLiteral(text.trim());
            }
            if ("date".equals(type)) {
                return Date.valueOf(text.trim());
            }
            if (isTimeCastType(type)) {
                return parseTimeLiteral(text.trim());
            }
            if (isTimestampCastType(type)) {
                return Timestamp.valueOf(text.trim());
            }
            if (isTimestampTzCastType(type)) {
                return parseTimestampTzLiteral(text.trim());
            }
            if ("bytea".equals(type)) {
                return parseByteaLiteral(text);
            }
            // json/jsonb/uuid/xml/interval/枚举/自定义类型等：按字符串绑定会类型不匹配，
            // 返回 null 让插入省略该列，由数据库按 DEFAULT 计算。
            return null;
        }
        if (literal instanceof Boolean bool) {
            return isBooleanCastType(type) ? bool : null;
        }
        if (literal instanceof Number) {
            if (isStringCastType(type)) {
                return literal.toString();
            }
            if (isIntegerCastType(type)) {
                if (literal instanceof Long) {
                    return literal;
                }
                if (literal instanceof BigDecimal decimal) {
                    try {
                        return decimal.longValueExact();
                    } catch (ArithmeticException ex) {
                        return null;
                    }
                }
                return null;
            }
            if (isNumericCastType(type)) {
                return literal instanceof BigDecimal decimal ? decimal : new BigDecimal(literal.toString());
            }
            return null;
        }
        return null;
    }

    /**
     * 解析字符串字面量结束位置。
     *
     * @param text  文本
     * @param start 起始位置（开引号之后）
     * @return 结束位置（闭引号之后），未闭合返回 -1
     */
    private static int endOfQuotedString(String text, int start) {
        int i = start;
        while (i < text.length()) {
            if (text.charAt(i) == '\'') {
                if (i + 1 < text.length() && text.charAt(i + 1) == '\'') {
                    i += 2;
                    continue;
                }
                return i + 1;
            }
            i++;
        }
        return -1;
    }

    /**
     * 解析 E'...' 转义字符串字面量结束位置。
     *
     * @param text  文本
     * @param start 起始位置（开引号之后）
     * @return 结束位置（闭引号之后），未闭合返回 -1
     */
    private static int endOfEscapeString(String text, int start) {
        int i = start;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\\') {
                i += 2;
                continue;
            }
            if (c == '\'') {
                if (i + 1 < text.length() && text.charAt(i + 1) == '\'') {
                    i += 2;
                    continue;
                }
                return i + 1;
            }
            i++;
        }
        return -1;
    }

    /**
     * 解析尾随类型转换链并返回最终类型。
     *
     * @param rest 以 :: 开头的文本
     * @return 最后一个转换类型；包含表达式运算符或格式非法返回 null
     */
    private static String parseCastChain(String rest) {
        int i = 0;
        String last = null;
        while (i < rest.length()) {
            if (!rest.startsWith("::", i)) {
                return null;
            }
            i += 2;
            int start = i;
            int paren = 0;
            boolean inQuote = false;
            while (i < rest.length()) {
                char c = rest.charAt(i);
                if (inQuote) {
                    if (c == '"') {
                        if (i + 1 < rest.length() && rest.charAt(i + 1) == '"') {
                            i += 2;
                            continue;
                        }
                        inQuote = false;
                    }
                    i++;
                    continue;
                }
                if (c == '"') {
                    inQuote = true;
                    i++;
                    continue;
                }
                if (c == '(') {
                    paren++;
                    i++;
                    continue;
                }
                if (c == ')') {
                    if (paren == 0) {
                        return null;
                    }
                    paren--;
                    i++;
                    continue;
                }
                if (paren == 0) {
                    if (c == ':') {
                        break;
                    }
                    if (Character.isLetterOrDigit(c) || c == '_' || c == '$' || c == '.'
                            || Character.isWhitespace(c) || c == '[' || c == ']') {
                        i++;
                        continue;
                    }
                    return null;
                }
                i++;
            }
            if (paren != 0 || inQuote) {
                return null;
            }
            String type = rest.substring(start, i).trim();
            if (type.isEmpty()) {
                return null;
            }
            last = type;
            while (i < rest.length() && Character.isWhitespace(rest.charAt(i))) {
                i++;
            }
        }
        return last;
    }

    /**
     * 规范化类型转换文本：转小写、去精度修饰、压缩空白。
     *
     * @param castType 转换类型
     * @return 规范化后的类型名
     */
    private static String normalizeCastType(String castType) {
        String type = castType.trim().toLowerCase(Locale.ROOT);
        type = type.replaceAll("\\(\\s*\\d+(\\s*,\\s*\\d+)?\\s*\\)", " ");
        return type.replaceAll("\\s+", " ").trim();
    }

    /**
     * 是否为字符类型
     */
    private static boolean isStringCastType(String type) {
        return "character varying".equals(type)
                || "varchar".equals(type)
                || "character".equals(type)
                || "char".equals(type)
                || "bpchar".equals(type)
                || "text".equals(type)
                || "name".equals(type)
                || "citext".equals(type);
    }

    /**
     * 是否为整数类型
     */
    private static boolean isIntegerCastType(String type) {
        return "smallint".equals(type)
                || "integer".equals(type)
                || "int".equals(type)
                || "int2".equals(type)
                || "int4".equals(type)
                || "int8".equals(type)
                || "bigint".equals(type)
                || "smallserial".equals(type)
                || "serial".equals(type)
                || "bigserial".equals(type);
    }

    /**
     * 是否为数值类型
     */
    private static boolean isNumericCastType(String type) {
        return "numeric".equals(type)
                || "decimal".equals(type)
                || "real".equals(type)
                || "float4".equals(type)
                || "float8".equals(type)
                || "double precision".equals(type)
                || "money".equals(type);
    }

    /**
     * 是否为布尔类型
     */
    private static boolean isBooleanCastType(String type) {
        return "boolean".equals(type) || "bool".equals(type);
    }

    /**
     * 是否为 time 类型
     */
    private static boolean isTimeCastType(String type) {
        return "time".equals(type) || "time without time zone".equals(type);
    }

    /**
     * 是否为 timestamp 类型
     */
    private static boolean isTimestampCastType(String type) {
        return "timestamp".equals(type) || "timestamp without time zone".equals(type);
    }

    /**
     * 是否为 timestamptz 类型
     */
    private static boolean isTimestampTzCastType(String type) {
        return "timestamp with time zone".equals(type) || "timestamptz".equals(type);
    }

    /**
     * 解析布尔字面量
     */
    private static Boolean parseBooleanLiteral(String text) {
        String value = text.toLowerCase(Locale.ROOT);
        if ("true".equals(value) || "t".equals(value) || "yes".equals(value)
                || "y".equals(value) || "on".equals(value) || "1".equals(value)) {
            return Boolean.TRUE;
        }
        if ("false".equals(value) || "f".equals(value) || "no".equals(value)
                || "n".equals(value) || "off".equals(value) || "0".equals(value)) {
            return Boolean.FALSE;
        }
        return null;
    }

    /**
     * 解析数值字面量
     */
    private static Object parseNumberToken(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        try {
            if (token.indexOf('.') < 0 && token.indexOf('e') < 0 && token.indexOf('E') < 0) {
                try {
                    return Long.parseLong(token);
                } catch (NumberFormatException ex) {
                    return new BigDecimal(token);
                }
            }
            return new BigDecimal(token);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 解析 time 字面量
     */
    private static Time parseTimeLiteral(String text) {
        try {
            return Time.valueOf(LocalTime.parse(text));
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /**
     * 解析 timestamptz 字面量
     */
    private static Timestamp parseTimestampTzLiteral(String text) {
        String iso = text.replace(' ', 'T');
        // CockroachDB 默认输出时区偏移可能是 +00，补全为 +00:00 便于 ISO 解析
        iso = iso.replaceFirst("([+-]\\d{2})$", "$1:00");
        try {
            return Timestamp.from(OffsetDateTime.parse(iso).toInstant());
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /**
     * 解析 bytea 十六进制字面量
     */
    private static byte[] parseByteaLiteral(String text) {
        if (!text.startsWith("\\x") && !text.startsWith("\\X")) {
            return null;
        }
        String hex = text.substring(2);
        if ((hex.length() & 1) != 0 || !hex.matches("[0-9a-fA-F]+")) {
            return null;
        }
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return bytes;
    }

    /**
     * 反转义 E'...' 字符串
     */
    private static String unescapeEString(String text) {
        StringBuilder builder = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i++);
            if (c != '\\' || i >= text.length()) {
                builder.append(c);
                continue;
            }
            char next = text.charAt(i++);
            switch (next) {
                case 'n' -> builder.append('\n');
                case 'r' -> builder.append('\r');
                case 't' -> builder.append('\t');
                case 'b' -> builder.append('\b');
                case 'f' -> builder.append('\f');
                case '\\' -> builder.append('\\');
                case '\'' -> builder.append('\'');
                case '"' -> builder.append('"');
                case 'x' -> {
                    int start = i;
                    while (i < text.length() && i - start < 2
                            && Character.digit(text.charAt(i), 16) >= 0) {
                        i++;
                    }
                    if (i > start) {
                        builder.append((char) Integer.parseInt(text.substring(start, i), 16));
                    }
                }
                case 'u' -> {
                    if (i + 4 <= text.length()) {
                        String hex = text.substring(i, i + 4);
                        if (hex.matches("[0-9a-fA-F]{4}")) {
                            builder.append((char) Integer.parseInt(hex, 16));
                            i += 4;
                            continue;
                        }
                    }
                    builder.append('\\').append(next);
                }
                default -> builder.append(next);
            }
        }
        return builder.toString();
    }

    /**
     * 剥离平衡的外层圆括号
     */
    private static String stripOuterParentheses(String text) {
        while (text.length() >= 2 && text.charAt(0) == '(' && text.charAt(text.length() - 1) == ')') {
            int depth = 0;
            boolean wraps = true;
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '\'') {
                    i++;
                    while (i < text.length()) {
                        if (text.charAt(i) == '\'') {
                            if (i + 1 < text.length() && text.charAt(i + 1) == '\'') {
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
                    if ((depth == 0 && i < text.length() - 1) || depth < 0) {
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
     * 忽略大小写前缀匹配
     */
    private static boolean startsWithIgnoreCase(String text, String prefix) {
        return text.regionMatches(true, 0, prefix, 0, prefix.length());
    }
}
