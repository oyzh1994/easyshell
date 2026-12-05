package cn.oyzh.easyshell.llm.agent;

import java.util.Locale;

/**
 * Agent worker tool domain.
 *
 * @author oyzh
 * @since 2026-11-21
 */
public enum LLMAgentType {

    CONNECTION,

    INTERNAL,

    LOCAL,

    MCP;

    /**
     * 从
     *
     * @param value 值
     * @return 处理结果
     */
    public static LLMAgentType from(String value) {
        if (value == null) {
            return CONNECTION;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "internal", "application", "app" -> INTERNAL;
            case "local", "local_execution", "local-machine", "machine" -> LOCAL;
            case "mcp", "external" -> MCP;
            default -> CONNECTION;
        };
    }
}
