package cn.oyzh.easyshell.trino;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a trino connection.
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoLLMTools extends AbstractJdbcLLMTools<ShellTrinoClient> {

    @Override
    public void setClient(ShellTrinoClient client) {
        super.setClient(client);
    }

    /**
     * trino_get_server_version
     */
    @Tool(name = "trino_get_server_version", value = "Get the Trino database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * trino_get_current_scope
     */
    @Tool(name = "trino_get_current_scope",
            value = "Get the current catalog/schema scope used by the bound Trino connection; omitted database arguments use this catalog/schema")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * trino_execute_sql
     */
    @Tool(name = "trino_execute_sql", value = "Execute SQL on the bound Trino connection")
    public String executeSql(
            @P(name = "database", value = "Optional Trino scope (catalog/schema); omit to use the current catalog/schema") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * trino_execute_sql_default_database
     */
    @Tool(name = "trino_execute_sql_default_database", value = "Execute SQL on the bound Trino connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * trino_execute_sql_raw
     */
    @Tool(name = "trino_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional Trino scope (catalog/schema); omit to use the current catalog/schema") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * trino_execute_sql_raw_default_database
     */
    @Tool(name = "trino_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * trino_list_databases
     */
    @Tool(name = "trino_list_databases", value = "List Trino databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * trino_list_tables
     */
    @Tool(name = "trino_list_tables", value = "List tables in a Trino database")
    public String listTables(
            @P(name = "database", value = "Optional Trino scope (catalog/schema); omit to use the current catalog/schema") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * trino_list_views
     */
    @Tool(name = "trino_list_views", value = "List views in a Trino database")
    public String listViews(
            @P(name = "database", value = "Optional Trino scope (catalog/schema); omit to use the current catalog/schema") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * trino_show_create_table
     */
    @Tool(name = "trino_show_create_table", value = "Get the CREATE TABLE statement for a Trino table")
    public String showCreateTable(
            @P(name = "database", value = "Optional Trino scope (catalog/schema); omit to use the current catalog/schema") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * trino_show_create_view
     */
    @Tool(name = "trino_show_create_view", value = "Get the CREATE VIEW statement for a Trino view")
    public String showCreateView(
            @P(name = "database", value = "Optional Trino scope (catalog/schema); omit to use the current catalog/schema") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * trino_explain_sql
     */
    @Tool(name = "trino_explain_sql", value = "Explain a Trino SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional Trino scope (catalog/schema); omit to use the current catalog/schema") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "trino_tool.txt";
    }
}
