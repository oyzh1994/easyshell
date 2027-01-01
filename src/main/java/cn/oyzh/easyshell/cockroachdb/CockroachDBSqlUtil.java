package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.common.util.StringUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CockroachDB 视图定义解析工具。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class CockroachDBSqlUtil {

    private CockroachDBSqlUtil() {
    }

    /**
     * 简单视图查询解析结果
     *
     * @param schema      基表所在模式（定义中未限定则为 null，使用视图所在模式）
     * @param table       基表名
     * @param projections 各投影列表达式
     */
    public record ViewQuery(String schema, String table, List<String> projections) {
    }

    private enum TokenKind {
        WORD, QUOTED, LITERAL, SYMBOL
    }

    private record Token(TokenKind kind, String text, int depth, int start, int end) {
    }

    private static final Set<String> VIEW_FORBIDDEN_KEYWORDS = Set.of(
            "JOIN", "UNION", "INTERSECT", "EXCEPT", "GROUP", "HAVING", "DISTINCT",
            "OVER", "WINDOW", "LATERAL", "TABLESAMPLE", "WITH", "VALUES", "INTO",
            "RETURNING", "FOR", "USING");

    private static final Set<String> VIEW_TRAILING_CLAUSES = Set.of(
            "WHERE", "ORDER", "LIMIT", "OFFSET", "FETCH");

    private static final Pattern SIMPLE_COLUMN = Pattern.compile(
            "^(?:\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)"
                    + "(?:\\s*\\.\\s*(?:\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*))*$");

    private static final Pattern WILDCARD_PROJECTION = Pattern.compile(
            "^(?:(?:\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)\\s*\\.\\s*)*\\*$");

    private static final Pattern EXPLICIT_ALIAS = Pattern.compile(
            "(?is)^(.+?)\\s+AS\\s+(?:\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)$");

    private static final Pattern IMPLICIT_ALIAS = Pattern.compile(
            "(?is)^(.+?)\\s+(?:\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)$");

    /**
     * 解析简单的单表 SELECT 视图定义。
     * <p>
     * 仅接受从单个基表投影的查询；包含连接、集合运算、分组、去重、子查询、
     * 窗口函数等结构时返回 null，表示该视图不可映射回基表编辑。
     * WHERE/ORDER BY 等行过滤与排序不影响按主键写回基表，允许出现在定义中。
     * CockroachDB 的 pg_get_viewdef 会输出三段式基表名与带模式前缀的投影列，
     * 解析器均按限定标识符处理。
     *
     * @param definition 视图定义
     * @return 解析结果；非简单单表查询返回 null
     */
    public static ViewQuery parseSimpleView(String definition) {
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        String sql = definition.trim();
        while (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).trim();
        }
        if (sql.isEmpty()) {
            return null;
        }
        List<Token> tokens = tokenize(sql);
        if (tokens == null || tokens.isEmpty()) {
            return null;
        }
        Token first = tokens.get(0);
        if (first.kind() != TokenKind.WORD || first.depth() != 0
                || !"SELECT".equalsIgnoreCase(first.text())) {
            return null;
        }
        int selectCount = 0;
        for (Token token : tokens) {
            if (token.kind() == TokenKind.WORD) {
                String word = token.text().toUpperCase(Locale.ROOT);
                if ("SELECT".equals(word)) {
                    selectCount++;
                }
                if (VIEW_FORBIDDEN_KEYWORDS.contains(word)) {
                    return null;
                }
            } else if (token.kind() == TokenKind.SYMBOL && ";".equals(token.text())) {
                return null;
            }
        }
        if (selectCount != 1) {
            return null;
        }
        int fromIndex = -1;
        for (int i = 1; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            if (token.kind() == TokenKind.WORD && token.depth() == 0
                    && "FROM".equalsIgnoreCase(token.text())) {
                fromIndex = i;
                break;
            }
        }
        if (fromIndex < 0) {
            return null;
        }
        String selectList = sql.substring(first.end(), tokens.get(fromIndex).start()).trim();
        List<String> projections = splitTopLevel(selectList, ',');
        if (projections.isEmpty() || projections.stream().anyMatch(StringUtil::isBlank)) {
            return null;
        }
        int cursor = fromIndex + 1;
        if (cursor >= tokens.size() || !isIdentifier(tokens.get(cursor))) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        parts.add(tokenIdentifier(tokens.get(cursor++)));
        while (cursor + 1 < tokens.size() && isSymbol(tokens.get(cursor), '.')
                && isIdentifier(tokens.get(cursor + 1))) {
            parts.add(tokenIdentifier(tokens.get(cursor + 1)));
            cursor += 2;
        }
        if (parts.size() > 3) {
            return null;
        }
        String table = parts.get(parts.size() - 1);
        String schema = parts.size() >= 2 ? parts.get(parts.size() - 2) : null;
        if (StringUtil.isBlank(table)) {
            return null;
        }
        if (cursor < tokens.size()) {
            Token next = tokens.get(cursor);
            if (next.kind() == TokenKind.WORD && "AS".equalsIgnoreCase(next.text())) {
                cursor++;
                if (cursor >= tokens.size() || !isIdentifier(tokens.get(cursor))) {
                    return null;
                }
                cursor++;
            } else if (isIdentifier(next) && !(next.kind() == TokenKind.WORD
                    && VIEW_TRAILING_CLAUSES.contains(next.text().toUpperCase(Locale.ROOT)))) {
                cursor++;
            }
        }
        if (cursor < tokens.size()) {
            Token next = tokens.get(cursor);
            if (next.depth() != 0 || next.kind() != TokenKind.WORD
                    || !VIEW_TRAILING_CLAUSES.contains(next.text().toUpperCase(Locale.ROOT))) {
                return null;
            }
        }
        return new ViewQuery(schema, table, projections);
    }

    /**
     * 判断投影表达式是否为通配列（* 或 表别名.*）。
     *
     * @param expression 投影表达式
     * @return 是否通配列
     */
    public static boolean isWildcardProjection(String expression) {
        if (StringUtil.isBlank(expression)) {
            return false;
        }
        return WILDCARD_PROJECTION.matcher(expression.trim()).matches();
    }

    /**
     * 提取简单列引用投影对应的源列名。
     * <p>
     * 仅处理“列引用”或“列引用 AS 别名 / 列引用 别名”形式的投影，
     * 计算表达式、函数、字面量等返回 null。
     *
     * @param expression 投影表达式
     * @return 源列名；非简单列引用返回 null
     */
    public static String projectionSourceColumn(String expression) {
        if (StringUtil.isBlank(expression)) {
            return null;
        }
        String value = expression.trim();
        String direct = simpleColumnName(value);
        if (direct != null) {
            return direct;
        }
        String source = stripProjectionAlias(value);
        return source == null ? null : simpleColumnName(source);
    }

    private static String stripProjectionAlias(String expression) {
        Matcher explicit = EXPLICIT_ALIAS.matcher(expression);
        if (explicit.matches()) {
            return explicit.group(1).trim();
        }
        Matcher implicit = IMPLICIT_ALIAS.matcher(expression);
        if (implicit.matches()) {
            return implicit.group(1).trim();
        }
        return null;
    }

    private static String simpleColumnName(String expression) {
        if (StringUtil.isBlank(expression)) {
            return null;
        }
        String value = expression.trim();
        if (!SIMPLE_COLUMN.matcher(value).matches()) {
            return null;
        }
        return lastIdentifier(value);
    }

    private static String lastIdentifier(String value) {
        int start = 0;
        boolean quoted = false;
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (!quoted) {
                if (current == '"') {
                    quoted = true;
                } else if (current == '.') {
                    start = i + 1;
                }
            } else if (current == '"') {
                if (i + 1 < value.length() && value.charAt(i + 1) == '"') {
                    i++;
                } else {
                    quoted = false;
                }
            }
        }
        return unquoteIdentifier(value.substring(start).trim());
    }

    private static List<Token> tokenize(String sql) {
        List<Token> tokens = new ArrayList<>();
        int depth = 0;
        int length = sql.length();
        int index = 0;
        while (index < length) {
            char current = sql.charAt(index);
            if (Character.isWhitespace(current)) {
                index++;
            } else if (current == '-' && index + 1 < length && sql.charAt(index + 1) == '-') {
                int end = sql.indexOf('\n', index + 2);
                index = end < 0 ? length : end + 1;
            } else if (current == '/' && index + 1 < length && sql.charAt(index + 1) == '*') {
                int end = sql.indexOf("*/", index + 2);
                index = end < 0 ? length : end + 2;
            } else if (current == '\'' || current == '"') {
                int end = skipQuoted(sql, index, current);
                TokenKind kind = current == '"' ? TokenKind.QUOTED : TokenKind.LITERAL;
                tokens.add(new Token(kind, sql.substring(index, end), depth, index, end));
                index = end;
            } else if (current == '(') {
                tokens.add(new Token(TokenKind.SYMBOL, "(", depth, index, index + 1));
                depth++;
                index++;
            } else if (current == ')') {
                depth--;
                if (depth < 0) {
                    return null;
                }
                tokens.add(new Token(TokenKind.SYMBOL, ")", depth, index, index + 1));
                index++;
            } else if (Character.isLetter(current) || current == '_') {
                int end = index + 1;
                while (end < length) {
                    char next = sql.charAt(end);
                    if (!Character.isLetterOrDigit(next) && next != '_' && next != '$') {
                        break;
                    }
                    end++;
                }
                tokens.add(new Token(TokenKind.WORD, sql.substring(index, end), depth, index, end));
                index = end;
            } else {
                tokens.add(new Token(TokenKind.SYMBOL, String.valueOf(current), depth, index, index + 1));
                index++;
            }
        }
        return depth == 0 ? tokens : null;
    }

    private static boolean isIdentifier(Token token) {
        return token != null && (token.kind() == TokenKind.WORD || token.kind() == TokenKind.QUOTED);
    }

    private static boolean isSymbol(Token token, char symbol) {
        return token != null && token.kind() == TokenKind.SYMBOL && token.text().length() == 1
                && token.text().charAt(0) == symbol;
    }

    private static String tokenIdentifier(Token token) {
        return token.kind() == TokenKind.QUOTED ? unquoteIdentifier(token.text()) : token.text();
    }

    private static String unquoteIdentifier(String name) {
        String value = StringUtil.blankToDefault(name, "").trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value;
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

    private static List<String> splitTopLevel(String value, char separator) {
        List<String> result = new ArrayList<>();
        int start = 0;
        int depth = 0;
        int index = 0;
        while (index < value.length()) {
            char current = value.charAt(index);
            if (current == '\'' || current == '"') {
                index = skipQuoted(value, index, current);
                continue;
            }
            if (current == '(') {
                depth++;
            } else if (current == ')') {
                depth--;
                if (depth < 0) {
                    return List.of();
                }
            } else if (current == separator && depth == 0) {
                result.add(value.substring(start, index).trim());
                start = index + 1;
            }
            index++;
        }
        if (depth != 0) {
            return List.of();
        }
        result.add(value.substring(start).trim());
        return result;
    }
}
