package cn.oyzh.easyshell.terminal.dragonfly;

import cn.oyzh.easyshell.terminal.dragonfly.basic.DragonflyConnectCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * Dragonfly v2 终端管理器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class DragonflyTerminalManager {

    /**
     * 注册 Dragonfly v2 终端的静态命令处理器。
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(DragonflyTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(DragonflyTerminalPane.TERMINAL_NAME, DragonflyHelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(DragonflyTerminalPane.TERMINAL_NAME, DragonflyHelpCommandHandler.class);
        TerminalManager.registerHandler(DragonflyTerminalPane.TERMINAL_NAME, DragonflyConnectCommandHandler.class);
    }
}
