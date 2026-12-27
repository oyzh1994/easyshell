package cn.oyzh.easyshell.llm;

import cn.oyzh.easyshell.llm.tool.LLMTools;

import java.util.function.Supplier;

/**
 * LLMTabCapability 接口。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public interface LLMTabCapability {

    /**
     * 获取Tab标识
     *
     * @return 获取到的Tab标识
     */
    String getTabId();

    /**
     * 获取Tab名称
     *
     * @return 获取到的Tab名称
     */
    String getTabName();

    /**
     * 获取ToolsFunc
     *
     * @return 获取到的ToolsFunc
     */
    Supplier<? extends LLMTools> getToolsFunc();

}
