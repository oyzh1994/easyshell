package cn.oyzh.easyshell.polardbx;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a polardbx connection.
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellPolardbxLLMTools extends AbstractJdbcLLMTools<ShellPolardbxClient> {

    @Override
    public void setClient(ShellPolardbxClient client) {
        super.setClient(client);
    }

    /**
     * polardbx_get_server_version
     */
    @Tool(name = "polardbx_get_server_version", value = "Get the PolarDB-X database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * polardbx_get_current_scope
     */
    @Tool(name = "polardbx_get_current_scope",
            value = "Get the current database and scope used by the bound PolarDB-X connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * polardbx_execute_sql
     */
    @Tool(name = "polardbx_execute_sql", value = "Execute SQL on the bound PolarDB-X connection")
    public String executeSql(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * polardbx_execute_sql_default_database
     */
    @Tool(name = "polardbx_execute_sql_default_database", value = "Execute SQL on the bound PolarDB-X connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * polardbx_execute_sql_raw
     */
    @Tool(name = "polardbx_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * polardbx_execute_sql_raw_default_database
     */
    @Tool(name = "polardbx_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * polardbx_list_databases
     */
    @Tool(name = "polardbx_list_databases", value = "List PolarDB-X databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * polardbx_list_tables
     */
    @Tool(name = "polardbx_list_tables", value = "List tables in a PolarDB-X database")
    public String listTables(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * polardbx_list_views
     */
    @Tool(name = "polardbx_list_views", value = "List views in a PolarDB-X database")
    public String listViews(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * polardbx_show_create_table
     */
    @Tool(name = "polardbx_show_create_table", value = "Get the CREATE TABLE statement for a PolarDB-X table")
    public String showCreateTable(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * polardbx_show_create_view
     */
    @Tool(name = "polardbx_show_create_view", value = "Get the CREATE VIEW statement for a PolarDB-X view")
    public String showCreateView(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * polardbx_list_indexes
     */
    @Tool(name = "polardbx_list_indexes", value = "List indexes for a PolarDB-X table")
    public String listIndexes(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * polardbx_explain_sql
     */
    @Tool(name = "polardbx_explain_sql", value = "Explain a PolarDB-X SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional PolarDB-X database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "polardbx_tool.txt";
    }
}
