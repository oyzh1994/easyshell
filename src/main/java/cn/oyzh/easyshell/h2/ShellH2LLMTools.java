package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.db.table.DBTableBase;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

/**
 * 绑定 H2 连接的 LLM 工具。
 *
 * @since 2026-11-03
 */
public class ShellH2LLMTools implements LLMTools {

    private ShellH2Client client;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellH2Client client) {
        this.client = client;
    }

    /**
     * 获取服务端版本
     *
     * @return 获取到的服务端版本
     */
    @Tool(name = "h2_get_server_version", value = "Get the H2 engine version")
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
     * @param sql SQL
     * @return 结果字符串
     */
    @Tool(name = "h2_execute_sql", value = "Execute SQL on the bound H2 database file")
    public String executeSql(@P(name = "sql", value = "SQL statement") String sql) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (sql == null || sql.isBlank()) {
            return "SQL is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.client.executeSql(null, this.client.schema(), sql));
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
    @Tool(name = "h2_execute_sql_raw", value = "Execute SQL on the bound H2 database and return a safely serialized JSON representation of JDBC result sets")
    public String executeSqlRaw(@P(name = "sql", value = "SQL statement") String sql) {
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
     * 获取列表Databases
     *
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "h2_list_databases", value = "List attached H2 databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        try {
            return LLMDBToolsUtil.formatList("database", this.client.databaseNames(), filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Tables
     *
     * @param database 数据库
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "h2_list_tables", value = "List tables in a H2 database")
    public String listTables(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "filter", value = "Optional case-insensitive table name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        String dbName = database == null || database.isBlank() ? this.client.defaultDatabaseName() : database.trim();
        try {
            List<String> names = new ArrayList<>();
            for (var table : this.client.selectTablesSimple(dbName, dbName)) {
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
     * @param database 数据库
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "h2_list_views", value = "List views in a H2 database")
    public String listViews(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "filter", value = "Optional case-insensitive view name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        String dbName = database == null || database.isBlank() ? this.client.defaultDatabaseName() : database.trim();
        try {
            List<String> names = new ArrayList<>();
            for (var view : this.client.selectViewsSimple(dbName, dbName)) {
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
     * @param database 数据库
     * @param table 表
     * @return 结果字符串
     */
    @Tool(name = "h2_show_create_table", value = "Get the CREATE TABLE statement for a H2 table")
    public String showCreateTable(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "table", value = "Table name") String table) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (table == null || table.isBlank()) {
            return "Table is required.";
        }
        String dbName = database == null || database.isBlank() ? this.client.defaultDatabaseName() : database.trim();
        try {
            DBTable target = new DBTableBase(this.client.getDialect());
            target.setDbName(dbName);
            target.setSchema(dbName);
            target.setName(table);
            String result = this.client.showCreateTable(target);
            return result == null || result.isBlank() ? "Not found: " + table : result;
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取show创建视图
     *
     * @param database 数据库
     * @param view 视图
     * @return 结果字符串
     */
    @Tool(name = "h2_show_create_view", value = "Get the CREATE VIEW statement for a H2 view")
    public String showCreateView(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "view", value = "View name") String view) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (view == null || view.isBlank()) {
            return "View is required.";
        }
        String dbName = database == null || database.isBlank() ? this.client.defaultDatabaseName() : database.trim();
        try {
            DBView target = new DBViewBase(this.client.getDialect());
            target.setDbName(dbName);
            target.setSchema(dbName);
            target.setName(view);
            String result = this.client.showCreateView(target);
            return result == null || result.isBlank() ? "Not found: " + view : result;
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Indexes
     *
     * @param database 数据库
     * @param table 表
     * @return 结果字符串
     */
    @Tool(name = "h2_list_indexes", value = "List indexes for a H2 table")
    public String listIndexes(
            @P(name = "database", value = "H2 database name, usually the default database name") String database,
            @P(name = "table", value = "Table name") String table) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (table == null || table.isBlank()) {
            return "Table is required.";
        }
        String dbName = database == null || database.isBlank() ? this.client.defaultDatabaseName() : database.trim();
        try {
            List<String> indexes = new ArrayList<>();
        for (var index : this.client.selectIndexes(this.client.indexesParam(dbName, dbName, table))) {
                indexes.add(index.getName() + " | table: " + index.getTableName()
                        + " | definition: " + index.getCreateDefinition());
            }
            return LLMDBToolsUtil.formatList("index", indexes, null, 500);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取explainSQL
     *
     * @param sql SQL
     * @return 结果字符串
     */
    @Tool(name = "h2_explain_sql", value = "Explain a H2 SQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "SQL statement to explain") String sql) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (sql == null || sql.isBlank()) {
            return "SQL is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.client.explainSql(null, null, sql));
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("h2_tool.txt");
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
