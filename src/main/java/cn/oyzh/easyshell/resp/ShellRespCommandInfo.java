package cn.oyzh.easyshell.resp;

import java.util.List;
import java.util.Map;

/**
 * RESP 命令元数据（屏蔽驱动差异）
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespCommandInfo {

    private final String name;
    private final long arity;
    private final List<String> flags;
    private final long firstKey;
    private final long lastKey;
    private final long step;
    private final Map<String, ShellRespCommandInfo> subcommands;

    public ShellRespCommandInfo(String name, long arity, List<String> flags, long firstKey, long lastKey, long step,
                                Map<String, ShellRespCommandInfo> subcommands) {
        this.name = name;
        this.arity = arity;
        this.flags = flags;
        this.firstKey = firstKey;
        this.lastKey = lastKey;
        this.step = step;
        this.subcommands = subcommands;
    }

    public String getName() {
        return name;
    }

    public long getArity() {
        return arity;
    }

    public List<String> getFlags() {
        return flags;
    }

    public long getFirstKey() {
        return firstKey;
    }

    public long getLastKey() {
        return lastKey;
    }

    public long getStep() {
        return step;
    }

    public Map<String, ShellRespCommandInfo> getSubcommands() {
        return subcommands;
    }
}
