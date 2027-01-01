package cn.oyzh.easyshell.phoenix;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phoenix SQL 文本规整与视图 DDL 解析工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class PhoenixSqlUtil {

    private static final Pattern CREATE_VIEW = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(OR\\s+REPLACE\\s+)?(?:TEMP(?:ORARY)?\\s+)?VIEW\\s+"
                    + "(\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)\\s+AS\\s+(.+?)\\s*;?\\s*$");

    private static final Set<String> END_FROM_KEYWORDS = Set.of(
            "WHERE", "GROUP", "HAVING", "ORDER", "LIMIT", "OFFSET", "WINDOW",
            "QUALIFY", "UNION", "INTERSECT", "EXCEPT", "FETCH", "FOR", "RETURNING");

    private PhoenixSqlUtil() {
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
     * 规整待执行的 Phoenix SQL 语句（去除首尾空白并补齐语句分隔）。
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
     * 替换查询 SQL 中指定表的引用名。
     * <p>
     * 仅在 FROM / JOIN / FROM 列表关系位置替换表标识符，跳过字符串与注释；
     * 支持未限定模式以及已限定模式的表引用，保留原模式前缀与其它 SQL 文本。
     *
     * @param sql          SQL 语句
     * @param schema       表所在模式
     * @param sourceTable  源表名
     * @param targetTable  目标表名
     * @return 替换后的 SQL
     */
    public static String replaceTableReference(String sql, String schema, String sourceTable, String targetTable) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(sourceTable) || StringUtil.isBlank(targetTable)
                || StringUtil.equalsIgnoreCase(sourceTable.trim(), targetTable.trim())) {
            return sql;
        }
        List<Token> tokens = tokenize(sql);
        if (tokens == null || tokens.isEmpty()) {
            return sql;
        }
        String source = sourceTable.trim();
        String targetToken = quoteIdentifier(targetTable.trim());
        String normalizedSchema = StringUtil.blankToDefault(schema, "").trim();
        List<TextReplacement> replacements = new ArrayList<>();
        boolean[] relationScope = new boolean[tokens.size() + 2];
        boolean[] inFrom = new boolean[tokens.size() + 2];
        relationScope[0] = true;
        int index = 0;
        while (index < tokens.size()) {
            Token token = tokens.get(index);
            int depth = token.depth();
            if (token.kind() == TokenKind.SYMBOL && "(".equals(token.text())) {
                Token next = index + 1 < tokens.size() ? tokens.get(index + 1) : null;
                relationScope[depth + 1] = next != null && next.kind() == TokenKind.WORD
                        && ("SELECT".equalsIgnoreCase(next.text()) || "WITH".equalsIgnoreCase(next.text()));
                inFrom[depth + 1] = false;
                index++;
                continue;
            }
            if (depth >= relationScope.length || !relationScope[depth]) {
                index++;
                continue;
            }
            if (token.kind() == TokenKind.WORD) {
                String word = token.text().toUpperCase(Locale.ROOT);
                if ("FROM".equals(word)) {
                    inFrom[depth] = true;
                    index = renameRelation(tokens, index + 1, depth, normalizedSchema,
                            source, targetToken, replacements);
                    continue;
                }
                if ("JOIN".equals(word)) {
                    index = renameRelation(tokens, index + 1, depth, normalizedSchema,
                            source, targetToken, replacements);
                    continue;
                }
                if (END_FROM_KEYWORDS.contains(word)) {
                    inFrom[depth] = false;
                }
            } else if (token.kind() == TokenKind.SYMBOL && ",".equals(token.text()) && inFrom[depth]) {
                index = renameRelation(tokens, index + 1, depth, normalizedSchema,
                        source, targetToken, replacements);
                continue;
            }
            index++;
        }
        if (replacements.isEmpty()) {
            return sql;
        }
        StringBuilder builder = new StringBuilder(sql);
        for (int i = replacements.size() - 1; i >= 0; i--) {
            TextReplacement replacement = replacements.get(i);
            builder.replace(replacement.start(), replacement.end(), replacement.text());
        }
        return builder.toString();
    }

    /**
     * 收集关系位置的表引用替换
     *
     * @param tokens        词元
     * @param start         起始位置
     * @param depth         当前层级
     * @param schema        表所在模式
     * @param sourceTable   源表名
     * @param targetToken   目标表标识符
     * @param replacements  替换列表
     * @return 下一个待处理词元位置
     */
    private static int renameRelation(List<Token> tokens, int start, int depth, String schema,
                                      String sourceTable, String targetToken, List<TextReplacement> replacements) {
        int cursor = start;
        while (cursor < tokens.size()) {
            Token token = tokens.get(cursor);
            if (token.depth() != depth) {
                return cursor;
            }
            if (token.kind() == TokenKind.WORD && "LATERAL".equalsIgnoreCase(token.text())) {
                cursor++;
                continue;
            }
            break;
        }
        if (cursor >= tokens.size()) {
            return cursor;
        }
        Token first = tokens.get(cursor);
        if (first.depth() != depth || (first.kind() != TokenKind.WORD && first.kind() != TokenKind.QUOTED)) {
            return cursor;
        }
        if (first.kind() == TokenKind.WORD) {
            String word = first.text().toUpperCase(Locale.ROOT);
            if ("VALUES".equalsIgnoreCase(word) || "UNNEST".equalsIgnoreCase(word)) {
                return cursor;
            }
        }
        List<Token> parts = new ArrayList<>();
        parts.add(first);
        int end = cursor + 1;
        while (end + 1 < tokens.size()) {
            Token dot = tokens.get(end);
            Token next = tokens.get(end + 1);
            if (dot.depth() == depth && next.depth() == depth && isSymbol(dot, '.') && isIdentifier(next)) {
                parts.add(next);
                end += 2;
            } else {
                break;
            }
        }
        if (end < tokens.size() && tokens.get(end).depth() == depth && isSymbol(tokens.get(end), '(')) {
            return cursor;
        }
        Token tableToken = parts.get(parts.size() - 1);
        if (StringUtil.equalsIgnoreCase(tokenIdentifier(tableToken), sourceTable)) {
            boolean matched = parts.size() == 1;
            if (parts.size() >= 2) {
                matched = StringUtil.equalsIgnoreCase(schema, tokenIdentifier(parts.get(parts.size() - 2)));
            }
            if (matched) {
                replacements.add(new TextReplacement(tableToken.start(), tableToken.end(), targetToken));
            }
        }
        return end;
    }

    /**
     * 为查询语句中未限定模式的表引用补全模式。
     * <p>
     * 仅处理 FROM / JOIN / FROM 列表中的单表名引用，已限定模式的引用、
     * 子查询、表函数以及 WITH 查询保持原样。
     *
     * @param sql    查询 SQL
     * @param schema 模式
     * @return 处理后的 SQL
     */
    public static String qualifyRelations(String sql, String schema) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema)
                || PhoenixDdlUtil.isDefaultSchema(schema)) {
            return sql;
        }
        List<Token> tokens = tokenize(sql);
        if (tokens == null || tokens.isEmpty()) {
            return sql;
        }
        for (Token token : tokens) {
            if (token.kind() == TokenKind.WORD && "WITH".equalsIgnoreCase(token.text())) {
                return sql;
            }
        }
        String targetSchema = schema.trim();
        String prefix = quoteIdentifier(targetSchema) + ".";
        List<Integer> insertions = new ArrayList<>();
        boolean[] relationScope = new boolean[tokens.size() + 2];
        boolean[] inFrom = new boolean[tokens.size() + 2];
        relationScope[0] = true;
        int index = 0;
        while (index < tokens.size()) {
            Token token = tokens.get(index);
            int depth = token.depth();
            if (token.kind() == TokenKind.SYMBOL && "(".equals(token.text())) {
                Token next = index + 1 < tokens.size() ? tokens.get(index + 1) : null;
                relationScope[depth + 1] = next != null && next.kind() == TokenKind.WORD
                        && ("SELECT".equalsIgnoreCase(next.text()) || "WITH".equalsIgnoreCase(next.text()));
                inFrom[depth + 1] = false;
                index++;
                continue;
            }
            if (!relationScope[depth] || depth >= relationScope.length) {
                index++;
                continue;
            }
            if (token.kind() == TokenKind.WORD) {
                String word = token.text().toUpperCase(Locale.ROOT);
                if ("FROM".equalsIgnoreCase(word)) {
                    inFrom[depth] = true;
                    index = collectRelation(tokens, index + 1, depth, prefix, insertions);
                    continue;
                }
                if ("JOIN".equalsIgnoreCase(word)) {
                    index = collectRelation(tokens, index + 1, depth, prefix, insertions);
                    continue;
                }
                if (END_FROM_KEYWORDS.contains(word)) {
                    inFrom[depth] = false;
                }
            } else if (token.kind() == TokenKind.SYMBOL && ",".equals(token.text()) && inFrom[depth]) {
                index = collectRelation(tokens, index + 1, depth, prefix, insertions);
                continue;
            }
            index++;
        }
        if (insertions.isEmpty()) {
            return sql;
        }
        StringBuilder builder = new StringBuilder(sql);
        for (int i = insertions.size() - 1; i >= 0; i--) {
            builder.insert(insertions.get(i), prefix);
        }
        return builder.toString();
    }

    /**
     * 收集 FROM/JOIN 后的表引用位置
     *
     * @param tokens     词元
     * @param start      起始位置
     * @param depth      当前层级
     * @param prefix     模式前缀
     * @param knownTypes 已知类型名
     * @param insertions 待插入位置
     * @return 下一个待处理词元位置
     */
    private static int collectRelation(List<Token> tokens, int start, int depth, String prefix,
                                       List<Integer> insertions) {
        int cursor = start;
        while (cursor < tokens.size()) {
            Token token = tokens.get(cursor);
            if (token.depth() != depth) {
                return cursor;
            }
            if (token.kind() == TokenKind.WORD && "LATERAL".equalsIgnoreCase(token.text())) {
                cursor++;
                continue;
            }
            break;
        }
        if (cursor >= tokens.size()) {
            return cursor;
        }
        Token first = tokens.get(cursor);
        if (first.depth() != depth || (first.kind() != TokenKind.WORD && first.kind() != TokenKind.QUOTED)) {
            return cursor;
        }
        if (first.kind() == TokenKind.WORD) {
            String word = first.text().toUpperCase(Locale.ROOT);
            if ("VALUES".equalsIgnoreCase(word) || "UNNEST".equalsIgnoreCase(word)) {
                return cursor;
            }
        }
        List<String> parts = new ArrayList<>();
        parts.add(tokenIdentifier(first));
        int end = cursor + 1;
        while (end + 1 < tokens.size()) {
            Token dot = tokens.get(end);
            Token next = tokens.get(end + 1);
            if (dot.depth() == depth && next.depth() == depth && isSymbol(dot, '.') && isIdentifier(next)) {
                parts.add(tokenIdentifier(next));
                end += 2;
            } else {
                break;
            }
        }
        if (end < tokens.size() && tokens.get(end).depth() == depth && isSymbol(tokens.get(end), '(')) {
            return cursor;
        }
        if (parts.size() == 1) {
            insertions.add(first.start());
        }
        return end;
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

    /**
     * 简单视图查询解析结果
     *
     * @param schema      基表所在模式（定义中未限定则为 null，使用视图所在模式）
     * @param table       基表名
     * @param projections 各投影列表达式
     */
    public record ViewQuery(String schema, String table, List<String> projections) {
    }

    /**
     * SQL 文本替换片段
     *
     * @param start 起始位置
     * @param end   结束位置
     * @param text  替换文本
     */
    private record TextReplacement(int start, int end, String text) {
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
