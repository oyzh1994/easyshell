package cn.oyzh.easyshell.llm.context;

import cn.oyzh.easyshell.llm.token.LLMTokenEstimator;
import cn.oyzh.common.log.JulLog;

/**
 * Incremental summary merging and adoption decision.
 *
 * <p>A new summary is accepted only when it is shorter than the text it would
 * replace. This prevents compaction from making the request larger.</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class LLMCompactionSummary {

    /**
     * 构造LLMCompactionSummary实例
     */
    private LLMCompactionSummary() {
    }

    /**
     * 合并新摘要并决定是否采用。
     *
     * @param previous       旧状态
     * @param plan           压缩规划
     * @param generated      模型摘要，可为空
     * @param config         配置
     * @return 更新结果
     */
    public static Update update(LLMCompactionState previous,
                                LLMContextCompactor.Plan plan,
                                String generated,
                                LLMCompactionConfig config) {
        LLMCompactionState base = previous == null ? new LLMCompactionState() : previous;
        if (plan == null || !plan.compactable() || plan.coveredIds().isEmpty()
                || plan.coveredIds().stream().noneMatch(id -> id != null && !id.isEmpty())) {
            return new Update(base.copy(), false, 0, 0);
        }
        long originalTokens = base.getSummaryTokens() + plan.coveredTokens();
        String segment = generated;
        if (segment == null || segment.isBlank()) {
            segment = LLMContextCompactor.fallbackSummary(plan.coveredMessages(), config);
        }
        segment = clip(segment, config.maxSummaryChars());
        if (segment.isEmpty()) {
            return new Update(base.copy(), false, originalTokens, 0);
        }
        String merged = base.getSummary().isBlank()
                ? segment
                : base.getSummary().trim() + "\n\nNewer segment:\n" + segment;
        merged = clip(merged, config.maxSummaryChars());
        long summaryTokens = LLMTokenEstimator.estimateText(merged);
        if (summaryTokens >= originalTokens) {
            JulLog.info("llm context compaction skipped: summary not shorter, "
                            + "original={}, summary={}",
                    originalTokens, summaryTokens);
            return new Update(base.copy(), false, originalTokens, summaryTokens);
        }
        LLMCompactionState result = base.copy();
        result.setSummary(merged);
        result.setSummaryTokens(summaryTokens);
        result.addCoveredMessageIds(plan.coveredIds());
        result.setUpdatedAt(System.currentTimeMillis());
        return new Update(result, true, originalTokens, summaryTokens);
    }

    private static String clip(String value, int maxChars) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String normalized = value.trim();
        return normalized.length() <= maxChars
                ? normalized : normalized.substring(0, Math.max(0, maxChars - 1)) + "…";
    }

    /**
     * 更新结果。
     *
     * @param state          新状态
     * @param adopted        是否采用
     * @param originalTokens 原文令牌数
     * @param summaryTokens  摘要令牌数
     */
    public record Update(LLMCompactionState state,
                         boolean adopted,
                         long originalTokens,
                         long summaryTokens) {
    }
}
