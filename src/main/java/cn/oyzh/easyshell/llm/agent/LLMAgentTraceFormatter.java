package cn.oyzh.easyshell.llm.agent;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.i18n.I18nResourceBundle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Formats agent execution traces for the chat message component.
 *
 * @author oyzh
 * @since 2026-11-21
 */
public final class LLMAgentTraceFormatter {

    private static final int MAX_THINKING_LENGTH = 32 * 1024;

    private static final int MAX_CONCLUSION_LENGTH = 24 * 1024;

    private static final int MAX_TRACE_LENGTH = 128 * 1024;

    /**
     * 构造LLMAgentTraceFormatter实例
     */
    private LLMAgentTraceFormatter() {
    }

    /**
     * 格式化
     *
     * @param traces 参数
     * @return 结果字符串
     */
    public static String format(Collection<LLMAgentTrace> traces) {
        if (CollectionUtil.isEmpty(traces)) {
            return "";
        }
        List<LLMAgentTrace> ordered = traces.stream()
                .filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparingLong(LLMAgentTrace::startedAt)
                        .thenComparingInt(trace -> typeOrder(trace.type()))
                        .thenComparingInt(LLMAgentTrace::stepIndex))
                .toList();
        StringBuilder result = new StringBuilder();
        boolean previousTool = false;
        for (int i = 0; i < ordered.size(); ) {
            LLMAgentTrace trace = ordered.get(i);
            boolean tool = trace.type() == LLMAgentTrace.Type.TOOL;
            if (!result.isEmpty()) {
                if (tool || previousTool) {
                    result.append("\n\n");
                } else {
                    result.append("\n\n---\n\n");
                }
            }
            if (tool) {
                List<LLMAgentTrace> commands = new ArrayList<>();
                while (i < ordered.size()
                        && ordered.get(i).type() == LLMAgentTrace.Type.TOOL) {
                    commands.add(ordered.get(i++));
                }
                appendCommandGroup(result, commands);
                previousTool = true;
                if (result.length() >= MAX_TRACE_LENGTH) {
                    return limit(result.toString(), MAX_TRACE_LENGTH);
                }
                continue;
            }
            result.append("### ").append(title(trace))
                    .append(" · ").append(status(trace.status())).append('\n')
                    .append("- **").append(text("shell.llm.agent.trace.agent")).append(":** ")
                    .append(trace.agent()).append('\n');
            if (trace.type() != LLMAgentTrace.Type.SINGLE) {
                result.append("- **").append(text("shell.llm.agent.trace.orchestration"))
                        .append(":** ").append(trace.orchestrationMode().getDisplayName())
                        .append('\n');
            }
            result
                    .append("- **").append(text("shell.llm.agent.trace.objective")).append(":** ")
                    .append(trace.objective()).append('\n')
                    .append("- **").append(text("shell.llm.agent.trace.duration")).append(":** ")
                    .append(formatDuration(trace.durationMillis())).append('\n');
            String thinking = limit(trace.thinking(), MAX_THINKING_LENGTH);
            if (!thinking.isBlank()) {
                result.append("\n\n**").append(text("shell.llm.thinkingLabel"))
                        .append("**\n\n").append(thinking);
            } else if (trace.status() != LLMAgentTrace.Status.RUNNING) {
                result.append("\n\n**").append(text("shell.llm.thinkingLabel"))
                        .append("**\n\n").append(text("shell.llm.agent.trace.noThinking"));
            }
            String conclusion = limit(trace.conclusion(), MAX_CONCLUSION_LENGTH);
            if (!conclusion.isBlank()) {
                result.append("\n\n**").append(text("shell.llm.agent.trace.result"))
                        .append("**\n\n").append(conclusion);
            }
            if (!trace.error().isBlank()) {
                result.append("\n\n**").append(text("shell.llm.agent.trace.error"))
                        .append("**\n\n").append(trace.error());
            }
            previousTool = false;
            i++;
            if (result.length() >= MAX_TRACE_LENGTH) {
                return limit(result.toString(), MAX_TRACE_LENGTH);
            }
        }
        return result.toString();
    }

    /**
     * 追加命令组
     *
     * @param result 结果
     * @param commands 参数
     */
    private static void appendCommandGroup(StringBuilder result,
                                           List<LLMAgentTrace> commands) {
        String title = commands.size() == 1
                ? text("shell.llm.agent.trace.command")
                : text("shell.llm.agent.trace.command.group") + " (" + commands.size() + ")";
        result.append("### ").append(title).append("\n\n");
        for (LLMAgentTrace command : commands) {
            result.append(commandStatus(command.status())).append(" $ ")
                    .append(preview(command.objective(), 180)).append('\n');
        }
    }

    /**
     * 获取命令状态
     *
     * @param status 状态
     * @return 结果字符串
     */
    private static String commandStatus(LLMAgentTrace.Status status) {
        return switch (status) {
            case RUNNING -> "…";
            case COMPLETED -> "✓";
            case FAILED -> "✗";
            case CANCELLED -> "−";
        };
    }

    /**
     * 获取类型Order
     *
     * @param type 类型
     * @return 处理结果
     */
    private static int typeOrder(LLMAgentTrace.Type type) {
        return switch (type) {
            case PLANNER -> 0;
            case SINGLE -> 1;
            case WORKER -> 2;
            case VERIFIER -> 3;
            case TOOL -> 4;
        };
    }

    /**
     * Removes thinking sections from a formatted trace while keeping execution
     * headers, durations, results, and errors visible.
     *
     * @param trace formatted trace
     * @return trace without thinking sections
     */
    public static String hideThinking(String trace) {
        if (StringUtil.isBlank(trace)) {
            return "";
        }
        String result = removeThinkingSections(trace);
        return result.replaceAll("\\R{3,}", "\n\n").strip();
    }

    /**
     * 删除ThinkingSections
     *
     * @param trace 跟踪信息
     * @return 结果字符串
     */
    private static String removeThinkingSections(String trace) {
        String separator = "\n\n---\n\n";
        String thinkingHeader = "**" + text("shell.llm.thinkingLabel") + "**";
        String resultHeader = "**" + text("shell.llm.agent.trace.result") + "**";
        String errorHeader = "**" + text("shell.llm.agent.trace.error") + "**";
        StringBuilder output = new StringBuilder();
        for (String block : trace.split(java.util.regex.Pattern.quote(separator), -1)) {
            if (!output.isEmpty()) {
                output.append(separator);
            }
            StringBuilder filtered = new StringBuilder();
            boolean skip = false;
            for (String line : block.lines().toList()) {
                if (line.equals(thinkingHeader)) {
                    skip = true;
                    continue;
                }
                if (skip && (line.equals(resultHeader) || line.equals(errorHeader))) {
                    skip = false;
                }
                if (!skip) {
                    if (!filtered.isEmpty()) {
                        filtered.append('\n');
                    }
                    filtered.append(line);
                }
            }
            output.append(filtered.toString().strip());
        }
        return output.toString();
    }

    /**
     * 获取title
     *
     * @param trace 跟踪信息
     * @return 结果字符串
     */
    private static String title(LLMAgentTrace trace) {
        return switch (trace.type()) {
            case SINGLE -> text("shell.llm.agent.trace.single");
            case PLANNER -> text("shell.llm.agent.trace.planner");
            case WORKER -> String.format(Locale.ROOT, text("shell.llm.agent.trace.worker"),
                    trace.stepIndex() + 1);
            case VERIFIER -> text("shell.llm.agent.trace.verifier");
            case TOOL -> text("shell.llm.agent.trace.command");
        };
    }

    /**
     * 获取preview
     *
     * @param value 值
     * @param maxLength 最大值长度
     * @return 结果字符串
     */
    private static String preview(String value, int maxLength) {
        String text = value == null ? "" : value.replaceAll("\\s+", " ").strip();
        return text.length() <= maxLength
                ? text
                : text.substring(0, Math.max(0, maxLength - 3)) + "...";
    }

    /**
     * 获取状态
     *
     * @param status 状态
     * @return 结果字符串
     */
    private static String status(LLMAgentTrace.Status status) {
        return switch (status) {
            case RUNNING -> text("shell.llm.agent.trace.status.running");
            case COMPLETED -> text("shell.llm.agent.trace.status.completed");
            case FAILED -> text("shell.llm.agent.trace.status.failed");
            case CANCELLED -> text("shell.llm.agent.trace.status.cancelled");
        };
    }

    /**
     * 获取文本
     *
     * @param key 键
     * @return 结果字符串
     */
    private static String text(String key) {
        return I18nResourceBundle.i18nString(key);
    }

    /**
     * 格式化时长
     *
     * @param millis 参数
     * @return 结果字符串
     */
    private static String formatDuration(long millis) {
        long value = Math.max(0, millis);
        if (value < 1_000) {
            return value + " ms";
        }
        if (value < 60_000) {
            return String.format(Locale.ROOT, "%.1f s", value / 1_000.0);
        }
        long totalSeconds = value / 1_000;
        return String.format(Locale.ROOT, "%02d:%02d",
                totalSeconds / 60, totalSeconds % 60);
    }

    /**
     * 获取限制
     *
     * @param value 值
     * @param maxLength 最大值长度
     * @return 结果字符串
     */
    private static String limit(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength) + "\n...[truncated]";
    }
}
