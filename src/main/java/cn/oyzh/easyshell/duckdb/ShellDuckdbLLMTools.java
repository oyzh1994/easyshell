package cn.oyzh.easyshell.duckdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/**
 * LLM tools bound to an Duckdb connection.
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellDuckdbLLMTools extends AbstractJdbcLLMTools<ShellDuckdbClient> {

    @Override
    public void setClient(ShellDuckdbClient client) {
        super.setClient(client);
    }

    /**
     * duckdb_get_server_version
     */
    @Tool(name = "duckdb_get_server_version", value = "Get the DuckDB engine version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * duckdb_get_current_scope
     */
    @Tool(name = "duckdb_get_current_scope",
            value = "Get the current database and scope used by the bound Duckdb connection")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * duckdb_execute_sql
     */
    @Tool(name = "duckdb_execute_sql", value = "Execute SQL on the bound Duckdb database file")
    public String executeSql(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * duckdb_execute_sql_raw
     */
    @Tool(name = "duckdb_execute_sql_raw", value = "Execute SQL on the bound Duckdb database and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * duckdb_list_databases
     */
    @Tool(name = "duckdb_list_databases", value = "List databases on the bound Duckdb connection (Duckdb is a single-file database)")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * duckdb_list_tables
     */
    @Tool(name = "duckdb_list_tables", value = "List tables in the bound Duckdb database")
    public String listTables(
            @P(name = "database", value = "Optional database scope name for Duckdb single-file database; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * duckdb_list_views
     */
    @Tool(name = "duckdb_list_views", value = "List views in the bound Duckdb database")
    public String listViews(
            @P(name = "database", value = "Optional database scope name for Duckdb single-file database; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * duckdb_show_create_table
     */
    @Tool(name = "duckdb_show_create_table", value = "Get the CREATE TABLE statement for an Duckdb table")
    public String showCreateTable(
            @P(name = "database", value = "Optional database scope name for Duckdb single-file database; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * duckdb_show_create_view
     */
    @Tool(name = "duckdb_show_create_view", value = "Get the CREATE VIEW statement for an Duckdb view")
    public String showCreateView(
            @P(name = "database", value = "Optional database scope name for Duckdb single-file database; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * duckdb_list_indexes
     */
    @Tool(name = "duckdb_list_indexes", value = "List indexes for an Duckdb table")
    public String listIndexes(
            @P(name = "database", value = "Optional database scope name for Duckdb single-file database; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * duckdb_explain_sql
     */
    @Tool(name = "duckdb_explain_sql", value = "Explain an Duckdb SQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }

    @Override
    protected String toolText() {
        return "duckdb_tool.txt";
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
        String dbName = StringUtil.isBlank(raw) ? "duckdb" : raw.trim();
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
