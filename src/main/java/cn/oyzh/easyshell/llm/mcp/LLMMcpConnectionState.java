package cn.oyzh.easyshell.llm.mcp;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import java.util.Locale;


/**
 * MCP Server 连接检查状态。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public enum LLMMcpConnectionState {

    UNKNOWN,

    CHECKING,

    CONNECTED,

    FAILED;

    /**
     * 获取Display文本
     *
     * @param toolCount tool数量
     * @return 获取到的Display文本
     */
    public String getDisplayText(int toolCount) {
        return switch (this) {
            case UNKNOWN -> ShellI18nHelper.shellLlmMcpConnectionUnknown();
            case CHECKING -> ShellI18nHelper.shellLlmMcpConnectionChecking();
            case CONNECTED -> String.format(Locale.ROOT,
                    ShellI18nHelper.shellLlmMcpConnectionConnected(), toolCount);
            case FAILED -> ShellI18nHelper.shellLlmMcpConnectionFailed();
        };
    }
}
