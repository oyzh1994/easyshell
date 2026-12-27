package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.terminal.sqlserver.SqlServerTerminalManager;
import cn.oyzh.easyshell.terminal.sqlserver.SqlServerTerminalPane;
import cn.oyzh.fx.db.terminal.DBShowTablesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBUseTerminalCommandHandler;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import javafx.application.Platform;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server终端真实实例测试。
 *
 * @author oyzh
 * @since 2026-11-22
 */
public class SqlServerTerminalIntegrationTest {

    private static ShellSqlServerClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
        SqlServerTerminalManager.registerHandlers();
        // 连接建立依赖 JDBC provider manager，必须先完成驱动上下文初始化
        ShellJdbcDriverContext.initialize();

        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost("127.0.0.1:14333");
        connect.setDatabase("EASYSHELL_SQLSERVER");
        connect.setUser("sa");
        connect.setPassword("easyshell@2026");
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        client = new ShellSqlServerClient(connect);
        client.start(10000);
        client.executeSqlSimple(null, "EASYSHELL_SRC", """
                IF OBJECT_ID(N'[EASYSHELL_SRC].[TERMINAL_TEST]', N'U') IS NULL
                    CREATE TABLE [EASYSHELL_SRC].[TERMINAL_TEST] ([ID] INT NOT NULL PRIMARY KEY)
                """);
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    /**
     * 终端从模式节点打开后按「库 + 模式」分别记录作用域，{@code use} 只写命中的那一维
     * <p>
     * 回归点：曾把同一个名称同时写进库名与模式名，模式名因此被当成库去建连接，
     * {@code show tables} 直接报 «Cannot open database»。这里用真实实例走一遍
     * 「模式节点打开 → use 切模式 → show tables → use 切库」。
     *
     * @throws Exception 异常
     */
    @Test
    public void switchesScopeWithoutOpeningSameNameDatabase() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                SqlServerTerminalPane pane = new SqlServerTerminalPane();
                setField(pane, "client", client);
                // 模拟从模式节点 EASYSHELL_DST 打开终端：所属库与模式分别记录
                pane.setDbName("EASYSHELL_SQLSERVER");
                pane.setSchema("EASYSHELL_DST");
                String prompt = pane.prompt();
                assertTrue(prompt, prompt.startsWith("EASYSHELL_SQLSERVER.EASYSHELL_DST@"));

                // 切模式：库维度必须保留，否则连接会拿模式名去打开同名库
                String useSchema = execute(new DBUseTerminalCommandHandler(), "use EASYSHELL_SRC;", pane);
                assertTrue(useSchema, useSchema.contains("Schema changed"));
                assertEquals("EASYSHELL_SRC", pane.getSchema());
                assertEquals("EASYSHELL_SQLSERVER", pane.getDbName());
                assertTrue(pane.prompt().startsWith("EASYSHELL_SQLSERVER.EASYSHELL_SRC@"));

                // 切模式后元数据命令走的是该模式，且不再出现 Cannot open database
                String tables = execute(new DBShowTablesTerminalCommandHandler(), "show tables;", pane);
                assertTrue(tables, tables.contains("TERMINAL_TEST"));

                // 切库：库维度更新，模式回到该库的会话默认模式
                String useDatabase = execute(new DBUseTerminalCommandHandler(), "use EASYSHELL_SQLSERVER;", pane);
                assertTrue(useDatabase, useDatabase.contains("Database changed"));
                assertEquals("EASYSHELL_SQLSERVER", pane.getDbName());
                assertEquals("dbo", pane.getSchema());
                assertTrue(pane.prompt().startsWith("EASYSHELL_SQLSERVER.dbo@"));

                // 名字不存在时不改动任何维度
                String invalid = execute(new DBUseTerminalCommandHandler(), "use NOT_EXIST_SCOPE;", pane);
                assertTrue(invalid, invalid.contains("invalid"));
                assertEquals("EASYSHELL_SQLSERVER", pane.getDbName());
                assertEquals("dbo", pane.getSchema());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(String.valueOf(error.get().getMessage()), error.get());
        }
    }

//    @Test
//    public void executesShowUseAndMetadataCommandsThroughClient() throws Exception {
//        AtomicReference<Throwable> error = new AtomicReference<>();
//        CountDownLatch done = new CountDownLatch(1);
//        Platform.runLater(() -> {
//            try {
//                SqlServerTerminalPane pane = new SqlServerTerminalPane();
//                setField(pane, "client", client);
//                setField(pane, "schema", "EASYSHELL_SRC");
//
//                String databases = execute(new SqlServerShowDatabasesTerminalCommandHandler(),
//                        "show databases;", pane);
//                assertTrue(databases.contains("EASYSHELL_SQLSERVER"));
//
//                String schemas = execute(new SqlServerShowDbsTerminalCommandHandler(),
//                        "show dbs;", pane);
//                assertTrue(schemas.contains("EASYSHELL_SRC"));
//
//                String tables = execute(new SqlServerShowTablesTerminalCommandHandler(),
//                        "show tables;", pane);
//                assertTrue(tables.contains("TERMINAL_TEST"));
//
//                String use = execute(new SqlServerUseTerminalCommandHandler(),
//                        "use EASYSHELL_DST;", pane);
//                assertTrue(use.contains("Schema changed"));
//                assertTrue("EASYSHELL_DST".equals(pane.getSchema()));
//            } catch (Throwable ex) {
//                error.set(ex);
//            } finally {
//                done.countDown();
//            }
//        });
//        assertTrue(done.await(30, TimeUnit.SECONDS));
//        if (error.get() != null) {
//            throw new AssertionError(error.get());
//        }
//    }

    /**
     * 执行
     *
     * @param handler 处理器
     * @param input 输入
     * @param pane 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static String execute(TerminalCommandHandler handler,
                                  String input, SqlServerTerminalPane pane) throws Exception {
        TerminalExecuteResult result = handler.execute(handler.parseCommand(input), pane);
        assertNull(String.valueOf(result.getException()), result.getException());
        assertFalse(result.getResult() == null);
        return String.valueOf(result.getResult());
    }

    /**
     * 设置字段
     *
     * @param target 目标
     * @param name 名称
     * @param value 值
     * @throws Exception 异常
     */
    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
