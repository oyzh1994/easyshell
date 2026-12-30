package cn.oyzh.easyshell.cratedb;

import cn.oyzh.common.util.StringUtil;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CrateDB SQL 文本规整与视图 DDL 解析工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class CrateDBSqlUtil {

    private static final Pattern CREATE_VIEW = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(OR\\s+REPLACE\\s+)?(?:TEMP(?:ORARY)?\\s+)?VIEW\\s+"
                    + "(\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)\\s+AS\\s+(.+?)\\s*;?\\s*$");

    private CrateDBSqlUtil() {
    }

    /**
     * CREATE VIEW 语句解析结果
     *
     * @param name       视图名
     * @param definition SELECT 定义
     * @param replace    是否 OR REPLACE
     */
    public record CreateViewStatement(String name, String definition, boolean replace) {
    }

    /**
     * 规整待执行的 CrateDB SQL 语句（去除首尾空白并补齐语句分隔）。
     *
     * @param sql SQL 语句
     * @return 规整后的 SQL
     */
    public static String normalizeStatement(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        String value = sql.trim();
        if (!value.endsWith(";")) {
            value += ";";
        }
        return value;
    }

    /**
     * 将 SQL 中紧跟对象名的源 schema 限定替换为目标 schema。
     * <p>
     * 仅处理 SQL 标识符，跳过字符串、行注释和块注释，避免修改数据值。
     *
     * @param sql    SQL 语句
     * @param source 源 schema
     * @param target 目标 schema
     * @return 替换后的 SQL
     */
    public static String replaceSchema(String sql, String source, String target) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(source) || StringUtil.isBlank(target)
                || StringUtil.equalsIgnoreCase(source.trim(), target.trim())) {
            return sql;
        }
        String sourceSchema = source.trim();
        String targetToken = quoteIdentifier(target.trim());
        StringBuilder result = new StringBuilder(sql.length());
        int length = sql.length();
        int index = 0;
        while (index < length) {
            char ch = sql.charAt(index);
            if (ch == '\'') {
                int end = skipQuoted(sql, index, '\'');
                result.append(sql, index, end);
                index = end;
            } else if (ch == '-' && index + 1 < length && sql.charAt(index + 1) == '-') {
                int end = sql.indexOf('\n', index);
                end = end < 0 ? length : end;
                result.append(sql, index, end);
                index = end;
            } else if (ch == '/' && index + 1 < length && sql.charAt(index + 1) == '*') {
                int end = sql.indexOf("*/", index + 2);
                end = end < 0 ? length : end + 2;
                result.append(sql, index, end);
                index = end;
            } else if (ch == '"') {
                int end = skipQuoted(sql, index, '"');
                String identifier = unquoteIdentifier(sql.substring(index, end));
                if (sourceSchema.equals(identifier) && followedByDot(sql, end)) {
                    result.append(targetToken);
                } else {
                    result.append(sql, index, end);
                }
                index = end;
            } else if (Character.isLetter(ch) || ch == '_') {
                int end = index + 1;
                while (end < length) {
                    char next = sql.charAt(end);
                    if (!Character.isLetterOrDigit(next) && next != '_' && next != '$') {
                        break;
                    }
                    end++;
                }
                String identifier = sql.substring(index, end);
                if (sourceSchema.equalsIgnoreCase(identifier) && followedByDot(sql, end)) {
                    result.append(targetToken);
                } else {
                    result.append(identifier);
                }
                index = end;
            } else {
                result.append(ch);
                index++;
            }
        }
        return result.toString();
    }

    /**
     * 解析 CREATE VIEW 语句。
     *
     * @param sql SQL 语句
     * @return 解析结果，非 CREATE VIEW 返回 null
     */
    public static CreateViewStatement parseCreateView(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = CREATE_VIEW.matcher(sql);
        if (!matcher.matches()) {
            return null;
        }
        String name = unquoteIdentifier(matcher.group(2));
        String definition = matcher.group(3).trim();
        while (definition.endsWith(";")) {
            definition = definition.substring(0, definition.length() - 1).trim();
        }
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            return null;
        }
        String replace = matcher.group(1);
        return new CreateViewStatement(name, definition,
                StringUtil.isNotBlank(replace) && "or replace".equals(replace.trim().toLowerCase(Locale.ROOT)));
    }

    private static String unquoteIdentifier(String name) {
        String value = StringUtil.blankToDefault(name, "").trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value;
    }

    private static String quoteIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    private static boolean followedByDot(String sql, int offset) {
        int index = offset;
        while (index < sql.length() && Character.isWhitespace(sql.charAt(index))) {
            index++;
        }
        return index < sql.length() && sql.charAt(index) == '.';
    }

    private static int skipQuoted(String sql, int start, char quote) {
        int index = start + 1;
        while (index < sql.length()) {
            if (sql.charAt(index) == quote) {
                if (index + 1 < sql.length() && sql.charAt(index + 1) == quote) {
                    index += 2;
                    continue;
                }
                return index + 1;
            }
            index++;
        }
        return sql.length();
    }
}