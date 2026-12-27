package cn.oyzh.easyshell.sqlite;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a sqlite connection.
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class ShellSqliteLLMTools extends AbstractJdbcLLMTools<ShellSqliteClient> {

    @Override
    public void setClient(ShellSqliteClient client) {
        super.setClient(client);
    }

    /**
     * sqlite_get_server_version
     */
    @Tool(name = "sqlite_get_server_version", value = "Get the SQLite engine version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * sqlite_get_current_scope
     */
    @Tool(name = "sqlite_get_current_scope",
            value = "Get the current database and scope used by the bound SQLite connection (usually main)")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * sqlite_execute_sql
     */
    @Tool(name = "sqlite_execute_sql", value = "Execute SQL on the bound SQLite database file")
    public String executeSql(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * sqlite_execute_sql_raw
     */
    @Tool(name = "sqlite_execute_sql_raw", value = "Execute SQL on the bound SQLite database and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * sqlite_list_databases
     */
    @Tool(name = "sqlite_list_databases", value = "List attached SQLite databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * sqlite_list_tables
     */
    @Tool(name = "sqlite_list_tables", value = "List tables in a SQLite database")
    public String listTables(
            @P(name = "database", value = "Optional SQLite database name, usually main; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * sqlite_list_views
     */
    @Tool(name = "sqlite_list_views", value = "List views in a SQLite database")
    public String listViews(
            @P(name = "database", value = "Optional SQLite database name, usually main; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * sqlite_show_create_table
     */
    @Tool(name = "sqlite_show_create_table", value = "Get the CREATE TABLE statement for a SQLite table")
    public String showCreateTable(
            @P(name = "database", value = "Optional SQLite database name, usually main; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * sqlite_show_create_view
     */
    @Tool(name = "sqlite_show_create_view", value = "Get the CREATE VIEW statement for a SQLite view")
    public String showCreateView(
            @P(name = "database", value = "Optional SQLite database name, usually main; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * sqlite_list_indexes
     */
    @Tool(name = "sqlite_list_indexes", value = "List indexes for a SQLite table")
    public String listIndexes(
            @P(name = "database", value = "Optional SQLite database name, usually main; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * sqlite_explain_sql
     */
    @Tool(name = "sqlite_explain_sql", value = "Explain a SQLite SQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }

    @Override
    protected String toolText() {
        return "sqlite_tool.txt";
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
        String dbName = StringUtil.isBlank(raw) ? "main" : raw.trim();
        return new Scope(dbName, null, null);
    }

    @Override
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        return this.client.executeSql(sql);
    }

    @Override
    protected DBQueryResults<?> explainWithoutScope(String sql) {
        return this.client.explainSql(sql);
    }
}
