package cn.oyzh.easyshell.oceanbase;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a oceanbase connection.
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOceanbaseLLMTools extends AbstractJdbcLLMTools<ShellOceanbaseClient> {

    @Override
    public void setClient(ShellOceanbaseClient client) {
        super.setClient(client);
    }

    /**
     * oceanbase_get_server_version
     */
    @Tool(name = "oceanbase_get_server_version", value = "Get the OceanBase database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * oceanbase_get_current_scope
     */
    @Tool(name = "oceanbase_get_current_scope",
            value = "Get the current database and scope used by the bound OceanBase connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * oceanbase_execute_sql
     */
    @Tool(name = "oceanbase_execute_sql", value = "Execute SQL on the bound OceanBase connection")
    public String executeSql(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * oceanbase_execute_sql_default_database
     */
    @Tool(name = "oceanbase_execute_sql_default_database", value = "Execute SQL on the bound OceanBase connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * oceanbase_execute_sql_raw
     */
    @Tool(name = "oceanbase_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * oceanbase_execute_sql_raw_default_database
     */
    @Tool(name = "oceanbase_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * oceanbase_list_databases
     */
    @Tool(name = "oceanbase_list_databases", value = "List OceanBase databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * oceanbase_list_tables
     */
    @Tool(name = "oceanbase_list_tables", value = "List tables in a OceanBase database")
    public String listTables(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * oceanbase_list_views
     */
    @Tool(name = "oceanbase_list_views", value = "List views in a OceanBase database")
    public String listViews(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * oceanbase_show_create_table
     */
    @Tool(name = "oceanbase_show_create_table", value = "Get the CREATE TABLE statement for a OceanBase table")
    public String showCreateTable(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * oceanbase_show_create_view
     */
    @Tool(name = "oceanbase_show_create_view", value = "Get the CREATE VIEW statement for a OceanBase view")
    public String showCreateView(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * oceanbase_list_indexes
     */
    @Tool(name = "oceanbase_list_indexes", value = "List indexes for a OceanBase table")
    public String listIndexes(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * oceanbase_explain_sql
     */
    @Tool(name = "oceanbase_explain_sql", value = "Explain a OceanBase SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional OceanBase database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "oceanbase_tool.txt";
    }
}
