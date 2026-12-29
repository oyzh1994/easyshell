package cn.oyzh.easyshell.dolt;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a dolt connection.
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellDoltLLMTools extends AbstractJdbcLLMTools<ShellDoltClient> {

    @Override
    public void setClient(ShellDoltClient client) {
        super.setClient(client);
    }

    /**
     * dolt_get_server_version
     */
    @Tool(name = "dolt_get_server_version", value = "Get the Dolt database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * dolt_get_current_scope
     */
    @Tool(name = "dolt_get_current_scope",
            value = "Get the current database and scope used by the bound Dolt connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * dolt_execute_sql
     */
    @Tool(name = "dolt_execute_sql", value = "Execute SQL on the bound Dolt connection")
    public String executeSql(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * dolt_execute_sql_default_database
     */
    @Tool(name = "dolt_execute_sql_default_database", value = "Execute SQL on the bound Dolt connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * dolt_execute_sql_raw
     */
    @Tool(name = "dolt_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * dolt_execute_sql_raw_default_database
     */
    @Tool(name = "dolt_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * dolt_list_databases
     */
    @Tool(name = "dolt_list_databases", value = "List Dolt databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * dolt_list_tables
     */
    @Tool(name = "dolt_list_tables", value = "List tables in a Dolt database")
    public String listTables(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * dolt_list_views
     */
    @Tool(name = "dolt_list_views", value = "List views in a Dolt database")
    public String listViews(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * dolt_show_create_table
     */
    @Tool(name = "dolt_show_create_table", value = "Get the CREATE TABLE statement for a Dolt table")
    public String showCreateTable(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * dolt_show_create_view
     */
    @Tool(name = "dolt_show_create_view", value = "Get the CREATE VIEW statement for a Dolt view")
    public String showCreateView(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * dolt_list_indexes
     */
    @Tool(name = "dolt_list_indexes", value = "List indexes for a Dolt table")
    public String listIndexes(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * dolt_explain_sql
     */
    @Tool(name = "dolt_explain_sql", value = "Explain a Dolt SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional Dolt database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "dolt_tool.txt";
    }
}
