package cn.oyzh.easyshell.qa;

import java.util.ArrayList;
import java.util.List;

/**
 * 测试脚本切分器：把 docker/init SQL 拆成可逐条执行的语句。
 *
 * <p>支持行注释、单引号字符串、双引号标识符和 $$ 例程体；深度表设计 fixture
 * 只使用简单语句，但保留 $$ 处理以便后续接入完整 init.sql。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class SqlScriptSupport {

    private SqlScriptSupport() {
    }

    /**
     * 按分号切分脚本，忽略注释与字符串中的分号。
     *
     * @param script SQL 脚本
     * @return 语句列表
     */
    public static List<String> statements(String script) {
        List<String> result = new ArrayList<>();
        if (script == null || script.isBlank()) {
            return result;
        }
        StringBuilder current = new StringBuilder();
        boolean singleQuote = false;
        boolean doubleQuote = false;
        boolean dollarBody = false;
        boolean lineComment = false;
        boolean blockComment = false;
        for (int i = 0; i < script.length(); i++) {
            char c = script.charAt(i);
            char next = i + 1 < script.length() ? script.charAt(i + 1) : 0;
            if (lineComment) {
                if (c == '\n') {
                    lineComment = false;
                    current.append('\n');
                }
                continue;
            }
            if (blockComment) {
                if (c == '*' && next == '/') {
                    blockComment = false;
                    i++;
                }
                continue;
            }
            if (!singleQuote && !doubleQuote && !dollarBody) {
                if (c == '-' && next == '-') {
                    lineComment = true;
                    i++;
                    continue;
                }
                if (c == '/' && next == '*') {
                    blockComment = true;
                    i++;
                    continue;
                }
                if (c == '$' && next == '$') {
                    dollarBody = true;
                    current.append(c).append(next);
                    i++;
                    continue;
                }
            }
            if (dollarBody) {
                current.append(c);
                if (c == '$' && next == '$') {
                    current.append(next);
                    dollarBody = false;
                    i++;
                }
                continue;
            }
            if (c == '\'' && !doubleQuote) {
                singleQuote = !singleQuote;
                current.append(c);
                continue;
            }
            if (c == '"' && !singleQuote) {
                doubleQuote = !doubleQuote;
                current.append(c);
                continue;
            }
            if (c == ';' && !singleQuote && !doubleQuote) {
                String statement = current.toString().trim();
                if (!statement.isEmpty()) {
                    result.add(statement);
                }
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        String last = current.toString().trim();
        if (!last.isEmpty()) {
            result.add(last);
        }
        return result;
    }
}
