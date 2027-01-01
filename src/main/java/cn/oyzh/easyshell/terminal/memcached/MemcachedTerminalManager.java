package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * memcached 终端管理器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedTerminalManager {

    /**
     * 注册 memcached 终端的静态命令处理器
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(MemcachedTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(MemcachedTerminalPane.TERMINAL_NAME, MemcachedHelpCommandHandler.class);
    }
}