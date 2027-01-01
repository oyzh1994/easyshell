package cn.oyzh.easyshell.terminal.resp;

import cn.oyzh.easyshell.terminal.resp.basic.RespConnectCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * Resp v2 终端管理器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class RespTerminalManager {

    /**
     * 注册 Resp v2 终端的静态命令处理器。
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(RespTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(RespTerminalPane.TERMINAL_NAME, RespHelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(RespTerminalPane.TERMINAL_NAME, RespHelpCommandHandler.class);
        TerminalManager.registerHandler(RespTerminalPane.TERMINAL_NAME, RespConnectCommandHandler.class);
    }
}
