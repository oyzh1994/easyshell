package cn.oyzh.easyshell.tdsql;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a tdsql connection.
 */
public class ShellTdsqlLLMTools extends AbstractJdbcLLMTools<ShellTdsqlClient> {

    @Override
    public void setClient(ShellTdsqlClient client) {
        super.setClient(client);
    }

    /**
     * tdsql_get_server_version
     */
    @Tool(name = "tdsql_get_server_version", value = "Get the TDSQL database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * tdsql_get_current_scope
     */
    @Tool(name = "tdsql_get_current_scope",
            value = "Get the current database and scope used by the bound TDSQL connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * tdsql_execute_sql
     */
    @Tool(name = "tdsql_execute_sql", value = "Execute SQL on the bound TDSQL connection")
    public String executeSql(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * tdsql_execute_sql_default_database
     */
    @Tool(name = "tdsql_execute_sql_default_database", value = "Execute SQL on the bound TDSQL connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * tdsql_execute_sql_raw
     */
    @Tool(name = "tdsql_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * tdsql_execute_sql_raw_default_database
     */
    @Tool(name = "tdsql_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * tdsql_list_databases
     */
    @Tool(name = "tdsql_list_databases", value = "List TDSQL databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * tdsql_list_tables
     */
    @Tool(name = "tdsql_list_tables", value = "List tables in a TDSQL database")
    public String listTables(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * tdsql_list_views
     */
    @Tool(name = "tdsql_list_views", value = "List views in a TDSQL database")
    public String listViews(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * tdsql_show_create_table
     */
    @Tool(name = "tdsql_show_create_table", value = "Get the CREATE TABLE statement for a TDSQL table")
    public String showCreateTable(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * tdsql_show_create_view
     */
    @Tool(name = "tdsql_show_create_view", value = "Get the CREATE VIEW statement for a TDSQL view")
    public String showCreateView(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * tdsql_list_indexes
     */
    @Tool(name = "tdsql_list_indexes", value = "List indexes for a TDSQL table")
    public String listIndexes(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * tdsql_explain_sql
     */
    @Tool(name = "tdsql_explain_sql", value = "Explain a TDSQL SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional TDSQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "tdsql_tool.txt";
    }
}
