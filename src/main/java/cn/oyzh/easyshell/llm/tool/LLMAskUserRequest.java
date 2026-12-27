package cn.oyzh.easyshell.llm.tool;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 一次“询问用户”工具调用的请求与应答载体。
 *
 * <p>模型通过 {@code ask_user} 工具发起询问：可以只问一道题，也可以一次给出多个步骤
 * （步骤 1、步骤 2……）。工具执行在后台线程，把本对象投递给 JavaFX 线程渲染成内联卡片；
 * 用户逐步作答后调用 {@link #complete()} 解除阻塞，全部答案作为工具返回值回传模型。</p>
 *
 * <p>等待采用 {@link #await()} 的显式超时与 {@link #cancel()} 配合，避免用户不响应时
 * 永久阻塞工具线程。</p>
 *
 * @author oyzh
 * @since 1.2.7
 */
public final class LLMAskUserRequest {

    /** 默认最长等待时长（毫秒）：5 分钟 */
    public static final long DEFAULT_TIMEOUT_MILLIS = 5 * 60 * 1000L;

    private final String id = UUIDUtil.uuidSimple();

    /** 步骤列表：单题时只有一个元素 */
    private final List<LLMAskUserStep> steps;

    private final boolean allowCustomInput;

    private final long timeoutMillis;

    private final Object lock = new Object();

    /** 各步骤答案：步骤下标 → 答案。允许重复作答覆盖。 */
    private final Map<Integer, StepAnswer> answers = new LinkedHashMap<>();

    /** 是否已解除阻塞（全部提交、取消或超时） */
    private boolean done;

    /** 单题兼容字段：用户选择的候选项文本 */
    private String selected;

    /** 单题兼容字段：用户自定义输入文本 */
    private String customInput;

    /** 结束了这次询问的原因 */
    private Outcome outcome = Outcome.PENDING;

    /** 单题构造：保持原有行为。 */
    public LLMAskUserRequest(String question, List<String> options,
                             boolean allowCustomInput) {
        this(question, options, allowCustomInput, DEFAULT_TIMEOUT_MILLIS);
    }

    /** 单题构造（可指定超时）。 */
    public LLMAskUserRequest(String question, List<String> options,
                             boolean allowCustomInput, long timeoutMillis) {
        this(List.of(LLMAskUserStep.of(question, options, allowCustomInput)),
                allowCustomInput, timeoutMillis);
    }

    /** 多阶段构造。 */
    public LLMAskUserRequest(List<LLMAskUserStep> steps) {
        this(steps, false, DEFAULT_TIMEOUT_MILLIS);
    }

    /** 多阶段构造（可指定超时）。 */
    public LLMAskUserRequest(List<LLMAskUserStep> steps, long timeoutMillis) {
        this(steps, false, timeoutMillis);
    }

    private LLMAskUserRequest(List<LLMAskUserStep> steps, boolean defaultAllowCustom,
                              long timeoutMillis) {
        List<LLMAskUserStep> copy = new ArrayList<>();
        if (steps != null) {
            for (LLMAskUserStep step : steps) {
                if (step == null || !step.isValid()) {
                    continue;
                }
                copy.add(step);
                if (copy.size() >= LLMAskUserStep.MAX_STEPS) {
                    break;
                }
            }
        }
        if (copy.isEmpty()) {
            copy.add(LLMAskUserStep.of("", List.of(), defaultAllowCustom));
        }
        this.steps = List.copyOf(copy);
        this.allowCustomInput = this.steps.stream().anyMatch(LLMAskUserStep::isAllowCustomInput);
        this.timeoutMillis = timeoutMillis > 0 ? timeoutMillis : DEFAULT_TIMEOUT_MILLIS;
    }

    /**
     * 获取标识。
     *
     * @return 处理结果。
     */
    public String getId() {
        return id;
    }

    /** 所有步骤（不可变）。 */
    public List<LLMAskUserStep> getSteps() {
        return steps;
    }

    /** 第一步题干，兼容旧的调用方与消息标题。 */
    public String getQuestion() {
        return this.steps.get(0).getQuestion();
    }

    /** 第一步候选项，兼容旧的调用方。 */
    public List<String> getOptions() {
        return this.steps.get(0).getOptions();
    }

    /**
     * 判断是否AllowCustomInput。
     *
     * @return 判断结果。
     */
    public boolean isAllowCustomInput() {
        return allowCustomInput;
    }

    /** 是否为多阶段询问。 */
    public boolean isMultiStep() {
        return this.steps.size() > 1;
    }

    /**
     * 执行 stepCount 操作。
     *
     * @return 处理结果。
     */
    public int stepCount() {
        return this.steps.size();
    }

    /**
     * 获取超时时间Millis。
     *
     * @return 处理结果。
     */
    public long getTimeoutMillis() {
        return timeoutMillis;
    }

    /**
     * 获取Outcome。
     *
     * @return 处理结果。
     */
    public Outcome getOutcome() {
        synchronized (this.lock) {
            return this.outcome;
        }
    }

    /**
     * 判断是否Done。
     *
     * @return 判断结果。
     */
    public boolean isDone() {
        synchronized (this.lock) {
            return this.done;
        }
    }

    /**
     * 记录某一步的答案，但不结束询问；用户可在步骤间来回修改。
     *
     * @param stepIndex   步骤下标，从 0 开始
     * @param selected    选中的候选项文本（可为 null）
     * @param customInput 自定义输入文本（可为 null）
     * @return 是否记录成功（询问已结束、下标越界或答案为空时返回 false）
     */
    public boolean answerStep(int stepIndex, String selected, String customInput) {
        synchronized (this.lock) {
            if (this.done || stepIndex < 0 || stepIndex >= this.steps.size()) {
                return false;
            }
            String option = blankToNull(selected);
            String custom = blankToNull(customInput);
            if (option == null && custom == null) {
                return false;
            }
            // 选项与自定义输入互斥；同时传入时以选项为准。
            if (option != null) {
                custom = null;
            }
            this.answers.put(stepIndex, new StepAnswer(option, custom));
            return true;
        }
    }

    /** 获取某一步已记录的答案（未作答返回 null）。 */
    public StepAnswer getStepAnswer(int stepIndex) {
        synchronized (this.lock) {
            return this.answers.get(stepIndex);
        }
    }

    /** 某一步是否已作答。 */
    public boolean hasStepAnswer(int stepIndex) {
        synchronized (this.lock) {
            return this.answers.containsKey(stepIndex);
        }
    }

    /** 已作答步骤数。 */
    public int answeredStepCount() {
        synchronized (this.lock) {
            return this.answers.size();
        }
    }

    /**
     * 全部步骤作答完毕后提交，解除阻塞。
     *
     * @return 是否提交成功（有步骤未作答或已经结束时返回 false）
     */
    public boolean complete() {
        synchronized (this.lock) {
            if (this.done || this.answers.size() < this.steps.size()) {
                return false;
            }
            boolean hasCustom = false;
            for (StepAnswer answer : this.answers.values()) {
                if (answer.customInput() != null) {
                    hasCustom = true;
                }
            }
            StepAnswer first = this.answers.get(0);
            this.selected = first == null ? null : first.selected();
            this.customInput = first == null ? null : first.customInput();
            this.outcome = hasCustom ? Outcome.CUSTOM : Outcome.SELECTED;
            this.done = true;
            this.lock.notifyAll();
            return true;
        }
    }

    /**
     * 兼容单题场景：记录第一步答案并立即提交。
     *
     * @param selected 候选项文本
     * @return 是否首次应答成功
     */
    public boolean answer(String selected) {
        if (!this.answerStep(0, selected, null)) {
            return false;
        }
        if (this.isMultiStep()) {
            return true;
        }
        return this.complete();
    }

    /**
     * 兼容单题场景：记录第一步自定义输入并立即提交。
     *
     * @param customInput 自定义输入文本
     * @return 是否首次应答成功
     */
    public boolean answerCustom(String customInput) {
        if (!this.answerStep(0, null, customInput)) {
            return false;
        }
        if (this.isMultiStep()) {
            return true;
        }
        return this.complete();
    }

    /** 用户跳过/取消并解除阻塞。 */
    public boolean cancel() {
        synchronized (this.lock) {
            if (this.done) {
                return false;
            }
            this.done = true;
            this.outcome = Outcome.CANCELLED;
            this.lock.notifyAll();
            return true;
        }
    }

    /**
     * 返回结果快照（不阻塞）。用于已结束状态的只读展示。
     *
     * @return 当前结果
     */
    public Result result() {
        synchronized (this.lock) {
            List<StepAnswer> snapshot = new ArrayList<>();
            for (int i = 0; i < this.steps.size(); i++) {
                snapshot.add(this.answers.get(i));
            }
            return new Result(this.outcome, this.selected, this.customInput, snapshot);
        }
    }

    /**
     * 阻塞等待应答，超时后自动按 {@link Outcome#TIMEOUT} 结束。
     *
     * @return 最终结果（不会为 null）
     * @throws InterruptedException 等待线程被中断
     */
    public Result await() throws InterruptedException {
        synchronized (this.lock) {
            long remaining = this.timeoutMillis;
            long start = System.currentTimeMillis();
            while (!this.done && remaining > 0) {
                this.lock.wait(remaining);
                remaining = this.timeoutMillis - (System.currentTimeMillis() - start);
            }
            if (!this.done) {
                this.done = true;
                this.outcome = Outcome.TIMEOUT;
            }
            return this.result();
        }
    }

    /** 把应答结果格式化为回传模型的工具返回值文本。 */
    public String toToolResult() {
        Result result;
        try {
            result = this.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            result = new Result(Outcome.CANCELLED, null, null);
        }
        return this.formatResult(result);
    }

    /** 提取答案的纯文本（用于历史持久化展示），不带工具返回前缀。 */
    public String formatAnswer(Result result) {
        if (result == null) {
            return "";
        }
        if (this.isMultiStep() && result.answered()) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < this.steps.size(); i++) {
                if (i > 0) {
                    text.append('\n');
                }
                LLMAskUserStep step = this.steps.get(i);
                String question = step.getQuestion().isEmpty() ? step.getTitle() : step.getQuestion();
                text.append(ShellI18nHelper.askUserQuestionLabel()).append(question)
                        .append('\n').append(ShellI18nHelper.askUserAnswerLabel())
                        .append(answerText(result.answerAt(i)));
            }
            return text.toString();
        }
        return switch (result.outcome()) {
            case SELECTED -> result.selected() == null ? "" : result.selected();
            case CUSTOM -> result.customInput() == null ? "" : result.customInput();
            case CANCELLED -> I18nHelper.canceled();
            case TIMEOUT -> ShellI18nHelper.askUserTimeout();
            case PENDING -> "";
        };
    }

    /** 把一次结果格式化为稳定、可读的工具返回文本（考虑多阶段）。 */
    public String formatResult(Result result) {
        if (result == null) {
            return "User did not answer.";
        }
        if (this.isMultiStep()) {
            return switch (result.outcome()) {
                case CANCELLED -> "User cancelled the questions.";
                case TIMEOUT -> "User did not answer the questions in time.";
                case PENDING -> "User has not answered the questions yet.";
                default -> formatMultiStepAnswers(result);
            };
        }
        return switch (result.outcome()) {
            case SELECTED -> "User selected: " + result.selected();
            case CUSTOM -> "User answered: " + result.customInput();
            case CANCELLED -> "User cancelled the question.";
            case TIMEOUT -> "User did not answer in time.";
            case PENDING -> "User has not answered yet.";
        };
    }

    /** 静态方法：保持原有 {@code format(Result)} 用法。 */
    public static String format(Result result) {
        if (result == null) {
            return "User did not answer.";
        }
        return switch (result.outcome()) {
            case SELECTED -> "User selected: " + result.selected();
            case CUSTOM -> "User answered: " + result.customInput();
            case CANCELLED -> "User cancelled the question.";
            case TIMEOUT -> "User did not answer in time.";
            case PENDING -> "User has not answered yet.";
        };
    }

    private String formatMultiStepAnswers(Result result) {
        StringBuilder text = new StringBuilder();
        text.append("User answered ").append(this.steps.size()).append(" questions:\n");
        for (int i = 0; i < this.steps.size(); i++) {
            LLMAskUserStep step = this.steps.get(i);
            text.append(i + 1).append(". ")
                    .append(step.getQuestion().isEmpty() ? step.getTitle() : step.getQuestion())
                    .append("\n   A: ").append(answerText(result.answerAt(i)));
            if (i < this.steps.size() - 1) {
                text.append('\n');
            }
        }
        return text.toString();
    }

    private static String answerText(StepAnswer answer) {
        if (answer == null) {
            return ShellI18nHelper.askUserUnanswered();
        }
        if (answer.selected() == null) {
            return answer.customInput() == null ? "" : answer.customInput();
        }
        return answer.customInput() == null
                ? answer.selected()
                : answer.selected() + " - " + answer.customInput();
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    public enum Outcome {
        PENDING,
        SELECTED,
        CUSTOM,
        CANCELLED,
        TIMEOUT
    }

    /** 单步答案。 */
    public record StepAnswer(String selected, String customInput) {

        public StepAnswer {
            if (selected == null && customInput == null) {
                throw new IllegalArgumentException("answer must not be empty");
            }
        }

        /** 综合展示文本。 */
        public String displayText() {
            return LLMAskUserRequest.answerText(this);
        }
    }

    /** 一次询问的最终结果。 */
    public record Result(Outcome outcome, String selected, String customInput,
                         List<StepAnswer> answers) {

        public Result {
            Objects.requireNonNull(outcome, "outcome");
            // 未作答步骤以 null 占位，不能用 List.copyOf（会拒绝 null）
            answers = Collections.unmodifiableList(
                    new ArrayList<>(answers == null ? List.of() : answers));
        }

        public Result(Outcome outcome, String selected, String customInput) {
            this(outcome, selected, customInput, List.of());
        }

        public boolean answered() {
            return this.outcome == Outcome.SELECTED || this.outcome == Outcome.CUSTOM;
        }

        /** 第 index 步答案（未作答或越界返回 null）。 */
        public StepAnswer answerAt(int index) {
            return index >= 0 && index < this.answers.size() ? this.answers.get(index) : null;
        }
    }
}
