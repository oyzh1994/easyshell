package cn.oyzh.easyshell.h2;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.List;

/**
 * LLM tools bound to a h2 connection.
 */
public class ShellH2LLMTools extends AbstractJdbcLLMTools<ShellH2Client> {

    @Override
    public void setClient(ShellH2Client client) {
        super.setClient(client);
    }

    /**
     * h2_get_server_version
     */
    @Tool(name = "h2_get_server_version", value = "Get the H2 engine version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * h2_execute_sql
     */
    @Tool(name = "h2_execute_sql", value = "Execute SQL on the bound H2 database file")
    public String executeSql(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * h2_execute_sql_raw
     */
    @Tool(name = "h2_execute_sql_raw", value = "Execute SQL on the bound H2 database and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * h2_list_databases
     */
    @Tool(name = "h2_list_databases", value = "List attached H2 databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * h2_list_tables
     */
    @Tool(name = "h2_list_tables", value = "List tables in a H2 database")
    public String listTables(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * h2_list_views
     */
    @Tool(name = "h2_list_views", value = "List views in a H2 database")
    public String listViews(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * h2_show_create_table
     */
    @Tool(name = "h2_show_create_table", value = "Get the CREATE TABLE statement for a H2 table")
    public String showCreateTable(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * h2_show_create_view
     */
    @Tool(name = "h2_show_create_view", value = "Get the CREATE VIEW statement for a H2 view")
    public String showCreateView(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * h2_list_indexes
     */
    @Tool(name = "h2_list_indexes", value = "List indexes for a H2 table")
    public String listIndexes(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * h2_explain_sql
     */
    @Tool(name = "h2_explain_sql", value = "Explain a H2 SQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }


    @Override
    protected String toolText() {
        return "h2_tool.txt";
    }

    @Override
    protected boolean scopeRequired() {
        return false;
    }

    @Override
    protected boolean detailedIndexFormat() {
        return false;
    }

    @Override
    protected Scope scope(String raw) {
        String dbName = StringUtil.isBlank(raw) ? this.client.defaultDatabaseName() : raw.trim();
        return new Scope(dbName, dbName, null);
    }

    @Override
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        return this.client.executeSql(null, this.client.schema(), sql);
    }

    @Override
    protected DBQueryResults<?> explainWithoutScope(String sql) {
        return this.client.explainSql(null, null, sql);
    }
}
