package cn.oyzh.easyshell.test.llm;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

/**
 * Assistant 测试类。
 *
 * @author oyzh
 * @since 2026-10-30
 */
interface Assistant {
    /**
     * 获取chat
     *
     * @param sessionId 会话标识
     * @param userMessage 用户消息
     * @return 结果字符串
     */
    String chat(@MemoryId String sessionId, @UserMessage String userMessage);

    /**
     * 获取chat流
     *
     * @param sessionId 会话标识
     * @param userMessage 用户消息
     * @return 处理结果
     */
    TokenStream chatStream(@MemoryId String sessionId, @UserMessage String userMessage);
}