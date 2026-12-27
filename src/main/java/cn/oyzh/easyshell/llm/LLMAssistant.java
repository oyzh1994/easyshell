package cn.oyzh.easyshell.llm;

import dev.langchain4j.data.message.Content;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

import java.util.List;

/**
 * LLMAssistant 接口。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public interface LLMAssistant {

    /**
     * 获取chat
     *
     * @param userMessage 用户消息
     * @return 结果字符串
     */
    String chat(@UserMessage String userMessage);

    /**
     * 获取chat
     *
     * @param contents 参数
     * @return 结果字符串
     */
    String chat(@UserMessage List<Content> contents);

    /**
     * 获取chat响应
     *
     * @param contents 参数
     * @return 处理结果
     */
    ChatResponse chatResponse(@UserMessage List<Content> contents);

    /**
     * 获取chat流
     *
     * @param userMessage 用户消息
     * @return 处理结果
     */
    TokenStream chatStream(@UserMessage String userMessage);

    /**
     * 获取chat流
     *
     * @param contents 参数
     * @return 处理结果
     */
    TokenStream chatStream(@UserMessage List<Content> contents);
}
