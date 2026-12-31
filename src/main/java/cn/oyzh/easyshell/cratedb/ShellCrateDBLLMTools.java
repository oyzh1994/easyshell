package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.cratedb.object.CrateDBSchema;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to a CrateDB connection.
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBLLMTools extends AbstractJdbcLLMTools<ShellCrateDBClient> {

    @Override
    public void setClient(ShellCrateDBClient client) {
        super.setClient(client);
    }

    /**
     * cratedb_get_server_version
     */
    @Tool(name = "cratedb_get_server_version", value = "Get the CrateDB engine version")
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
     * cratedb_get_current_scope
     */
    @Tool(name = "cratedb_get_current_scope",
            value = "Get the current schema and scope used by the bound CrateDB connection; omitted schema arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * cratedb_execute_sql
     */
    @Tool(name = "cratedb_execute_sql", value = "Execute SQL on the bound CrateDB connection in the given schema")
    public String executeSql(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSql(schema, sql);
    }

    /**
     * cratedb_execute_sql_default_schema
     */
    @Tool(name = "cratedb_execute_sql_default_schema", value = "Execute SQL on the bound CrateDB connection in the current schema")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * cratedb_execute_sql_raw
     */
    @Tool(name = "cratedb_execute_sql_raw", value = "Execute SQL in the given schema and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRaw(schema, sql);
    }

    /**
     * cratedb_execute_sql_raw_default_schema
     */
    @Tool(name = "cratedb_execute_sql_raw_default_schema", value = "Execute SQL in the current schema and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * cratedb_list_schemas
     */
    @Tool(name = "cratedb_list_schemas", value = "List schemas on the bound CrateDB connection")
    public String listSchemas(
            @P(name = "filter", value = "Optional case-insensitive schema name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * cratedb_list_tables
     */
    @Tool(name = "cratedb_list_tables", value = "List tables in a CrateDB schema")
    public String listTables(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(schema, filter, maxResults);
    }

    /**
     * cratedb_list_views
     */
    @Tool(name = "cratedb_list_views", value = "List views in a CrateDB schema")
    public String listViews(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(schema, filter, maxResults);
    }

    /**
     * cratedb_show_create_table
     */
    @Tool(name = "cratedb_show_create_table", value = "Get the CREATE TABLE statement for a CrateDB table")
    public String showCreateTable(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(schema, table);
    }

    /**
     * cratedb_show_create_view
     */
    @Tool(name = "cratedb_show_create_view", value = "Get the CREATE VIEW statement for a CrateDB view")
    public String showCreateView(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(schema, view);
    }

    /**
     * cratedb_list_indexes
     */
    @Tool(name = "cratedb_list_indexes", value = "List indexes for a CrateDB table")
    public String listIndexes(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(schema, table);
    }

    /**
     * cratedb_explain_sql
     */
    @Tool(name = "cratedb_explain_sql", value = "Explain a CrateDB SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "schema", value = "Optional CrateDB schema name; omit to use the current schema") String schema,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSql(schema, sql);
    }

    /**
     * cratedb_explain_sql_default_schema
     */
    @Tool(name = "cratedb_explain_sql_default_schema", value = "Explain a CrateDB SQL statement in the current schema without executing its data changes")
    public String explainSql(
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }

    @Override
    protected String toolText() {
        return "cratedb_tool.txt";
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
            for (CrateDBSchema schema : this.client.<CrateDBSchema>selectSchemas()) {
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
