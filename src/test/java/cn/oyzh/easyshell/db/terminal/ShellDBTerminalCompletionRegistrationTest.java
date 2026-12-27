package cn.oyzh.easyshell.db.terminal;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * 九个数据库终端必须注册 Tab 补全处理器，防止只接了部分方言。
 *
 * @since 2026-12-09
 *
 * @author oyzh
 */
public class ShellDBTerminalCompletionRegistrationTest {

    /**
     * 已接入补全的终端面板源码路径
     */
    private static final List<String> PANES = List.of(
            "src/main/java/cn/oyzh/easyshell/terminal/mysql/MysqlTerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/mariadb/MariadbTerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/postgresql/PostgresqlTerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/oracle/OracleTerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/sqlserver/SqlServerTerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/db2/Db2TerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/dameng/DamengTerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/h2/ShellH2TerminalPane.java",
            "src/main/java/cn/oyzh/easyshell/terminal/sqlite/ShellSqliteTerminalPane.java");

    /**
     * 空输入必须先展示内置命令列表，不能被 NOP 边界检查提前拦截
     *
     * @throws IOException 异常
     */
    @Test
    public void emptyInputHandledBeforeNopGuard() throws IOException {
        String path = "src/main/java/cn/oyzh/easyshell/db/terminal/ShellDBTerminalCompleteHandler.java";
        String source = Files.readString(Path.of(path));
        int method = source.indexOf("public boolean completion(String line, DBTerminalPane terminal)");
        assertTrue(path + " 缺少 completion 方法", method >= 0);
        int emptyBranch = source.indexOf("StringUtil.isEmpty(input)", method);
        int nopGuard = source.indexOf("terminal.checkNop()", method);
        assertTrue(path + " 缺少空输入内置命令分支", emptyBranch > method);
        assertTrue(path + " 空输入必须在 NOP 边界判断之前处理", nopGuard > emptyBranch);
    }

    /**
     * 执行allDatabaseTerminalsRegisterCompletionHandler处理
     *
     * @throws IOException 异常
     */
    @Test
    public void allDatabaseTerminalsRegisterCompletionHandler() throws IOException {
        for (String path : PANES) {
            String source = Files.readString(Path.of(path));
            int method = source.indexOf("public void initNode()");
            assertTrue(path + " 缺少 initNode", method >= 0);
            int handler = source.indexOf("this.completeHandler(ShellDBTerminalCompleteHandler.INSTANCE);", method);
            assertTrue(path + " 未注册数据库终端补全处理器", handler >= 0);
            int superCall = source.indexOf("super.initNode();", method);
            assertTrue(path + " 补全处理器被基类覆盖，必须放在 super.initNode() 之后",
                    superCall >= 0 && handler > superCall);
            assertTrue(path + " 初始化时未预热补全索引",
                    source.contains("ShellDBTerminalCompleteHandler.activate(this);"));
        }
    }
}
