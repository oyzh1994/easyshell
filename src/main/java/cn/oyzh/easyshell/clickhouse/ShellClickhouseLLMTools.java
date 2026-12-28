package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a clickhouse connection.
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseLLMTools extends AbstractJdbcLLMTools<ShellClickhouseClient> {

    @Override
    public void setClient(ShellClickhouseClient client) {
        super.setClient(client);
    }

    /**
     * clickhouse_get_server_version
     */
    @Tool(name = "clickhouse_get_server_version", value = "Get the ClickHouse database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * clickhouse_get_current_scope
     */
    @Tool(name = "clickhouse_get_current_scope",
            value = "Get the current database and scope used by the bound ClickHouse connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * clickhouse_execute_sql
     */
    @Tool(name = "clickhouse_execute_sql", value = "Execute SQL on the bound ClickHouse connection")
    public String executeSql(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * clickhouse_execute_sql_default_database
     */
    @Tool(name = "clickhouse_execute_sql_default_database", value = "Execute SQL on the bound ClickHouse connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * clickhouse_execute_sql_raw
     */
    @Tool(name = "clickhouse_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * clickhouse_execute_sql_raw_default_database
     */
    @Tool(name = "clickhouse_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * clickhouse_list_databases
     */
    @Tool(name = "clickhouse_list_databases", value = "List ClickHouse databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * clickhouse_list_tables
     */
    @Tool(name = "clickhouse_list_tables", value = "List tables in a ClickHouse database")
    public String listTables(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * clickhouse_list_views
     */
    @Tool(name = "clickhouse_list_views", value = "List views in a ClickHouse database")
    public String listViews(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * clickhouse_show_create_table
     */
    @Tool(name = "clickhouse_show_create_table", value = "Get the CREATE TABLE statement for a ClickHouse table")
    public String showCreateTable(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * clickhouse_show_create_view
     */
    @Tool(name = "clickhouse_show_create_view", value = "Get the CREATE VIEW statement for a ClickHouse view")
    public String showCreateView(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * clickhouse_list_indexes
     */
    @Tool(name = "clickhouse_list_indexes", value = "List indexes for a ClickHouse table")
    public String listIndexes(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * clickhouse_explain_sql
     */
    @Tool(name = "clickhouse_explain_sql", value = "Explain a ClickHouse SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional ClickHouse database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "clickhouse_tool.txt";
    }
}
