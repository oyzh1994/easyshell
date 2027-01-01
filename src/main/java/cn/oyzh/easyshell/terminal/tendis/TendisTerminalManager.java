package cn.oyzh.easyshell.terminal.tendis;

import cn.oyzh.easyshell.terminal.tendis.basic.TendisConnectCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * Tendis v2 终端管理器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TendisTerminalManager {

    /**
     * 注册 Tendis v2 终端的静态命令处理器。
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(TendisTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(TendisTerminalPane.TERMINAL_NAME, TendisHelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(TendisTerminalPane.TERMINAL_NAME, TendisHelpCommandHandler.class);
        TerminalManager.registerHandler(TendisTerminalPane.TERMINAL_NAME, TendisConnectCommandHandler.class);
    }
}
