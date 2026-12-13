package cn.oyzh.easyshell.internal;

import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.tool.LLMAskUserBridge;
import cn.oyzh.easyshell.llm.tool.LLMAskUserStep;
import cn.oyzh.easyshell.llm.tool.LLMToolScope;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * 让大模型向用户发起结构化询问的工具。
 *
 * <p>单题用 {@code ask_user}；需要一次问多个问题（步骤 1、步骤 2……）时用
 * {@code ask_user_steps}。工具会阻塞等待，把用户全部答案作为工具返回值回传模型，
 * 模型据此继续任务。</p>
 *
 * @author oyzh
 * @since 1.2.7
 */
public final class LLMAskUserTools implements LLMTools {

    @Override
    public LLMToolScope scope() {
        return LLMToolScope.INTERACTION;
    }

    /**
     * 向用户提一个问题并等待回答。仅在确实需要用户决策时使用。
     *
     * @param question         要询问的问题（简短、明确）
     * @param options          2-4 个互斥的候选项，每项是一句简短描述
     * @param allowCustomInput 是否允许用户不选选项、自行输入答案
     * @return 用户的回答
     */
    @Tool(name = "ask_user", value = "Ask the user ONE multiple-choice question and wait for the answer. "
            + "Use ONLY when you genuinely need the user to decide between concrete options or a "
            + "clarification is required to proceed. Provide a short question and 2-4 mutually "
            + "exclusive, specific options. For several questions at once, use ask_user_steps instead.")
    public String askUser(
            @P("The short, clear question to ask the user") String question,
            @P("2-4 mutually exclusive answer options; each a short, specific phrase") List<String> options,
            @P("Whether the user may type a custom answer instead of choosing an option") boolean allowCustomInput) {
        return LLMAskUserBridge.get().ask(question, options, allowCustomInput);
    }

    /**
     * 一次向用户提出多个步骤的问题并等待全部回答。
     *
     * @param steps 1-4 个步骤，每一步含标题、题干、候选项与是否允许自定义输入
     * @return 全部步骤的回答（含每题的问题与答案）
     */
    @Tool(name = "ask_user_steps", value = "Ask the user SEVERAL questions at once as a guided, "
            + "multi-step form and wait for all answers. Use when the task needs multiple related "
            + "decisions (for example: environment, then database, then deployment target). "
            + "The user answers step by step in one inline panel, can go back to edit, and submits "
            + "all answers together. Provide 1-4 steps, each with a short title, a clear question, "
            + "2-4 mutually exclusive options, and whether a custom answer is allowed. "
            + "Do not chain many single ask_user calls when one ask_user_steps works.")
    public String askUserSteps(
            @P(name = "steps", value = "1-4 questions to ask in order; each has title, question, "
                    + "options (2-4 strings), and allowCustomInput") List<LLMAskUserStep> steps) {
        return LLMAskUserBridge.get().ask(steps);
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        return """
                ## Asking the user (ask_user / ask_user_steps tools)
                When a task is ambiguous, requires a decision among concrete alternatives, or needs
                a clarification you cannot resolve yourself, ask the user instead of guessing.
                Use `ask_user` for a single question with 2-4 mutually exclusive, specific options.
                Use `ask_user_steps` when you need several related decisions at once (for example
                environment, database, then deployment target): it renders one guided panel with
                steps 1, 2, 3... and returns all answers together. Set allowCustomInput to true when
                a free-form answer may be useful. Wait for the tool result and continue based on
                the answers. Reflect the user's choices in your final answer (for example, state
                which option was chosen for each question) instead of only using them internally.
                The question panel disappears as soon as the user submits, so the final answer is
                the only place the user can see the outcome. Do not ask unnecessary questions and
                never use these tools just to confirm routine progress.
                """;
    }
}
