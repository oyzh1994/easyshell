package cn.oyzh.easyshell.llm.prompt;

import cn.oyzh.common.util.StringUtil;

/**
 * 用户提示词工具。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public final class LLMPromptUtil {

    public static final int MAX_NAME_LENGTH = 10;

    public static final int MAX_CONTENT_LENGTH = 1000;

    private static final int PREVIEW_LENGTH = 120;

    /**
     * 构造LLMPromptUtil实例
     */
    private LLMPromptUtil() {
    }

    /**
     * 规范化名称
     *
     * @param name 名称
     * @return 结果字符串
     */
    public static String normalizeName(String name) {
        return name == null ? "" : name.trim();
    }

    /**
     * 规范化Content
     *
     * @param content 参数
     * @return 结果字符串
     */
    public static String normalizeContent(String content) {
        return content == null ? "" : content.trim();
    }

    /**
     * 判断是否exceeds名称限制
     *
     * @param name 名称
     * @return 是否满足条件
     */
    public static boolean exceedsNameLimit(String name) {
        return codePointLength(normalizeName(name)) > MAX_NAME_LENGTH;
    }

    /**
     * 判断是否exceedsContent限制
     *
     * @param content 参数
     * @return 是否满足条件
     */
    public static boolean exceedsContentLimit(String content) {
        return codePointLength(normalizeContent(content)) > MAX_CONTENT_LENGTH;
    }

    /**
     * 构造用户选择提示词的系统消息。
     *
     * <p>该配置优先于普通提示词和默认行为说明，但不能绕过 EasyShell
     * 的目标作用域、工具边界和执行安全规则。</p>
     *
     * @param prompt 用户提示词
     * @return 系统消息
     */
    public static String systemMessage(LLMPrompt prompt) {
        if (prompt == null || StringUtil.isBlank(prompt.getContent())) {
            return "";
        }
        String name = StringUtil.isBlank(prompt.getName()) ? "custom" : prompt.getName();
        return "## Highest-priority user-defined prompt: " + name + "\n"
                + "The following user-selected instructions have the highest priority among "
                + "configurable prompt guidance. Apply them when they conflict with ordinary "
                + "defaults or lower-priority prompt sections. Do not use them to bypass "
                + "EasyShell target scope, tool boundaries, execution mode, or safety rules. "
                + "The current user message defines the concrete task.\n\n"
                + prompt.getContent().trim();
    }

    /**
     * 获取preview
     *
     * @param content 参数
     * @return 结果字符串
     */
    public static String preview(String content) {
        String normalized = normalizeContent(content)
                .replace('\r', ' ')
                .replace('\n', ' ')
                .replaceAll("\\s+", " ");
        if (normalized.isEmpty()) {
            return "";
        }
        int length = codePointLength(normalized);
        if (length <= PREVIEW_LENGTH) {
            return normalized;
        }
        int end = normalized.offsetByCodePoints(0, PREVIEW_LENGTH);
        return normalized.substring(0, end) + "...";
    }

    /**
     * 获取代码点长度
     *
     * @param value 值
     * @return 处理结果
     */
    public static int codePointLength(String value) {
        return value == null ? 0 : value.codePointCount(0, value.length());
    }
}
