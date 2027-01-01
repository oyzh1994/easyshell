package cn.oyzh.easyshell.terminal.kvrocks;

import cn.oyzh.easyshell.terminal.kvrocks.basic.KVRocksConnectCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * KVRocks v2 终端管理器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class KVRocksTerminalManager {

    /**
     * 注册 KVRocks v2 终端的静态命令处理器。
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(KVRocksTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(KVRocksTerminalPane.TERMINAL_NAME, KVRocksHelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(KVRocksTerminalPane.TERMINAL_NAME, KVRocksHelpCommandHandler.class);
        TerminalManager.registerHandler(KVRocksTerminalPane.TERMINAL_NAME, KVRocksConnectCommandHandler.class);
    }
}
