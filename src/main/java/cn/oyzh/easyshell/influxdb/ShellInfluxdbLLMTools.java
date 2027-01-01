package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.llm.tool.AbstractJdbcLLMTools;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to an InfluxDB connection.
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbLLMTools extends AbstractJdbcLLMTools<ShellInfluxdbClient> {

    @Override
    public void setClient(ShellInfluxdbClient client) {
        super.setClient(client);
    }

    /**
     * influxdb_get_server_version
     */
    @Tool(name = "influxdb_get_server_version", value = "Get the InfluxDB engine version")
    public String getServerVersion() {
        return toolGetServerVersion();
    }

    /**
     * influxdb_get_current_scope
     */
    @Tool(name = "influxdb_get_current_scope",
            value = "Get the current database and scope used by the bound InfluxDB connection")
    public String getCurrentScope() {
        return this.toolCurrentScope();
    }

    /**
     * influxdb_execute_sql
     */
    @Tool(name = "influxdb_execute_sql",
            value = "Execute an InfluxQL query on the bound InfluxDB connection. InfluxDB does not support standard SQL INSERT, UPDATE, CREATE TABLE, views, indexes or triggers; use SHOW/SELECT/CREATE DATABASE/DROP MEASUREMENT/DELETE FROM/EXPLAIN InfluxQL statements.")
    public String executeSql(@P(name = "sql", value = "InfluxQL statement") String sql) {
        return toolExecuteSqlDefault(sql);
    }

    /**
     * influxdb_execute_sql_raw
     */
    @Tool(name = "influxdb_execute_sql_raw",
            value = "Execute an InfluxQL statement on the bound InfluxDB connection and return a safely serialized JSON representation of the result sets")
    public String executeSqlRaw(@P(name = "sql", value = "InfluxQL statement") String sql) {
        return toolExecuteSqlRawDefault(sql);
    }

    /**
     * influxdb_list_databases
     */
    @Tool(name = "influxdb_list_databases",
            value = "List non-system databases on the bound InfluxDB connection (the _internal database is hidden)")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListScope(filter, maxResults);
    }

    /**
     * influxdb_list_tables
     */
    @Tool(name = "influxdb_list_tables",
            value = "List measurements in an InfluxDB database (measurements correspond to tables in relational databases)")
    public String listTables(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "filter", value = "Optional case-insensitive measurement name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        return toolListTables(database, filter, maxResults);
    }

    /**
     * influxdb_describe_measurement
     */
    @Tool(name = "influxdb_describe_measurement",
            value = "Describe a measurement's columns in InfluxDB: time, tag keys and field keys with their InfluxDB types")
    public String describeMeasurement(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "measurement", value = "Measurement name") String measurement) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        Scope scope = this.scope(database);
        if (StringUtil.isBlank(measurement)) {
            return "Measurement name is required.";
        }
        try {
            this.recordScope(scope);
            List<InfluxdbColumn> columns = this.client.selectColumns(
                    new DBColumnSelectParam(scope.database(), null, measurement.trim()));
            if (columns.isEmpty()) {
                return "Measurement not found: " + measurement + " in database " + scope.database();
            }
            StringBuilder builder = new StringBuilder("columns of ").append(scope.database())
                    .append('.').append(measurement).append(':');
            for (InfluxdbColumn column : columns) {
                builder.append("\n- ").append(column.getName()).append(": ").append(column.getType());
                if (column.isTag()) {
                    builder.append(" (tag)");
                }
                if (column.isPrimaryKey()) {
                    builder.append(" (primary/time)");
                }
            }
            return builder.toString();
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * influxdb_write_line_protocol
     */
    @Tool(name = "influxdb_write_line_protocol",
            value = "Write InfluxDB line protocol points into a database. Only use this when the user explicitly asks to write or import data; measurement and tags are created implicitly by InfluxDB.")
    public String writeLineProtocol(
            @P(name = "database", value = "Optional database name; omit to use the current database") String database,
            @P(name = "lines", value = "Line protocol text, one or more lines in measurement,tag=value field=value timestamp format") String lines) {
        if (this.client == null) {
            return UNAVAILABLE;
        }
        if (StringUtil.isBlank(lines)) {
            return "Line protocol text is required.";
        }
        Scope scope = this.scope(database);
        try {
            this.recordScope(scope);
            List<String> batch = new ArrayList<>();
            for (String raw : lines.split("\\R")) {
                String line = raw.trim();
                if (StringUtil.isNotBlank(line) && !line.startsWith("#")) {
                    batch.add(line);
                }
            }
            if (batch.isEmpty()) {
                return "No line protocol points to write.";
            }
            int count = this.client.insertBatch(scope.database(), null, batch, false);
            return "Wrote " + count + " line protocol point(s) into database " + scope.database();
        } catch (Exception ex) {
            return failure(ex);
        }
    }

    /**
     * influxdb_explain_sql
     */
    @Tool(name = "influxdb_explain_sql", value = "Explain an InfluxQL statement without executing its data changes")
    public String explainSql(@P(name = "sql", value = "InfluxQL statement to explain") String sql) {
        return toolExplainSqlDefault(sql);
    }

    @Override
    protected String toolText() {
        return "influxdb_tool.txt";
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
        String dbName = trimToNull(raw);
        if (dbName == null && this.client != null) {
            dbName = this.client.currentDatabase();
        }
        return new Scope(dbName, null, null);
    }

    @Override
    protected DBQueryResults<?> execSqlWithoutScope(String sql) {
        return this.client.executeSql(null, null, sql);
    }

    @Override
    protected DBQueryResults<?> explainWithoutScope(String sql) {
        return this.client.explainSql(null, null, sql);
    }
}
