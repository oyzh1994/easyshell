package cn.oyzh.easyshell.llm.agent;

/**
 * Agent progress and streaming callbacks.
 *
 * @author oyzh
 * @since 2026-11-21
 */
public interface LLMAgentListener {

    /**
     * 执行on事件处理
     *
     * @param event 事件
     */
    default void onEvent(LLMAgentEvent event) {
    }

    /**
     * 执行onPartialThinking处理
     *
     * @param text 文本
     */
    default void onPartialThinking(String text) {
    }

    /**
     * 执行onPartial响应处理
     *
     * @param text 文本
     */
    default void onPartialResponse(String text) {
    }

    /**
     * Receives a snapshot whenever an agent stage starts or changes.
     *
     * @param trace agent trace snapshot
     */
    default void onAgentTrace(LLMAgentTrace trace) {
    }
}
