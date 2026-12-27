package cn.oyzh.easyshell.llm.tool;

import dev.langchain4j.model.output.structured.Description;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 多阶段“询问用户”中的单个步骤（一道题）。
 *
 * <p>一次 ask_user 调用可包含多个步骤，每个步骤独立持有题干、候选项与是否允许自定义输入。
 * 本类同时作为工具入参的结构化对象，便于模型直接生成数组参数，无需手写 JSON 字符串。</p>
 *
 * @author oyzh
 * @since 1.2.7
 */
public final class LLMAskUserStep {

    /** 单次询问允许的最大步骤数 */
    public static final int MAX_STEPS = 4;

    /** 单个步骤允许的最大选项数 */
    public static final int MAX_OPTIONS = 6;

    /** 步骤短标题（可为空，界面用于步骤标签） */
    @Description("Short step label shown as a tab, e.g. 'Environment'. Can be empty.")
    private String title;

    /** 题干 */
    @Description("The clear, concise question for this step")
    private String question;

    /** 候选项 */
    @Description("2-4 mutually exclusive, specific answer options")
    private List<String> options;

    /** 是否允许自定义输入 */
    @Description("Whether the user may type a custom answer instead of choosing an option")
    private boolean allowCustomInput;

    /** 反序列化所需无参构造 */
    public LLMAskUserStep() {
        this.options = new ArrayList<>();
    }

    public LLMAskUserStep(String title, String question, List<String> options,
                          boolean allowCustomInput) {
        this.title = clean(title);
        this.question = clean(question);
        List<String> copy = new ArrayList<>();
        if (options != null) {
            for (String option : options) {
                String value = clean(option);
                if (!value.isEmpty() && !copy.contains(value)) {
                    copy.add(value);
                    if (copy.size() >= MAX_OPTIONS) {
                        break;
                    }
                }
            }
        }
        this.options = List.copyOf(copy);
        this.allowCustomInput = allowCustomInput;
    }

    /**
     * 执行 of 操作。
     *
     * @param question 参数 question。
     * @param options 选项。
     * @param allowCustomInput 参数 allowCustomInput。
     * @return 处理结果。
     */
    public static LLMAskUserStep of(String question, List<String> options,
                                    boolean allowCustomInput) {
        return new LLMAskUserStep("", question, options, allowCustomInput);
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }

    /**
     * 获取标题。
     *
     * @return 处理结果。
     */
    public String getTitle() {
        return title == null ? "" : title;
    }

    /**
     * 设置标题。
     *
     * @param title 标题。
     */
    public void setTitle(String title) {
        this.title = clean(title);
    }

    /**
     * 获取Question。
     *
     * @return 处理结果。
     */
    public String getQuestion() {
        return question == null ? "" : question;
    }

    /**
     * 设置Question。
     *
     * @param question 参数 question。
     */
    public void setQuestion(String question) {
        this.question = clean(question);
    }

    /**
     * 获取选项。
     *
     * @return 处理结果。
     */
    public List<String> getOptions() {
        return options == null ? List.of() : options;
    }

    /**
     * 设置选项。
     *
     * @param options 选项。
     */
    public void setOptions(List<String> options) {
        List<String> copy = new ArrayList<>();
        if (options != null) {
            for (String option : options) {
                String value = clean(option);
                if (!value.isEmpty() && !copy.contains(value)) {
                    copy.add(value);
                    if (copy.size() >= MAX_OPTIONS) {
                        break;
                    }
                }
            }
        }
        this.options = List.copyOf(copy);
    }

    /**
     * 判断是否AllowCustomInput。
     *
     * @return 判断结果。
     */
    public boolean isAllowCustomInput() {
        return allowCustomInput;
    }

    /**
     * 设置AllowCustomInput。
     *
     * @param allowCustomInput 参数 allowCustomInput。
     */
    public void setAllowCustomInput(boolean allowCustomInput) {
        this.allowCustomInput = allowCustomInput;
    }

    /** 用于展示的短标签：优先标题，其次题干前 12 个字符。 */
    public String displayTitle() {
        String t = this.getTitle();
        if (!t.isEmpty()) {
            return t;
        }
        String q = this.getQuestion();
        return q.length() <= 12 ? q : q.substring(0, 12) + "…";
    }

    /** 校验步骤是否有可作答内容。 */
    public boolean isValid() {
        return !this.getQuestion().isEmpty()
                && (!this.getOptions().isEmpty() || this.allowCustomInput);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof LLMAskUserStep step)) {
            return false;
        }
        return this.allowCustomInput == step.allowCustomInput
                && Objects.equals(this.title, step.title)
                && Objects.equals(this.question, step.question)
                && Objects.equals(this.options, step.options);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.title, this.question, this.options, this.allowCustomInput);
    }
}
