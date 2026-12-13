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
        int fences = 0;
        String[] lines = text.split("\\R", -1);
        for (String line : lines) {
            String stripped = line.stripLeading();
            if (stripped.startsWith("```") || stripped.startsWith("~~~")) {
                fences++;
            }
        }
        if ((fences & 1) != 0) {
            return false;
        }
        return (count(text, "**") & 1) == 0;
    }

    /**
     * 统计子串出现次数。
     *
     * @param source 源字符串
     * @param token  目标子串
     * @return 出现次数
     */
    private static int count(String source, String token) {
        int total = 0;
        int index = source.indexOf(token);
        while (index >= 0) {
            total++;
            index = source.indexOf(token, index + token.length());
        }
        return total;
    }
}
