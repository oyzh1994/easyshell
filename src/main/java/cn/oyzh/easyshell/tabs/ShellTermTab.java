package cn.oyzh.easyshell.tabs;

import cn.oyzh.fx.plus.gui.tabs.RichTabController;

/**
 * shell终端tab
 *
 * @author oyzh
 * @since 2025-06-11
 */
public abstract class ShellTermTab extends ShellConnectTab {

    @Override
    protected RichTabController controller() {
        return super.controller();
    }

    /**
     * 运行片段
     *
     * @param content 内容
     * @throws Exception 异常
     */
    public abstract void runSnippet(String content) throws Exception;

}
