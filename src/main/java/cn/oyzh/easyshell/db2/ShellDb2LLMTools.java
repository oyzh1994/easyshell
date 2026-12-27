package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to a db2 connection.
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellDb2LLMTools extends AbstractJdbcLLMTools<ShellDb2Client> {

    @Override
    public void setClient(ShellDb2Client client) {
        super.setClient(client);
    }

    /**
     * db2_get_server_version
     */
    @Tool(name = "db2_get_server_version", value = "Get the Db2 database server version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * db2_get_current_scope
     */
    @Tool(name = "db2_get_current_scope",
            value = "Get the current database, schema and scope used by the bound Db2 connection; omitted schema arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * db2_execute_sql
     */
    @Tool(name = "db2_execute_sql", value = "Execute SQL on the bound Db2 connection")
    public String executeSql(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(schema, sql);
    }

    /**
     * db2_execute_sql_default_schema
     */
    @Tool(name = "db2_execute_sql_default_schema", value = "Execute SQL on the bound Db2 connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * db2_execute_sql_raw
     */
    @Tool(name = "db2_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(schema, sql);
    }

    /**
     * db2_execute_sql_raw_default_schema
     */
    @Tool(name = "db2_execute_sql_raw_default_schema", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * db2_list_schemas
     */
    @Tool(name = "db2_list_schemas", value = "List Db2 schemas on the bound connection")
    public String listSchemas(
            @P(name = "filter", value = "Optional case-insensitive schema name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * db2_list_tables
     */
    @Tool(name = "db2_list_tables", value = "List tables in a Db2 schema")
    public String listTables(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(schema, filter, maxResults);
    }

    /**
     * db2_list_views
     */
    @Tool(name = "db2_list_views", value = "List views in a Db2 schema")
    public String listViews(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(schema, filter, maxResults);
    }

    /**
     * db2_show_create_table
     */
    @Tool(name = "db2_show_create_table", value = "Get the CREATE TABLE statement for a Db2 table")
    public String showCreateTable(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(schema, table);
    }

    /**
     * db2_show_create_view
     */
    @Tool(name = "db2_show_create_view", value = "Get the CREATE VIEW statement for a Db2 view")
    public String showCreateView(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(schema, view);
    }

    /**
     * db2_list_indexes
     */
    @Tool(name = "db2_list_indexes", value = "List indexes for a Db2 table")
    public String listIndexes(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(schema, table);
    }

    /**
     * db2_explain_sql
     */
    @Tool(name = "db2_explain_sql", value = "Explain a Db2 SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "schema", value = "Optional Db2 schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(schema, sql);
    }

    @Override
    protected String toolText() {
        return "db2_tool.txt";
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
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        return this.client.executeSql(null, this.scope(null).schema(), sql);
    }
}
