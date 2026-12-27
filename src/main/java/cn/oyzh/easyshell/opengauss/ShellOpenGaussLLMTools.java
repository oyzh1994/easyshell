package cn.oyzh.easyshell.opengauss;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSchema;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * openGauss 连接绑定的 LLM 工具。
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellOpenGaussLLMTools extends AbstractJdbcLLMTools<ShellOpenGaussClient> {

    @Override
    public void setClient(ShellOpenGaussClient client) {
        super.setClient(client);
    }

    /**
     * opengauss_get_server_version
     */
    @Tool(name = "opengauss_get_server_version", value = "Get the OpenGauss database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * opengauss_get_current_scope
     */
    @Tool(name = "opengauss_get_current_scope",
            value = "Get the current database, schema and scope used by the bound OpenGauss connection; omitted schema arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * opengauss_execute_sql
     */
    @Tool(name = "opengauss_execute_sql", value = "Execute SQL on the bound OpenGauss connection")
    public String executeSql(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(schema, sql);
    }

    /**
     * opengauss_execute_sql_default_schema
     */
    @Tool(name = "opengauss_execute_sql_default_schema", value = "Execute SQL on the bound OpenGauss connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * opengauss_execute_sql_raw
     */
    @Tool(name = "opengauss_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(schema, sql);
    }

    /**
     * opengauss_execute_sql_raw_default_schema
     */
    @Tool(name = "opengauss_execute_sql_raw_default_schema", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * opengauss_list_schemas
     */
    @Tool(name = "opengauss_list_schemas", value = "List OpenGauss schemas on the bound connection")
    public String listSchemas(
            @P(name = "filter", value = "Optional case-insensitive schema name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * opengauss_list_tables
     */
    @Tool(name = "opengauss_list_tables", value = "List tables in a OpenGauss schema")
    public String listTables(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(schema, filter, maxResults);
    }

    /**
     * opengauss_list_views
     */
    @Tool(name = "opengauss_list_views", value = "List views in a OpenGauss schema")
    public String listViews(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(schema, filter, maxResults);
    }

    /**
     * opengauss_show_create_table
     */
    @Tool(name = "opengauss_show_create_table", value = "Get the CREATE TABLE statement for a OpenGauss table")
    public String showCreateTable(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(schema, table);
    }

    /**
     * opengauss_show_create_view
     */
    @Tool(name = "opengauss_show_create_view", value = "Get the CREATE VIEW statement for a OpenGauss view")
    public String showCreateView(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(schema, view);
    }

    /**
     * opengauss_list_indexes
     */
    @Tool(name = "opengauss_list_indexes", value = "List indexes for a OpenGauss table")
    public String listIndexes(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(schema, table);
    }

    /**
     * opengauss_explain_sql
     */
    @Tool(name = "opengauss_explain_sql", value = "Explain a OpenGauss SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "schema", value = "Optional OpenGauss schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(schema, sql);
    }

    @Override
    protected String toolText() {
        return "opengauss_tool.txt";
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
        for (OpenGaussSchema schema : this.client.<OpenGaussSchema>selectSchemas()) {
            names.add(schema.getName());
        }
        return names;
    }

    @Override
    protected DBQueryResults<?> execSqlInScope(Scope scope, String sql) {
        return this.client.executeSql(null, scope.schema(), sql);
    }
}
