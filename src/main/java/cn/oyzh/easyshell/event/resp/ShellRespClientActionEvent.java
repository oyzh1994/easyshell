package cn.oyzh.easyshell.event.resp;

import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;

import java.util.List;

/**
 * RESP 客户端操作事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespClientActionEvent extends Event<String> implements EventFormatter {

    /**
     * 命令参数
     */
    private List<String> arguments;

    public List<String> getArguments() {
        return arguments;
    }

    public void setArguments(List<String> arguments) {
        this.arguments = arguments;
    }

    @Override
    public String eventFormat() {
        if (this.data() == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(this.data());
        sb.append(" >");
        if (this.arguments != null) {
            for (String argument : this.arguments) {
                sb.append(" ").append(argument);
            }
        }
        return sb.toString();
    }
}
