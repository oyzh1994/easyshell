package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Hsqldb LLM 工具真实库测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbLLMToolsTest {

    @Test
    public void toolsReadAndExecuteOnLiveDatabase() throws Throwable {
        HsqldbDriver driver = new HsqldbDriver();
        driver.open();
        try {
            driver.execute("CREATE TABLE \"QA_LLM\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(20))");
            driver.execute("CREATE INDEX \"IDX_QA_LLM_NAME\" ON \"QA_LLM\" (\"NAME\")");
            driver.execute("INSERT INTO \"QA_LLM\" VALUES (1, 'alpha')");
            driver.execute("CREATE VIEW \"QA_LLM_V\" AS SELECT \"ID\", \"NAME\" FROM \"QA_LLM\"");

            ShellHsqldbLLMTools tools = new ShellHsqldbLLMTools();
            tools.setClient(driver.client());

            assertTrue(tools.getServerVersion().contains("2.7.4"));

            String scope = tools.getCurrentScope();
            assertTrue(scope, scope.toUpperCase().contains("PUBLIC"));

            String databases = tools.listDatabases(null, 50);
            assertTrue(databases, databases.toUpperCase().contains("PUBLIC"));

            String tables = tools.listTables(null, null, 50);
            assertTrue(tables, tables.contains("QA_LLM"));

            String views = tools.listViews(null, null, 50);
            assertTrue(views, views.contains("QA_LLM_V"));

            String createTable = tools.showCreateTable(null, "QA_LLM");
            assertTrue(createTable, createTable.toUpperCase().contains("CREATE MEMORY TABLE")
                    && createTable.contains("QA_LLM"));

            String createView = tools.showCreateView(null, "QA_LLM_V");
            assertTrue(createView, createView.toUpperCase().contains("CREATE VIEW")
                    && createView.contains("QA_LLM_V"));

            String indexes = tools.listIndexes(null, "QA_LLM");
            assertTrue(indexes, indexes.contains("IDX_QA_LLM_NAME"));

            String query = tools.executeSql("SELECT COUNT(*) AS \"C\" FROM \"QA_LLM\"");
            assertTrue(query, query.contains("1") && !query.toLowerCase().contains("error"));

            String raw = tools.executeSqlRaw("SELECT \"ID\", \"NAME\" FROM \"QA_LLM\"");
            assertTrue(raw, raw.contains("alpha"));

            String explain = tools.explainSql("SELECT * FROM \"QA_LLM\"");
            assertFalse(explain, explain.toLowerCase().contains("error"));
        } finally {
            driver.close();
        }
    }
}
