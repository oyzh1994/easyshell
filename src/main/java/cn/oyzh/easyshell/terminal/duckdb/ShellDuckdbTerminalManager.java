package cn.oyzh.easyshell.terminal.duckdb;

import cn.oyzh.fx.db.terminal.DBShowDatabasesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowDbsTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowSchemasTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowTablesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBUseTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * Duckdb 终端管理器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellDuckdbTerminalManager {

    /**
     * 构造ShellDuckdbTerminalManager实例
     */
    private ShellDuckdbTerminalManager() {
    }

    /**
     * 注册命令处理器。
     */
    public static void registerHandlers() {
        // 标准命令
        TerminalManager.registerHandler(ShellDuckdbTerminalPane.TERMINAL_NAME, HelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDuckdbTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);

        // 基础命令
        TerminalManager.registerHandler(ShellDuckdbTerminalPane.TERMINAL_NAME, DBUseTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDuckdbTerminalPane.TERMINAL_NAME, DBShowDbsTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDuckdbTerminalPane.TERMINAL_NAME, DBShowTablesTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDuckdbTerminalPane.TERMINAL_NAME, DBShowSchemasTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellDuckdbTerminalPane.TERMINAL_NAME, DBShowDatabasesTerminalCommandHandler.class);
    }
}
