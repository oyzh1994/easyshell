package cn.oyzh.easyshell.llm.mcp;
import java.util.Locale;

import cn.oyzh.i18n.I18nResourceBundle;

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
            case UNKNOWN -> I18nResourceBundle.i18nString("shell.llm.mcp.connection.unknown");
            case CHECKING -> I18nResourceBundle.i18nString("shell.llm.mcp.connection.checking");
            case CONNECTED -> String.format(Locale.ROOT,
                    I18nResourceBundle.i18nString("shell.llm.mcp.connection.connected"), toolCount);
            case FAILED -> I18nResourceBundle.i18nString("shell.llm.mcp.connection.failed");
        };
    }
}
