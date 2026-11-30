package cn.oyzh.easyshell.terminal.mysql;

import cn.oyzh.fx.db.terminal.DBShowDatabasesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowDbsTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowSchemasTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowTablesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBUseTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * mysql终端管理器
 *
 * @author oyzh
 * @since 2026-06-16
 */
public class MysqlTerminalManager {

    /**
     * 注册处理器
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(MysqlTerminalPane.TERMINAL_NAME, HelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(MysqlTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);

        TerminalManager.registerHandler(MysqlTerminalPane.TERMINAL_NAME, DBUseTerminalCommandHandler.class);
        TerminalManager.registerHandler(MysqlTerminalPane.TERMINAL_NAME, DBShowDbsTerminalCommandHandler.class);
        TerminalManager.registerHandler(MysqlTerminalPane.TERMINAL_NAME, DBShowTablesTerminalCommandHandler.class);
        TerminalManager.registerHandler(MysqlTerminalPane.TERMINAL_NAME, DBShowSchemasTerminalCommandHandler.class);
        TerminalManager.registerHandler(MysqlTerminalPane.TERMINAL_NAME, DBShowDatabasesTerminalCommandHandler.class);
    }
}
