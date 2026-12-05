package cn.oyzh.easyshell.llm.mcp;

/**
 * MCP 客户端传输方式。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public enum LLMMcpTransport {

    STDIO,

    STREAMABLE_HTTP,

    WEBSOCKET;

    /**
     * 从Ordinal
     *
     * @param ordinal 参数
     * @return 处理结果
     */
    public static LLMMcpTransport fromOrdinal(int ordinal) {
        LLMMcpTransport[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return STDIO;
        }
        return values[ordinal];
    }

    /**
     * 判断是否usesURL
     *
     * @return 是否满足条件
     */
    public boolean usesUrl() {
        return this != STDIO;
    }

    /**
     * 获取Display名称
     *
     * @return 获取到的Display名称
     */
    public String getDisplayName() {
        return switch (this) {
            case STDIO -> "stdio";
            case STREAMABLE_HTTP -> "Streamable HTTP";
            case WEBSOCKET -> "WebSocket";
        };
    }

    @Override
    public String toString() {
        return this.getDisplayName();
    }
}
