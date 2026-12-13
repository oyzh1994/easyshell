package cn.oyzh.easyshell.llm.context;

/**
 * Produces a compact summary of a covered conversation segment.
 *
 * <p>The summarizer is deliberately isolated so tests and environments without
 * a model can supply a deterministic implementation.</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@FunctionalInterface
public interface LLMCompactionSummarizer {

    /**
     * 摘要
     *
     * @param material   摘要材料
     * @param maxTokens  最大令牌数
     * @return 摘要，失败时返回 null 或空串
     * @throws Exception 摘要失败
     */
    String summarize(String material, int maxTokens) throws Exception;
}
