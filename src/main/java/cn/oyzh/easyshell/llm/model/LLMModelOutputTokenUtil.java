package cn.oyzh.easyshell.llm.model;

import cn.oyzh.easyshell.llm.LLMParameterUtil;

import java.util.List;

/**
 * Supported model output-token values.
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class LLMModelOutputTokenUtil {

    public static final int DEFAULT_TOKENS = LLMParameterUtil.DEFAULT_MAX_OUTPUT_TOKENS;

    public static final List<Integer> OPTIONS = List.of(
            2 * 1024,
            4 * 1024,
            8 * 1024,
            16 * 1024,
            32 * 1024,
            64 * 1024,
            128 * 1024);

    /**
     * 构造LLMModelOutputTokenUtil实例
     */
    private LLMModelOutputTokenUtil() {
    }

    /**
     * Normalizes a configured value to one of the supported values.
     *
     * @param tokens configured token count
     * @return supported token count
     */
    public static int normalize(int tokens) {
        return OPTIONS.contains(tokens) ? tokens : DEFAULT_TOKENS;
    }

    /**
     * Formats an output-token option for menus and tables.
     *
     * @param tokens token count
     * @return compact label
     */
    public static String label(int tokens) {
        return LLMModelContextWindowUtil.formatTokens(tokens);
    }
}
