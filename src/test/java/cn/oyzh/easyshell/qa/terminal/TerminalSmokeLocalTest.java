package cn.oyzh.easyshell.qa.terminal;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.terminal.h2.ShellH2TerminalManager;
import cn.oyzh.easyshell.terminal.sqlite.ShellSqliteTerminalManager;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.util.TerminalManager;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 数据库终端冒烟 · 本地 H2 / SQLite。
 *
 * <p>不只看 FXML 能加载，而是从真实树作用域构造方言终端面板，走产品
 * {@link ShellTerminalTargets#of(Object)} 入口，执行真实命令处理器（show tables /
 * show databases / use）与 {@link DBTerminalPane#eval(String)} 真实 SQL，断言输出
 * 确实来自真实库。这样验证的是「终端打开即可用」的冒烟链路。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TerminalSmokeLocalTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void h2TerminalSmoke() throws Throwable {
        ShellH2TerminalManager.registerHandlers();
        H2Driver driver = new H2Driver();
        driver.open();
        try {
            run(driver);
        } finally {
            driver.close();
        }
    }

    @Test
    public void sqliteTerminalSmoke() throws Throwable {
        ShellSqliteTerminalManager.registerHandlers();
        SqliteDriver driver = new SqliteDriver();
        driver.open();
        try {
            run(driver);
        } finally {
            driver.close();
        }
    }

    private void run(DbDriver driver) throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        String table = "QA_TERM_" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        driver.execute("CREATE TABLE \"" + table + "\" (\"V\" INT)");
        driver.execute("INSERT INTO \"" + table + "\" (\"V\") VALUES (42)");
        try {
            // 从真实树作用域构造终端面板：走产品 ShellTerminalTargets 入口
            DBTerminalPane pane = runOnFx(() -> {
                ComponentTestSupport.UiContext ui = new ComponentTestSupport.UiContext(driver);
                ShellTerminalTarget target = ShellTerminalTargets.of(ui.scopeItem);
                assertTrue("终端目标不应为 null", target != null);
                DBTerminalPane p = target.newTerminalPane();
                assertTrue("方言终端面板不应为 null", p != null);
                return p;
            });

            ScenarioAssert.check(driver, matrix, "term-open-and-prompt",
                    "真实终端面板从树作用域构造且提示符含作用域", () -> {
                        String prompt = runOnFx(pane::prompt);
                        assertTrue("提示符不应为空: " + prompt, prompt != null && !prompt.isBlank());
                        String scope = "h2".equals(driver.id()) ? "PUBLIC" : "main";
                        assertTrue("提示符应含作用域 " + scope + ": " + prompt, prompt.contains(scope));
                    });

            ScenarioAssert.check(driver, matrix, "term-eval-select",
                    "终端执行 SELECT 返回结果文本含真实数据", () -> {
                        String out = runOnFx(() -> {
                            TerminalExecuteResult result = pane.eval(
                                    "SELECT \"V\" FROM \"" + table + "\"");
                            if (result.getException() != null) {
                                throw new AssertionError("eval 异常", result.getException());
                            }
                            return String.valueOf(result.getResult());
                        });
                        assertTrue("终端 SELECT 输出应含 42: " + out, out.contains("42"));
                    });

            ScenarioAssert.check(driver, matrix, "term-show-tables",
                    "show tables 命令处理器返回真实表名", () -> {
                        String out = runOnFx(() -> exec(pane, "show tables;"));
                        assertTrue("show tables 应含新建表 " + table + ": " + out, out.contains(table));
                    });

            ScenarioAssert.check(driver, matrix, "term-show-databases",
                    "show databases 命令处理器返回非空库/模式列表", () -> {
                        String out = runOnFx(() -> exec(pane, "show databases;"));
                        assertTrue("show databases 输出不应为空", out != null && !out.isBlank());
                    });

            ScenarioAssert.check(driver, matrix, "term-use-scope",
                    "use 命令切换到有效作用域后提示符更新", () -> {
                        String scope = "h2".equals(driver.id()) ? "PUBLIC" : "main";
                        String out = runOnFx(() -> exec(pane, "use " + scope + ";"));
                        assertTrue("use 应报告切换: " + out,
                                out.contains("changed") || out.contains("changed".toUpperCase()));
                    });
        } finally {
            System.out.println(matrix.render());
            assertFalse(driver.id() + " 终端冒烟存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    /**
     * 走 Product 命令处理器注册表执行终端命令，返回真实处理器输出。
     */
    private static String exec(DBTerminalPane pane, String input) throws Exception {
        TerminalCommandHandler handler = TerminalManager.findHandler(pane.terminalName(), input);
        if (handler == null) {
            throw new AssertionError("未找到终端命令处理器: " + input);
        }
        TerminalCommand command = handler.parseCommand(input);
        TerminalExecuteResult result = handler.execute(command, pane);
        if (result.getException() != null) {
            throw new AssertionError("终端命令执行异常: " + input, result.getException());
        }
        return String.valueOf(result.getResult());
    }
}
