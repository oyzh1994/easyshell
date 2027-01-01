package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a hive connection.
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveLLMTools extends AbstractJdbcLLMTools<ShellHiveClient> {

    @Override
    public void setClient(ShellHiveClient client) {
        super.setClient(client);
    }

    /**
     * hive_get_server_version
     */
    @Tool(name = "hive_get_server_version", value = "Get the Hive database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * hive_get_current_scope
     */
    @Tool(name = "hive_get_current_scope",
            value = "Get the current database and scope used by the bound Hive connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * hive_execute_sql
     */
    @Tool(name = "hive_execute_sql", value = "Execute SQL on the bound Hive connection")
    public String executeSql(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * hive_execute_sql_default_database
     */
    @Tool(name = "hive_execute_sql_default_database", value = "Execute SQL on the bound Hive connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * hive_execute_sql_raw
     */
    @Tool(name = "hive_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * hive_execute_sql_raw_default_database
     */
    @Tool(name = "hive_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * hive_list_databases
     */
    @Tool(name = "hive_list_databases", value = "List Hive databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * hive_list_tables
     */
    @Tool(name = "hive_list_tables", value = "List tables in a Hive database")
    public String listTables(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * hive_list_views
     */
    @Tool(name = "hive_list_views", value = "List views in a Hive database")
    public String listViews(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * hive_show_create_table
     */
    @Tool(name = "hive_show_create_table", value = "Get the CREATE TABLE statement for a Hive table")
    public String showCreateTable(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * hive_show_create_view
     */
    @Tool(name = "hive_show_create_view", value = "Get the CREATE VIEW statement for a Hive view")
    public String showCreateView(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * hive_list_indexes
     */
    @Tool(name = "hive_list_indexes", value = "List indexes for a Hive table")
    public String listIndexes(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * hive_explain_sql
     */
    @Tool(name = "hive_explain_sql", value = "Explain a Hive SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional Hive database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    @Override
    protected String toolText() {
        return "hive_tool.txt";
    }
}
