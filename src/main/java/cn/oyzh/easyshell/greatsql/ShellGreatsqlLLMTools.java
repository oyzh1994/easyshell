package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a greatsql connection.
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellGreatsqlLLMTools extends AbstractJdbcLLMTools<ShellGreatsqlClient> {

    @Override
    public void setClient(ShellGreatsqlClient client) {
        super.setClient(client);
    }

    /**
     * greatsql_get_server_version
     */
    @Tool(name = "greatsql_get_server_version", value = "Get the GreatSQL database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * greatsql_get_current_scope
     */
    @Tool(name = "greatsql_get_current_scope",
            value = "Get the current database and scope used by the bound GreatSQL connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * greatsql_execute_sql
     */
    @Tool(name = "greatsql_execute_sql", value = "Execute SQL on the bound GreatSQL connection")
    public String executeSql(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * greatsql_execute_sql_default_database
     */
    @Tool(name = "greatsql_execute_sql_default_database", value = "Execute SQL on the bound GreatSQL connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * greatsql_execute_sql_raw
     */
    @Tool(name = "greatsql_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * greatsql_execute_sql_raw_default_database
     */
    @Tool(name = "greatsql_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * greatsql_list_databases
     */
    @Tool(name = "greatsql_list_databases", value = "List GreatSQL databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * greatsql_list_tables
     */
    @Tool(name = "greatsql_list_tables", value = "List tables in a GreatSQL database")
    public String listTables(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * greatsql_list_views
     */
    @Tool(name = "greatsql_list_views", value = "List views in a GreatSQL database")
    public String listViews(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * greatsql_show_create_table
     */
    @Tool(name = "greatsql_show_create_table", value = "Get the CREATE TABLE statement for a GreatSQL table")
    public String showCreateTable(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * greatsql_show_create_view
     */
    @Tool(name = "greatsql_show_create_view", value = "Get the CREATE VIEW statement for a GreatSQL view")
    public String showCreateView(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * greatsql_list_indexes
     */
    @Tool(name = "greatsql_list_indexes", value = "List indexes for a GreatSQL table")
    public String listIndexes(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * greatsql_explain_sql
     */
    @Tool(name = "greatsql_explain_sql", value = "Explain a GreatSQL SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional GreatSQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "greatsql_tool.txt";
    }
}
