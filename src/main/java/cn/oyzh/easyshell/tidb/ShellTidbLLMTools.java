package cn.oyzh.easyshell.tidb;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a tidb connection.
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellTidbLLMTools extends AbstractJdbcLLMTools<ShellTidbClient> {

    @Override
    public void setClient(ShellTidbClient client) {
        super.setClient(client);
    }

    /**
     * tidb_get_server_version
     */
    @Tool(name = "tidb_get_server_version", value = "Get the TiDB database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * tidb_get_current_scope
     */
    @Tool(name = "tidb_get_current_scope",
            value = "Get the current database and scope used by the bound TiDB connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * tidb_execute_sql
     */
    @Tool(name = "tidb_execute_sql", value = "Execute SQL on the bound TiDB connection")
    public String executeSql(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * tidb_execute_sql_default_database
     */
    @Tool(name = "tidb_execute_sql_default_database", value = "Execute SQL on the bound TiDB connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * tidb_execute_sql_raw
     */
    @Tool(name = "tidb_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * tidb_execute_sql_raw_default_database
     */
    @Tool(name = "tidb_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * tidb_list_databases
     */
    @Tool(name = "tidb_list_databases", value = "List TiDB databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * tidb_list_tables
     */
    @Tool(name = "tidb_list_tables", value = "List tables in a TiDB database")
    public String listTables(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * tidb_list_views
     */
    @Tool(name = "tidb_list_views", value = "List views in a TiDB database")
    public String listViews(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * tidb_show_create_table
     */
    @Tool(name = "tidb_show_create_table", value = "Get the CREATE TABLE statement for a TiDB table")
    public String showCreateTable(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * tidb_show_create_view
     */
    @Tool(name = "tidb_show_create_view", value = "Get the CREATE VIEW statement for a TiDB view")
    public String showCreateView(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * tidb_list_indexes
     */
    @Tool(name = "tidb_list_indexes", value = "List indexes for a TiDB table")
    public String listIndexes(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * tidb_explain_sql
     */
    @Tool(name = "tidb_explain_sql", value = "Explain a TiDB SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional TiDB database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "tidb_tool.txt";
    }
}
