package cn.oyzh.easyshell.terminal.jdbc;

import cn.oyzh.fx.db.terminal.DBShowDatabasesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowDbsTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowSchemasTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowTablesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBUseTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * 通用 JDBC 终端管理器。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class ShellJdbcTerminalManager {

    /**
     * 构造ShellJdbcTerminalManager实例
     */
    private ShellJdbcTerminalManager() {
    }

    /**
     * 注册命令处理器。
     */
    public static void registerHandlers() {
        // 标准命令
        TerminalManager.registerHandler(ShellJdbcTerminalPane.TERMINAL_NAME, HelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellJdbcTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);

        // 基础命令
        TerminalManager.registerHandler(ShellJdbcTerminalPane.TERMINAL_NAME, DBUseTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellJdbcTerminalPane.TERMINAL_NAME, DBShowDbsTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellJdbcTerminalPane.TERMINAL_NAME, DBShowTablesTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellJdbcTerminalPane.TERMINAL_NAME, DBShowSchemasTerminalCommandHandler.class);
        TerminalManager.registerHandler(ShellJdbcTerminalPane.TERMINAL_NAME, DBShowDatabasesTerminalCommandHandler.class);
    }
}
