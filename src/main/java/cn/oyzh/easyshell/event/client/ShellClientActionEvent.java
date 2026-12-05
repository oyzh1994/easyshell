package cn.oyzh.easyshell.event.client;

import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;

/**
 * 客户端操作事件
 *
 * @author oyzh
 * @since 2025-04-21
 */
public class ShellClientActionEvent extends Event<String> implements EventFormatter {

    /**
     * 操作
     */
    private String action;

    /**
     * 获取Action
     *
     * @return 获取到的Action
     */
    public String getAction() {
        return action;
    }

    /**
     * 设置Action
     *
     * @param action 参数
     */
    public void setAction(String action) {
        this.action = action;
    }

    @Override
    public String eventFormat() {
        StringBuilder sb = new StringBuilder();
        sb.append(this.data());
        sb.append(" > ");
        sb.append(this.action);
        return sb.toString();
    }
}
