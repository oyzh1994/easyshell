package cn.oyzh.easyshell.llm.context;

import cn.oyzh.easyshell.llm.token.LLMTokenAwareChatMemory;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMCompactionFlowTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMCompactionFlowTest {

    @Test
    public void compactedViewFeedsTokenAwareMemoryWithoutLosingLatestUser() throws Exception {
        List<ChatMessage> history = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            history.add(UserMessage.from("第 " + i + " 轮约束：使用 PostgreSQL"));
            history.add(AiMessage.from("第 " + i + " 轮回复：" + "详细说明".repeat(30)));
            ids.add("u" + i);
            ids.add("a" + i);
        }
        String lastUserText = "最后一个问题：下一步做什么？";
        history.add(UserMessage.from(lastUserText));
        ids.add("last-user");

        String sessionId = "flow-test";
        LLMCompactionService.get().clear(sessionId);
        LLMCompactionConfig config = new LLMCompactionConfig(
                true, 0.01, 0.005, 3, 120, 512, 2000, 8000);
        LLMCompactionService.get().updateAsync(sessionId, history, ids, 10_000, config,
                (material, maxTokens) -> "历史约束：使用 PostgreSQL，共 20 轮", null)
                .get(10, TimeUnit.SECONDS);

        LLMCompactionState state = LLMCompactionService.get().state(sessionId);
        assertFalse(state.isEmpty());
        List<ChatMessage> view = LLMContextCompactor.buildView(history, ids, state, config);

        LLMTokenAwareChatMemory memory = LLMTokenAwareChatMemory.builder()
                .id(sessionId)
                .maxMessages(20)
                .maxTokens(10_000)
                .build();
        memory.set(view);
        List<ChatMessage> modelMessages = memory.messages();

        boolean hasSummary = modelMessages.stream()
                .filter(UserMessage.class::isInstance)
                .map(message -> ((UserMessage) message).singleText())
                .anyMatch(text -> text.contains("<conversation_summary>")
                        && text.contains("使用 PostgreSQL"));
        assertTrue(hasSummary);
        assertTrue(((UserMessage) modelMessages.get(modelMessages.size() - 1))
                .singleText().endsWith(lastUserText));
        assertFalse(modelMessages.stream()
                .filter(UserMessage.class::isInstance)
                .map(message -> ((UserMessage) message).singleText())
                .anyMatch(text -> text.contains("第 0 轮约束")));
        assertTrue(modelMessages.size() <= 20);
        assertTrue(memory.lastTrim().latestUserPreserved());
        LLMCompactionService.get().clear(sessionId);
    }

    @Test
    public void tokenWindowNeverDropsRollingSummary() {
        LLMTokenAwareChatMemory memory = LLMTokenAwareChatMemory.builder()
                .id("summary-window")
                .maxMessages(3)
                .maxTokens(10_000)
                .build();
        memory.add(UserMessage.from(LLMContextCompactor.wrapSummary("用户约束：不要改生产配置")));
        for (int index = 0; index < 8; index++) {
            memory.add(UserMessage.from("第 " + index + " 轮"));
            memory.add(AiMessage.from("回复 " + index));
        }

        List<ChatMessage> result = memory.messages();

        boolean hasSummary = result.stream()
                .filter(UserMessage.class::isInstance)
                .map(message -> ((UserMessage) message).singleText())
                .anyMatch(text -> text.contains("<conversation_summary>")
                        && text.contains("不要改生产配置"));
        assertTrue(hasSummary);
        assertTrue(memory.lastTrim().latestUserPreserved());
    }
}
