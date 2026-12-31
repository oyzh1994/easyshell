package cn.oyzh.easyshell.derby.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Map;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Derby SQL 生成基础工具。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public final class DerbyGeneratorUtil {

    /**
     * 构造DerbyGeneratorUtil实例
     */
    private DerbyGeneratorUtil() {
    }

    /**
     * 转换对象名称
     *
     * @param name 对象名称
     * @return 转换后的对象名称
     */
    public static String quote(String name) {
        return DBUtil.wrap(name, DBDialect.DERBY);
    }

    /**
     * 转换带模式限定的对象名称。
     *
     * @param schema 模式名称
     * @param name   对象名称
     * @return 模式限定名称
     */
    public static String qualified(String schema, String name) {
        return StringUtil.isBlank(schema) ? quote(name) : quote(schema) + "." + quote(name);
    }

    /**
     * 还原对象名称
     *
     * @param name 对象名称
     * @return 还原后的对象名称
     */
    public static String unquote(String name) {
        if (name == null || name.length() < 2) {
            return name;
        }
        char first = name.charAt(0);
        char last = name.charAt(name.length() - 1);
        if (first == '"' && last == '"') {
            return name.substring(1, name.length() - 1).replace("\"\"", "\"");
        }
        if (first == '`' && last == '`') {
            return name.substring(1, name.length() - 1).replace("``", "`");
        }
        if (first == '[' && last == ']') {
            return name.substring(1, name.length() - 1);
        }
        return name;
    }

    /**
     * 转换SQL字面量
     *
     * @param value 数据值
     * @return SQL字面量
     */
    public static String literal(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        if (value instanceof byte[] bytes) {
            StringBuilder builder = new StringBuilder("X'");
            for (byte item : bytes) {
                builder.append(String.format(Locale.ROOT, "%02X", item));
            }
            return builder.append("'").toString();
        }
        return String.valueOf(DBUtil.wrapData(value, DBDialect.DERBY));
    }

    /**
     * 移除SQL末尾分号
     *
     * @param sql SQL语句
     * @return SQL语句
     */
    public static String stripSemicolon(String sql) {
        return sql.trim().replaceAll(";\\s*$", "");
    }

    /**
     * 查找SQL关键字位置
     *
     * @param sql       SQL语句
     * @param keyword   SQL关键字
     * @param fromIndex 开始位置
     * @return 关键字位置，不存在时返回-1
     */
    public static int keywordIndex(String sql, String keyword, int fromIndex) {
        char quote = 0;
        for (int index = Math.max(0, fromIndex); index <= sql.length() - keyword.length(); index++) {
            char value = sql.charAt(index);
            if (quote != 0) {
                if (value == quote) {
                    if (quote != ']' && index + 1 < sql.length() && sql.charAt(index + 1) == quote) {
                        index++;
                    } else {
                        quote = 0;
                    }
                } else if (quote == ']' && value == ']') {
                    quote = 0;
                }
                continue;
            }
            if (value == '\'' || value == '"' || value == '`') {
                quote = value;
            } else if (value == '[') {
                quote = ']';
            } else if (sql.regionMatches(true, index, keyword, 0, keyword.length())
                    && (index == 0 || !Character.isLetterOrDigit(sql.charAt(index - 1)))
                    && (index + keyword.length() == sql.length()
                    || !Character.isLetterOrDigit(sql.charAt(index + keyword.length())))) {
                return index;
            }
        }
        return -1;
    }

    /**
     * 替换SQL表达式中的字段引用，保留字符串、注释和函数名称。
     *
     * @param sql          SQL表达式或约束
     * @param replacements 字段名称映射，键为原名称，值为新名称
     * @return 替换后的SQL
     */
    public static String replaceColumnReferences(String sql, Map<String, String> replacements) {
        if (StringUtil.isBlank(sql) || CollectionUtil.isEmpty(replacements)) {
            return sql;
        }
        StringBuilder result = new StringBuilder(sql.length());
        boolean afterConstraint = false;
        int index = 0;
        while (index < sql.length()) {
            char value = sql.charAt(index);
            if (value == '-' && index + 1 < sql.length() && sql.charAt(index + 1) == '-') {
                int end = sql.indexOf('\n', index + 2);
                end = end < 0 ? sql.length() : end + 1;
                result.append(sql, index, end);
                index = end;
                continue;
            }
            if (value == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
                int end = sql.indexOf("*/", index + 2);
                end = end < 0 ? sql.length() : end + 2;
                result.append(sql, index, end);
                index = end;
                continue;
            }
            if (value == '\'') {
                int end = quotedEnd(sql, index, '\'', '\'');
                result.append(sql, index, end);
                index = end;
                continue;
            }
            if (value == '"' || value == '`' || value == '[') {
                char closing = value == '[' ? ']' : value;
                int end = quotedEnd(sql, index, value, closing);
                String quotedName = sql.substring(index, end);
                String name = DerbyGeneratorUtil.unquote(quotedName);
                if (afterConstraint) {
                    result.append(quotedName);
                    afterConstraint = false;
                } else {
                    String replacement = replacementName(name, replacements);
                    result.append(replacement == null ? quotedName : quote(replacement));
                }
                index = end;
                continue;
            }
            if (isIdentifierStart(value)) {
                int end = index + 1;
                while (end < sql.length() && isIdentifierPart(sql.charAt(end))) {
                    end++;
                }
                String name = sql.substring(index, end);
                int previous = previousSignificant(sql, index);
                int next = nextSignificant(sql, end);
                boolean functionCall = next >= 0 && sql.charAt(next) == '(';
                boolean qualifier = next >= 0 && sql.charAt(next) == '.';
                boolean qualifiedColumn = previous >= 0 && sql.charAt(previous) == '.';
                if (afterConstraint) {
                    result.append(name);
                    afterConstraint = false;
                } else if (functionCall || (qualifier && !qualifiedColumn)) {
                    result.append(name);
                } else {
                    String replacement = replacementName(name, replacements);
                    result.append(replacement == null ? name : quote(replacement));
                }
                if ("CONSTRAINT".equalsIgnoreCase(name)) {
                    afterConstraint = true;
                }
                index = end;
                continue;
            }
            result.append(value);
            index++;
        }
        return result.toString();
    }

    /**
     * 获取replacement名称
     *
     * @param name 名称
     * @param replacements 参数
     * @return 结果字符串
     */
    private static String replacementName(String name, Map<String, String> replacements) {
        for (Map.Entry<String, String> item : replacements.entrySet()) {
            if (item.getKey() != null && item.getKey().equalsIgnoreCase(name)) {
                return StringUtil.blankToDefault(item.getValue(), name);
            }
        }
        return null;
    }

    /**
     * 获取quotedEnd
     *
     * @param sql SQL
     * @param start 参数
     * @param opening 参数
     * @param closing 参数
     * @return 处理结果
     */
    private static int quotedEnd(String sql, int start, char opening, char closing) {
        int index = start + 1;
        while (index < sql.length()) {
            char value = sql.charAt(index);
            if (value == closing) {
                if (opening != '[' && index + 1 < sql.length() && sql.charAt(index + 1) == closing) {
                    index += 2;
                    continue;
                }
                return index + 1;
            }
            index++;
        }
        return sql.length();
    }

    /**
     * 获取前一个Significant
     *
     * @param sql SQL
     * @param start 参数
     * @return 处理结果
     */
    private static int previousSignificant(String sql, int start) {
        for (int index = start - 1; index >= 0; index--) {
            if (!Character.isWhitespace(sql.charAt(index))) {
                return index;
            }
        }
        return -1;
    }

    /**
     * 获取下一个Significant
     *
     * @param sql SQL
     * @param start 参数
     * @return 处理结果
     */
    private static int nextSignificant(String sql, int start) {
        for (int index = start; index < sql.length(); index++) {
            if (!Character.isWhitespace(sql.charAt(index))) {
                return index;
            }
        }
        return -1;
    }

    /**
     * 判断是否为IdentifierStart
     *
     * @param value 值
     * @return 是否满足条件
     */
    private static boolean isIdentifierStart(char value) {
        return Character.isLetter(value) || value == '_' || Character.getType(value) == Character.CURRENCY_SYMBOL;
    }

    /**
     * 判断是否为IdentifierPart
     *
     * @param value 值
     * @return 是否满足条件
     */
    private static boolean isIdentifierPart(char value) {
        return Character.isLetterOrDigit(value) || value == '_' || value == '$'
                || Character.getType(value) == Character.CURRENCY_SYMBOL;
    }

    /**
     * 校验对象名称
     *
     * @param name 对象名称
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Derby object name is empty");
        }
    }

    /**
     * 替换 CREATE TABLE/INDEX/VIEW/TRIGGER 后的对象名称，保留其余 DDL。
     *
     * @param sql        原 DDL
     * @param targetName 目标名称
     * @return 新 DDL
     */
    public static String replaceCreateObjectName(String sql, String targetName) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        Pattern pattern = Pattern.compile(
                "(?is)^(\\s*CREATE\\s+(?:TEMP(?:ORARY)?\\s+)?(?:UNIQUE\\s+)?"
                        + "(?:TABLE|INDEX|VIEW|TRIGGER)\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?)"
                        // 可选的「模式.」限定前缀，替换时一并丢弃，避免把模式名误当成对象名
                        + "(?:(?:\\\"(?:[^\\\"]|\\\"\\\")*+\\\"|`(?:[^`]|``)*+`|[^\\s.(]+)\\s*\\.\\s*)?"
                        + "(\\\"(?:[^\\\"]|\\\"\\\")*+\\\"|`(?:[^`]|``)*+`|[^\\s(]+)");
        Matcher matcher = pattern.matcher(sql);
        if (!matcher.find()) {
            return sql;
        }
        return matcher.group(1) + quote(targetName) + sql.substring(matcher.end());
    }

    /**
     * 重建 {@code CREATE INDEX} 语句，把索引名与 {@code ON} 表名强制改写为指定对象并补模式前缀。
     *
     * <p>设计页索引定义是可编辑文本，可能残留改名前的旧表名、大小写不一致或未限定模式；
     * 原样执行会在改表事务里报 {@code Table xxx not found} 或把索引建到默认模式。
     * 索引一定属于当前被修改的表，因此以参数中的 schema/tableName 为准重写 DDL。</p>
     *
     * @param sql        原索引 DDL
     * @param schema     模式名称
     * @param indexName  索引名称，为空时保留定义里的名称
     * @param tableName  索引所属表名
     * @return 归一化后的索引 DDL；不是标准 CREATE INDEX 时原样返回
     */
    public static String normalizeCreateIndex(String sql, String schema, String indexName, String tableName) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(tableName)) {
            return sql;
        }
        String identifier = "(?:\"(?:[^\"]|\"\")*+\"|`(?:[^`]|``)*+`|[^\\s.(]+)";
        Pattern pattern = Pattern.compile(
                "(?is)^(\\s*CREATE\\s+(?:UNIQUE\\s+)?INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?)"
                        + "(?:" + identifier + "\\s*\\.\\s*)?(" + identifier + ")"
                        + "(\\s+ON\\s+)"
                        + "(?:" + identifier + "\\s*\\.\\s*)?" + identifier
                        + "(\\s*\\(.*)$");
        Matcher matcher = pattern.matcher(sql.trim());
        if (!matcher.matches()) {
            return sql;
        }
        String prefix = StringUtil.isBlank(schema) ? "" : quote(schema) + ".";
        String name = StringUtil.isBlank(indexName) ? matcher.group(2) : quote(indexName);
        return matcher.group(1) + prefix + name
                + matcher.group(3) + prefix + quote(tableName) + matcher.group(4);
    }

    /**
     * 给 {@code CREATE TRIGGER} 语句的触发器名与 {@code ON} 表名补上模式前缀。
     *
     * @param sql    触发器 DDL
     * @param schema 模式名称
     * @return 限定后的触发器 DDL
     */
    public static String qualifyCreateTrigger(String sql, String schema) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema)) {
            return sql;
        }
        String identifier = "(?:\"(?:[^\"]|\"\")*+\"|`(?:[^`]|``)*+`|[^\\s.(]+)";
        Pattern pattern = Pattern.compile(
                "(?is)^(\\s*CREATE\\s+TRIGGER\\s+)(?:" + identifier + "\\s*\\.\\s*)?(" + identifier + ")"
                        + "(.*?)(\\s+ON\\s+)(?:" + identifier + "\\s*\\.\\s*)?(" + identifier + ")(\\s.*)$");
        Matcher matcher = pattern.matcher(sql.trim());
        if (!matcher.matches()) {
            return sql;
        }
        String prefix = quote(schema) + ".";
        return matcher.group(1) + prefix + matcher.group(2)
                + matcher.group(3) + matcher.group(4) + prefix + matcher.group(5) + matcher.group(6);
    }

    /**
     * 给 {@code CREATE INDEX} 语句的索引名与 {@code ON} 表名补上模式前缀。
     *
     * <p>Derby 使用单一连接，未限定的对象会落到连接默认模式（通常是 PUBLIC），
     * 因此在非默认模式中执行索引 DDL 时必须显式限定模式。</p>
     *
     * @param sql    索引 DDL
     * @param schema 模式名称，为空时原样返回
     * @return 限定后的索引 DDL
     */
    public static String qualifyCreateIndex(String sql, String schema) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema)) {
            return sql;
        }
        String identifier = "(?:\"(?:[^\"]|\"\")*+\"|`(?:[^`]|``)*+`|[^\\s.(]+)";
        Pattern pattern = Pattern.compile(
                "(?is)^(\\s*CREATE\\s+(?:UNIQUE\\s+)?INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?)"
                        + "(?:" + identifier + "\\s*\\.\\s*)?(" + identifier + ")"
                        + "(\\s+ON\\s+)"
                        + "(?:" + identifier + "\\s*\\.\\s*)?(" + identifier + ")"
                        + "(.*)$");
        Matcher matcher = pattern.matcher(sql);
        if (!matcher.matches()) {
            return sql;
        }
        String prefix = quote(schema) + ".";
        return matcher.group(1) + prefix + matcher.group(2)
                + matcher.group(3) + prefix + matcher.group(4) + matcher.group(5);
    }

    /**
     * 替换 SQL 中引用指定表的标识符（FROM/JOIN/UPDATE/INTO/ON/TABLE 之后）。
     *
     * @param sql     原 SQL
     * @param oldName 原表名
     * @param newName 新表名
     * @return 替换后的 SQL
     */
    public static String replaceTableReference(String sql, String oldName, String newName) {
        return replaceTableReference(sql, oldName, newName, false);
    }

    /**
     * 替换 SQL 中的表引用。
     *
     * @param sql      原 SQL
     * @param oldName  旧表名
     * @param newName  新表名
     * @param quoteNew 未引号化表名替换后是否强制加双引号（用于保留新表大小写）
     * @return 结果
     */
    public static String replaceTableReference(String sql, String oldName, String newName, boolean quoteNew) {
        if (StringUtil.equals(oldName, newName) || StringUtil.isBlank(sql)) {
            return sql;
        }
        String escapedNewName = newName.replace("\"", "\"\"");
        String replacement = Matcher.quoteReplacement(escapedNewName);
        // 表名可能带「模式.」限定前缀，替换时保留前缀，只替换对象名
        String qualifier = "((?:\"(?:[^\"]|\"\")*+\"|`(?:[^`]|``)*+`|[\\w$]+)\\s*\\.\\s*)?";
        // 引号化表名：ON "old" / FROM "old" / REFERENCES "old" 等
        String result = sql.replaceAll("(?i)(\\b(?:ON|FROM|JOIN|UPDATE|INTO|TABLE|REFERENCES)\\s+)"
                        + qualifier + "\"\\Q" + oldName + "\\E\"",
                "$1$2\"" + replacement + "\"");
        // 未引号化表名
        String unquotedReplacement = quoteNew ? "\"" + replacement + "\"" : replacement;
        return result.replaceAll("(?i)(\\b(?:ON|FROM|JOIN|UPDATE|INTO|TABLE|REFERENCES)\\s+)"
                        + qualifier + "(?!(?:\"|`))\\Q" + oldName + "\\E(?![\\w$])",
                "$1$2" + unquotedReplacement);
    }

    /**
     * 判断 SQL 是否引用了指定表。
     *
     * @param sql       原 SQL
     * @param tableName 表名称
     * @return 是否引用
     */
    public static boolean referencesTable(String sql, String tableName) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(tableName)) {
            return false;
        }
        Pattern pattern = Pattern.compile(
                "(?is)(?:FROM|JOIN|UPDATE|INTO)\\s+"
                        + "(?:(?:\"(?:[^\"]|\"\")*+\"|`[^`]*`|\\[[^\\]]*\\]|[\\w$]+)\\s*\\.\\s*)*+"
                        + "(?:\"\\Q" + tableName + "\\E\"|`\\Q" + tableName + "\\E`|\\Q"
                        + tableName + "\\E)(?![\\w$])");
        return pattern.matcher(sql).find();
    }
}
