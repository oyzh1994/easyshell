package cn.oyzh.easyshell.llm.tool;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * LLMAskUserBridge 单元测试：投递、应答、取消与活动请求清理。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMAskUserBridgeTest {

    private LLMAskUserBridge bridge;

    @Before
    public void setUp() {
        this.bridge = LLMAskUserBridge.get();
        this.bridge.cancelAll();
        // 立即调度：presenter 在当前线程同步执行，模拟 UI 线程呈现。
        this.bridge.setDispatcher(Runnable::run);
    }

    @After
    public void tearDown() {
        this.bridge.cancelAll();
        this.bridge.setPresenter(null);
        this.bridge.setDispatcher(null);
    }

    @Test
    public void answerSelectCompletesAsk() throws Exception {
        this.bridge.setPresenter(request -> this.bridge.answer(request, "MySQL"));
        String result = this.bridge.ask("选数据库", List.of("MySQL", "PostgreSQL"), true);
        assertEquals("User selected: MySQL", result);
        assertEquals(0, this.bridge.activeCount());
    }

    @Test
    public void answerCustomCompletesAsk() throws Exception {
        this.bridge.setPresenter(request -> this.bridge.answer(request, null, "自己填的答案"));
        String result = this.bridge.ask("怎么办", List.of("A", "B"), true);
        assertEquals("User answered: 自己填的答案", result);
    }

    @Test
    public void answerOptionWithCustomMerges() throws Exception {
        this.bridge.setPresenter(request -> this.bridge.answer(request, "A", "补充说明"));
        String result = this.bridge.ask("怎么办", List.of("A", "B"), true);
        assertEquals("User answered: A - 补充说明", result);
    }

    @Test
    public void skipCompletesAsk() throws Exception {
        this.bridge.setPresenter(this.bridge::cancel);
        String result = this.bridge.ask("问题", List.of("A"), true);
        assertEquals("User cancelled the question.", result);
    }

    @Test
    public void lateAnswerIsIgnored() throws Exception {
        AtomicReference<LLMAskUserRequest> captured = new AtomicReference<>();
        CountDownLatch presented = new CountDownLatch(1);
        this.bridge.setPresenter(request -> {
            captured.set(request);
            presented.countDown();
        });
        AtomicReference<String> result = new AtomicReference<>();
        Thread worker = new Thread(() -> result.set(
                this.bridge.ask("问题", List.of("A", "B"), true)));
        worker.start();
        assertTrue(presented.await(2, TimeUnit.SECONDS));
        // 用另一个线程发两次应答，验证幂等：首次生效。
        this.bridge.answer(captured.get(), "A");
        this.bridge.answer(captured.get(), "B");
        worker.join(2000);
        assertEquals("User selected: A", result.get());
    }

    @Test
    public void noPresenterCancelsImmediately() {
        this.bridge.setPresenter(null);
        String result = this.bridge.ask("问题", List.of("A"), true);
        assertEquals("User cancelled the question.", result);
    }

    @Test
    public void multiStepAskWaitsForComplete() {
        this.bridge.setPresenter(request -> {
            this.bridge.answerStep(request, 0, "生产", null);
            this.bridge.answerStep(request, 1, null, "自定义");
            this.bridge.complete(request);
        });
        String result = this.bridge.ask(java.util.List.of(
                LLMAskUserStep.of("环境", List.of("生产", "测试"), true),
                LLMAskUserStep.of("备注", List.of("A"), true)));
        assertTrue(result.contains("A: 生产"));
        assertTrue(result.contains("A: 自定义"));
        assertEquals(0, this.bridge.activeCount());
    }

    @Test
    public void multiStepCancelAllReleasesAsk() throws Exception {
        CountDownLatch presenting = new CountDownLatch(1);
        this.bridge.setPresenter(request -> presenting.countDown());
        AtomicReference<String> result = new AtomicReference<>();
        Thread worker = new Thread(() -> result.set(this.bridge.ask(java.util.List.of(
                LLMAskUserStep.of("A", List.of("1"), true),
                LLMAskUserStep.of("B", List.of("2"), true)))));
        worker.start();
        assertTrue(presenting.await(2, TimeUnit.SECONDS));
        assertEquals(1, this.bridge.activeCount());
        this.bridge.cancelAll();
        worker.join(2000);
        assertEquals("User cancelled the questions.", result.get());
    }

    @Test
    public void cancelAllReleasesPendingAsk() throws Exception {
        CountDownLatch presenting = new CountDownLatch(1);
        this.bridge.setPresenter(request -> presenting.countDown());
        AtomicReference<String> result = new AtomicReference<>();
        Thread worker = new Thread(() -> result.set(
                this.bridge.ask("问题", List.of("A"), true)));
        worker.start();
        assertTrue(presenting.await(2, TimeUnit.SECONDS));
        assertEquals(1, this.bridge.activeCount());
        this.bridge.cancelAll();
        worker.join(2000);
        assertEquals("User cancelled the question.", result.get());
        assertEquals(0, this.bridge.activeCount());
    }
}
