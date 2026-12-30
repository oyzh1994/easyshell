package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.easyshell.terminal.hsqldb.ShellHsqldbTerminalManager;
import cn.oyzh.easyshell.terminal.hsqldb.ShellHsqldbTerminalPane;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/**
 * Hsqldb 终端命令测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbTerminalTest {

    @Test
    public void testSqlAndLegacyCommandsUseSqlFallback() throws Exception {
        ShellHsqldbTerminalManager.registerHandlers();

        assertNull(TerminalManager.findHandler(ShellHsqldbTerminalPane.TERMINAL_NAME, "SELECT 1;"));
        assertNull(TerminalManager.findHandler(ShellHsqldbTerminalPane.TERMINAL_NAME, ".tables"));
    }

    @Test
    public void testBasicCommandHandlers() throws Exception {
        ShellHsqldbTerminalManager.registerHandlers();

        TerminalCommandHandler<?, ?> showTables = TerminalManager.findHandler(
                ShellHsqldbTerminalPane.TERMINAL_NAME, "show tables;");
        assertNotNull(showTables);
        TerminalCommand tableCommand = showTables.parseCommand("show tables;");
        assertArrayEquals(new String[]{"show", "tables;"}, tableCommand.getArgs());

        TerminalCommandHandler<?, ?> showSchemas = TerminalManager.findHandler(
                ShellHsqldbTerminalPane.TERMINAL_NAME, "show schemas;");
        assertNotNull(showSchemas);

        TerminalCommandHandler<?, ?> use = TerminalManager.findHandler(
                ShellHsqldbTerminalPane.TERMINAL_NAME, "use PUBLIC;");
        assertNotNull(use);
        TerminalCommand useCommand = use.parseCommand("use PUBLIC;");
        assertArrayEquals(new String[]{"use", "PUBLIC;"}, useCommand.getArgs());
    }
}
