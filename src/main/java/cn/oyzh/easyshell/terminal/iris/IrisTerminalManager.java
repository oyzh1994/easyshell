package cn.oyzh.easyshell.terminal.iris;

import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * IRIS终端管理器
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisTerminalManager {

    public static void registerHandlers() {
        TerminalManager.registerHandler(IrisTerminalPane.TERMINAL_NAME, HelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(IrisTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
    }
}
