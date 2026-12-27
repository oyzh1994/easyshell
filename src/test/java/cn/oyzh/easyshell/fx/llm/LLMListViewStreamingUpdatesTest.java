package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import javafx.application.Platform;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Headful 回归：流式回调在后台线程高频追加/替换消息时，更新必须合并到 FX 脉冲执行，
 * 且替换操作要先清掉此前排队的旧片段，避免旧 token 在替换后回灌正文。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMListViewStreamingUpdatesTest {

    /**
     * 队列中的旧片段必须在替换前先按序应用，之后延迟的刷新任务不得把旧片段追加回新内容。
     */
    @Test
    public void replaceDropsQueuedStaleStreamingTokens() {
        startToolkit();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            listView.addAssistantMessage("");
            listRef.set(listView);
        });
        LLMListView listView = listRef.get();
        LLMMessage message = runFx(() -> listView.getItems().getFirst());
        assertNotNull(message);

        runFxAndWait(() -> {
            // appendMessage/appendThinking 只入队并调度到下一脉冲，此处尚未落到属性
            listView.appendMessage(message, "stale-1");
            listView.appendMessage(message, "stale-2");
            listView.appendThinking(message, "stale-thinking");
            assertTrue("append 不应在调用线程同步写入模型属性",
                    message.getMessage().isEmpty() && message.getThinking().isEmpty());

            listView.replaceMessage(message, "fresh-body");
            listView.replaceThinking(message, "fresh-thinking");
            assertEquals("fresh-body", message.getMessage());
            assertEquals("fresh-thinking", message.getThinking());
        });
        waitForPulses();
        runFxAndWait(() -> {
            assertEquals("fresh-body", message.getMessage());
            assertEquals("fresh-thinking", message.getThinking());
            assertTrue(listView.getMessages().getFirst() == message);
        });
    }

    /**
     * 后台线程连续追加大量 token 时，所有属性写入都发生在 FX 线程，内容完整合并。
     */
    @Test
    public void backgroundAppendsFlushOnFxThreadAndMergeCompletely() throws Exception {
        startToolkit();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        AtomicReference<LLMMessage> messageRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            LLMMessage message = listView.addAssistantMessage("");
            listRef.set(listView);
            messageRef.set(message);
        });
        LLMListView listView = listRef.get();
        LLMMessage message = messageRef.get();

        AtomicBoolean listenerRanOffFx = new AtomicBoolean();
        AtomicBoolean listenerRan = new AtomicBoolean();
        runFxAndWait(() -> message.messageProperty().addListener((observable, oldValue, newValue) -> {
            listenerRan.set(true);
            if (!Platform.isFxApplicationThread()) {
                listenerRanOffFx.set(true);
            }
        }));

        int tokenCount = 800;
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread producer = new Thread(() -> {
            try {
                for (int i = 0; i < tokenCount; i++) {
                    if ((i & 1) == 0) {
                        listView.appendMessage(message, "a");
                    } else {
                        listView.appendThinking(message, "t");
                    }
                }
                listView.replaceAgentTrace(message, "trace-body");
            } catch (Throwable ex) {
                failure.set(ex);
            }
        }, "llm-stream-producer-test");
        producer.start();
        producer.join(10_000L);
        assertTrue("producer thread hung", !producer.isAlive());
        assertNull("append 不得在后台线程抛异常", failure.get());

        // 从非 FX 线程读取完整快照：应先排空队列，且不能出现跨线程写属性
        List<LLMMessage> snapshot = listView.getMessages();
        assertEquals(1, snapshot.size());
        String body = snapshot.getFirst().getMessage();
        String thinking = snapshot.getFirst().getThinking();
        assertEquals(tokenCount / 2, body.length());
        assertEquals(tokenCount / 2, thinking.length());
        assertEquals("trace-body", snapshot.getFirst().getAgentTrace());
        assertTrue("监听器至少应收到一次模型更新", listenerRan.get());
        assertTrue("模型属性监听器必须在 FX 线程触发", !listenerRanOffFx.get());

        waitForPulses();
        runFxAndWait(() -> {
            assertEquals(tokenCount / 2, message.getMessage().length());
            assertEquals(tokenCount / 2, message.getThinking().length());
            assertEquals("trace-body", message.getAgentTrace());
        });
    }

    /**
     * 后台线程（如流式错误回调）添加/移除消息必须在 FX 线程安全完成。
     */
    @Test
    public void backgroundAddAndRemoveMessageAreSafe() throws Exception {
        startToolkit();
        AtomicReference<LLMListView> listRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMListView listView = new LLMListView();
            listView.addAssistantMessage("hello");
            listRef.set(listView);
        });
        LLMListView listView = listRef.get();
        AtomicReference<LLMMessage> addedRef = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try {
                LLMMessage error = LLMMessage.error("stream failed");
                addedRef.set(error);
                listView.addMessage(error);
                assertEquals(2, listView.getMessages().size());
                assertEquals("stream failed", listView.getMessages().getLast().getMessage());
                listView.removeMessage(error);
            } catch (Throwable ex) {
                failure.set(ex);
            }
        }, "llm-error-callback-test");
        worker.start();
        worker.join(10_000L);
        assertTrue("worker thread hung", !worker.isAlive());
        assertNull("后台线程增删消息不得抛异常", failure.get());
        runFxAndWait(() -> {
            assertEquals(1, listView.getItems().size());
            assertEquals("hello", listView.getItems().getFirst().getMessage());
        });
    }

    private static void startToolkit() {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
            // toolkit already running
        }
    }

    private static void waitForPulses() {
        for (int i = 0; i < 4; i++) {
            runFxAndWait(() -> {
            });
            try {
                Thread.sleep(25);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AssertionError(ex);
            }
        }
    }

    private static void runFxAndWait(Runnable task) {
        runFx(() -> {
            task.run();
            return null;
        });
    }

    private static <T> T runFx(java.util.concurrent.Callable<T> task) {
        if (Platform.isFxApplicationThread()) {
            try {
                return task.call();
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch completed = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                failure.set(ex);
            } finally {
                completed.countDown();
            }
        });
        try {
            assertTrue("JavaFX task timed out", completed.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError(ex);
        }
        if (failure.get() != null) {
            throw new RuntimeException(failure.get());
        }
        return result.get();
    }
}
