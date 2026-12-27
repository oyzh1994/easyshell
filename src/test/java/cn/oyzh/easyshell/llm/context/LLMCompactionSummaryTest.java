package cn.oyzh.easyshell.llm.context;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMCompactionSummaryTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMCompactionSummaryTest {

    private static final LLMCompactionConfig CONFIG = LLMCompactionConfig.DEFAULT;

    @Test
    public void adoptsShorterSummaryAndCoversMessages() throws Exception {
        List<ChatMessage> covered = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            covered.add(UserMessage.from("用户要求 " + i + "：" + "很长的原始内容".repeat(20)));
        }
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < covered.size(); i++) {
            ids.add("m" + i);
        }
        LLMContextCompactor.Plan plan = new LLMContextCompactor.Plan(
                12, covered, ids, 1200, true);
        LLMCompactionSummary.Update update = LLMCompactionSummary.update(
                new LLMCompactionState(), plan, "用户要求：保持 12 项配置", CONFIG);

        assertTrue(update.adopted());
        assertTrue(update.summaryTokens() < update.originalTokens());
        assertEquals("用户要求：保持 12 项配置", update.state().getSummary());
        assertTrue(update.state().covers("m0"));
        assertTrue(update.state().covers("m11"));
        assertTrue(update.state().getUpdatedAt() > 0);
    }

    @Test
    public void reusesFallbackWhenModelSummaryMissing() {
        List<ChatMessage> covered = List.of(
                UserMessage.from("Deploy to staging"),
                AiMessage.from("Done."));
        LLMContextCompactor.Plan plan = new LLMContextCompactor.Plan(
                1, covered, List.of("a", "b"), 200, true);

        LLMCompactionSummary.Update update = LLMCompactionSummary.update(
                new LLMCompactionState(), plan, null, CONFIG);

        assertTrue(update.adopted());
        assertTrue(update.state().getSummary().contains("Deploy to staging"));
    }

    @Test
    public void refusesSummaryThatIsNotShorter() {
        List<ChatMessage> covered = List.of(UserMessage.from("short"));
        LLMContextCompactor.Plan plan = new LLMContextCompactor.Plan(
                1, covered, List.of("a"), 3, true);

        LLMCompactionSummary.Update update = LLMCompactionSummary.update(
                new LLMCompactionState(), plan, "a much longer summary than the original", CONFIG);

        assertFalse(update.adopted());
        assertTrue(update.state().isEmpty());
    }

    @Test
    public void mergesIncrementallyWithPreviousSummary() {
        List<ChatMessage> covered = List.of(UserMessage.from("new requirement ".repeat(30)));
        LLMContextCompactor.Plan plan = new LLMContextCompactor.Plan(
                1, covered, List.of("c"), 200, true);
        LLMCompactionState previous = new LLMCompactionState();
        previous.setSummary("earlier decision");
        previous.setSummaryTokens(10);

        LLMCompactionSummary.Update update = LLMCompactionSummary.update(
                previous, plan, "new requirement", CONFIG);

        assertTrue(update.adopted());
        assertTrue(update.state().getSummary().contains("earlier decision"));
        assertTrue(update.state().getSummary().contains("Newer segment"));
        assertTrue(update.state().covers("c"));
    }

    @Test
    public void nonCompactablePlanLeavesStateUntouched() {
        LLMCompactionState previous = new LLMCompactionState();
        previous.setSummary("kept");
        LLMContextCompactor.Plan plan = new LLMContextCompactor.Plan(
                0, List.of(), List.of(), 0, false);

        LLMCompactionSummary.Update update = LLMCompactionSummary.update(
                previous, plan, "ignored", CONFIG);

        assertFalse(update.adopted());
        assertEquals("kept", update.state().getSummary());
    }

    @Test
    public void modelSummarizerUsesChatModelResponse() throws Exception {
        AtomicReference<String> captured = new AtomicReference<>();
        ChatModel model = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                captured.set(request.messages().get(0).toString());
                return ChatResponse.builder().aiMessage(AiMessage.from("模型摘要")).build();
            }
        };

        String result = new LLMModelSummarizer(model).summarize("material", 512);

        assertEquals("模型摘要", result);
        assertTrue(captured.get().contains("Conversation material"));
        assertTrue(captured.get().contains("material"));
    }

    @Test
    public void modelSummarizerReturnsNullWhenResponseMissing() throws Exception {
        ChatModel model = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                return null;
            }
        };

        assertEquals(null, new LLMModelSummarizer(model).summarize("material", 512));
    }
}
