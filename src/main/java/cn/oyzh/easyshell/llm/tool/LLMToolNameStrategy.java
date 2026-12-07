package cn.oyzh.easyshell.llm.tool;

import cn.oyzh.common.util.StringUtil;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.agent.tool.ToolSpecifications;
import dev.langchain4j.data.message.ToolExecutionResultMessage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Returns a corrective tool result when the model uses an unregistered tool name.
 *
 * @author oyzh
 * @since 2026-11-09
 */
public final class LLMToolNameStrategy {

    /**
     * 构造LLMToolNameStrategy实例
     */
    private LLMToolNameStrategy() {
    }

    /**
     * Creates a strategy containing the exact tool names registered in the current AI service.
     *
     * @param tools tool objects
     * @return hallucinated tool name strategy
     */
    public static Function<ToolExecutionRequest, ToolExecutionResultMessage> create(Collection<?> tools) {
        return create(tools, Set.of());
    }

    /**
     * Creates a strategy containing local and provider-supplied tool names.
     *
     * @param tools tool objects
     * @param additionalNames provider-supplied tool names
     * @return hallucinated tool name strategy
     */
    public static Function<ToolExecutionRequest, ToolExecutionResultMessage> create(Collection<?> tools,
                                                                                     Collection<String> additionalNames) {
        validateUnique(tools, additionalNames);
        Set<String> names = new LinkedHashSet<>();
        for (Object tool : tools) {
            for (ToolSpecification specification : ToolSpecifications.toolSpecificationsFrom(tool)) {
                names.add(specification.name());
            }
        }
        if (additionalNames != null) {
            names.addAll(additionalNames);
        }
        return request -> result(request, names);
    }

    /**
     * Rejects duplicate tool names before the AI service is created.
     *
     * @param tools           local tool objects
     * @param additionalNames provider-supplied tool names
     */
    public static void validateUnique(Collection<?> tools, Collection<String> additionalNames) {
        Map<String, List<String>> sources = new LinkedHashMap<>();
        if (tools != null) {
            for (Object tool : tools) {
                if (tool == null) {
                    continue;
                }
                String source = tool.getClass().getName();
                for (ToolSpecification specification : ToolSpecifications.toolSpecificationsFrom(tool)) {
                    sources.computeIfAbsent(specification.name(),
                            ignored -> new ArrayList<>()).add(source);
                }
            }
        }
        if (additionalNames != null) {
            for (String name : additionalNames) {
                if (StringUtil.isNotBlank(name)) {
                    sources.computeIfAbsent(name,
                            ignored -> new ArrayList<>()).add("provider");
                }
            }
        }
        List<String> duplicateNames = sources.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .map(entry -> entry.getKey() + " <- " + String.join(", ", entry.getValue()))
                .toList();
        if (!duplicateNames.isEmpty()) {
            throw new IllegalArgumentException(
                    "Duplicate LLM tool names: " + String.join("; ", duplicateNames));
        }
    }

    /**
     * 获取结果
     *
     * @param request 请求
     * @param toolNames toolNames
     * @return 处理结果
     */
    static ToolExecutionResultMessage result(ToolExecutionRequest request, Collection<String> toolNames) {
        String suggestion = suggest(toolNames, request.name());
        StringBuilder text = new StringBuilder()
                .append("Tool '").append(request.name()).append("' is not registered. ")
                .append("Tool names are case-sensitive and must be used exactly as defined. ");
        if (suggestion != null) {
            text.append("Did you mean '").append(suggestion).append("'? ")
                    .append("Retry the tool call with name '").append(suggestion)
                    .append("' and the same arguments.");
        } else {
            text.append("Use only a tool name explicitly defined in the current request; ")
                    .append("do not translate names to snake_case or kebab-case.");
        }
        return ToolExecutionResultMessage.builder()
                .id(request.id())
                .toolName(request.name())
                .text(text.toString())
                .isError(true)
                .build();
    }

    /**
     * 获取suggest
     *
     * @param toolNames toolNames
     * @param requestedName requested名称
     * @return 结果字符串
     */
    static String suggest(Collection<String> toolNames, String requestedName) {
        String requested = normalize(requestedName);
        if (requested.isEmpty()) {
            return null;
        }
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String name : toolNames) {
            String normalized = normalize(name);
            if (requested.equals(normalized)) {
                return name;
            }
            int distance = distance(requested, normalized);
            if (distance < bestDistance) {
                best = name;
                bestDistance = distance;
            }
        }
        int threshold = Math.max(2, requested.length() / 3);
        return bestDistance <= threshold ? best : null;
    }

    /**
     * 规范化
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String normalize(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (Character.isLetterOrDigit(character)) {
                result.append(Character.toLowerCase(character));
            }
        }
        return result.toString().toLowerCase(Locale.ROOT);
    }

    /**
     * 获取distance
     *
     * @param first 参数
     * @param second 参数
     * @return 处理结果
     */
    private static int distance(String first, String second) {
        int[] previous = new int[second.length() + 1];
        int[] current = new int[second.length() + 1];
        for (int index = 0; index <= second.length(); index++) {
            previous[index] = index;
        }
        for (int firstIndex = 1; firstIndex <= first.length(); firstIndex++) {
            current[0] = firstIndex;
            for (int secondIndex = 1; secondIndex <= second.length(); secondIndex++) {
                int substitution = previous[secondIndex - 1]
                        + (first.charAt(firstIndex - 1) == second.charAt(secondIndex - 1) ? 0 : 1);
                current[secondIndex] = Math.min(
                        Math.min(previous[secondIndex] + 1, current[secondIndex - 1] + 1),
                        substitution);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[second.length()];
    }
}
