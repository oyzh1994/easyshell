package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisSqlScopeUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS 专用 LLM 工具真库集成测试（Docker 容器 easyshell-iris）。
 * <p>通过 ShellIrisLLMTools 业务入口验证元数据/DDL/SQL/原始JSON/EXPLAIN/当前作用域，
 * 工具内部异常被捕获包装为文本，故断言均结合返回内容与实际数据库状态。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisLLMToolsIntegrationTest {

    private static final String NS = "USER";
    private static final String SCH = "IRS_LLM";

    private static ShellIrisClient client;
    private static ShellIrisLLMTools tools;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        ShellConnect connect = new ShellConnect();
        connect.setId("iris-llm-" + UUID.randomUUID());
        connect.setType("Iris");
        connect.setOsType("Iris");
        connect.setHost("127.0.0.1:11972");
        connect.setDatabase(NS);
        connect.setUser("_SYSTEM");
        connect.setPassword("Iris#Pass2026");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        client = new ShellIrisClient(connect);
        client.start(30000);
        client.executeSqlList(NS, null, List.of(
                "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE",
                "CREATE SCHEMA \"" + SCH + "\""));
        client.executeSqlList(NS, SCH, List.of(
                "CREATE TABLE \"" + SCH + "\".\"T_BOOK\" (\"ID\" INTEGER NOT NULL PRIMARY KEY, \"TITLE\" VARCHAR(100) NOT NULL)",
                "CREATE INDEX \"IX_BOOK_TITLE\" ON \"" + SCH + "\".\"T_BOOK\" (\"TITLE\")",
                "INSERT INTO \"" + SCH + "\".\"T_BOOK\" (\"ID\", \"TITLE\") VALUES (1, 'alpha')",
                "CREATE VIEW \"" + SCH + "\".\"V_BOOK\" AS SELECT \"ID\", \"TITLE\" FROM \"" + SCH + "\".\"T_BOOK\""));
        tools = new ShellIrisLLMTools();
        tools.setClient(client);
    }

    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                client.executeSqlList(NS, null, List.of("DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE"));
            } catch (Exception ignored) {
            }
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void l01MetadataAndDdlToolsAgainstLiveSchema() {
        String version = tools.getServerVersion();
        assertNotNull(version);
        assertTrue(version, !version.startsWith("Execution failed:") && version.contains("2025"));
        String schemas = tools.listSchemas(SCH, 10);
        assertTrue(schemas, schemas.contains(SCH));
        String tables = tools.listTables(SCH, "T_BOOK", 10);
        assertTrue(tables, tables.contains("T_BOOK"));
        String views = tools.listViews(SCH, "V_BOOK", 10);
        assertTrue(views, views.contains("V_BOOK"));
        String ddlTable = tools.showCreateTable(SCH, "T_BOOK");
        assertTrue(ddlTable, ddlTable.contains("T_BOOK") && ddlTable.toUpperCase().contains("CREATE"));
        String ddlView = tools.showCreateView(SCH, "V_BOOK");
        assertTrue(ddlView, ddlView.contains("V_BOOK"));
        String indexes = tools.listIndexes(SCH, "T_BOOK");
        assertTrue(indexes, indexes.contains("IX_BOOK_TITLE"));
    }

    @Test
    public void l02ExecuteSqlRoutesUnqualifiedStatementsToSchema() {
        String insert = tools.executeSql(SCH, "INSERT INTO T_BOOK (ID, TITLE) VALUES (2, 'beta')");
        assertTrue(insert, !insert.startsWith("Execution failed:"));
        String select = tools.executeSql(SCH, "SELECT TITLE FROM T_BOOK WHERE ID = 2");
        assertTrue(select, select.contains("beta") && !select.startsWith("Execution failed:"));
        // CTE 名称、字符串字面量中的表名均不得被错误补 schema 前缀
        String cteSql = "WITH CTE_BOOK AS (SELECT ID FROM T_BOOK WHERE ID = 1) "
                + "SELECT ID FROM CTE_BOOK WHERE 'FROM T_BOOK' = 'FROM T_BOOK'";
        String cteResult = tools.executeSql(SCH, cteSql);
        assertTrue(cteResult, cteResult.contains("1") && !cteResult.startsWith("Execution failed:") && !cteResult.contains("SQLCODE"));
        long before = bookCount();
        String badOut = tools.executeSql(SCH, "INSERT INTO T_BOOK (ID, TITLE) VALUES ('NOT_AN_INT', 'bad')");
        assertTrue(badOut, badOut.startsWith("Execution failed:") || badOut.startsWith("ERROR:"));
        assertEquals("Failed insert must not persist rows", before, bookCount());
    }

    @Test
    public void l03RawSqlAndExplainToolsUseSchemaScope() {
        String raw = tools.executeSqlRaw(SCH, "SELECT ID, TITLE FROM T_BOOK WHERE ID = 1");
        assertTrue(raw, raw.contains("1") && raw.toLowerCase().contains("title") && !raw.startsWith("Execution failed:"));
        String rawDefault = tools.executeSqlRaw("SELECT ID FROM T_BOOK WHERE ID = 1");
        assertTrue(rawDefault, rawDefault.contains("1") && rawDefault.toLowerCase(Locale.ROOT).contains("id") && !rawDefault.startsWith("Execution failed:") && !"OK".equals(rawDefault));
        String plan = tools.explainSql(SCH, "SELECT * FROM T_BOOK WHERE ID = 1");
        assertNotNull(plan);
        assertTrue(plan, !plan.startsWith("Execution failed:") && !plan.isBlank());
    }

    @Test
    public void l04CurrentScopeFallbackAndSystemPrompt() {
        tools.executeSql(SCH, "SELECT COUNT(*) FROM T_BOOK");
        String current = tools.getCurrentScope();
        assertTrue(current, current.contains(SCH));
        String sysPrompt = tools.systemMessage(LLMExecutionMode.SUGGEST);
        assertTrue(sysPrompt, sysPrompt.contains("Current connection scope:") && sysPrompt.contains(SCH));
        String viaDefaultTool = tools.executeSql("SELECT TITLE FROM T_BOOK WHERE ID = 1");
        assertTrue(viaDefaultTool, viaDefaultTool.contains("alpha"));
        String rawViaDefaultTool = tools.executeSqlRaw("SELECT TITLE FROM T_BOOK WHERE ID = 1");
        assertTrue(rawViaDefaultTool, rawViaDefaultTool.contains("alpha"));
    }

    @Test
    public void l05ClientBatchResultsExposePerStatementSuccess() {
        long before = bookCount();
        DBQueryResults<ShellIrisExecuteResult> batch = client.executeSql(NS, SCH,
                "INSERT INTO T_BOOK (ID, TITLE) VALUES (901, 'batchOk'); "
                        + "INSERT INTO T_BOOK (ID, TITLE) VALUES ('badType', 'bad'); "
                        + "SELECT TITLE FROM T_BOOK WHERE ID = 901;");
        assertEquals(3, batch.getResults().size());
        assertTrue(batch.getResults().get(0).isSuccess());
        assertFalse(batch.getResults().get(1).isSuccess());
        assertTrue(batch.getResults().get(2).isSuccess());
        assertNotNull(batch.getErrMsg());
        assertEquals(before + 1, bookCount());
        // SQL 词法补全器边界：已限定表、CTE、双引号标识符内容、单引号字符串、外键 ON UPDATE CASCADE 均不误改
        String tricky = "SELECT \"note FROM X\" FROM \"A\".\"B\" JOIN C ON C.ID = B.ID WHERE B.NAME = 'FROM D'";
        String qualified = ShellIrisSqlScopeUtil.qualifyUnqualifiedTables(tricky, SCH);
        assertEquals("SELECT \"note FROM X\" FROM \"A\".\"B\" JOIN \"" + SCH + "\".C ON C.ID = B.ID WHERE B.NAME = 'FROM D'", qualified);
        assertFalse(qualified.contains("\"FROM D\""));
    }

    private static long bookCount() {
        DBRecordSelectParam param = new DBRecordSelectParam(NS, SCH, "T_BOOK");
        return client.selectRecordCount(param);
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertNotNull("iris-jdbc missing in drivers.json", driver);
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
        JdbcDriver refreshed = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertNotNull(refreshed);
        JdbcDriverVersion installedVersion = refreshed.findVersion("3.11.1");
        assertNotNull(installedVersion);
        assertTrue(installedVersion.isInstalled());
    }
}
