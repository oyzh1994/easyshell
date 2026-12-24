package cn.oyzh.easyshell.terminal.tdsql;

import cn.oyzh.fx.db.terminal.DBShowDatabasesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowDbsTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowSchemasTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowTablesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBUseTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;

/**
 * tdsql终端管理器
 *
 * @author oyzh
 * @since 2026-06-16
 */
public class TdsqlTerminalManager {

    /**
     * 注册处理器
     */
    public static void registerHandlers() {
        TerminalManager.registerHandler(TdsqlTerminalPane.TERMINAL_NAME, HelpTerminalCommandHandler.class);
        TerminalManager.registerHandler(TdsqlTerminalPane.TERMINAL_NAME, ClearTerminalCommandHandler.class);

        TerminalManager.registerHandler(TdsqlTerminalPane.TERMINAL_NAME, DBUseTerminalCommandHandler.class);
        TerminalManager.registerHandler(TdsqlTerminalPane.TERMINAL_NAME, DBShowDbsTerminalCommandHandler.class);
        TerminalManager.registerHandler(TdsqlTerminalPane.TERMINAL_NAME, DBShowTablesTerminalCommandHandler.class);
        TerminalManager.registerHandler(TdsqlTerminalPane.TERMINAL_NAME, DBShowSchemasTerminalCommandHandler.class);
        TerminalManager.registerHandler(TdsqlTerminalPane.TERMINAL_NAME, DBShowDatabasesTerminalCommandHandler.class);
    }
}
