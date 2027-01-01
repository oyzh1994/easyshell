package cn.oyzh.easyshell.phoenix;

import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to a Phoenix connection.
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixLLMTools extends AbstractJdbcLLMTools<ShellPhoenixClient> {

    @Override
    public void setClient(ShellPhoenixClient client) {
        super.setClient(client);
    }

    /**
     * phoenix_get_server_version
     */
    @Tool(name = "phoenix_get_server_version", value = "Get the Phoenix engine version")
    public String getServerVersion() {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        try {
            return this.client.selectProduct() + " " + this.client.selectVersion();
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * phoenix_get_current_scope
     */
    @Tool(name = "phoenix_get_current_scope",
            value = "Get the current schema and scope used by the bound Phoenix connection; omitted schema arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * phoenix_execute_sql
     */
    @Tool(name = "phoenix_execute_sql", value = "Execute SQL on the bound Phoenix connection in the given schema")
    public String executeSql(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(schema, sql);
    }

    /**
     * phoenix_execute_sql_default_schema
     */
    @Tool(name = "phoenix_execute_sql_default_schema", value = "Execute SQL on the bound Phoenix connection in the current schema")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * phoenix_execute_sql_raw
     */
    @Tool(name = "phoenix_execute_sql_raw", value = "Execute SQL in the given schema and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(schema, sql);
    }

    /**
     * phoenix_execute_sql_raw_default_schema
     */
    @Tool(name = "phoenix_execute_sql_raw_default_schema", value = "Execute SQL in the current schema and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * phoenix_list_schemas
     */
    @Tool(name = "phoenix_list_schemas", value = "List schemas on the bound Phoenix connection")
    public String listSchemas(
            @P(name = "filter", value = "Optional case-insensitive schema name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * phoenix_list_tables
     */
    @Tool(name = "phoenix_list_tables", value = "List tables in a Phoenix schema")
    public String listTables(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(schema, filter, maxResults);
    }

    /**
     * phoenix_list_views
     */
    @Tool(name = "phoenix_list_views", value = "List views in a Phoenix schema")
    public String listViews(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(schema, filter, maxResults);
    }

    /**
     * phoenix_show_create_table
     */
    @Tool(name = "phoenix_show_create_table", value = "Get the CREATE TABLE statement for a Phoenix table")
    public String showCreateTable(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(schema, table);
    }

    /**
     * phoenix_show_create_view
     */
    @Tool(name = "phoenix_show_create_view", value = "Get the CREATE VIEW statement for a Phoenix view")
    public String showCreateView(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(schema, view);
    }

    /**
     * phoenix_list_indexes
     */
    @Tool(name = "phoenix_list_indexes", value = "List indexes for a Phoenix table")
    public String listIndexes(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(schema, table);
    }

    /**
     * phoenix_explain_sql
     */
    @Tool(name = "phoenix_explain_sql", value = "Explain a Phoenix SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "schema", value = "Optional Phoenix schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(schema, sql);
    }

    /**
     * phoenix_explain_sql_default_schema
     */
    @Tool(name = "phoenix_explain_sql_default_schema", value = "Explain a Phoenix SQL statement in the current schema without executing its data changes")
    public String explainSql(
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }

    @Override
    protected String toolText() {
        return "phoenix_tool.txt";
    }

    @Override
    protected boolean scopeRequired() {
        return false;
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
    protected DBQueryResults<?> execSqlInScope(Scope scope, String sql) {
        return this.client.executeSql(null, scope.schema(), sql);
    }

    @Override
    protected DBRawQueryResults execSqlRawInScope(Scope scope, String sql) throws Exception {
        return this.client.executeSqlRaw(scope.schema(), sql);
    }

    @Override
    protected List<String> scopeNames() {
        List<String> names = new ArrayList<>();
        if (this.client != null) {
            for (PhoenixSchema schema : this.client.<PhoenixSchema>selectSchemas()) {
                if (schema != null && schema.getName() != null) {
                    names.add(schema.getName());
                }
            }
        }
        return names;
    }

    @Override
    protected boolean detailedIndexFormat() {
        return false;
    }
}
