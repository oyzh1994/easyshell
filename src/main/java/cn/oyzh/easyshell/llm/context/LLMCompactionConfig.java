package cn.oyzh.easyshell.llm.context;

/**
 * Thresholds and limits for threshold-driven context compaction.
 *
 * <p>The trigger ratio is applied to the history token budget. Once history
 * grows beyond it, compaction tries to bring the view down to the target ratio
 * instead of dropping a fixed number of messages.</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class LLMCompactionConfig {

    public static final boolean DEFAULT_ENABLED = true;

    public static final double DEFAULT_TRIGGER_RATIO = 0.8;

    public static final double DEFAULT_TARGET_RATIO = 0.6;

    public static final int DEFAULT_RECENT_UNITS = 3;

    public static final int DEFAULT_TOOL_PREVIEW_CHARS = 120;

    public static final int DEFAULT_SUMMARY_MAX_TOKENS = 1024;

    public static final int DEFAULT_MAX_SUMMARY_CHARS = 4000;

    public static final int DEFAULT_MAX_MATERIAL_CHARS = 16_000;

    public static final LLMCompactionConfig DEFAULT = new LLMCompactionConfig(
            DEFAULT_ENABLED, DEFAULT_TRIGGER_RATIO, DEFAULT_TARGET_RATIO,
            DEFAULT_RECENT_UNITS, DEFAULT_TOOL_PREVIEW_CHARS,
            DEFAULT_SUMMARY_MAX_TOKENS, DEFAULT_MAX_SUMMARY_CHARS,
            DEFAULT_MAX_MATERIAL_CHARS);

    private final boolean enabled;

    private final double triggerRatio;

    private final double targetRatio;

    private final int recentUnits;

    private final int toolPreviewChars;

    private final int summaryMaxTokens;

    private final int maxSummaryChars;

    private final int maxMaterialChars;

    /**
     * 构造LLMCompactionConfig实例
     *
     * @param enabled          是否启用
     * @param triggerRatio     触发比例
     * @param targetRatio      目标比例
     * @param recentUnits      保留单元数
     * @param toolPreviewChars 工具预览字符数
     * @param summaryMaxTokens 摘要最大令牌数
     * @param maxSummaryChars  摘要最大字符数
     * @param maxMaterialChars 摘要材料最大字符数
     */
    public LLMCompactionConfig(boolean enabled,
                               double triggerRatio,
                               double targetRatio,
                               int recentUnits,
                               int toolPreviewChars,
                               int summaryMaxTokens,
                               int maxSummaryChars,
                               int maxMaterialChars) {
        if (triggerRatio <= 0 || triggerRatio > 1) {
            throw new IllegalArgumentException("triggerRatio must be in (0, 1]");
        }
        if (targetRatio <= 0 || targetRatio >= triggerRatio) {
            throw new IllegalArgumentException("targetRatio must be in (0, triggerRatio)");
        }
        if (recentUnits < 1) {
            throw new IllegalArgumentException("recentUnits must be >= 1");
        }
        if (toolPreviewChars < 40) {
            throw new IllegalArgumentException("toolPreviewChars must be >= 40");
        }
        this.enabled = enabled;
        this.triggerRatio = triggerRatio;
        this.targetRatio = targetRatio;
        this.recentUnits = recentUnits;
        this.toolPreviewChars = toolPreviewChars;
        this.summaryMaxTokens = Math.max(256, summaryMaxTokens);
        this.maxSummaryChars = Math.max(512, maxSummaryChars);
        this.maxMaterialChars = Math.max(2000, maxMaterialChars);
    }

    /**
     * 是否启用
     *
     * @return 结果
     */
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * 获取触发比例
     *
     * @return 结果
     */
    public double triggerRatio() {
        return this.triggerRatio;
    }

    /**
     * 获取目标比例
     *
     * @return 结果
     */
    public double targetRatio() {
        return this.targetRatio;
    }

    /**
     * 获取保留单元数
     *
     * @return 结果
     */
    public int recentUnits() {
        return this.recentUnits;
    }

    /**
     * 获取工具预览字符数
     *
     * @return 结果
     */
    public int toolPreviewChars() {
        return this.toolPreviewChars;
    }

    /**
     * 获取摘要最大令牌数
     *
     * @return 结果
     */
    public int summaryMaxTokens() {
        return this.summaryMaxTokens;
    }

    /**
     * 获取摘要最大字符数
     *
     * @return 结果
     */
    public int maxSummaryChars() {
        return this.maxSummaryChars;
    }

    /**
     * 获取摘要材料最大字符数
     *
     * @return 结果
     */
    public int maxMaterialChars() {
        return this.maxMaterialChars;
    }

    /**
     * 是否已达到触发阈值
     *
     * @param estimatedTokens 估算令牌数
     * @param budget          令牌预算
     * @return 结果
     */
    public boolean shouldCompact(long estimatedTokens, int budget) {
        if (!this.enabled || budget <= 0) {
            return false;
        }
        return estimatedTokens >= this.triggerRatio * budget;
    }

    /**
     * 压缩目标预算
     *
     * @param budget 令牌预算
     * @return 结果
     */
    public int targetBudget(int budget) {
        return (int) Math.max(1, Math.floor(this.targetRatio * Math.max(1, budget)));
    }
}
