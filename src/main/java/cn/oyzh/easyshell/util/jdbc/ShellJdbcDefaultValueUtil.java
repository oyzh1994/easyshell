package cn.oyzh.easyshell.util.jdbc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 通用 JDBC 默认值工具。
 * <p>
 * 只解析数据库元数据返回的标准默认值定义，不绑定具体数据库产品：
 * 例如序列默认值 {@code nextval('seq'::regclass)}、{@code nextval('schema.seq')}，
 * 用于把表达式原文与数据库侧生成值区分开，并在插入后通过同一连接回读序列当前值。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class ShellJdbcDefaultValueUtil {

    /**
     * 序列取值表达式（忽略大小写，允许空白与换行）
     */
    private static final Pattern NEXTVAL_PATTERN = Pattern.compile("(?is)^nextval\\s*\\((.*)\\)$");

    /**
     * 构造ShellJdbcDefaultValueUtil实例
     */
    private ShellJdbcDefaultValueUtil() {
    }

    /**
     * 判断默认值定义是否为 {@code nextval(...)} 序列表达式。
     *
     * @param definition 默认值定义
     * @return 是序列表达式返回 true
     */
    public static boolean isNextval(Object definition) {
        return nextvalArgument(definition) != null;
    }

    /**
     * 提取 {@code nextval(...)} 的括号内参数原文。
     * <p>
     * 返回的原文（如 {@code 'seq_demo'::regclass}、{@code 'demo.seq_demo'}）
     * 可直接作为 {@code currval(...)} 的参数，保持数据库元数据中的类型转换与限定名不变。
     *
     * @param definition 默认值定义
     * @return 参数原文；默认值不是 {@code nextval(...)} 时返回 null
     */
    public static String nextvalArgument(Object definition) {
        if (!(definition instanceof CharSequence text)) {
            return null;
        }
        String expression = stripOuterParentheses(text.toString().trim());
        if (expression.isEmpty()) {
            return null;
        }
        Matcher matcher = NEXTVAL_PATTERN.matcher(expression);
        if (!matcher.matches()) {
            return null;
        }
        String argument = matcher.group(1).trim();
        return argument.isEmpty() ? null : argument;
    }

    /**
     * 去除包裹整个表达式的最外层括号。
     *
     * @param text 文本
     * @return 去括号后的文本
     */
    private static String stripOuterParentheses(String text) {
        String result = text == null ? "" : text.trim();
        while (result.length() >= 2 && result.charAt(0) == '('
                && result.charAt(result.length() - 1) == ')') {
            int depth = 0;
            boolean wrapsWhole = true;
            boolean inQuote = false;
            for (int index = 0; index < result.length(); index++) {
                char current = result.charAt(index);
                if (inQuote) {
                    if (current == '\'') {
                        if (index + 1 < result.length() && result.charAt(index + 1) == '\'') {
                            index++;
                            continue;
                        }
                        inQuote = false;
                    }
                    continue;
                }
                if (current == '\'') {
                    inQuote = true;
                } else if (current == '(') {
                    depth++;
                } else if (current == ')') {
                    depth--;
                    if (depth == 0 && index < result.length() - 1) {
                        wrapsWhole = false;
                        break;
                    }
                }
            }
            if (!wrapsWhole || depth != 0 || inQuote) {
                break;
            }
            result = result.substring(1, result.length() - 1).trim();
        }
        return result;
    }
}
