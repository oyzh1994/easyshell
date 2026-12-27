package cn.oyzh.easyshell.llm;

/**
 * LLMSendHandler 接口。
 *
 * @author oyzh
 * @since 2026-10-30
 */
@FunctionalInterface
public interface LLMSendHandler {
    /**
     * 发送
     *
     * @param message 消息
     */
    void send(LLMMessage message);
}