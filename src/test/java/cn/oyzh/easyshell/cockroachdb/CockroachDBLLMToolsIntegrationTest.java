package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CockroachDB 专用协议 LLM 工具真库集成测试（Docker 容器 easyshell-cockroachdb）。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBLLMToolsIntegrationTest {

    private static final String HOST = "127.0.0.1";

    private static final int PORT = 26257;

    private static final String SCH = "easyshell_crdb_llm";

    private static final String TABLE = "t_llm_book";

    private static ShellCockroachDBClient client;

    private static ShellCockroachDBLLMTools tools;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        Assume.assumeTrue("CockroachDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellCockroachDBColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setId("cockroachdb-llm-" + UUID.randomUUID());
        connect.setType(ShellPrototype.COCKROACHDB);
        connect.setOsType(ShellPrototype.COCKROACHDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser("root");
        connect.setPassword("");
        connect.setDatabase("defaultdb");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "cockroachdb-jdbc", "42.7.15", JdbcDriverVersion.SOURCE_REMOTE);
        client = new ShellCockroachDBClient(connect);
        client.start(15000);
        assertTrue("CockroachDB client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCH + "\"");
        client.executeSqlSimple(null, SCH, "CREATE TABLE \"" + SCH + "\".\"" + TABLE
                + "\" (\"id\" INT PRIMARY KEY, \"title\" VARCHAR(80))");
        client.executeSqlSimple(null, SCH, "CREATE INDEX \"idx_crdb_llm_title\" ON \"" + SCH + "\".\"" + TABLE
                + "\" (\"title\")");
        client.executeSqlSimple(null, SCH, "INSERT INTO \"" + SCH + "\".\"" + TABLE
                + "\" (\"id\", \"title\") VALUES (1, 'alpha')");
        client.executeSqlSimple(null, SCH, "CREATE VIEW \"" + SCH + "\".\"v_llm_book\" AS SELECT \"id\", \"title\" FROM \""
                + SCH + "\".\"" + TABLE + "\"");
        tools = new ShellCockroachDBLLMTools();
        tools.setClient(client);
    }

    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE");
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
        assertTrue(version, !version.startsWith("Execution failed:") && !version.isBlank());
        String schemas = tools.listSchemas(SCH, 10);
        assertTrue(schemas, schemas.contains(SCH));
        String tables = tools.listTables(SCH, TABLE, 10);
        assertTrue(tables, tables.contains(TABLE));
        String views = tools.listViews(SCH, "v_llm_book", 10);
        assertTrue(views, views.contains("v_llm_book"));
        String ddlTable = tools.showCreateTable(SCH, TABLE);
        assertTrue(ddlTable, ddlTable.contains(TABLE) && ddlTable.toUpperCase().contains("CREATE TABLE"));
        String ddlView = tools.showCreateView(SCH, "v_llm_book");
        assertTrue(ddlView, ddlView.contains("v_llm_book"));
        String indexes = tools.listIndexes(SCH, TABLE);
        assertTrue(indexes, indexes.contains("idx_crdb_llm_title"));
    }

    @Test
    public void l02ExecuteSqlRoutesUnqualifiedStatementsToSchema() {
        String select = tools.executeSql(SCH, "SELECT \"title\" FROM \"" + TABLE + "\" WHERE \"id\" = 1");
        assertTrue(select, select.contains("alpha") && !select.startsWith("Execution failed:"));
        String insert = tools.executeSql(SCH, "INSERT INTO \"" + TABLE + "\" (\"id\", \"title\") VALUES (2, 'beta')");
        assertTrue(insert, !insert.startsWith("Execution failed:"));
        String viaDefault = tools.executeSql("SELECT \"title\" FROM \"" + TABLE + "\" WHERE \"id\" = 2");
        assertTrue(viaDefault, viaDefault.contains("beta") && !viaDefault.startsWith("Execution failed:"));
        String bad = tools.executeSql(SCH, "INSERT INTO \"" + TABLE + "\" (\"id\", \"title\") VALUES ('bad', 'x')");
        assertTrue(bad, bad.startsWith("Execution failed:") || bad.startsWith("ERROR:"));
    }

    @Test
    public void l03RawSqlAndExplainToolsUseSchemaScope() {
        String raw = tools.executeSqlRaw(SCH, "SELECT \"id\", \"title\" FROM \"" + TABLE + "\" WHERE \"id\" = 1");
        assertTrue(raw, raw.contains("1") && raw.toLowerCase().contains("title") && !raw.startsWith("Execution failed:"));
        String rawDefault = tools.executeSqlRaw("SELECT \"id\" FROM \"" + TABLE + "\" WHERE \"id\" = 1");
        assertTrue(rawDefault, rawDefault.contains("1") && !rawDefault.startsWith("Execution failed:")
                && !"OK".equals(rawDefault));
        String plan = tools.explainSql(SCH, "SELECT * FROM \"" + TABLE + "\" WHERE \"id\" = 1");
        assertTrue(plan, !plan.startsWith("Execution failed:") && !plan.isBlank());
    }

    @Test
    public void l04CurrentScopeFallbackAndSystemPrompt() {
        tools.executeSql(SCH, "SELECT COUNT(*) FROM \"" + TABLE + "\"");
        String current = tools.getCurrentScope();
        assertTrue(current, current.contains(SCH));
        String sysPrompt = tools.systemMessage(LLMExecutionMode.SUGGEST);
        assertTrue(sysPrompt, sysPrompt.contains("Current connection scope:") && sysPrompt.contains(SCH));
        String viaDefaultRaw = tools.executeSqlRaw("SELECT \"title\" FROM \"" + TABLE + "\" WHERE \"id\" = 1");
        assertTrue(viaDefaultRaw, viaDefaultRaw.contains("alpha"));
        String explainDefault = tools.explainSql(SCH, "SELECT * FROM \"" + TABLE + "\"");
        assertTrue(explainDefault, !explainDefault.startsWith("Execution failed:") && !explainDefault.isBlank());
    }

    @Test
    public void l05ToolResultIsNotBlankAndPromptTextLoaded() {
        String result = tools.executeSql(SCH, "SELECT \"title\" FROM \"" + TABLE + "\" WHERE \"id\" = 1");
        assertFalse("OK".equals(result));
        assertTrue(result, result.contains("alpha"));
        String prompt = tools.systemMessage(LLMExecutionMode.SUGGEST);
        assertTrue(prompt, prompt.contains("CockroachDB") && prompt.contains("cockroachdb_list_tables"));
        assertFalse(prompt, prompt.contains("触发器需先创建"));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
