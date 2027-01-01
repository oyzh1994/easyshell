package cn.oyzh.easyshell.event.dragonfly;

import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import redis.clients.jedis.CommandArguments;
import redis.clients.jedis.args.Rawable;

/**
 * dragonfly客户端操作事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyClientActionEvent extends Event<String> implements EventFormatter {

    /**
     * 命令参数
     */
    private CommandArguments arguments;

    /**
     * 获取Arguments
     *
     * @return 获取到的Arguments
     */
    public CommandArguments getArguments() {
        return arguments;
    }

    /**
     * 设置Arguments
     *
     * @param arguments 参数
     */
    public void setArguments(CommandArguments arguments) {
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
        for (Rawable argument : this.arguments) {
            sb.append(" ").append(new String(argument.getRaw()));
        }
        return sb.toString();
    }
}
