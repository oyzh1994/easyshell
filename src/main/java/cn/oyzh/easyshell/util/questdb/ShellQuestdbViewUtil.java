package cn.oyzh.easyshell.util.questdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * QuestDB 视图（保存查询）更新判定工具。
 * <p>
 * QuestDB 不支持直接修改视图（{@code cannot modify view}），简单单表查询视图的写入需映射回基础表；
 * DISTINCT、聚合、分组、连接、子查询、计算列或别名列等查询无法安全映射，保持只读。
 * 本工具负责从查询定义识别「可更新查询」并返回其基础表名，供记录页读写判定与记录写入映射使用。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbViewUtil {

    private static final Pattern SELECT_PATTERN = Pattern.compile("(?is)^SELECT\\s+(.*?)\\s+FROM\\s+(.*)$");

    private static final Pattern CREATE_VIEW_PATTERN =
            Pattern.compile("(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?VIEW\\s+[^\\s]+\\s+AS\\s+(.*)$");

    private ShellQuestdbViewUtil() {
    }

    /**
     * 识别可更新视图的基础表名。
     * <p>
     * 仅接受单表简单查询：无 DISTINCT/DISTINCTROW/TOP、无聚合/分组/HAVING/UNION、
     * 无连接与子查询，字段仅为 {@code *}、{@code table.*} 或直接列引用（可带表限定）。
     *
     * @param definition 视图定义
     * @return 基础表名；不可更新或无法识别时返回 null
     */
    public static String updatableTable(String definition) {
        String sql = QuestdbDdlUtil.stripSemicolon(definition);
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher createMatcher = CREATE_VIEW_PATTERN.matcher(sql);
        if (createMatcher.matches()) {
            sql = QuestdbDdlUtil.stripSemicolon(createMatcher.group(1));
        }
        sql = sql.trim();
        Matcher selectMatcher = SELECT_PATTERN.matcher(sql);
        if (!selectMatcher.matches()) {
            return null;
        }
        String selectPart = selectMatcher.group(1).trim();
        String rest = selectMatcher.group(2).trim();
        if (startsWithWord(selectPart, "DISTINCT") || startsWithWord(selectPart, "DISTINCTROW")
                || startsWithWord(selectPart, "TOP")) {
            return null;
        }
        if (findTopLevelKeyword(sql, "UNION", 0) >= 0
                || findTopLevelKeyword(sql, "INTO", 0) >= 0
                || findTopLevelKeyword(sql, "PARAMETERS", 0) >= 0
                || findTopLevelKeyword(rest, "GROUP BY", 0) >= 0
                || findTopLevelKeyword(rest, "HAVING", 0) >= 0
                || findTopLevelKeyword(rest, "PIVOT", 0) >= 0
                || containsWord(rest, "SELECT")) {
            return null;
        }
        List<String> items = splitTopLevel(selectPart, ',');
        if (items.isEmpty()) {
            return null;
        }
        for (String item : items) {
            if (!isUpdatableSelectItem(item.trim())) {
                return null;
            }
        }
        int clauseStart = rest.length();
        for (String keyword : new String[]{"WHERE", "ORDER BY"}) {
            int index = findTopLevelKeyword(rest, keyword, 0);
            if (index >= 0 && index < clauseStart) {
                clauseStart = index;
            }
        }
        String fromPart = rest.substring(0, clauseStart).trim();
        if (findTopLevelKeyword(fromPart, "JOIN", 0) >= 0) {
            return null;
        }
        return parseSingleTable(fromPart);
    }

    /**
     * 判断字段项是否为可直接更新的列引用。
     *
     * @param text 字段项
     * @return 是返回 true
     */
    private static boolean isUpdatableSelectItem(String text) {
        if ("*".equals(text)) {
            return true;
        }
        if (text.isEmpty()) {
            return false;
        }
        int index = 0;
        int parts = 0;
        while (index < text.length()) {
            Identifier identifier = readIdentifier(text, index);
            if (identifier == null) {
                return false;
            }
            parts++;
            index = skipWhitespace(text, identifier.end);
            if (index >= text.length()) {
                return parts <= 2;
            }
            if (text.charAt(index) != '.') {
                return false;
            }
            if (parts > 2) {
                return false;
            }
            index = skipWhitespace(text, index + 1);
            if (index < text.length() && text.charAt(index) == '*') {
                index = skipWhitespace(text, index + 1);
                return parts == 1 && index >= text.length();
            }
        }
        return false;
    }

    /**
     * 解析单表 FROM 子句（可带别名）。
     *
     * @param fromPart FROM 子句（不含 WHERE/ORDER BY）
     * @return 表名；包含多表或子查询时返回 null
     */
    private static String parseSingleTable(String fromPart) {
        if (StringUtil.isBlank(fromPart) || splitTopLevel(fromPart, ',').size() != 1) {
            return null;
        }
        String text = fromPart.trim();
        if (text.indexOf('(') >= 0 || text.indexOf(')') >= 0) {
            return null;
        }
        Identifier table = readIdentifier(text, 0);
        if (table == null) {
            return null;
        }
        String remainder = text.substring(table.end).trim();
        if (!remainder.isEmpty()) {
            if (startsWithWord(remainder, "AS")) {
                remainder = afterWord(remainder, "AS");
            }
            Identifier alias = readIdentifier(remainder, 0);
            if (alias == null || !remainder.substring(alias.end).trim().isEmpty()) {
                return null;
            }
        }
        return table.value;
    }

    /**
     * 读取标识符（普通标识符、反引号、双引号或方括号）。
     *
     * @param text  文本
     * @param start 起始索引
     * @return 标识符及结束位置；无法识别返回 null
     */
    private static Identifier readIdentifier(String text, int start) {
        int index = skipWhitespace(text, start);
        if (index >= text.length()) {
            return null;
        }
        char first = text.charAt(index);
        if (first == '`' || first == '"') {
            StringBuilder builder = new StringBuilder();
            int cursor = index + 1;
            while (cursor < text.length()) {
                char ch = text.charAt(cursor);
                if (ch == first) {
                    if (cursor + 1 < text.length() && text.charAt(cursor + 1) == first) {
                        builder.append(first);
                        cursor += 2;
                        continue;
                    }
                    return builder.isEmpty() ? null : new Identifier(builder.toString(), cursor + 1);
                }
                builder.append(ch);
                cursor++;
            }
            return null;
        }
        if (first == '[') {
            int close = text.indexOf(']', index + 1);
            if (close <= index + 1) {
                return null;
            }
            return new Identifier(text.substring(index + 1, close).trim(), close + 1);
        }
        if (!isIdentifierStart(first)) {
            return null;
        }
        int cursor = index + 1;
        while (cursor < text.length() && isIdentifierPart(text.charAt(cursor))) {
            cursor++;
        }
        return new Identifier(text.substring(index, cursor), cursor);
    }

    private static int skipWhitespace(String text, int index) {
        int cursor = index;
        while (cursor < text.length() && Character.isWhitespace(text.charAt(cursor))) {
            cursor++;
        }
        return cursor;
    }

    private static boolean isIdentifierStart(char ch) {
        return Character.isLetter(ch) || ch == '_' || ch == '$';
    }

    private static boolean isIdentifierPart(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_' || ch == '$';
    }

    private static boolean startsWithWord(String text, String word) {
        if (text == null || text.length() < word.length()) {
            return false;
        }
        if (!text.regionMatches(true, 0, word, 0, word.length())) {
            return false;
        }
        return text.length() == word.length() || !isIdentifierPart(text.charAt(word.length()));
    }

    private static String afterWord(String text, String word) {
        String value = text == null ? "" : text.trim();
        if (value.regionMatches(true, 0, word, 0, word.length())) {
            value = value.substring(word.length());
        }
        return value.trim();
    }

    private static boolean containsWord(String text, String word) {
        return findTopLevelKeyword(text, word, 0) >= 0 || findKeywordAnyDepth(text, word);
    }

    private static boolean findKeywordAnyDepth(String text, String word) {
        if (text == null) {
            return false;
        }
        String upper = text.toUpperCase(Locale.ROOT);
        String key = word.toUpperCase(Locale.ROOT);
        for (int i = 0; i <= upper.length() - key.length(); i++) {
            if (!upper.regionMatches(i, key, 0, key.length())) {
                continue;
            }
            if (i > 0 && isIdentifierPart(text.charAt(i - 1))) {
                continue;
            }
            int end = i + key.length();
            if (end >= text.length() || !isIdentifierPart(text.charAt(end))) {
                return true;
            }
        }
        return false;
    }

    private static int findTopLevelKeyword(String sql, String keyword, int from) {
        if (sql == null) {
            return -1;
        }
        String upper = sql.toUpperCase(Locale.ROOT);
        String key = keyword.toUpperCase(Locale.ROOT).trim();
        int depth = 0;
        char quote = 0;
        for (int i = Math.max(0, from); i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (quote != 0) {
                if (ch == quote) {
                    if (quote != ']' && i + 1 < sql.length() && sql.charAt(i + 1) == quote) {
                        i++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
                continue;
            }
            if (ch == '[') {
                quote = ']';
                continue;
            }
            if (ch == '(') {
                depth++;
                continue;
            }
            if (ch == ')') {
                depth--;
                continue;
            }
            if (depth != 0) {
                continue;
            }
            if (i > 0 && isIdentifierPart(sql.charAt(i - 1))) {
                continue;
            }
            int end = matchesPhrase(upper, i, key);
            if (end > 0 && (end >= sql.length() || !isIdentifierPart(sql.charAt(end)))) {
                return i;
            }
        }
        return -1;
    }

    private static int matchesPhrase(String upper, int start, String key) {
        int position = start;
        String[] words = key.split("\\s+");
        for (int w = 0; w < words.length; w++) {
            String word = words[w];
            if (position + word.length() > upper.length()
                    || !upper.regionMatches(position, word, 0, word.length())) {
                return -1;
            }
            position += word.length();
            if (w < words.length - 1) {
                int saved = position;
                while (position < upper.length() && Character.isWhitespace(upper.charAt(position))) {
                    position++;
                }
                if (position == saved) {
                    return -1;
                }
            }
        }
        return position;
    }

    private static List<String> splitTopLevel(String text, char separator) {
        List<String> parts = new ArrayList<>();
        if (text == null) {
            return parts;
        }
        StringBuilder builder = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quote != 0) {
                builder.append(ch);
                if (ch == quote) {
                    if (quote != ']' && i + 1 < text.length() && text.charAt(i + 1) == quote) {
                        builder.append(text.charAt(++i));
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (ch == '\'' || ch == '"' || ch == '`') {
                quote = ch;
                builder.append(ch);
            } else if (ch == '[') {
                quote = ']';
                builder.append(ch);
            } else if (ch == '(') {
                depth++;
                builder.append(ch);
            } else if (ch == ')') {
                depth--;
                builder.append(ch);
            } else if (ch == separator && depth == 0) {
                parts.add(builder.toString());
                builder.setLength(0);
            } else {
                builder.append(ch);
            }
        }
        parts.add(builder.toString());
        return parts;
    }

    private record Identifier(String value, int end) {
    }
}
