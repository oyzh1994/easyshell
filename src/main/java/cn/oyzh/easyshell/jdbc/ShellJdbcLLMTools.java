package cn.oyzh.easyshell.jdbc;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.ArrayList;
import java.util.List;

/**
 * 绑定通用 JDBC 兼容模式连接的 LLM 工具。
 * <p>
 * 通用 JDBC 连接下实际数据库类型取决于驱动与 URL（可能是 MySQL、PostgreSQL、H2、SQLite 等），
 * 因此系统提示与 {@code jdbc_get_database_info} 工具会提供实际数据库类型、版本、驱动以及
 * 作用域命名规则，便于模型使用对应方言的 SQL。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class ShellJdbcLLMTools extends AbstractJdbcLLMTools<ShellJdbcClient> {

    @Override
    public void setClient(ShellJdbcClient client) {
        super.setClient(client);
    }

    /**
     * jdbc_get_database_info
     */
    @Tool(name = "jdbc_get_database_info",
            value = "Get the actual database type, product version, JDBC driver and scope naming rules of the bound generic JDBC connection")
    public String getDatabaseInfo() {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        try {
            Connection connection = this.client.connection();
            DatabaseMetaData metaData = connection.getMetaData();
            StringBuilder builder = new StringBuilder();
            builder.append("connectionMode: generic JDBC compatible").append('\n');
            builder.append("databaseType: ")
                    .append(StringUtil.blankToDefault(metaData.getDatabaseProductName(), "unknown")).append('\n');
            builder.append("productVersion: ")
                    .append(StringUtil.blankToDefault(metaData.getDatabaseProductVersion(), "unknown")).append('\n');
            builder.append("driverName: ")
                    .append(StringUtil.blankToDefault(metaData.getDriverName(), "unknown")).append('\n');
            builder.append("driverVersion: ")
                    .append(StringUtil.blankToDefault(metaData.getDriverVersion(), "unknown")).append('\n');
            String driverLine = ShellJdbcHelper.resolvedDriver(this.client.getShellConnect());
            if (StringUtil.isNotBlank(driverLine)) {
                builder.append("driverLine: ").append(driverLine).append('\n');
            }
            builder.append("supportsCatalogs: ").append(this.client.supportCatalogs()).append('\n');
            builder.append("supportsSchemas: ").append(this.client.supportSchemas()).append('\n');
            String currentDatabase = this.client.supportCatalogs() ? this.client.currentDatabase() : null;
            String currentSchema = this.client.supportSchemas() ? this.client.currentSchema() : null;
            String currentScope = ShellJdbcHelper.currentScope(this.client);
            builder.append("currentDatabase: ")
                    .append(StringUtil.isBlank(currentDatabase) ? "(none)" : currentDatabase).append('\n');
            builder.append("currentSchema: ")
                    .append(StringUtil.isBlank(currentSchema) ? "(none)" : currentSchema).append('\n');
            builder.append("currentScope: ")
                    .append(StringUtil.isBlank(currentScope) ? "(none)" : currentScope).append('\n');
            builder.append("scopeFormat: ").append(this.scopeHint());
            return builder.toString();
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * jdbc_get_server_version
     */
    @Tool(name = "jdbc_get_server_version",
            value = "Get the actual database product name and server version of the bound generic JDBC connection")
    public String getServerVersion() {
        return this.toolGetServerVersion();
    }

    /**
     * jdbc_get_current_scope
     */
    @Tool(name = "jdbc_get_current_scope",
            value = "Get the current database, schema and scope used by the bound generic JDBC connection; omitted scope arguments use this scope")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * jdbc_execute_sql
     */
    @Tool(name = "jdbc_execute_sql",
            value = "Execute SQL on the bound generic JDBC connection; use SQL syntax of the actual database type reported by jdbc_get_database_info")
    public String executeSql(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "sql", value = "SQL statement") String sql) {
        return this.toolExecuteSql(scope, sql);
    }

    /**
     * jdbc_execute_sql_raw
     */
    @Tool(name = "jdbc_execute_sql_raw",
            value = "Execute SQL on the bound generic JDBC connection and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "sql", value = "SQL statement") String sql) {
        return this.toolExecuteSqlRaw(scope, sql);
    }

    /**
     * jdbc_list_scopes
     */
    @Tool(name = "jdbc_list_scopes",
            value = "List available scopes (database names, or database.schema combinations when the database has schema layer)")
    public String listScopes(
            @P(name = "filter", value = "Optional case-insensitive scope name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return this.toolListScope(filter, maxResults);
    }

    /**
     * jdbc_list_tables
     */
    @Tool(name = "jdbc_list_tables",
            value = "List tables in a scope of the bound generic JDBC connection")
    public String listTables(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return this.toolListTables(scope, filter, maxResults);
    }

    /**
     * jdbc_list_views
     */
    @Tool(name = "jdbc_list_views",
            value = "List views in a scope of the bound generic JDBC connection")
    public String listViews(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return this.toolListViews(scope, filter, maxResults);
    }

    /**
     * jdbc_show_create_table
     */
    @Tool(name = "jdbc_show_create_table",
            value = "Get the CREATE TABLE statement for a table on the bound generic JDBC connection")
    public String showCreateTable(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "table", value = "Table name") String table) {
        return this.toolShowCreateTable(scope, table);
    }

    /**
     * jdbc_show_create_view
     */
    @Tool(name = "jdbc_show_create_view",
            value = "Get the CREATE VIEW statement for a view on the bound generic JDBC connection")
    public String showCreateView(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "view", value = "View name") String view) {
        return this.toolShowCreateView(scope, view);
    }

    /**
     * jdbc_list_indexes
     */
    @Tool(name = "jdbc_list_indexes",
            value = "List indexes for a table on the bound generic JDBC connection")
    public String listIndexes(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "table", value = "Table name") String table) {
        return this.toolListIndexes(scope, table);
    }

    /**
     * jdbc_explain_sql
     */
    @Tool(name = "jdbc_explain_sql",
            value = "Explain a SQL statement without executing its data changes on the bound generic JDBC connection")
    public String explainSql(
            @P(name = "scope", value = "Optional scope: database name, or database.schema when the database has schema layer; omit to use the current scope") String scope,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        return this.toolExplainSql(scope, sql);
    }

    @Override
    protected String toolText() {
        return "jdbc_tool.txt";
    }

    @Override
    protected String scopeLabel() {
        return "scope";
    }

    @Override
    protected String scopeLabelDisplay() {
        return "Scope";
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
        String value = trimToNull(raw);
        if (value == null) {
            String database = this.client != null && this.client.supportCatalogs()
                    ? this.client.currentDatabase() : null;
            String schema = this.client != null && this.client.supportSchemas()
                    ? this.client.currentSchema() : null;
            return new Scope(database, schema, ShellJdbcHelper.scopeName(database, schema));
        }
        String[] parts = ShellJdbcHelper.scopeParts(this.client, value);
        return new Scope(parts[0], parts[1], ShellJdbcHelper.scopeName(parts[0], parts[1]));
    }

    @Override
    protected boolean supportsDatabaseScope() {
        return this.client != null && this.client.supportCatalogs();
    }

    @Override
    protected boolean supportsSchemaScope() {
        return this.client != null && this.client.supportSchemas();
    }

    @Override
    protected String connectionScopePrompt() {
        // 通用 JDBC 的 systemMessage 已在 connectionContext 中附带实际数据库类型与作用域提示，
        // 且未连接时不应触发驱动探测连接。
        return null;
    }

    @Override
    protected List<String> scopeNames() {
        List<String> names = new ArrayList<>();
        if (this.client == null) {
            return names;
        }
        try {
            List<String> databases = new ArrayList<>();
            if (this.client.supportCatalogs()) {
                for (DBDatabase database : this.client.selectDatabases()) {
                    if (database != null && StringUtil.isNotBlank(database.getName())) {
                        databases.add(database.getName());
                    }
                }
            }
            if (this.client.supportSchemas()) {
                if (!databases.isEmpty()) {
                    for (String database : databases) {
                        try {
                            for (DBSchema schema : this.client.selectSchemas(database)) {
                                if (schema != null && StringUtil.isNotBlank(schema.getName())) {
                                    names.add(ShellJdbcHelper.scopeName(database, schema.getName()));
                                }
                            }
                        } catch (Exception ignored) {
                            // 单个库无法连接时忽略，避免拖垮整个列表
                        }
                    }
                } else {
                    for (DBSchema schema : this.client.selectSchemas(null)) {
                        if (schema != null && StringUtil.isNotBlank(schema.getName())) {
                            names.add(schema.getName());
                        }
                    }
                }
            } else {
                names.addAll(databases);
            }
            if (names.isEmpty()) {
                String current = ShellJdbcHelper.currentScope(this.client);
                if (StringUtil.isNotBlank(current)) {
                    names.add(current);
                }
            }
        } catch (Exception ignored) {
        }
        return names;
    }

    @Override
    protected DBQueryResults<?> execSqlInScope(Scope scope, String sql) {
        return this.client.executeSql(scope.database(), scope.schema(), sql);
    }

    @Override
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        Scope scope = this.scope(null);
        return this.client.executeSql(scope.database(), scope.schema(), sql);
    }

    @Override
    protected DBRawQueryResults execSqlRawInScope(Scope scope, String sql) throws Exception {
        return this.client.executeSqlRaw(scope.database(), scope.schema(), sql);
    }

    @Override
    protected DBRawQueryResults execSqlRawWithoutScope(String sql) throws Exception {
        Scope scope = this.scope(null);
        return this.client.executeSqlRaw(scope.database(), scope.schema(), sql);
    }

    @Override
    protected DBQueryResults<?> explainInScope(Scope scope, String sql) {
        return this.client.explainSql(scope.database(), scope.schema(), sql);
    }

    @Override
    protected DBQueryResults<?> explainWithoutScope(String sql) {
        Scope scope = this.scope(null);
        return this.client.explainSql(scope.database(), scope.schema(), sql);
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String message = super.systemMessage(executionMode);
        String context = this.connectionContext();
        return StringUtil.isBlank(context) ? message : message + "\n\n" + context;
    }

    /**
     * 作用域格式说明
     *
     * @return 说明文本
     */
    private String scopeHint() {
        if (this.client.supportSchemas()) {
            return this.client.supportCatalogs()
                    ? "database.schema (for example db_name.schema_name); omit scope to use the current scope"
                    : "schema name; omit scope to use the current scope";
        }
        if (this.client.supportCatalogs()) {
            return "database (catalog) name; omit scope to use the current scope";
        }
        return "not required (driver has no catalog/schema layer); omit scope";
    }

    /**
     * 当前连接上下文提示
     *
     * @return 上下文文本
     */
    private String connectionContext() {
        if (this.client == null) {
            return null;
        }
        StringBuilder builder = new StringBuilder("Current connection: generic JDBC compatible mode");
        ShellConnect connect = this.client.getShellConnect();
        if (connect != null && StringUtil.isNotBlank(connect.getName())) {
            builder.append("; connectionName=").append(connect.getName());
        }
        String driverLine = ShellJdbcHelper.resolvedDriver(connect);
        if (StringUtil.isNotBlank(driverLine)) {
            builder.append("; driver=").append(driverLine);
        }
        try {
            if (this.client.stateProperty() != null
                    && this.client.stateProperty().get() == ShellConnState.CONNECTED) {
                Connection connection = this.client.connection();
                if (connection != null && !connection.isClosed()) {
                    DatabaseMetaData metaData = connection.getMetaData();
                    builder.append("; databaseType=")
                            .append(StringUtil.blankToDefault(metaData.getDatabaseProductName(), "unknown"));
                    String version = metaData.getDatabaseProductVersion();
                    if (StringUtil.isNotBlank(version)) {
                        builder.append("; productVersion=").append(version);
                    }
                    String currentScope = ShellJdbcHelper.currentScope(this.client);
                    if (StringUtil.isNotBlank(currentScope)) {
                        builder.append("; currentScope=").append(currentScope);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        builder.append("; call jdbc_get_database_info to detect the actual database type, version and scope naming rules before writing dialect-specific SQL.");
        return builder.toString();
    }
}
