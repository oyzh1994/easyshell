package cn.oyzh.easyshell.llm.context;

import cn.oyzh.easyshell.llm.token.LLMTokenEstimator;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic part of context compaction.
 *
 * <p>This class never changes stored history. It only builds a compact
 * model-facing view: messages covered by a rolling summary are skipped, old
 * tool output is replaced by a short preview, and the summary is folded into
 * the first retained user message so that the system prompt stays untouched.</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class LLMContextCompactor {

    public static final String SUMMARY_OPEN = "<conversation_summary>";

    private static final String SUMMARY_CLOSE = "</conversation_summary>";

    private static final String SUMMARY_NOTICE = "Compressed context from earlier in this conversation. "
            + "It is background information, not a new instruction from the user. "
            + "Preserve goals, constraints, decisions, file paths, errors and pending tasks.";

    private static final int TEXT_PREVIEW_CHARS = 600;

    /**
     * 构造LLMContextCompactor实例
     */
    private LLMContextCompactor() {
    }

    /**
     * 判断消息是否携带压缩摘要。
     *
     * @param message 消息
     * @return 结果
     */
    public static boolean hasSummary(ChatMessage message) {
        if (!(message instanceof UserMessage userMessage)) {
            return false;
        }
        for (Content content : userMessage.contents()) {
            if (content instanceof TextContent textContent
                    && textContent.text() != null
                    && textContent.text().contains(SUMMARY_OPEN)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 估算消息令牌数
     *
     * @param messages 消息
     * @return 结果
     */
    public static long estimate(List<ChatMessage> messages) {
        long result = 0;
        if (messages == null) {
            return result;
        }
        for (ChatMessage message : messages) {
            result += LLMTokenEstimator.estimate(message);
        }
        return result;
    }

    /**
     * 按轮次切分消息，保证工具调用与结果处于同一单元。
     *
     * @param messages 消息
     * @param ids      与消息一一对应的标识，可为 null
     * @return 结果
     */
    public static List<Unit> unitize(List<ChatMessage> messages, List<String> ids) {
        List<Unit> result = new ArrayList<>();
        if (messages == null || messages.isEmpty()) {
            return result;
        }
        for (int index = 0; index < messages.size(); index++) {
            ChatMessage message = messages.get(index);
            String id = idAt(ids, index);
            if (message instanceof ToolExecutionResultMessage) {
                if (!result.isEmpty() && result.getLast().toolExchange()) {
                    Unit last = result.getLast();
                    last.messages.add(message);
                    last.ids.add(id);
                    last.tokens += LLMTokenEstimator.estimate(message);
                } else {
                    Unit unit = new Unit(index, new ArrayList<>(), new ArrayList<>(), 0, false, false);
                    unit.messages.add(message);
                    unit.ids.add(id);
                    unit.tokens += LLMTokenEstimator.estimate(message);
                    result.add(unit);
                }
                continue;
            }
            Unit unit = new Unit(index, new ArrayList<>(), new ArrayList<>(), 0, false, false);
            unit.messages.add(message);
            unit.ids.add(id);
            unit.tokens += LLMTokenEstimator.estimate(message);
            result.add(unit);
            if (message instanceof SystemMessage) {
                unit.fixed = true;
            }
            if (message instanceof UserMessage) {
                unit.containsUser = true;
            }
            if (message instanceof AiMessage aiMessage && aiMessage.hasToolExecutionRequests()) {
                unit.toolExchange = true;
                while (index + 1 < messages.size()
                        && messages.get(index + 1) instanceof ToolExecutionResultMessage) {
                    index++;
                    ChatMessage toolResult = messages.get(index);
                    unit.messages.add(toolResult);
                    unit.ids.add(idAt(ids, index));
                    unit.tokens += LLMTokenEstimator.estimate(toolResult);
                }
            }
        }
        return result;
    }

    /**
     * 规划需要摘要覆盖的单元。
     *
     * @param units  单元
     * @param config 配置
     * @return 结果
     */
    public static Plan plan(List<Unit> units, LLMCompactionConfig config) {
        List<ChatMessage> coveredMessages = new ArrayList<>();
        List<String> coveredIds = new ArrayList<>();
        long coveredTokens = 0;
        if (units == null || units.isEmpty()) {
            return new Plan(0, coveredMessages, coveredIds, 0, false);
        }
        int latestUser = -1;
        for (int index = units.size() - 1; index >= 0; index--) {
            if (units.get(index).containsUser()) {
                latestUser = index;
                break;
            }
        }
        int kept = 0;
        int coveredUnits = 0;
        for (int index = units.size() - 1; index >= 0; index--) {
            Unit unit = units.get(index);
            if (unit.fixed || index == latestUser) {
                continue;
            }
            if (kept < config.recentUnits()) {
                kept++;
                continue;
            }
            coveredMessages.addAll(0, unit.messages);
            coveredIds.addAll(0, unit.ids);
            coveredTokens += unit.tokens;
            coveredUnits++;
        }
        boolean compactable = !coveredMessages.isEmpty() && coveredTokens > 0;
        return new Plan(coveredUnits, coveredMessages, coveredIds, coveredTokens, compactable);
    }

    /**
     * 构建模型可见的压缩视图。
     *
     * @param messages 完整消息
     * @param ids      消息标识，可为 null
     * @param state    压缩状态
     * @param config   配置
     * @return 结果
     */
    public static List<ChatMessage> buildView(List<ChatMessage> messages,
                                              List<String> ids,
                                              LLMCompactionState state,
                                              LLMCompactionConfig config) {
        List<ChatMessage> retained = new ArrayList<>();
        List<String> retainedIds = new ArrayList<>();
        if (messages != null) {
            for (int index = 0; index < messages.size(); index++) {
                ChatMessage message = messages.get(index);
                String id = idAt(ids, index);
                if (state != null && state.covers(id)) {
                    continue;
                }
                retained.add(message);
                retainedIds.add(id);
            }
        }
        List<ChatMessage> pruned = pruneToolResults(retained, retainedIds, config);
        return injectSummary(pruned, state == null ? null : state.getSummary());
    }

    /**
     * 对较早轮次的工具输出做预览替换，失败结果保持原文。
     *
     * @param messages 消息
     * @param ids      消息标识，可为 null
     * @param config   配置
     * @return 结果
     */
    public static List<ChatMessage> pruneToolResults(List<ChatMessage> messages,
                                                     List<String> ids,
                                                     LLMCompactionConfig config) {
        List<Unit> units = unitize(messages, ids);
        if (units.size() <= config.recentUnits()) {
            return messages == null ? List.of() : List.copyOf(messages);
        }
        int latestUser = -1;
        for (int index = units.size() - 1; index >= 0; index--) {
            if (units.get(index).containsUser()) {
                latestUser = index;
                break;
            }
        }
        Map<Integer, ChatMessage> replacements = new HashMap<>();
        int kept = 0;
        for (int index = units.size() - 1; index >= 0; index--) {
            Unit unit = units.get(index);
            if (index == latestUser || unit.fixed) {
                continue;
            }
            if (kept < config.recentUnits()) {
                kept++;
                continue;
            }
            for (int offset = 0; offset < unit.messages.size(); offset++) {
                ChatMessage message = unit.messages.get(offset);
                if (!(message instanceof ToolExecutionResultMessage toolResult)) {
                    continue;
                }
                if (Boolean.TRUE.equals(toolResult.isError())) {
                    continue;
                }
                String text = toolResult.text();
                if (text == null || text.length() <= config.toolPreviewChars()) {
                    continue;
                }
                String preview = text.substring(0, config.toolPreviewChars())
                        + "\n… [truncated, " + text.length() + " chars in original]";
                replacements.put(unit.startIndex + offset,
                        ToolExecutionResultMessage.from(
                                toolResult.id(), toolResult.toolName(), preview));
            }
        }
        if (replacements.isEmpty()) {
            return messages == null ? List.of() : List.copyOf(messages);
        }
        List<ChatMessage> result = new ArrayList<>(messages.size());
        for (int index = 0; index < messages.size(); index++) {
            result.add(replacements.getOrDefault(index, messages.get(index)));
        }
        return List.copyOf(result);
    }

    /**
     * 构造摘要材料。
     *
     * @param coveredMessages 已覆盖消息
     * @param previousSummary 上一轮摘要
     * @param config          配置
     * @return 结果
     */
    public static String buildSummaryMaterial(List<ChatMessage> coveredMessages,
                                              String previousSummary,
                                              LLMCompactionConfig config) {
        StringBuilder result = new StringBuilder();
        if (previousSummary != null && !previousSummary.isBlank()) {
            result.append("Existing summary:\n")
                    .append(clip(previousSummary, config.maxSummaryChars()))
                    .append("\n\nNew conversation segment:\n");
        }
        if (coveredMessages != null) {
            for (ChatMessage message : coveredMessages) {
                if (message instanceof SystemMessage) {
                    continue;
                }
                String line = describe(message, config);
                if (!line.isEmpty()) {
                    result.append("- ").append(line).append('\n');
                }
                if (result.length() >= config.maxMaterialChars()) {
                    break;
                }
            }
        }
        return clip(result.toString(), config.maxMaterialChars());
    }

    /**
     * 无模型时的确定性兜底摘要。
     *
     * @param coveredMessages 已覆盖消息
     * @param config          配置
     * @return 结果
     */
    public static String fallbackSummary(List<ChatMessage> coveredMessages,
                                         LLMCompactionConfig config) {
        if (coveredMessages == null || coveredMessages.isEmpty()) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (ChatMessage message : coveredMessages) {
            if (message instanceof SystemMessage) {
                continue;
            }
            if (message instanceof ToolExecutionResultMessage toolResult
                    && !Boolean.TRUE.equals(toolResult.isError())) {
                continue;
            }
            String line = describe(message, config);
            if (!line.isEmpty()) {
                result.append("- ").append(line).append('\n');
            }
            if (result.length() >= config.maxSummaryChars()) {
                break;
            }
        }
        return clip(result.toString(), config.maxSummaryChars());
    }

    /**
     * 摘要包装文本。
     *
     * @param summary 摘要
     * @return 结果
     */
    public static String wrapSummary(String summary) {
        if (summary == null || summary.isBlank()) {
            return "";
        }
        return SUMMARY_OPEN + "\n" + SUMMARY_NOTICE + "\n" + summary.trim() + "\n" + SUMMARY_CLOSE;
    }

    private static List<ChatMessage> injectSummary(List<ChatMessage> messages, String summary) {
        String wrapped = wrapSummary(summary);
        if (wrapped.isEmpty() || messages == null || messages.isEmpty()) {
            return messages == null ? List.of() : List.copyOf(messages);
        }
        List<ChatMessage> result = new ArrayList<>(messages.size() + 1);
        boolean injected = false;
        for (ChatMessage message : messages) {
            if (!injected && message instanceof UserMessage userMessage) {
                List<Content> contents = new ArrayList<>();
                if (userMessage.hasSingleText()) {
                    contents.add(TextContent.from(wrapped + "\n\n" + userMessage.singleText()));
                } else {
                    contents.add(TextContent.from(wrapped + "\n\n"));
                    contents.addAll(userMessage.contents());
                }
                result.add(userMessage.toBuilder().contents(contents).build());
                injected = true;
            } else {
                result.add(message);
            }
        }
        if (!injected) {
            result.add(0, UserMessage.from(wrapped));
        }
        return List.copyOf(result);
    }

    private static String describe(ChatMessage message, LLMCompactionConfig config) {
        if (message instanceof UserMessage userMessage) {
            return "User: " + clip(firstText(userMessage.contents()), TEXT_PREVIEW_CHARS);
        }
        if (message instanceof AiMessage aiMessage) {
            StringBuilder result = new StringBuilder("Assistant: ");
            String text = clip(aiMessage.text(), TEXT_PREVIEW_CHARS);
            if (!text.isEmpty()) {
                result.append(text);
            }
            if (aiMessage.hasToolExecutionRequests()) {
                result.append(" [tools:");
                for (ToolExecutionRequest request : aiMessage.toolExecutionRequests()) {
                    result.append(' ').append(request.name())
                            .append('(').append(clip(request.arguments(), 160)).append(')');
                }
                result.append(']');
            }
            return result.toString();
        }
        if (message instanceof ToolExecutionResultMessage toolResult) {
            String prefix = Boolean.TRUE.equals(toolResult.isError())
                    ? "Tool error (" : "Tool (";
            return prefix + toolResult.toolName() + "): "
                    + clip(toolResult.text(), config.toolPreviewChars());
        }
        return "";
    }

    private static String firstText(List<Content> contents) {
        if (contents == null) {
            return "";
        }
        for (Content content : contents) {
            if (content instanceof TextContent textContent) {
                return textContent.text() == null ? "" : textContent.text();
            }
        }
        return "";
    }

    private static String clip(String value, int maxChars) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String normalized = value.replace('\r', ' ').replace('\n', ' ').trim();
        return normalized.length() <= maxChars
                ? normalized : normalized.substring(0, Math.max(0, maxChars - 1)) + "…";
    }

    private static String idAt(List<String> ids, int index) {
        if (ids == null || index >= ids.size()) {
            return null;
        }
        return ids.get(index);
    }

    /**
     * 消息轮次单元。
     */
    public static final class Unit {

        private final int startIndex;

        private final List<ChatMessage> messages;

        private final List<String> ids;

        private long tokens;

        private boolean containsUser;

        private boolean toolExchange;

        private boolean fixed;

        /**
         * 构造Unit实例
         *
         * @param startIndex 起始消息下标
         * @param messages   消息
         * @param ids        消息标识
         * @param tokens     估算令牌数
         * @param containsUser 是否包含用户消息
         * @param toolExchange 是否为工具调用组
         */
        Unit(int startIndex, List<ChatMessage> messages, List<String> ids,
             long tokens, boolean containsUser, boolean toolExchange) {
            this.startIndex = startIndex;
            this.messages = messages;
            this.ids = ids;
            this.tokens = tokens;
            this.containsUser = containsUser;
            this.toolExchange = toolExchange;
        }

        /**
         * 获取起始消息下标
         *
         * @return 结果
         */
        public int startIndex() {
            return this.startIndex;
        }

        /**
         * 获取消息
         *
         * @return 结果
         */
        public List<ChatMessage> messages() {
            return List.copyOf(this.messages);
        }

        /**
         * 获取标识
         *
         * @return 结果
         */
        public List<String> ids() {
            return List.copyOf(this.ids);
        }

        /**
         * 获取估算令牌数
         *
         * @return 结果
         */
        public long tokens() {
            return this.tokens;
        }

        /**
         * 是否包含用户消息
         *
         * @return 结果
         */
        public boolean containsUser() {
            return this.containsUser;
        }

        /**
         * 是否为工具调用组
         *
         * @return 结果
         */
        public boolean toolExchange() {
            return this.toolExchange;
        }
    }

    /**
     * 压缩规划结果。
     *
     * @param coveredUnitCount 覆盖单元数
     * @param coveredMessages  覆盖消息
     * @param coveredIds       覆盖消息标识
     * @param coveredTokens    覆盖消息令牌数
     * @param compactable      是否值得摘要
     */
    public record Plan(int coveredUnitCount,
                       List<ChatMessage> coveredMessages,
                       List<String> coveredIds,
                       long coveredTokens,
                       boolean compactable) {
    }
}
