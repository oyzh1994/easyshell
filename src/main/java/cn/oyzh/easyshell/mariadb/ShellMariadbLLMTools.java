package cn.oyzh.easyshell.mariadb;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a mariadb connection.
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellMariadbLLMTools extends AbstractJdbcLLMTools<ShellMariadbClient> {

    @Override
    public void setClient(ShellMariadbClient client) {
        super.setClient(client);
    }

    /**
     * mariadb_get_server_version
     */
    @Tool(name = "mariadb_get_server_version", value = "Get the MariaDB database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * mariadb_get_current_scope
     */
    @Tool(name = "mariadb_get_current_scope",
            value = "Get the current database and scope used by the bound MariaDB connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * mariadb_execute_sql
     */
    @Tool(name = "mariadb_execute_sql", value = "Execute SQL on the bound MariaDB connection")
    public String executeSql(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * mariadb_execute_sql_default_database
     */
    @Tool(name = "mariadb_execute_sql_default_database", value = "Execute SQL on the bound MariaDB connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * mariadb_execute_sql_raw
     */
    @Tool(name = "mariadb_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * mariadb_execute_sql_raw_default_database
     */
    @Tool(name = "mariadb_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * mariadb_list_databases
     */
    @Tool(name = "mariadb_list_databases", value = "List MariaDB databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * mariadb_list_tables
     */
    @Tool(name = "mariadb_list_tables", value = "List tables in a MariaDB database")
    public String listTables(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * mariadb_list_views
     */
    @Tool(name = "mariadb_list_views", value = "List views in a MariaDB database")
    public String listViews(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * mariadb_show_create_table
     */
    @Tool(name = "mariadb_show_create_table", value = "Get the CREATE TABLE statement for a MariaDB table")
    public String showCreateTable(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * mariadb_show_create_view
     */
    @Tool(name = "mariadb_show_create_view", value = "Get the CREATE VIEW statement for a MariaDB view")
    public String showCreateView(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * mariadb_list_indexes
     */
    @Tool(name = "mariadb_list_indexes", value = "List indexes for a MariaDB table")
    public String listIndexes(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * mariadb_explain_sql
     */
    @Tool(name = "mariadb_explain_sql", value = "Explain a MariaDB SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional MariaDB database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "mariadb_tool.txt";
    }
}
