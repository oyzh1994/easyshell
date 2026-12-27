package cn.oyzh.easyshell.terminal;

import cn.oyzh.easyshell.terminal.dameng.DamengTerminalManager;
import cn.oyzh.easyshell.terminal.dameng.DamengTerminalPane;
import cn.oyzh.easyshell.terminal.mariadb.MariadbTerminalManager;
import cn.oyzh.easyshell.terminal.mariadb.MariadbTerminalPane;
import cn.oyzh.easyshell.terminal.mongo.MongoTerminalManager;
import cn.oyzh.easyshell.terminal.mongo.MongoTerminalPane;
import cn.oyzh.easyshell.terminal.mysql.MysqlTerminalManager;
import cn.oyzh.easyshell.terminal.mysql.MysqlTerminalPane;
import cn.oyzh.easyshell.terminal.sqlite.ShellSqliteTerminalManager;
import cn.oyzh.easyshell.terminal.sqlite.ShellSqliteTerminalPane;
import cn.oyzh.easyshell.terminal.sqlserver.SqlServerTerminalManager;
import cn.oyzh.easyshell.terminal.sqlserver.SqlServerTerminalPane;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommand;
import cn.oyzh.fx.terminal.standard.ClearTerminalCommandHandler;
import cn.oyzh.fx.terminal.standard.HelpTerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * 数据库终端内置命令测试。
 *
 * @since 2026-11-04
 *
 * @author oyzh
 */
public class DatabaseTerminalCommandTest {

    /**
     * 测试Help清空Commands
     *
     * @throws Exception 异常
     */
    @Test
    public void testHelpAndClearCommands() throws Exception {
        this.assertBuiltInCommands(MysqlTerminalPane.TERMINAL_NAME, MysqlTerminalManager::registerHandlers);
        this.assertBuiltInCommands(MariadbTerminalPane.TERMINAL_NAME, MariadbTerminalManager::registerHandlers);
        this.assertBuiltInCommands(DamengTerminalPane.TERMINAL_NAME, DamengTerminalManager::registerHandlers);
        this.assertBuiltInCommands(MongoTerminalPane.TERMINAL_NAME, MongoTerminalManager::registerHandlers);
        this.assertBuiltInCommands(ShellSqliteTerminalPane.TERMINAL_NAME, ShellSqliteTerminalManager::registerHandlers);
        this.assertBuiltInCommands(SqlServerTerminalPane.TERMINAL_NAME, SqlServerTerminalManager::registerHandlers);

//        this.assertUseCommand(MysqlTerminalPane.TERMINAL_NAME, "use test;", MysqlUseTerminalCommandHandler.class);
//        this.assertUseCommand(MariadbTerminalPane.TERMINAL_NAME, "use test;", MariadbUseTerminalCommandHandler.class);
//        this.assertUseCommand(DamengTerminalPane.TERMINAL_NAME, "use test;", DamengUseTerminalCommandHandler.class);
//        this.assertUseCommand(ShellSqliteTerminalPane.TERMINAL_NAME, "use main;", SqliteUseTerminalCommandHandler.class);
//        this.assertUseCommand(SqlServerTerminalPane.TERMINAL_NAME, "use dbo;", SqlServerUseTerminalCommandHandler.class);
    }

    /**
     * 断言BuiltInCommands
     *
     * @param terminalName 终端名称
     * @param register 参数
     * @throws Exception 异常
     */
    private void assertBuiltInCommands(String terminalName, Runnable register) throws Exception {
        register.run();
        assertTrue(TerminalManager.findHandler(terminalName, "help") instanceof HelpTerminalCommandHandler);
        assertTrue(TerminalManager.findHandler(terminalName, "help;") instanceof HelpTerminalCommandHandler);
        assertTrue(TerminalManager.findHandler(terminalName, "clear") instanceof ClearTerminalCommandHandler);
        assertTrue(TerminalManager.findHandler(terminalName, "clear;") instanceof ClearTerminalCommandHandler);

        ClearTerminalCommandHandler clearHis = (ClearTerminalCommandHandler) TerminalManager.findHandler(terminalName, "clear -his;");
        assertTrue(clearHis != null);
        ClearTerminalCommand clearHisCommand = clearHis.parseCommand("clear -his;");
        assertTrue(clearHisCommand.isClearHis());
    }

    /**
     * 断言Use命令
     *
     * @param terminalName 终端名称
     * @param input 输入
     * @param handlerType 处理器类型
     */
    private void assertUseCommand(String terminalName, String input, Class<?> handlerType) {
        assertTrue(handlerType.isInstance(TerminalManager.findHandler(terminalName, input)));
    }
}
