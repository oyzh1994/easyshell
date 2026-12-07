package cn.oyzh.easyshell.postgresql;

import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.llm.LLMUtil;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

/**
 * LLM tools bound to a Postgresql connection.
 */
public class ShellPostgresqlLLMTools implements LLMTools {

    private ShellPostgresqlClient client;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellPostgresqlClient client) {
        this.client = client;
    }

    /**
     * 获取服务端版本
     *
     * @return 获取到的服务端版本
     */
    @Tool(name = "postgresql_get_server_version", value = "Get the PostgreSQL database server version")
    public String getServerVersion() {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        try {
            return LLMDBToolsUtil.formatServerVersion(
                    this.client.connection().getMetaData());
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 执行SQL
     *
     * @param schema 参数
     * @param sql SQL
     * @return 结果字符串
     */
    @Tool(name = "postgresql_execute_sql", value = "Execute SQL on the bound Postgresql connection")
    public String executeSql(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank()) {
            return "Schema is required.";
        }
        if (sql == null || sql.isBlank()) {
            return "SQL is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.client.executeSql(null, schema, sql));
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 执行SQL
     *
     * @param sql SQL
     * @return 结果字符串
     */
    @Tool(name = "postgresql_execute_sql_default_schema", value = "Execute SQL on the bound Postgresql connection")
    public String executeSql(
            @P(name = "sql", value = "SQL statement") String sql) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (sql == null || sql.isBlank()) {
            return "SQL is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.client.executeSql(sql));
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 执行SQLRaw
     *
     * @param schema 参数
     * @param sql SQL
     * @return 结果字符串
     */
    @Tool(name = "postgresql_execute_sql_raw", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "sql", value = "SQL statement") String sql) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank() || sql == null || sql.isBlank()) {
            return "Schema and SQL are required.";
        }
        try (DBRawQueryResults results = this.client.executeSqlRaw(schema, sql)) {
            return LLMDBToolsUtil.formatRaw(results);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 执行SQLRaw
     *
     * @param sql SQL
     * @return 结果字符串
     */
    @Tool(name = "postgresql_execute_sql_raw_default_schema", value = "Execute SQL and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(
            @P(name = "sql", value = "SQL statement") String sql) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (sql == null || sql.isBlank()) {
            return "SQL is required.";
        }
        try (DBRawQueryResults results = this.client.executeSqlRaw(sql)) {
            return LLMDBToolsUtil.formatRaw(results);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Schemas
     *
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "postgresql_list_schemas", value = "List Postgresql schemas on the bound connection")
    public String listSchemas(
            @P(name = "filter", value = "Optional case-insensitive schema name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (var schema : this.client.selectSchemas()) {
                names.add(schema.getName());
            }
            return LLMDBToolsUtil.formatList("schema", names, filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Tables
     *
     * @param schema 参数
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "postgresql_list_tables", value = "List tables in a Postgresql schema")
    public String listTables(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank()) {
            return "Schema is required.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (var table : this.client.selectTablesSimple(null, schema)) {
                names.add(table.getName());
            }
            return LLMDBToolsUtil.formatList("table", names, filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Views
     *
     * @param schema 参数
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "postgresql_list_views", value = "List views in a Postgresql schema")
    public String listViews(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank()) {
            return "Schema is required.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (var view : this.client.selectViewsSimple(null, schema)) {
                names.add(view.getName());
            }
            return LLMDBToolsUtil.formatList("view", names, filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取show创建表
     *
     * @param schema 参数
     * @param table 表
     * @return 结果字符串
     */
    @Tool(name = "postgresql_show_create_table", value = "Get the CREATE TABLE statement for a Postgresql table")
    public String showCreateTable(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "table", value = "Table name") String table) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank() || table == null || table.isBlank()) {
            return "Schema and table are required.";
        }
        try {
            DBTable target = new DBTableBase(this.client.getDialect());
            target.setDbName(null);
            target.setSchema(schema);
            target.setName(table);
            String result = this.client.showCreateTable(target);
            return result == null || result.isBlank() ? "Not found: " + schema + "." + table : result;
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取show创建视图
     *
     * @param schema 参数
     * @param view 视图
     * @return 结果字符串
     */
    @Tool(name = "postgresql_show_create_view", value = "Get the CREATE VIEW statement for a Postgresql view")
    public String showCreateView(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "view", value = "View name") String view) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank() || view == null || view.isBlank()) {
            return "Schema and view are required.";
        }
        try {
            DBView target = new DBViewBase(this.client.getDialect());
            target.setDbName(null);
            target.setSchema(schema);
            target.setName(view);
            String result = this.client.showCreateView(target);
            return result == null || result.isBlank() ? "Not found: " + schema + "." + view : result;
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Indexes
     *
     * @param schema 参数
     * @param table 表
     * @return 结果字符串
     */
    @Tool(name = "postgresql_list_indexes", value = "List indexes for a Postgresql table")
    public String listIndexes(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "table", value = "Table name") String table) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank() || table == null || table.isBlank()) {
            return "Schema and table are required.";
        }
        try {
            List<String> indexes = new ArrayList<>();
            for (var index : this.client.selectIndexes(this.client.indexesParam(null, schema, table))) {
                StringBuilder columns = new StringBuilder();
                for (var column : index.getColumns()) {
                    if (!columns.isEmpty()) {
                        columns.append(',');
                    }
                    columns.append(column.getColumnName());
                }
                indexes.add(index.getName() + " | unique: " + index.isUnique()
                        + " | type: " + index.getType() + " | columns: " + columns);
            }
            return LLMDBToolsUtil.formatList("index", indexes, null, 500);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取explainSQL
     *
     * @param schema 参数
     * @param sql SQL
     * @return 结果字符串
     */
    @Tool(name = "postgresql_explain_sql", value = "Explain a Postgresql SQL statement without executing its data changes")
    public String explainSql(
            @P(name = "schema", value = "Postgresql schema name") String schema,
            @P(name = "sql", value = "SQL statement to explain") String sql) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (schema == null || schema.isBlank() || sql == null || sql.isBlank()) {
            return "Schema and SQL are required.";
        }
        try {
            return LLMDBToolsUtil.format(this.client.explainSql(null, schema, sql));
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("postgresql_tool.txt");
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
