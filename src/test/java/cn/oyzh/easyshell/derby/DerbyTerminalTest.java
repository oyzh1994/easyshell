package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.terminal.derby.ShellDerbyTerminalManager;
import cn.oyzh.easyshell.terminal.derby.ShellDerbyTerminalPane;
import cn.oyzh.fx.db.terminal.DBShowSchemasTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBShowTablesTerminalCommandHandler;
import cn.oyzh.fx.db.terminal.DBUseTerminalCommandHandler;
import javafx.application.Platform;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Derby 终端命令测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyTerminalTest {

    /**
     * SQL 与遗留命令不注册专用处理器，走 SQL 回退；基础命令由 Derby 终端管理器注册。
     */
    @Test
    public void testCommandWiring() {
        ShellDerbyTerminalManager.registerHandlers();
        assertNull(cn.oyzh.fx.terminal.util.TerminalManager.findHandler(
                ShellDerbyTerminalPane.TERMINAL_NAME, "SELECT 1;"));
        assertNull(cn.oyzh.fx.terminal.util.TerminalManager.findHandler(
                ShellDerbyTerminalPane.TERMINAL_NAME, ".tables"));
        assertNotNull(cn.oyzh.fx.terminal.util.TerminalManager.findHandler(
                ShellDerbyTerminalPane.TERMINAL_NAME, "show tables;"));
        assertNotNull(cn.oyzh.fx.terminal.util.TerminalManager.findHandler(
                ShellDerbyTerminalPane.TERMINAL_NAME, "show schemas;"));
        assertNotNull(cn.oyzh.fx.terminal.util.TerminalManager.findHandler(
                ShellDerbyTerminalPane.TERMINAL_NAME, "use APP;"));
    }

    /**
     * 真实嵌入式库上执行 show schemas / show tables / use，校验终端作用域切换与元数据命令输出。
     */
    @Test
    public void testScopeCommandsWithRealClient() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellDerbyTerminalManager.registerHandlers();

        Path directory = Files.createTempDirectory("easyshell-derby-terminal-");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-terminal-test");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(directory.resolve("terminal").toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        ShellDerbyClient client = new ShellDerbyClient(connect);
        client.start(5);
        try {
            client.executeSqlSimple(null, "APP", "CREATE TABLE ITEM(ID INT PRIMARY KEY)");
            client.executeSqlSimple(null, "APP", "CREATE SCHEMA DEMO");
            client.executeSqlSimple(null, "APP", "CREATE TABLE DEMO.OTHER(ID INT PRIMARY KEY)");

            AtomicReference<Throwable> error = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellDerbyTerminalPane pane = new ShellDerbyTerminalPane();
                    setField(pane, "client", client);
                    pane.setDbName("terminal");
                    pane.setSchema("APP");
                    String prompt = pane.prompt();
                    assertTrue("提示符应包含当前连接名: " + prompt, prompt.contains("terminal@"));

                    String schemas = execute(new DBShowSchemasTerminalCommandHandler(), "show schemas;", pane);
                    assertTrue(schemas, schemas.contains("APP"));
                    assertTrue(schemas, schemas.contains("DEMO"));

                    String tables = execute(new DBShowTablesTerminalCommandHandler(), "show tables;", pane);
                    assertTrue(tables, tables.contains("ITEM"));

                    String use = execute(new DBUseTerminalCommandHandler(), "use DEMO;", pane);
                    assertTrue(use, use.contains("Schema changed"));
                    assertTrue("DEMO".equals(pane.getSchema()));

                    String demoTables = execute(new DBShowTablesTerminalCommandHandler(), "show tables;", pane);
                    assertTrue(demoTables, demoTables.contains("OTHER"));
                    assertFalse("切模式后不应再列出 APP 的表: " + demoTables, demoTables.contains("ITEM"));

                    String invalid = execute(new DBUseTerminalCommandHandler(), "use NOT_EXIST_SCOPE;", pane);
                    assertTrue(invalid, invalid.contains("invalid"));
                    assertTrue("DEMO".equals(pane.getSchema()));
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    done.countDown();
                }
            });
            assertTrue("JavaFX 终端任务超时", done.await(30, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw error.get();
            }
        } finally {
            client.close();
            Files.walk(directory).sorted(Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }

    private static String execute(cn.oyzh.fx.terminal.command.TerminalCommandHandler<?, ?> handler,
                                  String line, ShellDerbyTerminalPane pane) throws Exception {
        Object command = invoke(handler, "parseCommand", new Class[]{String.class}, new Object[]{line});
        Object result = invoke(handler, "execute", new Class[]{cn.oyzh.fx.terminal.command.TerminalCommand.class,
                cn.oyzh.fx.db.terminal.DBTerminalPane.class}, new Object[]{command, pane});
        Object exception = invoke(result, "getException", new Class[0], new Object[0]);
        if (exception != null) {
            throw new RuntimeException((Throwable) exception);
        }
        Object value = invoke(result, "getResult", new Class[0], new Object[0]);
        return value == null ? "" : value.toString();
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object[] args) throws Exception {
        Method method = findMethod(target.getClass(), name, types);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    private static Method findMethod(Class<?> type, String name, Class<?>[] types) throws NoSuchMethodException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredMethod(name, types);
            } catch (NoSuchMethodException ignored) {
                // 继续在父类中查找
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // 继续在父类中查找
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }
}
