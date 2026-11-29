package cn.oyzh.easyshell.terminal.db2;

import cn.oyzh.easyshell.terminal.db2.Db2TerminalPane;
import cn.oyzh.easyshell.terminal.db2.basic.Db2ShowDatabasesTerminalCommandHandler;
import cn.oyzh.easyshell.terminal.db2.basic.Db2ShowDbsTerminalCommandHandler;
import cn.oyzh.easyshell.terminal.db2.basic.Db2ShowTablesTerminalCommandHandler;
import cn.oyzh.easyshell.terminal.db2.basic.Db2UseTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * Db2终端管理器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2TerminalManager {

    /**
     * 注册处理器
     */
    public static void registerHandlers() {
        // 标准命令
        TerminalManager.registerHandler(Db2TerminalPane.TERMINAL_NAME, HelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(Db2TerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);

        // 基础命令
        TerminalManager.registerHandler(Db2TerminalPane.TERMINAL_NAME, Db2ShowDatabasesTerminalCommandHandler.class);
        TerminalManager.registerHandler(Db2TerminalPane.TERMINAL_NAME, Db2ShowDbsTerminalCommandHandler.class);
        TerminalManager.registerHandler(Db2TerminalPane.TERMINAL_NAME, Db2ShowTablesTerminalCommandHandler.class);
        TerminalManager.registerHandler(Db2TerminalPane.TERMINAL_NAME, Db2UseTerminalCommandHandler.class);
    }
}
