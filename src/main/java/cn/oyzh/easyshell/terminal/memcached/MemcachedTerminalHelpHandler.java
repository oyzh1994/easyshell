package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;

/**
 * memcached 终端帮助处理器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedTerminalHelpHandler extends BaseTerminalHelpHandler<MemcachedTerminalPane> {

    /**
     * 当前实例
     */
    public static final MemcachedTerminalHelpHandler INSTANCE = new MemcachedTerminalHelpHandler();

    @Override
    public void help(String input, MemcachedTerminalPane terminal) {
        terminal.outputByPrompt(MemcachedHelpCommandHandler.render(input));
    }
}