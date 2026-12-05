package cn.oyzh.easyshell.llm.agent;

/**
 * Immutable snapshot of one composite-agent execution stage.
 *
 * @author oyzh
 * @since 2026-11-21
 */
public record LLMAgentTrace(String id,
                            Type type,
                            int stepIndex,
                            int totalSteps,
                            String agent,
                            String objective,
                            String thinking,
                            String conclusion,
                            String error,
                            Status status,
                            long startedAt,
                            long finishedAt,
                            LLMAgentOrchestrationMode orchestrationMode) {

    public LLMAgentTrace {
        agent = value(agent);
        objective = value(objective);
        thinking = value(thinking);
        conclusion = value(conclusion);
        error = value(error);
        status = status == null ? Status.RUNNING : status;
        orchestrationMode = orchestrationMode == null
                ? LLMAgentOrchestrationMode.SEQUENTIAL
                : orchestrationMode;
    }

    /**
     * 获取running
     *
     * @param id 标识
     * @param type 类型
     * @param stepIndex 步骤索引
     * @param totalSteps 总数Steps
     * @param agent 参数
     * @param objective 参数
     * @return 处理结果
     */
    public static LLMAgentTrace running(String id,
                                        Type type,
                                        int stepIndex,
                                        int totalSteps,
                                        String agent,
                                        String objective) {
        return running(id, type, stepIndex, totalSteps, agent, objective,
                LLMAgentOrchestrationMode.SEQUENTIAL);
    }

    /**
     * 获取running
     *
     * @param id 标识
     * @param type 类型
     * @param stepIndex 步骤索引
     * @param totalSteps 总数Steps
     * @param agent 参数
     * @param objective 参数
     * @param orchestrationMode orchestration模式
     * @return 处理结果
     */
    public static LLMAgentTrace running(String id,
                                        Type type,
                                        int stepIndex,
                                        int totalSteps,
                                        String agent,
                                        String objective,
                                        LLMAgentOrchestrationMode orchestrationMode) {
        return new LLMAgentTrace(id, type, stepIndex, totalSteps, agent, objective,
                "", "", "", Status.RUNNING, System.currentTimeMillis(), 0,
                orchestrationMode);
    }

    /**
     * 获取Thinking
     *
     * @param value 值
     * @return 处理结果
     */
    public LLMAgentTrace withThinking(String value) {
        return new LLMAgentTrace(this.id, this.type, this.stepIndex, this.totalSteps,
                this.agent, this.objective, value, this.conclusion, this.error,
                this.status, this.startedAt, this.finishedAt, this.orchestrationMode);
    }

    /**
     * 获取Conclusion
     *
     * @param value 值
     * @return 处理结果
     */
    public LLMAgentTrace withConclusion(String value) {
        return new LLMAgentTrace(this.id, this.type, this.stepIndex, this.totalSteps,
                this.agent, this.objective, this.thinking, value, this.error,
                this.status, this.startedAt, this.finishedAt, this.orchestrationMode);
    }

    /**
     * 获取错误
     *
     * @param value 值
     * @return 处理结果
     */
    public LLMAgentTrace withError(String value) {
        return new LLMAgentTrace(this.id, this.type, this.stepIndex, this.totalSteps,
                this.agent, this.objective, this.thinking, this.conclusion, value,
                this.status, this.startedAt, this.finishedAt, this.orchestrationMode);
    }

    /**
     * 获取complete
     *
     * @param value 值
     * @return 处理结果
     */
    public LLMAgentTrace complete(String value) {
        return new LLMAgentTrace(this.id, this.type, this.stepIndex, this.totalSteps,
                this.agent, this.objective, this.thinking, value, this.error,
                Status.COMPLETED, this.startedAt, System.currentTimeMillis(),
                this.orchestrationMode);
    }

    /**
     * 获取fail
     *
     * @param value 值
     * @return 处理结果
     */
    public LLMAgentTrace fail(String value) {
        return new LLMAgentTrace(this.id, this.type, this.stepIndex, this.totalSteps,
                this.agent, this.objective, this.thinking, this.conclusion, value,
                Status.FAILED, this.startedAt, System.currentTimeMillis(),
                this.orchestrationMode);
    }

    /**
     * 获取cancel
     *
     * @return 判断是否成立
     */
    public LLMAgentTrace cancel() {
        return new LLMAgentTrace(this.id, this.type, this.stepIndex, this.totalSteps,
                this.agent, this.objective, this.thinking, this.conclusion, this.error,
                Status.CANCELLED, this.startedAt, System.currentTimeMillis(),
                this.orchestrationMode);
    }

    /**
     * 获取时长Millis
     *
     * @return 处理结果
     */
    public long durationMillis() {
        return this.finishedAt > this.startedAt
                ? this.finishedAt - this.startedAt
                : Math.max(0, System.currentTimeMillis() - this.startedAt);
    }

    /**
     * 获取值
     *
     * @param text 文本
     * @return 结果字符串
     */
    private static String value(String text) {
        return text == null ? "" : text;
    }

    public enum Type {

        SINGLE,

        PLANNER,

        WORKER,

        VERIFIER,

        TOOL
    }

    public enum Status {

        RUNNING,

        COMPLETED,

        FAILED,

        CANCELLED
    }
}
