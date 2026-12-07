package cn.oyzh.easyshell.llm.agent;

import cn.oyzh.common.util.StringUtil;
import java.util.List;

/**
 * One planned agent step.
 *
 * @author oyzh
 * @since 2026-11-21
 */
public record LLMAgentStep(int index,
                           String id,
                           LLMAgentType type,
                           String objective,
                           String reason,
                           List<String> dependsOn) {

    public LLMAgentStep {
        id = StringUtil.isBlank(id) ? "step-" + (index + 1) : id.trim();
        dependsOn = dependsOn == null ? List.of() : List.copyOf(dependsOn);
    }

    /**
     * 构造LLMAgentStep实例
     *
     * @param index 索引
     * @param type 类型
     * @param objective 参数
     * @param reason 参数
     */
    public LLMAgentStep(int index,
                        LLMAgentType type,
                        String objective,
                        String reason) {
        this(index, "step-" + (index + 1), type, objective, reason, List.of());
    }
}
