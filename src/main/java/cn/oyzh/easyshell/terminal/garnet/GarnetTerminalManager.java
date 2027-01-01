package cn.oyzh.easyshell.terminal.garnet;

import cn.oyzh.easyshell.terminal.garnet.basic.GarnetConnectCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * Garnet v2 终端管理器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class GarnetTerminalManager {

    /**
     * 注册 Garnet v2 终端的静态命令处理器。
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(GarnetTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(GarnetTerminalPane.TERMINAL_NAME, GarnetHelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(GarnetTerminalPane.TERMINAL_NAME, GarnetHelpCommandHandler.class);
        TerminalManager.registerHandler(GarnetTerminalPane.TERMINAL_NAME, GarnetConnectCommandHandler.class);
    }
}
