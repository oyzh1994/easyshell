package cn.oyzh.easyshell.fx.llm;

/**
 * LLM 流式文本的 Markdown 结构完整性判定。
 * <p>
 * 流式输出时，正文常常停在半截代码块或半截粗体处。此时做全量语法高亮与折叠扫描，
 * 会得到不稳定的中间解析结果并引起布局抖动。这里只保守检测最容易造成抖动的两类结构：
 * 未闭合的代码围栏（``` / ~~~）与未闭合的粗体标记（**）。
 * <p>
 * 无法判断或结构完整时一律返回 {@code true}，让渲染尽快落到屏幕上；配合调用方的
 * 连续延后上限，保证任何情况下最终内容都会被渲染。
 * <p>
 * 纯逻辑、无 JavaFX 依赖，便于单独测试。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public final class LLMMarkdownStructureUtil {

    private LLMMarkdownStructureUtil() {
    }

    /**
     * 判断 Markdown 结构是否完整。
     *
     * @param text 当前完整文本
     * @return 结构完整返回 true
     */
    public static boolean isComplete(String text) {
        if (text == null || text.isEmpty()) {
            return true;
        }
        int length = text.length();
        int fences = 0;
        int lineStart = 0;
        while (lineStart <= length) {
            int lineEnd = lineStart;
            while (lineEnd < length) {
                char ch = text.charAt(lineEnd);
                if (ch == '\n' || ch == '\r' || ch == '\u0085' || ch == '\u2028'
                        || ch == '\u2029' || ch == '\u000B' || ch == '\f') {
                    break;
                }
                lineEnd++;
            }
            // 统计该行去除前导空白后的内容是否以代码围栏标记开头
            int p = lineStart;
            while (p < lineEnd && Character.isWhitespace(text.charAt(p))) {
                p++;
            }
            if (lineEnd - p >= 3) {
                char fence = text.charAt(p);
                if ((fence == '`' || fence == '~')
                        && text.charAt(p + 1) == fence
                        && text.charAt(p + 2) == fence) {
                    fences++;
                }
            }
            if (lineEnd >= length) {
                break;
            }
            char lineBreak = text.charAt(lineEnd);
            lineEnd++;
            if (lineBreak == '\r' && lineEnd < length && text.charAt(lineEnd) == '\n') {
                lineEnd++;
            }
            lineStart = lineEnd;
        }
        if ((fences & 1) != 0) {
            return false;
        }
        // 仅统计 "**" 出现次数的奇偶性，无需构造额外数组
        int boldParity = 0;
        int index = 0;
        while ((index = text.indexOf("**", index)) >= 0) {
            boldParity ^= 1;
            index += 2;
        }
        return boldParity == 0;
    }
}
