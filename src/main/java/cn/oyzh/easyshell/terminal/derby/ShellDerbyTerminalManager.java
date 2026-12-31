package cn.oyzh.easyshell.terminal.derby;

import cn.oyzh.fx.db.terminal.DBShowDatabasesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowDbsTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowSchemasTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowTablesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBUseTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * Derby 终端管理器。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class ShellDerbyTerminalManager {

    /**
     * 构造ShellDerbyTerminalManager实例
     */
    private ShellDerbyTerminalManager() {
    }

    /**
     * 注册命令处理器。
     */
    public static void registerHandlers() {
        // 标准命令
        TerminalManager.registerHandler(ShellDerbyTerminalPane.TERMINAL_NAME, HelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDerbyTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);

        // 基础命令
        TerminalManager.registerHandler(ShellDerbyTerminalPane.TERMINAL_NAME, DBUseTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDerbyTerminalPane.TERMINAL_NAME, DBShowDbsTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDerbyTerminalPane.TERMINAL_NAME, DBShowTablesTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDerbyTerminalPane.TERMINAL_NAME, DBShowSchemasTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDerbyTerminalPane.TERMINAL_NAME, DBShowDatabasesTerminalCommandHandler.class);
    }
}
