package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.tool.LLMAskUserBridge;
import cn.oyzh.easyshell.llm.tool.LLMAskUserRequest;
import cn.oyzh.easyshell.llm.tool.LLMAskUserStep;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nManager;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.TextInputControl;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMAskUserCard 交互测试：选项渲染与提交/跳过行为。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMAskUserCardTest {

    private LLMAskUserBridge bridge;

    @Before
    public void setUp() {
        this.bridge = LLMAskUserBridge.get();
        this.bridge.cancelAll();
        this.bridge.setDispatcher(Runnable::run);
    }

    @After
    public void tearDown() {
        this.bridge.cancelAll();
        this.bridge.setPresenter(null);
        this.bridge.setDispatcher(null);
    }

    private static void startToolkit() throws Exception {
        try {
            Platform.startup(() -> Platform.setImplicitExit(false));
        } catch (IllegalStateException ignored) {
        }
    }

    private static void runFxAndWait(Runnable task) throws Exception {
        if (Platform.isFxApplicationThread()) {
            task.run();
            return;
        }
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("FX task timeout");
        }
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    @Test
    public void cardRendersOptionsAndSubmitsSelection() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest(
                "选语言", List.of("Java", "Python", "Go"), true);
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));

        // 通过卡片钩子选择第二项并提交，验证桥接收到应答。
        runFxAndWait(() -> {
            LLMAskUserCard card = cardRef.get();
            card.selectOptionForTest(1);
            card.submitForTest();
        });
        assertEquals(LLMAskUserRequest.Outcome.SELECTED, request.getOutcome());
        assertEquals("Python", request.result().selected());
    }

    @Test
    public void cardSubmitsCustomInput() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest("说明", List.of("A"), true);
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));
        runFxAndWait(() -> {
            LLMAskUserCard card = cardRef.get();
            card.setCustomInputForTest("自由输入内容");
            card.submitForTest();
        });
        assertEquals(LLMAskUserRequest.Outcome.CUSTOM, request.getOutcome());
        assertEquals("自由输入内容", request.result().customInput());
    }

    @Test
    public void typingClearsSelectedOption() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest(
                "说明", List.of("A", "B"), true);
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));
        runFxAndWait(() -> {
            LLMAskUserCard card = cardRef.get();
            card.selectOptionForTest(0);
            assertTrue(card.hasSelectedOptionForTest());
            card.setCustomInputForTest("自由输入");
            assertFalse(card.hasSelectedOptionForTest());
            card.submitForTest();
        });
        assertEquals(LLMAskUserRequest.Outcome.CUSTOM, request.getOutcome());
        assertEquals("自由输入", request.result().customInput());
    }

    @Test
    public void selectingOptionClearsCustomInput() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest(
                "说明", List.of("A", "B"), true);
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));
        runFxAndWait(() -> {
            LLMAskUserCard card = cardRef.get();
            card.setCustomInputForTest("自由输入");
            card.selectOptionForTest(1);
            assertEquals("", card.getCustomInputForTest());
            card.submitForTest();
        });
        assertEquals(LLMAskUserRequest.Outcome.SELECTED, request.getOutcome());
        assertEquals("B", request.result().selected());
    }

    @Test
    public void cardSkipCompletesRequest() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest("问题", List.of("A"), true);
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));
        runFxAndWait(() -> cardRef.get().skipForTest());
        assertEquals(LLMAskUserRequest.Outcome.CANCELLED, request.getOutcome());
    }

    @Test
    public void multiStepCardAdvancesAndSubmitsAllAnswers() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest(java.util.List.of(
                LLMAskUserStep.of("第一步", List.of("A1", "B1"), true),
                LLMAskUserStep.of("第二步", List.of("A2", "B2"), false)));
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));

        runFxAndWait(() -> {
            LLMAskUserCard card = cardRef.get();
            card.selectOptionForTest(1);
            card.submitForTest();
        });
        // 第一步只暂存，工具线程继续等待
        org.junit.Assert.assertFalse(request.isDone());
        assertEquals("B1", request.getStepAnswer(0).selected());

        runFxAndWait(() -> {
            LLMAskUserCard card = cardRef.get();
            card.selectOptionForTest(0);
            card.submitForTest();
        });
        assertTrue(request.isDone());
        assertEquals("A2", request.getStepAnswer(1).selected());
    }

    @Test
    public void multiStepCardCanGoBackAndEdit() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest(java.util.List.of(
                LLMAskUserStep.of("第一步", List.of("A1", "B1"), false),
                LLMAskUserStep.of("第二步", List.of("A2"), false)));
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));
        runFxAndWait(() -> {
            cardRef.get().selectOptionForTest(0);
            cardRef.get().submitForTest();
        });
        runFxAndWait(() -> cardRef.get().backForTest());
        runFxAndWait(() -> {
            cardRef.get().selectOptionForTest(1);
            cardRef.get().submitForTest();
        });
        runFxAndWait(() -> {
            cardRef.get().selectOptionForTest(0);
            cardRef.get().submitForTest();
        });
        assertEquals("B1", request.getStepAnswer(0).selected());
        assertTrue(request.isDone());
    }

    @Test
    public void doneHandlerRunsOnSubmitAndSkip() throws Exception {
        startToolkit();
        AtomicInteger calls = new AtomicInteger();

        LLMAskUserRequest submitted = new LLMAskUserRequest("Q1", List.of("A"), true);
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> {
            LLMAskUserCard card = new LLMAskUserCard(submitted);
            card.setDoneHandler(calls::incrementAndGet);
            cardRef.set(card);
            card.selectOptionForTest(0);
            card.submitForTest();
        });
        assertEquals(1, calls.get());

        LLMAskUserRequest skipped = new LLMAskUserRequest("Q2", List.of("A"), true);
        runFxAndWait(() -> {
            LLMAskUserCard card = new LLMAskUserCard(skipped);
            card.setDoneHandler(calls::incrementAndGet);
            card.skipForTest();
        });
        assertEquals(2, calls.get());
    }

    @Test
    public void closedCardShowsReadOnlyAnswer() throws Exception {
        startToolkit();
        LLMAskUserRequest request = new LLMAskUserRequest("问题", List.of("A"), true);
        request.answer("A");
        AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
        runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));
        // 已应答的卡片构造为只读状态，不应抛异常，且保留 request 引用。
        runFxAndWait(() -> assertEquals(request, cardRef.get().getRequest()));
        assertTrue(request.isDone());
    }

    /** 英文区域下询问卡片所有界面文案均来自国际化资源，不含中文。 */
    @Test
    public void cardUsesLocalizedTextInEnglish() throws Exception {
        startToolkit();
        Locale previous = I18nManager.currentLocale();
        I18nManager.apply(Locale.ENGLISH);
        try {
            LLMAskUserRequest request = new LLMAskUserRequest("Q", List.of("A"), true);
            AtomicReference<LLMAskUserCard> cardRef = new AtomicReference<>();
            runFxAndWait(() -> cardRef.set(new LLMAskUserCard(request)));
            runFxAndWait(() -> {
                StringBuilder texts = new StringBuilder();
                collectText(cardRef.get(), texts);
                assertFalse(texts.toString(), texts.toString().matches(".*[\\u4e00-\\u9fff].*"));
                assertTrue(texts.toString().contains(ShellI18nHelper.askUserTitle()));
            });
        } finally {
            I18nManager.apply(previous);
        }
    }

    private static void collectText(Node node, StringBuilder texts) {
        if (node instanceof Labeled labeled) {
            if (labeled.getText() != null) {
                texts.append(labeled.getText()).append('|');
            }
            if (labeled.getTooltip() != null && labeled.getTooltip().getText() != null) {
                texts.append(labeled.getTooltip().getText()).append('|');
            }
        }
        if (node instanceof TextInputControl input && input.getPromptText() != null) {
            texts.append(input.getPromptText()).append('|');
        }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> collectText(child, texts));
        }
    }
}
