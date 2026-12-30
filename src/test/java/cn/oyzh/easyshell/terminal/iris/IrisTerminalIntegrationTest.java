package cn.oyzh.easyshell.terminal.iris;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.db.terminal.ShellDBTerminalCompleteHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryUtil;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.util.TerminalManager;
import javafx.application.Platform;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS 终端真实实例测试。
 * <p>
 * 覆盖 psql 风格元命令（方括号别名修复回归）、\\c 切模式后非限定 SQL 与字面量路由、
 * 展开/计时开关、终端补全索引预热与候选补全。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisTerminalIntegrationTest {

    private static final String HOST = "127.0.0.1";
    private static final String PORT = "11972";
    private static final String USER = "_SYSTEM";
    private static final String PASSWORD = "Iris#Pass2026";
    private static final String NS = "USER";
    private static final String SCH_A = "IRS_T_A";
    private static final String SCH_B = "IRS_T_B";
    private static ShellIrisClient client;

    @BeforeClass
    public static void setUpClass() throws Exception {
        JavaFxToolkitSupportHolder.ensure();
        IrisTerminalManager.registerHandlers();
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        client = openClient("iris-term");
        for (String sch : new String[]{SCH_A, SCH_B}) {
            dropSchemaSafe(sch);
            client.executeSqlSimple(NS, sch, "CREATE SCHEMA \"" + sch + "\"");
            client.executeSqlSimple(NS, sch, "CREATE TABLE \"" + sch + "\".\"T_ORDER\" (\"ID\" INTEGER PRIMARY KEY, \"TAG\" VARCHAR(20))");
        }
        client.executeSqlSimple(NS, SCH_A, "INSERT INTO \"" + SCH_A + "\".\"T_ORDER\" (\"ID\", \"TAG\") VALUES (1, 'A-ROW')");
        client.executeSqlSimple(NS, SCH_B, "INSERT INTO \"" + SCH_B + "\".\"T_ORDER\" (\"ID\", \"TAG\") VALUES (1, 'B-ROW')");
        client.executeSqlSimple(NS, SCH_A, "CREATE FUNCTION \"" + SCH_A + "\".\"F_TERM\"(a VARCHAR(10)) RETURNS VARCHAR(10) BEGIN SELECT UPPER(:a) INTO :r; RETURN :r; END");
        client.executeSqlSimple(NS, SCH_A, "CREATE VIEW \"" + SCH_A + "\".\"V_TERM\" AS SELECT \"ID\" FROM \"" + SCH_A + "\".\"T_ORDER\"");
    }

    @AfterClass
    public static void tearDownClass() {
        dropSchemaSafe(SCH_A);
        dropSchemaSafe(SCH_B);
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void m01MetaCommandsExecuteWithoutBracketAliasError() throws Exception {
        IrisTerminalPane pane = newPane(SCH_A);
        assertEquals(SCH_A, pane.getSchema());
        String schemas = ok(pane, "\\l");
        assertTrue(schemas.contains(SCH_A));
        assertTrue(ok(pane, "\\dn").contains(SCH_A));
        String tables = ok(pane, "\\dt");
        assertTrue("dt must list T_ORDER under current schema: " + tables, tables.contains("T_ORDER"));
        String dtPattern = ok(pane, "\\dt *ORDER*");
        assertTrue(dtPattern.contains("T_ORDER"));
        String desc = ok(pane, "\\d T_ORDER");
        assertTrue(desc.contains("ID") && desc.contains("TAG"));
        String descQualified = ok(pane, "\\d " + SCH_B + ".T_ORDER");
        assertTrue(descQualified.contains("TAG"));
        String views = ok(pane, "\\dv");
        assertTrue(views.contains("V_TERM"));
        String routines = ok(pane, "\\df F_TERM");
        assertTrue("df must list F_TERM and exclude Extent pseudo routines: " + routines, routines.contains("F_TERM"));
        String help = ok(pane, "\\?");
        assertTrue(help.contains("IRIS terminal commands") && help.contains("\\l"));
        String invalid = ok(pane, "\\bogus_cmd");
        assertTrue(invalid.contains("Invalid command"));
    }

    @Test
    public void m02ConnectSwitchSchemaRoutesUnqualifiedSqlAndStringsSafely() throws Exception {
        IrisTerminalPane pane = newPane(SCH_A);
        String r1 = ok(pane, "SELECT \"TAG\" FROM T_ORDER");
        assertTrue("schema A unqualified SQL must return A-ROW: " + r1, r1.contains("A-ROW"));
        assertFalse(r1.contains("B-ROW"));

        String changed = ok(pane, "\\c " + SCH_B);
        assertTrue(changed.contains("Current schema changed"));
        assertEquals(SCH_B, pane.getSchema());
        assertTrue(pane.prompt().contains("USER." + SCH_B));
        String r2 = ok(pane, "SELECT \"TAG\" FROM T_ORDER;");
        assertTrue("schema B unqualified SQL must return B-ROW after switch: " + r2, r2.contains("B-ROW"));
        assertFalse("must not reuse schema A cached plan: " + r2, r2.contains("A-ROW"));

        // DML 非限定表路由（当前仍在 SCH_B）
        ok(pane, "INSERT INTO T_ORDER (\"ID\", \"TAG\") VALUES (9, 'DML-B')");
        assertEquals(Long.valueOf(0L), countTag(SCH_A, "DML-B"));
        assertEquals(Long.valueOf(1L), countTag(SCH_B, "DML-B"));

        // 切回 A 验证计划缓存不串库，且字符串字面量中的 FROM 关键字不被改写
        ok(pane, "\\c " + SCH_A);
        assertEquals(SCH_A, pane.getSchema());
        String r3 = ok(pane, "SELECT \"TAG\" FROM T_ORDER");
        assertTrue(r3.contains("A-ROW") && !r3.contains("B-ROW"));
        String literal = ok(pane, "SELECT 'FROM T_ORDER' AS LIT FROM T_ORDER");
        assertTrue("string literal must remain untouched: " + literal, literal.contains("FROM T_ORDER"));

        // 显式限定名不应重复加 schema
        String explicit = ok(pane, "SELECT \"TAG\" FROM \"" + SCH_B + "\".\"T_ORDER\"");
        assertTrue(explicit.contains("B-ROW"));

        ok(pane, "\\x");
        String expandedOut = ok(pane, "SELECT \"TAG\" FROM T_ORDER");
        assertTrue("expanded mode shows RECORD header: " + expandedOut, expandedOut.contains("RECORD 1"));
        ok(pane, "\\x");
        ok(pane, "\\timing");
        ok(pane, "\\timing");
    }

    @Test
    public void m03TerminalCompletionSuggestsCurrentSchemaTables() throws Exception {
        String scopeB = IrisDataAdapter.scopeName(NS, SCH_B);
        ShellIrisQueryUtil.useScope(client, scopeB);
        long deadline = System.currentTimeMillis() + 10000;
        while (System.currentTimeMillis() < deadline && ShellIrisQueryUtil.getTables(client.iid(), scopeB).isEmpty()) {
            Thread.sleep(100);
        }
        assertFalse("terminal completion index for schema B must be preloaded",
                ShellIrisQueryUtil.getTables(client.iid(), scopeB).isEmpty());

        IrisTerminalPane pane = newPane(SCH_B);
        assertEquals(SCH_B, pane.getSchema());
        Boolean completed = onFx(() -> {
            pane.coverInput("SELECT * FROM T_ORD");
            pane.positionCaret(pane.getLength());
            String input = pane.getInput();
            boolean ok = ShellDBTerminalCompleteHandler.INSTANCE.completion(input, pane);
            return ok && pane.getInput().contains("T_ORDER");
        });
        assertTrue("terminal Tab completion should complete T_ORD -> T_ORDER from live index", completed);
    }

    @Test
    public void m04StandardCommandsMatchOtherDatabaseTerminals() throws Exception {
        IrisTerminalPane pane = newPane(SCH_A);
        String help = execCommand(pane, "help");
        assertTrue("help must list standard commands: " + help,
                help.contains("use") && help.contains("show") && help.contains("clear"));

        String databases = execCommand(pane, "show databases;");
        assertTrue("show databases must include current namespace: " + databases, databases.contains(NS));
        assertTrue(execCommand(pane, "show dbs;").contains(NS));

        String schemas = execCommand(pane, "show schemas;");
        assertTrue("show schemas must include test schemas: " + schemas,
                schemas.contains(SCH_A) && schemas.contains(SCH_B));

        String tables = execCommand(pane, "show tables;");
        assertTrue("show tables must list T_ORDER: " + tables, tables.contains("T_ORDER"));

        String useSchema = execCommand(pane, "use " + SCH_B + ";");
        assertTrue(useSchema, useSchema.contains("Schema changed"));
        assertEquals(SCH_B, pane.getSchema());
        assertEquals(NS, pane.getDbName());
        String schemaBTables = execCommand(pane, "show tables;");
        assertTrue("show tables after use schema: " + schemaBTables, schemaBTables.contains("T_ORDER"));
        String row = ok(pane, "SELECT \"TAG\" FROM T_ORDER");
        assertTrue("unqualified SQL after use schema must route to B: " + row, row.contains("B-ROW"));

        String useDatabase = execCommand(pane, "use " + NS + ";");
        assertTrue(useDatabase, useDatabase.contains("Database changed"));
        assertEquals(NS, pane.getDbName());
        assertEquals("SQLUser", pane.getSchema());

        String invalid = execCommand(pane, "use NOT_EXIST_SCOPE;");
        assertTrue(invalid, invalid.contains("invalid"));
        assertEquals(NS, pane.getDbName());
        assertEquals("SQLUser", pane.getSchema());
    }

    /**
     * 通过终端命令处理器执行标准命令，与界面输入走同一分发入口
     *
     * @param pane  终端
     * @param input 命令行
     * @return 输出
     * @throws Exception 异常
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private String execCommand(IrisTerminalPane pane, String input) throws Exception {
        return onFx(() -> {
            TerminalCommandHandler handler = TerminalManager.findHandler(IrisTerminalPane.TERMINAL_NAME, input);
            assertNotNull("standard command handler missing for " + input, handler);
            TerminalExecuteResult r = handler.execute(handler.parseCommand(input), pane);
            assertNotNull(r);
            assertNull("standard command failed for " + input + ": " + r.getException(), r.getException());
            assertTrue("standard command failed for " + input + ": " + r.getErrMsg(), r.isSuccess());
            return r.getResult() == null ? "" : String.valueOf(r.getResult());
        });
    }

    private IrisTerminalPane newPane(String schema) throws Exception {
        return onFx(() -> {
            IrisTerminalPane pane = new IrisTerminalPane();
            pane.init(client, schema);
            return pane;
        });
    }

    private String ok(IrisTerminalPane pane, String input) throws Exception {
        TerminalExecuteResult r = onFx(() -> pane.eval(input));
        assertNotNull(r);
        assertNull("terminal command failed for " + input + ": " + r.getException(), r.getException());
        String out = r.getResult() == null ? "" : String.valueOf(r.getResult());
        assertFalse("meta query SQL error for " + input + ": " + out,
                out.contains("SQLCODE") || out.contains("Invalid SQL statement"));
        return out;
    }

    private Long countTag(String schema, String tag) {
        DBQueryResults<ShellIrisExecuteResult> res = client.executeSql(NS, schema, "SELECT COUNT(*) FROM \"" + schema + "\".\"T_ORDER\" WHERE \"TAG\" = '" + tag + "'");
        assertTrue(res.isSuccess());
        ShellIrisExecuteResult er = res.getResults().get(0);
        IrisRecord rec = er.getRecords().get(0);
        return ((Number) rec.getValue(er.columnList().get(0).getName())).longValue();
    }

    private static <T> T onFx(Callable<T> call) throws Exception {
        AtomicReference<T> value = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                value.set(call.call());
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FX task timeout", latch.await(40, TimeUnit.SECONDS));
        if (error.get() != null) {
            if (error.get() instanceof Exception e) {
                throw e;
            }
            throw new RuntimeException(error.get());
        }
        return value.get();
    }

    private static class JavaFxToolkitSupportHolder {
        static void ensure() {
            JavaFxToolkitSupport.ensureStarted();
        }
    }
    private static ShellIrisClient openClient(String name) throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setId(name + "-" + UUID.randomUUID());
        connect.setName(name);
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(NS);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        ShellIrisClient cl = new ShellIrisClient(connect);
        try {
            cl.start(30000);
        } catch (Throwable th) {
            throw new IllegalStateException("IRIS client start failed", th);
        }
        assertTrue("IRIS real connection must be established", cl.isConnected());
        return cl;
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertTrue("iris-jdbc missing in drivers.json", driver != null);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
            assertTrue("IRIS JDBC jar not found locally", Files.isRegularFile(jarSource));
            Path versionDir = ShellJdbcDriverContext.REGISTRY.versionDir(driver, JdbcDriverVersion.SOURCE_REMOTE, "3.11.1");
            Files.createDirectories(versionDir);
            Files.copy(jarSource, versionDir.resolve("intersystems-jdbc-3.11.1.jar"), StandardCopyOption.REPLACE_EXISTING);
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion("3.11.1");
            version.setCoordinate("com.intersystems:intersystems-jdbc:3.11.1");
            version.setJarFile("intersystems-jdbc-3.11.1.jar");
            version.setDriverClass("com.intersystems.jdbc.IRISDriver");
            version.setSource(JdbcDriverVersion.SOURCE_REMOTE);
            version.setDepFiles(List.of());
            ShellJdbcDriverContext.REGISTRY.writeMetadata(versionDir, driver, version);
        }
    }

    private static void dropSchemaSafe(String schema) {
        if (client == null) {
            return;
        }
        try {
            client.executeSqlSimple(NS, schema, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

}
