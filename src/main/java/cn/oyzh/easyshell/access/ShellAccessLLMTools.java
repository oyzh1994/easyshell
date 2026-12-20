package cn.oyzh.easyshell.access;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/**
 * LLM tools bound to an Access connection.
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessLLMTools extends AbstractJdbcLLMTools<ShellAccessClient> {

    @Override
    public void setClient(ShellAccessClient client) {
        super.setClient(client);
    }

    /**
     * access_get_server_version
     */
    @Tool(name = "access_get_server_version", value = "Get the Microsoft Access engine version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * access_get_current_scope
     */
    @Tool(name = "access_get_current_scope",
            value = "Get the current database and scope used by the bound Access connection")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * access_execute_sql
     */
    @Tool(name = "access_execute_sql", value = "Execute SQL on the bound Access database file")
    public String executeSql(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * access_execute_sql_raw
     */
    @Tool(name = "access_execute_sql_raw", value = "Execute SQL on the bound Access database and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * access_list_databases
     */
    @Tool(name = "access_list_databases", value = "List databases on the bound Access connection (Access is a single-file database)")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * access_list_tables
     */
    @Tool(name = "access_list_tables", value = "List tables in the bound Access database")
    public String listTables(
            @P(name = "database", value = "Optional database scope name for Access single-file database; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * access_list_views
     */
    @Tool(name = "access_list_views", value = "List views in the bound Access database")
    public String listViews(
            @P(name = "database", value = "Optional database scope name for Access single-file database; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * access_show_create_table
     */
    @Tool(name = "access_show_create_table", value = "Get the CREATE TABLE statement for an Access table")
    public String showCreateTable(
            @P(name = "database", value = "Optional database scope name for Access single-file database; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * access_show_create_view
     */
    @Tool(name = "access_show_create_view", value = "Get the CREATE VIEW statement for an Access view")
    public String showCreateView(
            @P(name = "database", value = "Optional database scope name for Access single-file database; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * access_list_indexes
     */
    @Tool(name = "access_list_indexes", value = "List indexes for an Access table")
    public String listIndexes(
            @P(name = "database", value = "Optional database scope name for Access single-file database; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * access_explain_sql
     */
    @Tool(name = "access_explain_sql", value = "Explain an Access SQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }

    @Override
    protected String toolText() {
        return "access_tool.txt";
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
        String dbName = StringUtil.isBlank(raw) ? "access" : raw.trim();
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
