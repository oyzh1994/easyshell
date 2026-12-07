package cn.oyzh.easyshell.llm.agent;

import cn.oyzh.common.util.StringUtil;
import dev.langchain4j.model.chat.response.ChatResponse;

/**
 * Result produced by one agent worker.
 *
 * @author oyzh
 * @since 2026-11-21
 */
public record LLMAgentStepResult(LLMAgentStep step,
                                 String output,
                                 String error,
                                 ChatResponse response) {

    /**
     * 判断是否failed
     *
     * @return 是否满足条件
     */
    public boolean failed() {
        return this.error != null || StringUtil.isBlank(this.output);
    }
}
