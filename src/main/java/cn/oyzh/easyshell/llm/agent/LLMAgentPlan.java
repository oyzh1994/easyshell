package cn.oyzh.easyshell.llm.agent;

import java.util.List;

/**
 * Supervisor plan.
 *
 * @author oyzh
 * @since 2026-11-21
 */
public record LLMAgentPlan(String objective, List<LLMAgentStep> steps) {

    public LLMAgentPlan {
        steps = List.copyOf(steps);
    }

    /**
     * 判断是否composite
     *
     * @return 是否满足条件
     */
    public boolean composite() {
        return this.steps.size() > 1;
    }
}
