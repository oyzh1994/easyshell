package cn.oyzh.easyshell.llm.session;

import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.LLMMessageType;
import cn.oyzh.easyshell.llm.token.LLMTokenUsageStats;
import org.junit.After;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * LLMSessionUtilTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class LLMSessionUtilTest {

    private final List<Path> tempFiles = new ArrayList<>();

    /**
     * 执行cleanup处理
     *
     * @throws IOException 异常
     */
    @After
    public void cleanup() throws IOException {
        for (Path file : this.tempFiles) {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 执行roundTripsMessagesAttachment处理
     *
     * @throws IOException 异常
     */
    @Test
    public void roundTripsMessagesWithAttachment() throws IOException {
        Path file = Files.createTempFile("llm-session-", ".txt");
        Files.writeString(file, "hello", StandardCharsets.UTF_8);
        this.tempFiles.add(file);

        LLMMessage user = LLMMessage.user("总结附件", file.toFile());
        user.setMessageId("user-1");
        LLMMessage answer = new LLMMessage(LLMMessageType.LLM, 1700000000000L);
        answer.setMessageId("llm-1");
        answer.setMessage("附件内容很少");
        answer.setThinking("先检查附件内容。");
        answer.setThinkingCollapsed(true);
        answer.setAgentTrace("### Worker 1\n\n检查完成。");
        answer.setModel("test-model");

        String json = LLMSessionUtil.toJson(List.of(user, answer));
        List<LLMMessage> messages = LLMSessionUtil.fromJson(json);

        assertEquals(2, messages.size());
        assertEquals("user-1", messages.get(0).getMessageId());
        assertEquals(LLMMessageType.USER, messages.get(0).getType());
        assertEquals("总结附件", messages.get(0).getMessage());
        assertEquals(file.toFile().getAbsolutePath(), messages.get(0).getFile().getAbsolutePath());
        assertEquals(LLMMessageType.LLM, messages.get(1).getType());
        assertEquals(1700000000000L, messages.get(1).getTime());
        assertEquals("先检查附件内容。", messages.get(1).getThinking());
        assertTrue(messages.get(1).isThinkingCollapsed());
        assertEquals("### Worker 1\n\n检查完成。", messages.get(1).getAgentTrace());
        assertEquals("test-model", messages.get(1).getModel());
    }

    /**
     * 多附件按添加顺序序列化并恢复。
     */
    @Test
    public void roundTripsMessagesWithMultipleAttachments() throws IOException {
        Path first = Files.createTempFile("llm-session-first-", ".txt");
        Path second = Files.createTempFile("llm-session-second-", ".png");
        this.tempFiles.add(first);
        this.tempFiles.add(second);
        Files.writeString(first, "one", StandardCharsets.UTF_8);
        Files.writeString(second, "two", StandardCharsets.UTF_8);

        LLMMessage user = LLMMessage.user("总结附件",
                List.of(first.toFile(), second.toFile()));
        user.setMessageId("user-multi");

        List<LLMMessage> messages = LLMSessionUtil.fromJson(
                LLMSessionUtil.toJson(List.of(user)));

        assertEquals(1, messages.size());
        assertEquals(2, messages.getFirst().getFiles().size());
        assertEquals(first.toFile().getAbsolutePath(),
                messages.getFirst().getFiles().get(0).getAbsolutePath());
        assertEquals(second.toFile().getAbsolutePath(),
                messages.getFirst().getFiles().get(1).getAbsolutePath());
        assertEquals(first.toFile().getAbsolutePath(),
                messages.getFirst().getFile().getAbsolutePath());
    }

    /**
     * 执行handlesEmptyInvalidJSON处理
     */
    @Test
    public void handlesEmptyAndInvalidJson() {
        assertTrue(LLMSessionUtil.fromJson(null).isEmpty());
        assertTrue(LLMSessionUtil.fromJson("").isEmpty());
        assertTrue(LLMSessionUtil.fromJson("[]").isEmpty());
        assertTrue(LLMSessionUtil.fromJson("not-json").isEmpty());
    }

    /**
     * 执行creates会话FromBoundTab处理
     */
    @Test
    public void createsSessionFromBoundTab() {
        LLMSessionTab tab = new LLMSessionTab("tab-1", "SSH server");
        tab.setConnectId("connect-1");

        LLMSession session = LLMSessionUtil.newSession(tab);

        assertTrue(session.getUid() != null && !session.getUid().isBlank());
        assertEquals("tab-1", session.getSessionTabId());
        assertEquals("connect-1", session.getConnectId());
        assertEquals("SSH server", session.getTitle());
    }

    /**
     * 执行counts会话Messages处理
     */
    @Test
    public void countsSessionMessages() {
        LLMSession session = new LLMSession();
        session.setMessages(LLMSessionUtil.toJson(List.of(
                LLMMessage.user("hello"),
                new LLMMessage(LLMMessageType.LLM, 1700000000000L))));

        assertEquals(2, session.getMessageCount());
    }

    /**
     * 执行快照IsDetachedFromMutable会话处理
     */
    @Test
    public void snapshotIsDetachedFromMutableSession() {
        LLMSession session = new LLMSession();
        session.setUid("session-1");
        session.setTitle("before");
        session.setMessages("[]");
        session.setSessionTabId("tab-1");
        session.setConnectId("connect-1");
        session.setTokenUsageStats(new LLMTokenUsageStats(
                100, 20, 120, 300, 60, 360, true, 1_500));

        LLMSession snapshot = LLMSessionUtil.snapshot(session);
        session.setTitle("after");
        session.setMessages("[{\"message\":\"new\"}]");
        session.setSessionTabId("tab-2");
        session.setConnectId("connect-2");
        session.setTokenUsageStats(LLMTokenUsageStats.EMPTY);

        assertNotSame(session, snapshot);
        assertEquals("session-1", snapshot.getUid());
        assertEquals("before", snapshot.getTitle());
        assertEquals("[]", snapshot.getMessages());
        assertEquals("tab-1", snapshot.getSessionTabId());
        assertEquals("connect-1", snapshot.getConnectId());
        assertEquals(120, snapshot.getTokenUsageStats().lastTotalTokens());
        assertEquals(360, snapshot.getTokenUsageStats().sessionTotalTokens());
        assertEquals(1_500, snapshot.getTokenUsageStats().lastDurationMillis());
        assertNull(LLMSessionUtil.snapshot(null));
    }

    /**
     * 创建会话StartsWithout令牌Usage
     */
    @Test
    public void newSessionStartsWithoutTokenUsage() {
        LLMSession session = new LLMSession();

        assertEquals(LLMTokenUsageStats.EMPTY, session.getTokenUsageStats());
    }

    /**
     * 历史关联不到连接或默认会话时不显示连接名称。
     */
    @Test
    public void resolvesConnectNameOnlyForBoundExistingConnect() {
        Map<String, String> connectNames = Map.of("connect-1", "MySQL");

        LLMSession bound = new LLMSession();
        bound.setSessionTabId("tab-1");
        bound.setConnectId("connect-1");
        assertEquals("MySQL", LLMSessionUtil.resolveConnectName(bound, connectNames));

        LLMSession missing = new LLMSession();
        missing.setSessionTabId("tab-2");
        missing.setConnectId("connect-missing");
        assertNull(LLMSessionUtil.resolveConnectName(missing, connectNames));

        LLMSession temporary = new LLMSession();
        temporary.setConnectId("connect-1");
        assertNull(LLMSessionUtil.resolveConnectName(temporary, connectNames));

        LLMSession legacy = new LLMSession();
        legacy.setSessionTabId("tab-3");
        assertNull(LLMSessionUtil.resolveConnectName(legacy, connectNames));
    }

    /**
     * 连接筛选匹配关联连接、默认会话与全部。
     */
    @Test
    public void matchesConnectFilterByConnectAndDefaultSession() {
        LLMSession session = new LLMSession();
        session.setConnectId("connect-1");
        assertTrue(LLMSessionUtil.matchesConnectFilter(session, "connect-1", false));
        assertFalse(LLMSessionUtil.matchesConnectFilter(session, "connect-2", false));
        assertFalse(LLMSessionUtil.matchesConnectFilter(session, null, true));
        assertTrue(LLMSessionUtil.matchesConnectFilter(session, null, false));

        LLMSession defaultSession = new LLMSession();
        assertTrue(LLMSessionUtil.matchesConnectFilter(defaultSession, null, true));
        assertFalse(LLMSessionUtil.matchesConnectFilter(defaultSession, "connect-1", false));
    }
}
