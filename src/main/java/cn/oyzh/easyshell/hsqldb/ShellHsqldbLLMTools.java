package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to a hsqldb connection.
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbLLMTools extends AbstractJdbcLLMTools<ShellHsqldbClient> {

    @Override
    public void setClient(ShellHsqldbClient client) {
        super.setClient(client);
    }

    /**
     * hsqldb_get_server_version
     */
    @Tool(name = "hsqldb_get_server_version", value = "Get the Hsqldb engine version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * hsqldb_get_current_scope
     */
    @Tool(name = "hsqldb_get_current_scope",
            value = "Get the current schema and scope used by the bound Hsqldb connection; omitted schema arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * hsqldb_execute_sql
     */
    @Tool(name = "hsqldb_execute_sql", value = "Execute SQL on the bound Hsqldb database file")
    public String executeSql(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * hsqldb_execute_sql_raw
     */
    @Tool(name = "hsqldb_execute_sql_raw", value = "Execute SQL on the bound Hsqldb database and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(@P(name = "sql", value = "SQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * hsqldb_list_databases
     */
    @Tool(name = "hsqldb_list_databases", value = "List attached Hsqldb databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * hsqldb_list_tables
     */
    @Tool(name = "hsqldb_list_tables", value = "List tables in a Hsqldb database")
    public String listTables(
            @P(name = "database", value = "Optional Hsqldb schema name; omit to use the current schema") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * hsqldb_list_views
     */
    @Tool(name = "hsqldb_list_views", value = "List views in a Hsqldb database")
    public String listViews(
            @P(name = "database", value = "Optional Hsqldb schema name; omit to use the current schema") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListViews(database, filter, maxResults);
    }

    /**
     * hsqldb_show_create_table
     */
    @Tool(name = "hsqldb_show_create_table", value = "Get the CREATE TABLE statement for a Hsqldb table")
    public String showCreateTable(
            @P(name = "database", value = "Optional Hsqldb schema name; omit to use the current schema") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolShowCreateTable(database, table);
    }

    /**
     * hsqldb_show_create_view
     */
    @Tool(name = "hsqldb_show_create_view", value = "Get the CREATE VIEW statement for a Hsqldb view")
    public String showCreateView(
            @P(name = "database", value = "Optional Hsqldb schema name; omit to use the current schema") String database,
            @P(name = "view", value = "View name") String view) {
        return toolShowCreateView(database, view);
    }

    /**
     * hsqldb_list_indexes
     */
    @Tool(name = "hsqldb_list_indexes", value = "List indexes for a Hsqldb table")
    public String listIndexes(
            @P(name = "database", value = "Optional Hsqldb schema name; omit to use the current schema") String database,
            @P(name = "table", value = "Table name") String table) {
        return toolListIndexes(database, table);
    }

    /**
     * hsqldb_explain_sql
     */
    @Tool(name = "hsqldb_explain_sql", value = "Explain a Hsqldb SQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "SQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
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
    protected List<String> scopeNames() {
        List<String> names = new ArrayList<>();
        if (this.client != null) {
            for (HsqldbSchema schema : this.client.selectSchemas(null)) {
                names.add(schema.getName());
            }
        }
        return names;
    }

    @Override
    protected String toolText() {
        return "hsqldb_tool.txt";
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
    protected String currentSchema() {
        String schema = super.currentSchema();
        if (StringUtil.isNotBlank(schema)) {
            return schema;
        }
        return this.client == null ? null : this.client.schema();
    }

    @Override
    protected Scope scope(String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            value = StringUtil.blankToDefault(this.currentSchema(), this.client.schema());
        }
        return new Scope(null, value, value);
    }

    @Override
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        String schema = StringUtil.blankToDefault(this.currentSchema(), this.client.schema());
        return this.client.executeSql(null, schema, sql);
    }

    @Override
    protected DBQueryResults<?> explainWithoutScope(String sql) {
        String schema = this.currentSchema();
        return this.client.explainSql(null, schema, sql);
    }
}
