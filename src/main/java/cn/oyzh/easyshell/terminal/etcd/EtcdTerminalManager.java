package cn.oyzh.easyshell.terminal.etcd;

import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * etcd 终端管理器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdTerminalManager {

    /**
     * 注册 etcd 终端的静态命令处理器
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(EtcdTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);
        TerminalManager.registerHandler(EtcdTerminalPane.TERMINAL_NAME, EtcdHelpCommandHandler.class);
    }
}