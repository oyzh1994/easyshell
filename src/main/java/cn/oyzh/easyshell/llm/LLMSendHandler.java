package cn.oyzh.easyshell.llm;

@FunctionalInterface
public interface LLMSendHandler {
    /**
     * 发送
     *
     * @param message 消息
     */
    void send(LLMMessage message);
}