package cn.oyzh.easyshell.terminal.etcdv3;

import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * etcdv3 终端管理器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3TerminalManager {

    /**
     * 注册 etcdv3 终端的静态命令处理器
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(EtcdV3TerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(EtcdV3TerminalPane.TERMINAL_NAME, EtcdV3HelpCommandHandler.class);
    }
}