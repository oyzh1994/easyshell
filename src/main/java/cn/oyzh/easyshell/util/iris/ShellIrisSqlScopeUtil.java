package cn.oyzh.easyshell.util.iris;

import cn.oyzh.common.util.StringUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * IRIS 非限定表引用 schema 补全工具
 * <p>IRIS Connection.setSchema 为 no-op 且 SET OPTION DEFAULT_SCHEMA 存在命名空间级计划缓存串 schema，
 * 通过词法扫描对 FROM/JOIN/UPDATE/INSERT INTO/DELETE FROM/TRUNCATE 后的非限定表名显式补 "schema". 前缀</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisSqlScopeUtil {

    private static final int TYPE_WORD = 1;

    private static final int TYPE_QUOTED = 2;

    private static final int TYPE_STRING = 3;

    private static final int TYPE_SYMBOL = 4;

    private static final Set<String> TABLE_STOP_WORDS = Set.of(
            "SELECT", "VALUES", "SET", "WHERE", "AS", "ON", "OF", "CASCADE", "RESTRICT", "DEFAULT",
            "NULL", "NO", "BEGIN", "END", "WITH", "GROUP", "ORDER", "LIMIT", "HAVING", "LEFT", "RIGHT",
            "INNER", "OUTER", "CROSS", "JOIN", "UNION");

    private ShellIrisSqlScopeUtil() {
    }

    /**
     * 为非限定表引用补全指定 schema 限定
     *
     * @param sql    原始 SQL
     * @param schema 目标 schema
     * @return 补全限定后的 SQL
     */
    public static String qualifyUnqualifiedTables(String sql, String schema) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema)) {
            return sql;
        }
        String quotedSchema = "\"" + schema.replace("\"", "\"\"") + "\"";
        List<Token> tokens = tokenize(sql);
        List<Integer> sig = new ArrayList<>();
        for (int i = 0; i < tokens.size(); i++) {
            sig.add(i);
        }
        Set<String> cteNames = collectCteNames(tokens, sig);
        for (int k = 0; k < sig.size(); k++) {
            Token t = tokens.get(sig.get(k));
            if (t.type != TYPE_WORD) {
                continue;
            }
            String up = t.text.toUpperCase(Locale.ROOT);
            int target = -1;
            if ("FROM".equals(up) || "JOIN".equals(up) || "UPDATE".equals(up)) {
                target = k + 1;
            } else if ("INSERT".equals(up) || "MERGE".equals(up)) {
                if (k + 1 < sig.size() && isWord(tokens.get(sig.get(k + 1)), "INTO")) {
                    target = k + 2;
                }
            } else if ("DELETE".equals(up)) {
                if (k + 1 < sig.size() && isWord(tokens.get(sig.get(k + 1)), "FROM")) {
                    target = k + 2;
                }
            } else if ("TRUNCATE".equals(up)) {
                if (k + 1 < sig.size() && isWord(tokens.get(sig.get(k + 1)), "TABLE")) {
                    target = k + 2;
                } else {
                    target = k + 1;
                }
            }
            if (target >= 0 && target < sig.size()) {
                qualifyAt(tokens, sig, target, quotedSchema, cteNames);
            }
        }
        StringBuilder out = new StringBuilder(sql.length() + 32);
        for (Token t : tokens) {
            out.append(t.sep).append(t.text);
        }
        return out.toString();
    }

    private static void qualifyAt(List<Token> tokens, List<Integer> sig, int pos, String quotedSchema, Set<String> cteNames) {
        Token t = tokens.get(sig.get(pos));
        if (t.type != TYPE_WORD && t.type != TYPE_QUOTED) {
            return;
        }
        if (t.type == TYPE_WORD && TABLE_STOP_WORDS.contains(t.text.toUpperCase(Locale.ROOT))) {
            return;
        }
        String bare = t.type == TYPE_QUOTED ? t.text.substring(1, t.text.length() - 1).replace("\"\"", "\"") : t.text;
        if (cteNames.contains(bare.toLowerCase(Locale.ROOT))) {
            return;
        }
        if (pos + 1 < sig.size() && ".".equals(tokens.get(sig.get(pos + 1)).text)) {
            return;
        }
        t.text = quotedSchema + "." + t.text;
    }

    private static Set<String> collectCteNames(List<Token> tokens, List<Integer> sig) {
        Set<String> names = new HashSet<>();
        for (int s = 0; s < sig.size(); s++) {
            if (!isWord(tokens.get(sig.get(s)), "WITH")) {
                continue;
            }
            int i = s + 1;
            if (i < sig.size() && isWord(tokens.get(sig.get(i)), "RECURSIVE")) {
                i++;
            }
            while (i < sig.size()) {
                Token nameToken = tokens.get(sig.get(i));
                if (nameToken.type != TYPE_WORD && nameToken.type != TYPE_QUOTED) {
                    break;
                }
                String bare = nameToken.type == TYPE_QUOTED
                        ? nameToken.text.substring(1, nameToken.text.length() - 1).replace("\"\"", "\"")
                        : nameToken.text;
                names.add(bare.toLowerCase(Locale.ROOT));
                i++;
                if (i < sig.size() && isSym(tokens.get(sig.get(i)), "(")) {
                    i = skipParens(tokens, sig, i);
                }
                if (i + 1 < sig.size() && isWord(tokens.get(sig.get(i)), "AS") && isSym(tokens.get(sig.get(i + 1)), "(")) {
                    i = skipParens(tokens, sig, i + 1);
                    if (i < sig.size() && isSym(tokens.get(sig.get(i)), ",")) {
                        i++;
                        continue;
                    }
                }
                break;
            }
        }
        return names;
    }

    private static int skipParens(List<Token> tokens, List<Integer> sig, int from) {
        int depth = 0;
        int i = from;
        while (i < sig.size()) {
            String text = tokens.get(sig.get(i)).text;
            if ("(".equals(text)) {
                depth++;
            } else if (")".equals(text)) {
                depth--;
                if (depth == 0) {
                    return i + 1;
                }
            }
            i++;
        }
        return i;
    }

    private static boolean isWord(Token t, String word) {
        return t.type == TYPE_WORD && word.equalsIgnoreCase(t.text);
    }

    private static boolean isSym(Token t, String sym) {
        return t.type == TYPE_SYMBOL && sym.equals(t.text);
    }

    private static List<Token> tokenize(String sql) {
        List<Token> list = new ArrayList<>();
        int n = sql.length();
        int i = 0;
        StringBuilder sep = new StringBuilder();
        while (i < n) {
            char c = sql.charAt(i);
            if (Character.isWhitespace(c)) {
                sep.append(c);
                i++;
                continue;
            }
            if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {
                while (i < n && sql.charAt(i) != '\n') {
                    sep.append(sql.charAt(i));
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                int end = sql.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                sep.append(sql, i, end);
                i = end;
                continue;
            }
            int start = i;
            int type;
            if (c == '\'') {
                type = TYPE_STRING;
                i++;
                while (i < n) {
                    if (sql.charAt(i) == '\'') {
                        if (i + 1 < n && sql.charAt(i + 1) == '\'') {
                            i += 2;
                            continue;
                        }
                        i++;
                        break;
                    }
                    i++;
                }
            } else if (c == '"') {
                type = TYPE_QUOTED;
                i++;
                while (i < n) {
                    if (sql.charAt(i) == '"') {
                        if (i + 1 < n && sql.charAt(i + 1) == '"') {
                            i += 2;
                            continue;
                        }
                        i++;
                        break;
                    }
                    i++;
                }
            } else if (Character.isLetter(c) || c == '_' || c == '%') {
                type = TYPE_WORD;
                i++;
                while (i < n) {
                    char ch = sql.charAt(i);
                    if (Character.isLetterOrDigit(ch) || ch == '_' || ch == '$' || ch == '#' || ch == '%') {
                        i++;
                    } else {
                        break;
                    }
                }
            } else {
                type = TYPE_SYMBOL;
                i++;
            }
            list.add(new Token(sep.toString(), sql.substring(start, i), type));
            sep.setLength(0);
        }
        if (!sep.isEmpty()) {
            list.add(new Token(sep.toString(), "", TYPE_SYMBOL));
        }
        return list;
    }

    private static class Token {

        private final String sep;

        private String text;

        private final int type;

        private Token(String sep, String text, int type) {
            this.sep = sep;
            this.text = text;
            this.type = type;
        }
    }
}
