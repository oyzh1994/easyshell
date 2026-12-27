package cn.oyzh.easyshell.llm.context;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMContextCompactorTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMContextCompactorTest {

    private static final LLMCompactionConfig CONFIG =
            new LLMCompactionConfig(true, 0.8, 0.6, 2, 40, 512, 2000, 8000);

    @Test
    public void unitizeGroupsToolCallsWithResults() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call-1").name("read_file").arguments("{\"path\":\"a.txt\"}").build();
        List<ChatMessage> messages = List.of(
                UserMessage.from("read it"),
                AiMessage.from(List.of(request)),
                ToolExecutionResultMessage.from(request, "content"),
                ToolExecutionResultMessage.from("call-1", "read_file", "more"));

        List<LLMContextCompactor.Unit> units = LLMContextCompactor.unitize(messages, null);

        assertEquals(2, units.size());
        assertEquals(3, units.get(1).messages().size());
        assertTrue(units.get(1).toolExchange());
    }

    @Test
    public void planKeepsRecentUnitsAndLatestUser() {
        List<ChatMessage> messages = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            messages.add(i % 2 == 0 ? UserMessage.from("u" + i) : AiMessage.from("a" + i));
            ids.add("m" + i);
        }
        List<LLMContextCompactor.Unit> units = LLMContextCompactor.unitize(messages, ids);

        LLMContextCompactor.Plan plan = LLMContextCompactor.plan(units, CONFIG);

        assertTrue(plan.compactable());
        assertEquals(3, plan.coveredMessages().size());
        assertEquals("m0", plan.coveredIds().get(0));
        assertEquals("m4", ids.get(4));
        assertFalse(plan.coveredIds().contains("m5"));
    }

    @Test
    public void buildViewSkipsCoveredMessagesAndInjectsSummary() {
        List<ChatMessage> messages = List.of(
                UserMessage.from("first"),
                AiMessage.from("answer"),
                UserMessage.from("second"),
                AiMessage.from("latest"));
        List<String> ids = List.of("m1", "m2", "m3", "m4");
        LLMCompactionState state = new LLMCompactionState();
        state.setSummary("Earlier: chose PostgreSQL");
        state.setCoveredMessageIds(List.of("m1", "m2"));

        List<ChatMessage> view = LLMContextCompactor.buildView(messages, ids, state, CONFIG);

        assertEquals(2, view.size());
        assertTrue(view.get(0) instanceof UserMessage);
        String text = ((UserMessage) view.get(0)).singleText();
        assertTrue(text.contains("<conversation_summary>"));
        assertTrue(text.contains("chose PostgreSQL"));
        assertTrue(text.endsWith("second"));
        assertEquals("latest", ((AiMessage) view.get(1)).text());
    }

    @Test
    public void buildViewKeepsSystemPrefixStable() {
        List<ChatMessage> messages = List.of(
                SystemMessage.from("You are helpful."),
                UserMessage.from("one"),
                AiMessage.from("two"),
                UserMessage.from("three"));
        List<String> ids = List.of("s", "u1", "a2", "u3");
        LLMCompactionState state = new LLMCompactionState();
        state.setSummary("summary");
        state.setCoveredMessageIds(List.of("u1", "a2"));

        List<ChatMessage> view = LLMContextCompactor.buildView(messages, ids, state, CONFIG);

        assertTrue(view.get(0) instanceof SystemMessage);
        assertEquals("You are helpful.", ((SystemMessage) view.get(0)).text());
        assertTrue(view.get(1) instanceof UserMessage);
        assertTrue(((UserMessage) view.get(1)).singleText().contains("<conversation_summary>"));
    }

    @Test
    public void pruneToolResultsKeepsFailuresAndToolCallPairs() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call-1").name("run_sql").arguments("{}").build();
        String longText = "x".repeat(200);
        List<ChatMessage> messages = List.of(
                UserMessage.from("one"),
                AiMessage.from("answer one"),
                UserMessage.from("two"),
                AiMessage.from("answer two"),
                UserMessage.from("three"),
                AiMessage.from(List.of(request)),
                ToolExecutionResultMessage.from(request, longText),
                AiMessage.from("answer three"),
                UserMessage.from("four"),
                AiMessage.from("answer four"),
                UserMessage.from("five"));

        List<ChatMessage> view = LLMContextCompactor.pruneToolResults(messages, null, CONFIG);

        assertTrue(view.get(5) instanceof AiMessage);
        assertTrue(((AiMessage) view.get(5)).hasToolExecutionRequests());
        ToolExecutionResultMessage result = (ToolExecutionResultMessage) view.get(6);
        assertTrue(result.text().length() < longText.length());
        assertTrue(result.text().contains("truncated"));
        assertEquals(longText, ((ToolExecutionResultMessage) messages.get(6)).text());
    }

    @Test
    public void pruneToolResultsKeepsErrorOutput() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call-1").name("run_sql").arguments("{}").build();
        String error = "ERROR: " + "y".repeat(200);
        List<ChatMessage> messages = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            messages.add(UserMessage.from("u" + i));
            messages.add(AiMessage.from("a" + i));
        }
        messages.add(AiMessage.from(List.of(request)));
        messages.add(ToolExecutionResultMessage.builder()
                .id("call-1").toolName("run_sql").text(error).isError(true).build());
        messages.add(UserMessage.from("latest"));

        List<ChatMessage> view = LLMContextCompactor.pruneToolResults(messages, null, CONFIG);

        ToolExecutionResultMessage result = (ToolExecutionResultMessage) view.get(11);
        assertEquals(error, result.text());
    }

    @Test
    public void shouldCompactUsesConfiguredRatio() {
        assertTrue(CONFIG.shouldCompact(80, 100));
        assertFalse(CONFIG.shouldCompact(79, 100));
        assertEquals(60, CONFIG.targetBudget(100));
    }

    @Test
    public void stateJsonRoundTrip() {
        LLMCompactionState state = new LLMCompactionState();
        state.setSummary("summary text");
        state.setCoveredMessageIds(List.of("a", "b"));
        state.setSummaryTokens(12);
        state.setUpdatedAt(1234L);

        LLMCompactionState restored = LLMCompactionState.fromJson(state.toJson());

        assertEquals("summary text", restored.getSummary());
        assertTrue(restored.covers("a"));
        assertTrue(restored.covers("b"));
        assertEquals(12, restored.getSummaryTokens());
        assertEquals(1234L, restored.getUpdatedAt());
        assertEquals("", LLMCompactionState.fromJson("{broken").getSummary());
    }

    @Test
    public void fallbackSummaryKeepsUserTextAndToolErrors() {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call-1").name("run_sql").arguments("{}").build();
        List<ChatMessage> covered = List.of(
                UserMessage.from("Deploy to production"),
                AiMessage.from(List.of(request)),
                ToolExecutionResultMessage.builder()
                        .id("call-1").toolName("run_sql").text("ERROR: denied").isError(true).build());

        String summary = LLMContextCompactor.fallbackSummary(covered, CONFIG);

        assertTrue(summary.contains("Deploy to production"));
        assertTrue(summary.contains("ERROR: denied"));
        assertFalse(summary.contains("x".repeat(50)));
    }

    @Test
    public void buildSummaryMaterialCapsLength() {
        List<ChatMessage> covered = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            covered.add(UserMessage.from("message " + i + " " + "z".repeat(200)));
        }

        String material = LLMContextCompactor.buildSummaryMaterial(covered, null, CONFIG);

        assertTrue(material.length() <= CONFIG.maxMaterialChars());
    }

    @Test
    public void userMessageWithImagesKeepsAttachmentsWhenSummaryInjected() {
        List<ChatMessage> messages = List.of(UserMessage.builder()
                .contents(List.of(TextContent.from("look"),
                        dev.langchain4j.data.message.ImageContent.from("file:///tmp/a.png")))
                .build());
        LLMCompactionState state = new LLMCompactionState();
        state.setSummary("earlier context");

        List<ChatMessage> view = LLMContextCompactor.buildView(
                messages, List.of("u1"), state, CONFIG);

        UserMessage user = (UserMessage) view.get(0);
        assertEquals(3, user.contents().size());
        assertTrue(user.contents().get(0) instanceof TextContent);
    }
}
