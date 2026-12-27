package cn.oyzh.easyshell.llm.tool;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * LLMAskUserRequest 单元测试：应答、去重、超时与结果格式化。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMAskUserRequestTest {

    @Test
    public void answerWithOptionCompletesAndFormats() throws Exception {
        LLMAskUserRequest request = new LLMAskUserRequest(
                "选择数据库类型", List.of("MySQL", "PostgreSQL"), true);
        assertFalse(request.isDone());
        assertTrue(request.answer("MySQL"));
        assertTrue(request.isDone());
        assertEquals(LLMAskUserRequest.Outcome.SELECTED, request.getOutcome());
        LLMAskUserRequest.Result result = request.await();
        assertEquals("MySQL", result.selected());
        assertTrue(result.answered());
        assertEquals("User selected: MySQL", request.toToolResult());
    }

    @Test
    public void answerCustomCompletes() throws Exception {
        LLMAskUserRequest request = new LLMAskUserRequest(
                "如何处理", List.of("A", "B"), true);
        assertTrue(request.answerCustom("自己输入"));
        assertEquals(LLMAskUserRequest.Outcome.CUSTOM, request.getOutcome());
        assertEquals("User answered: 自己输入", request.toToolResult());
    }

    @Test
    public void firstAnswerWins() {
        LLMAskUserRequest request = new LLMAskUserRequest("Q", List.of("A"), true);
        assertTrue(request.answer("A"));
        assertFalse(request.answer("B"));
        assertFalse(request.cancel());
        assertEquals("A", request.formatAnswer(request.result()));
    }

    @Test
    public void cancelCompletes() {
        LLMAskUserRequest request = new LLMAskUserRequest("Q", List.of("A"), true);
        assertTrue(request.cancel());
        assertEquals(LLMAskUserRequest.Outcome.CANCELLED, request.getOutcome());
        assertEquals("User cancelled the question.", request.toToolResult());
    }

    @Test
    public void timeoutCompletesWithoutAnswer() throws Exception {
        LLMAskUserRequest request = new LLMAskUserRequest("Q", List.of("A"), true, 60);
        LLMAskUserRequest.Result result = request.await();
        assertEquals(LLMAskUserRequest.Outcome.TIMEOUT, result.outcome());
        assertFalse(result.answered());
        assertEquals("User did not answer in time.", LLMAskUserRequest.format(result));
    }

    @Test
    public void deduplicatesAndTrimsOptions() {
        LLMAskUserRequest request = new LLMAskUserRequest(
                "  Q  ", java.util.Arrays.asList(" A ", "A", "", null, "B"), true);
        assertEquals("Q", request.getQuestion());
        assertEquals(2, request.getOptions().size());
        assertEquals("A", request.getOptions().get(0));
        assertEquals("B", request.getOptions().get(1));
    }

    @Test
    public void formatsAnswerPlainText() {
        LLMAskUserRequest request = new LLMAskUserRequest("Q", List.of("A"), true);
        request.answerCustom("自定义");
        assertEquals("自定义", request.formatAnswer(request.result()));
    }

    @Test
    public void multiStepAnswersWaitForAllSteps() {
        LLMAskUserRequest request = new LLMAskUserRequest(List.of(
                LLMAskUserStep.of("选环境", List.of("生产", "测试"), true),
                LLMAskUserStep.of("选数据库", List.of("MySQL", "PG"), false)));
        assertTrue(request.isMultiStep());
        assertEquals(2, request.stepCount());

        assertTrue(request.answerStep(0, "生产", null));
        assertFalse(request.isDone());
        assertFalse(request.complete());
        assertTrue(request.answerStep(1, "PG", null));
        assertTrue(request.complete());
        assertTrue(request.isDone());

        String toolResult = request.toToolResult();
        assertTrue(toolResult.contains("User answered 2 questions:"));
        assertTrue(toolResult.contains("A: 生产"));
        assertTrue(toolResult.contains("A: PG"));
    }

    @Test
    public void multiStepCanOverrideAnswerAndFormatHistory() {
        LLMAskUserRequest request = new LLMAskUserRequest(List.of(
                LLMAskUserStep.of("第一步", List.of("A", "B"), false),
                LLMAskUserStep.of("第二步", List.of("C", "D"), true)));
        request.answerStep(0, "A", null);
        request.answerStep(0, "B", null);
        assertEquals("B", request.getStepAnswer(0).selected());
        request.answerStep(1, null, "自定义答案");
        request.complete();

        String history = request.formatAnswer(request.result());
        assertTrue(history.contains("问题：第一步\n回答：B"));
        assertTrue(history.contains("问题：第二步\n回答：自定义答案"));
    }

    @Test
    public void multiStepCancelAndTimeoutKeepStableFormat() {
        LLMAskUserRequest cancelled = new LLMAskUserRequest(List.of(
                LLMAskUserStep.of("A", List.of("1"), true),
                LLMAskUserStep.of("B", List.of("2"), true)));
        cancelled.cancel();
        assertEquals("User cancelled the questions.", cancelled.toToolResult());

        LLMAskUserRequest timedOut = new LLMAskUserRequest(List.of(
                LLMAskUserStep.of("A", List.of("1"), true),
                LLMAskUserStep.of("B", List.of("2"), true)), 60);
        assertEquals("User did not answer the questions in time.", timedOut.toToolResult());
    }

    @Test
    public void stepsAreCappedAndDeduplicated() {
        LLMAskUserRequest request = new LLMAskUserRequest(List.of(
                LLMAskUserStep.of("q1", List.of("A"), true),
                LLMAskUserStep.of("q2", List.of("B"), true),
                LLMAskUserStep.of("q3", List.of("C"), true),
                LLMAskUserStep.of("q4", List.of("D"), true),
                LLMAskUserStep.of("q5", List.of("E"), true)));
        assertEquals(LLMAskUserStep.MAX_STEPS, request.stepCount());
    }

    @Test
    public void selectedOptionWinsOverCustomInput() {
        LLMAskUserRequest request = new LLMAskUserRequest(
                "Q", List.of("A", "B"), true);
        assertTrue(request.answerStep(0, "B", "同时输入的文字"));
        LLMAskUserRequest.StepAnswer answer = request.getStepAnswer(0);
        assertEquals("B", answer.selected());
        assertNull(answer.customInput());
        request.complete();
        assertEquals(LLMAskUserRequest.Outcome.SELECTED, request.getOutcome());
    }
}
