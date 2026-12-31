package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 专用协议 LLM 工具真库集成测试（Docker 容器 easyshell-cratedb）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDbLLMToolsIntegrationTest {

    private static final String SCH = "easyshell_cratedb_llm";

    private static final String TABLE = "t_llm_book";

    private static ShellCrateDBClient client;

    private static ShellCrateDBLLMTools tools;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setId("cratedb-llm-" + UUID.randomUUID());
        connect.setType("CrateDB");
        connect.setOsType("CrateDB");
        connect.setHost("127.0.0.1:15436");
        connect.setUser("crate");
        connect.setPassword("");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "cratedb-jdbc", "2.9.0", JdbcDriverVersion.SOURCE_REMOTE);
        client = new ShellCrateDBClient(connect);
        client.start(15000);
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCH + "\"");
        client.executeSqlSimple(null, SCH, "CREATE TABLE \"" + SCH + "\".\"" + TABLE
                + "\" (\"id\" INTEGER PRIMARY KEY, \"title\" TEXT, INDEX \"idx_llm_title\" USING FULLTEXT (\"title\"))");
        client.executeSqlSimple(null, SCH, "INSERT INTO \"" + SCH + "\".\"" + TABLE
                + "\" (\"id\", \"title\") VALUES (1, 'alpha')");
        client.executeSqlSimple(null, SCH, "CREATE VIEW \"" + SCH + "\".\"v_llm_book\" AS SELECT \"id\", \"title\" FROM \""
                + SCH + "\".\"" + TABLE + "\"");
        tools = new ShellCrateDBLLMTools();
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
        assertTrue(version, !version.startsWith("Execution failed:") && version.contains("6."));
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
        assertTrue(indexes, indexes.contains("idx_llm_title"));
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
        String explainDefault = tools.explainSql("SELECT * FROM \"" + TABLE + "\"");
        assertTrue(explainDefault, !explainDefault.startsWith("Execution failed:") && !explainDefault.isBlank());
    }

    @Test
    public void l05ToolResultIsNotBlankAndToolTextLoaded() {
        String result = tools.executeSql(SCH, "SELECT \"title\" FROM \"" + TABLE + "\" WHERE \"id\" = 1");
        assertEquals(false, "OK".equals(result));
        assertTrue(result, result.contains("alpha"));
    }
}
