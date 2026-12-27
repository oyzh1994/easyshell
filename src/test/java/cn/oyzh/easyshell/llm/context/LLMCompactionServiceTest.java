package cn.oyzh.easyshell.llm.context;

import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.session.LLMSession;
import cn.oyzh.easyshell.llm.session.LLMSessionUtil;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * LLMCompactionServiceTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMCompactionServiceTest {

    private static final LLMCompactionConfig LOW_TRIGGER =
            new LLMCompactionConfig(true, 0.01, 0.005, 2, 40, 512, 2000, 8000);

    @Test
    public void updateAsyncAdoptsSummaryAndNotifies() throws Exception {
        String sessionId = "session-summary-ok";
        LLMCompactionService.get().clear(sessionId);
        List<ChatMessage> messages = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            messages.add(UserMessage.from("这是一条很长的历史消息 " + i + " " + "内容".repeat(60)));
            messages.add(AiMessage.from("回复 " + i));
            ids.add("u" + i);
            ids.add("a" + i);
        }
        AtomicReference<LLMCompactionState> notified = new AtomicReference<>();

        CompletableFuture<Void> future = LLMCompactionService.get().updateAsync(
                sessionId, messages, ids, 1000, LOW_TRIGGER,
                (material, maxTokens) -> "用户目标与约束摘要", notified::set);
        future.get(10, TimeUnit.SECONDS);

        LLMCompactionState state = LLMCompactionService.get().state(sessionId);
        assertFalse(state.isEmpty());
        assertTrue(state.getSummary().contains("用户目标与约束摘要"));
        assertTrue(state.covers("u0"));
        assertNotNullState(notified.get());
    }

    @Test
    public void updateAsyncSkipsWhenBelowThreshold() throws Exception {
        String sessionId = "session-below-threshold";
        LLMCompactionService.get().clear(sessionId);
        List<ChatMessage> messages = List.of(UserMessage.from("hi"), AiMessage.from("hello"));
        List<String> ids = List.of("u", "a");
        AtomicReference<LLMCompactionState> notified = new AtomicReference<>();

        LLMCompactionService.get().updateAsync(sessionId, messages, ids, 100_000,
                LLMCompactionConfig.DEFAULT, (material, maxTokens) -> "summary", notified::set)
                .get(10, TimeUnit.SECONDS);

        assertTrue(LLMCompactionService.get().state(sessionId).isEmpty());
        assertNull(notified.get());
    }

    @Test
    public void updateAsyncFallsBackWhenSummarizerThrows() throws Exception {
        String sessionId = "session-fallback";
        LLMCompactionService.get().clear(sessionId);
        List<ChatMessage> messages = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            messages.add(UserMessage.from("用户要求 " + i + " " + "细节".repeat(1000)));
            messages.add(AiMessage.from("好的"));
            ids.add("u" + i);
            ids.add("a" + i);
        }

        LLMCompactionService.get().updateAsync(sessionId, messages, ids, 1000, LOW_TRIGGER,
                (material, maxTokens) -> {
                    throw new IllegalStateException("model down");
                }, null).get(10, TimeUnit.SECONDS);

        LLMCompactionState state = LLMCompactionService.get().state(sessionId);
        assertFalse(state.isEmpty());
        assertTrue(state.getSummary().contains("用户要求"));
    }

    @Test
    public void updateAsyncSkipsWhenIdsMissing() throws Exception {
        String sessionId = "session-no-ids";
        LLMCompactionService.get().clear(sessionId);
        List<ChatMessage> messages = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            messages.add(UserMessage.from("message " + i + " " + "x".repeat(100)));
        }

        LLMCompactionService.get().updateAsync(sessionId, messages, null, 1000,
                LOW_TRIGGER, (material, maxTokens) -> "summary", null).get(10, TimeUnit.SECONDS);

        assertTrue(LLMCompactionService.get().state(sessionId).isEmpty());
    }

    @Test
    public void updateAsyncNotifiesLifecycle() throws Exception {
        String sessionId = "session-lifecycle";
        LLMCompactionService.get().clear(sessionId);
        List<ChatMessage> messages = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            messages.add(UserMessage.from("生命周期测试 " + i + " " + "细节".repeat(400)));
            messages.add(AiMessage.from("收到"));
            ids.add("u" + i);
            ids.add("a" + i);
        }
        AtomicBoolean started = new AtomicBoolean(false);
        AtomicBoolean settled = new AtomicBoolean(false);
        AtomicBoolean adopted = new AtomicBoolean(false);

        LLMCompactionService.get().updateAsync(sessionId, messages, ids, 1000, LOW_TRIGGER,
                (material, maxTokens) -> "目标与约束摘要",
                null,
                () -> started.set(true),
                value -> {
                    settled.set(true);
                    adopted.set(Boolean.TRUE.equals(value));
                }).get(10, TimeUnit.SECONDS);

        assertTrue(started.get());
        assertTrue(settled.get());
        assertTrue(adopted.get());
    }

    @Test
    public void updateAsyncSettlesWithoutAdoptWhenSkipped() throws Exception {
        String sessionId = "session-lifecycle-skip";
        LLMCompactionService.get().clear(sessionId);
        // 摘要比原文更长，会被判定不采用
        List<ChatMessage> messages = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            messages.add(UserMessage.from("短句"));
            messages.add(AiMessage.from("好"));
            ids.add("u" + i);
            ids.add("a" + i);
        }
        LLMCompactionConfig force = new LLMCompactionConfig(
                true, 0.001, 0.0005, 1, 40, 512, 2000, 8000);
        AtomicBoolean started = new AtomicBoolean(false);
        AtomicBoolean settled = new AtomicBoolean(false);
        AtomicBoolean adopted = new AtomicBoolean(true);

        LLMCompactionService.get().updateAsync(sessionId, messages, ids, 1000, force,
                (material, maxTokens) -> "这是一段明显比原文更长的摘要内容，用于触发跳过分支",
                null,
                () -> started.set(true),
                value -> {
                    settled.set(true);
                    adopted.set(Boolean.TRUE.equals(value));
                }).get(10, TimeUnit.SECONDS);

        assertTrue(started.get());
        assertTrue(settled.get());
        assertFalse(adopted.get());
    }

    @Test
    public void systemNoticePersistenceFollowsFlag() {
        LLMMessage transientNotice = LLMMessage.system(LLMMessage.CONTEXT_COMPACTING, false);
        LLMMessage doneNotice = LLMMessage.system(LLMMessage.CONTEXT_COMPACTED, true);
        assertTrue(transientNotice.isSystem());
        assertFalse(transientNotice.isSystemPersistent());
        assertTrue(doneNotice.isSystemPersistent());

        String json = LLMSessionUtil.toJson(List.of(transientNotice, doneNotice));
        List<LLMMessage> restored = LLMSessionUtil.fromJson(json);
        assertEquals(1, restored.size());
        assertTrue(restored.get(0).isSystem());
        assertEquals(LLMMessage.CONTEXT_COMPACTED, restored.get(0).getMessage());
        assertTrue(restored.get(0).isSystemPersistent());
    }

    @Test
    public void sessionPersistsCompactionState() {
        LLMCompactionState state = new LLMCompactionState();
        state.setSummary("persisted summary");
        state.setCoveredMessageIds(List.of("m1", "m2"));
        LLMSession session = new LLMSession();
        session.setUid("persist-session");
        session.setCompactionState(state.toJson());

        LLMSession snapshot = LLMSessionUtil.snapshot(session);

        assertEquals(state.toJson(), snapshot.getCompactionState());
        LLMCompactionState restored = LLMCompactionState.fromJson(snapshot.getCompactionState());
        assertEquals("persisted summary", restored.getSummary());
        assertTrue(restored.covers("m2"));
    }

    private static void assertNotNullState(LLMCompactionState state) {
        assertTrue(state != null);
    }
}
