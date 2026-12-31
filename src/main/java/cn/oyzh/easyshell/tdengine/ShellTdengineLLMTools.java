package cn.oyzh.easyshell.tdengine;

import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;

import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.table.DBTable;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to a tdengine connection.
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineLLMTools extends AbstractJdbcLLMTools<ShellTdengineClient> {

    @Override
    public void setClient(ShellTdengineClient client) {
        super.setClient(client);
    }

    /**
     * tdengine_get_server_version
     */
    @Tool(name = "tdengine_get_server_version", value = "Get the TDengine database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * tdengine_get_current_scope
     */
    @Tool(name = "tdengine_get_current_scope",
            value = "Get the current database and scope used by the bound TDengine connection; omitted database arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * tdengine_execute_sql
     */
    @Tool(name = "tdengine_execute_sql", value = "Execute SQL on the bound TDengine connection")
    public String executeSql(
            @P(name = "database", value = "Optional TDengine database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(database, sql);
    }

    /**
     * tdengine_execute_sql_default_database
     */
    @Tool(name = "tdengine_execute_sql_default_database", value = "Execute SQL on the bound TDengine connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * tdengine_execute_sql_raw
     */
    @Tool(name = "tdengine_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "database", value = "Optional TDengine database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(database, sql);
    }

    /**
     * tdengine_execute_sql_raw_default_database
     */
    @Tool(name = "tdengine_execute_sql_raw_default_database", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * tdengine_list_databases
     */
    @Tool(name = "tdengine_list_databases", value = "List TDengine databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * tdengine_list_tables
     */
    @Tool(name = "tdengine_list_tables", value = "List tables in a TDengine database")
    public String listTables(
            @P(name = "database", value = "Optional TDengine database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * tdengine_list_stables
     */
    @Tool(name = "tdengine_list_stables", value = "List super tables in a TDengine database")
    public String listStables(
            @P(name = "database", value = "Optional TDengine database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive super table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return this.toolListStables(database, filter, maxResults);
    }

    /**
     * tdengine_show_create_table
     */
    @Tool(name = "tdengine_show_create_table", value = "Get the CREATE TABLE statement for a TDengine table")
    public String showCreateTable(
            @P(name = "database", value = "Optional TDengine database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * tdengine_list_indexes
     */
    @Tool(name = "tdengine_list_indexes", value = "List indexes for a TDengine table")
    public String listIndexes(
            @P(name = "database", value = "Optional TDengine database name; omit to use the current database") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * tdengine_explain_sql
     */
    @Tool(name = "tdengine_explain_sql", value = "Explain a TDengine SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "database", value = "Optional TDengine database name; omit to use the current database") String database,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(database, sql);
    }

    private String toolListStables(String rawScope, String filter, int maxResults) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        Scope scope = this.scope(rawScope);
        if (this.scopeRequired() && this.scopeEmpty(scope)) {
            return this.scopeLabelDisplay() + " is required.";
        }
        try {
            this.recordScope(scope);
            List<String> names = new ArrayList<>();
            for (DBTable table : this.client.selectStables(new DBTableSelectParam(scope.database(), scope.schema()))) {
                names.add(table.getName());
            }
            return LLMDBToolsUtil.formatList("stable", names, filter, maxResults);
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    @Override
    protected String toolText() {
        return "tdengine_tool.txt";
    }
}
