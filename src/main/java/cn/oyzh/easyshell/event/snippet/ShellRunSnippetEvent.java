package cn.oyzh.easyshell.event.snippet;

import cn.oyzh.event.Event;

/**
 * 执行片段事件
 *
 * @author oyzh
 * @since 2025-06-11
 */
public class ShellRunSnippetEvent extends Event<String>   {

    /**
     * 是否在所有tab执行
     */
    private boolean runAll;

    /**
     * 判断是否为RunAll
     *
     * @return 是否满足条件
     */
    public boolean isRunAll() {
        return runAll;
    }

    /**
     * 设置RunAll
     *
     * @param runAll runAll
     */
    public void setRunAll(boolean runAll) {
        this.runAll = runAll;
    }
}
