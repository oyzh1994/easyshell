package cn.oyzh.easyshell.questdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/**
 * LLM tools bound to a QuestDB connection.
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbLLMTools extends AbstractJdbcLLMTools<ShellQuestdbClient> {

    @Override
    public void setClient(ShellQuestdbClient client) {
        super.setClient(client);
    }

    /**
     * questdb_get_server_version
     */
    @Tool(name = "questdb_get_server_version", value = "Get the QuestDB engine version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * questdb_get_current_scope
     */
    @Tool(name = "questdb_get_current_scope",
            value = "Get the current database and scope used by the bound QuestDB connection")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * questdb_execute_sql
     */
    @Tool(name = "questdb_execute_sql", value = "Execute SQL on the bound QuestDB connection")
    public String executeSql(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * questdb_execute_sql_raw
     */
    @Tool(name = "questdb_execute_sql_raw", value = "Execute SQL on the bound QuestDB connection and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * questdb_list_databases
     */
    @Tool(name = "questdb_list_databases", value = "List databases on the bound QuestDB connection (QuestDB exposes a single logical database)")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * questdb_list_tables
     */
    @Tool(name = "questdb_list_tables", value = "List tables in the bound QuestDB database")
    public String listTables(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * questdb_list_views
     */
    @Tool(name = "questdb_list_views", value = "List views in the bound QuestDB database")
    public String listViews(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * questdb_show_create_table
     */
    @Tool(name = "questdb_show_create_table", value = "Get the CREATE TABLE statement for a QuestDB table")
    public String showCreateTable(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * questdb_show_create_view
     */
    @Tool(name = "questdb_show_create_view", value = "Get the CREATE VIEW statement for a QuestDB view")
    public String showCreateView(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * questdb_list_indexes
     */
    @Tool(name = "questdb_list_indexes", value = "List indexed SYMBOL columns for a QuestDB table")
    public String listIndexes(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * questdb_explain_sql
     */
    @Tool(name = "questdb_explain_sql", value = "Explain a QuestDB SQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }

    @Override
    protected String toolText() {
        return "questdb_tool.txt";
    }

    @Override
    protected boolean scopeRequired() {
        return false;
    }

    @Override
    protected boolean detailedIndexFormat() {
        return false;
    }

    @Override
    protected Scope scope(String raw) {
        String dbName = StringUtil.isBlank(raw) ? "questdb" : raw.trim();
        return new Scope(dbName, null, null);
    }

    @Override
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        return this.client.executeSql(null, null, sql);
    }

    @Override
    protected DBQueryResults<?> explainWithoutScope(String sql) {
        return this.client.explainSql(null, null, sql);
    }
}
