package cn.oyzh.easyshell.mysql;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a mysql connection.
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellMysqlLLMTools extends AbstractJdbcLLMTools<ShellMysqlClient> {

    @Override
    public void setClient(ShellMysqlClient client) {
        super.setClient(client);
    }

    /**
     * mysql_get_server_version
     */
    @Tool(name = "mysql_get_server_version", value = "Get the MySQL database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * mysql_get_current_scope
     */
    @Tool(name = "mysql_get_current_scope",
            value = "Get the current database and scope used by the bound MySQL connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * mysql_execute_sql
     */
    @Tool(name = "mysql_execute_sql", value = "Execute SQL on the bound MySQL connection")
    public String executeSql(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * mysql_execute_sql_default_database
     */
    @Tool(name = "mysql_execute_sql_default_database", value = "Execute SQL on the bound MySQL connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * mysql_execute_sql_raw
     */
    @Tool(name = "mysql_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * mysql_execute_sql_raw_default_database
     */
    @Tool(name = "mysql_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * mysql_list_databases
     */
    @Tool(name = "mysql_list_databases", value = "List MySQL databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * mysql_list_tables
     */
    @Tool(name = "mysql_list_tables", value = "List tables in a MySQL database")
    public String listTables(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * mysql_list_views
     */
    @Tool(name = "mysql_list_views", value = "List views in a MySQL database")
    public String listViews(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * mysql_show_create_table
     */
    @Tool(name = "mysql_show_create_table", value = "Get the CREATE TABLE statement for a MySQL table")
    public String showCreateTable(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * mysql_show_create_view
     */
    @Tool(name = "mysql_show_create_view", value = "Get the CREATE VIEW statement for a MySQL view")
    public String showCreateView(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * mysql_list_indexes
     */
    @Tool(name = "mysql_list_indexes", value = "List indexes for a MySQL table")
    public String listIndexes(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * mysql_explain_sql
     */
    @Tool(name = "mysql_explain_sql", value = "Explain a MySQL SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional MySQL database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "mysql_tool.txt";
    }
}
