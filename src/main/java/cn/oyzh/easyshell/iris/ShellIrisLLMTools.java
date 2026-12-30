package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.easyshell.util.iris.ShellIrisSqlScopeUtil;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to a iris connection.
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisLLMTools extends AbstractJdbcLLMTools<ShellIrisClient> {

    @Override
    public void setClient(ShellIrisClient client) {
        super.setClient(client);
    }

    /**
     * iris_get_server_version
     */
    @Tool(name = "iris_get_server_version", value = "Get the Iris database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * iris_get_current_scope
     */
    @Tool(name = "iris_get_current_scope",
            value = "Get the current database, schema and scope used by the bound Iris connection; omitted schema arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * iris_execute_sql
     */
    @Tool(name = "iris_execute_sql", value = "Execute SQL on the bound Iris connection")
    public String executeSql(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(schema, sql);
    }

    /**
     * iris_execute_sql_default_schema
     */
    @Tool(name = "iris_execute_sql_default_schema", value = "Execute SQL on the bound Iris connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * iris_execute_sql_raw
     */
    @Tool(name = "iris_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(schema, sql);
    }

    /**
     * iris_execute_sql_raw_default_schema
     */
    @Tool(name = "iris_execute_sql_raw_default_schema", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * iris_list_schemas
     */
    @Tool(name = "iris_list_schemas", value = "List Iris schemas on the bound connection")
    public String listSchemas(
            @P(name = "filter", value = "Optional case-insensitive schema name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * iris_list_tables
     */
    @Tool(name = "iris_list_tables", value = "List tables in a Iris schema")
    public String listTables(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(schema, filter, maxResults);
    }

    /**
     * iris_list_views
     */
    @Tool(name = "iris_list_views", value = "List views in a Iris schema")
    public String listViews(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(schema, filter, maxResults);
    }

    /**
     * iris_show_create_table
     */
    @Tool(name = "iris_show_create_table", value = "Get the CREATE TABLE statement for a Iris table")
    public String showCreateTable(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(schema, table);
    }

    /**
     * iris_show_create_view
     */
    @Tool(name = "iris_show_create_view", value = "Get the CREATE VIEW statement for a Iris view")
    public String showCreateView(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(schema, view);
    }

    /**
     * iris_list_indexes
     */
    @Tool(name = "iris_list_indexes", value = "List indexes for a Iris table")
    public String listIndexes(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(schema, table);
    }

    /**
     * iris_explain_sql
     */
    @Tool(name = "iris_explain_sql", value = "Explain a Iris SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "schema", value = "Optional Iris schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(schema, sql);
    }

    @Override
    protected String toolText() {
        return "iris_tool.txt";
    }

    @Override
    protected String scopeLabel() {
        return "schema";
    }

    @Override
    protected String scopeLabelDisplay() {
        return "Schema";
    }

    @Override
    protected Scope scope(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            value = this.currentSchema();
        }
        return new Scope(null, value, value);
    }

    @Override
    protected List<String> scopeNames() {
        List<String> names = new ArrayList<>();
        for (DBSchema schema : this.client.selectSchemas()) {
            names.add(schema.getName());
        }
        return names;
    }

    @Override
    protected DBQueryResults<?> execSqlInScope(Scope scope, String sql) {
        return this.client.executeSql(null, scope.schema(), sql);
    }

    @Override
    protected DBRawQueryResults execSqlRawInScope(Scope scope, String sql) throws Exception {
        String execSql = ShellIrisSqlScopeUtil.qualifyUnqualifiedTables(sql, scope.schema());
        return this.client.executeSqlRaw(this.client.defaultDatabase(), execSql);
    }
}
