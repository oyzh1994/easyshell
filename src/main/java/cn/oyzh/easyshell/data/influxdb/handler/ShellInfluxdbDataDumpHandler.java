package cn.oyzh.easyshell.data.influxdb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.influxdb.ShellInfluxdbDataSqlUtil;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * InfluxDB 数据转储处理器。
 * <p>
 * 逐个 measurement 输出先删后写的语句与行协议数据，转储文件可直接通过“运行 SQL 文件”恢复。
 * InfluxDB 的关系库表结构由数据点隐式决定，因此不输出建表 DDL 与索引/视图定义。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbDataDumpHandler extends DBDataDumpHandler {

    private final ShellInfluxdbClient client;

    /**
     * 构造 ShellInfluxdbDataDumpHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellInfluxdbDataDumpHandler(ShellInfluxdbClient client, String dbName) {
        super(DBDialect.INFLUXDB);
        this.dbName = dbName;
        this.client = client;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Dump Starting");
        try {
            this.writeHeader();
            try {
                if (this.dumpType == 1) {
                    this.dumpDatabase();
                } else if (this.dumpType == 2) {
                    this.dumpTable(this.tableName);
                } else {
                    throw new IllegalArgumentException("Unsupported InfluxDB dump type: " + this.dumpType);
                }
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        } finally {
            try {
                this.writeTail();
            } finally {
                this.fileWriter.close();
                this.message("Dump Finished");
                this.message("Dump File To -> " + this.dumpFile.getPath());
            }
        }
    }

    /**
     * 获取实际数据库名称
     *
     * @return 数据库名称
     */
    private String database() {
        return this.client.databaseName(this.dbName);
    }

    /**
     * 输出数据库
     *
     * @throws Exception 异常
     */
    private void dumpDatabase() throws Exception {
        List<String> tableNames = new ArrayList<>();
        for (InfluxdbTable table : this.client.<InfluxdbTable>selectTables(
                this.client.tableParam(this.dbName, null, null, false))) {
            tableNames.add(table.getName());
        }
        for (String tableName : tableNames) {
            this.checkInterrupt();
            try {
                this.dumpTable(tableName);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 输出 measurement
     *
     * @param tableName measurement 名称
     * @throws Exception 异常
     */
    private void dumpTable(String tableName) throws Exception {
        InfluxdbTable table = this.client.selectTable(this.client.tableParam(this.dbName, null, tableName, false));
        if (table == null) {
            throw new IllegalArgumentException("InfluxDB table does not exist: " + tableName);
        }
        this.fileWriter.writeLine("-- Measurement: " + tableName);
        this.fileWriter.writeLine("DROP MEASUREMENT " + ShellInfluxdbHelper.quote(tableName) + ";");
        this.processedIncr();
        if (this.isDumpRecord()) {
            this.dumpRecords(tableName);
        }
    }

    /**
     * 输出记录（行协议）
     *
     * @param tableName measurement 名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        List<InfluxdbColumn> columns = this.client.selectColumns(
                new DBColumnSelectParam(this.dbName, null, tableName));
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records = ShellInfluxdbDataSqlUtil.selectRecordValues(
                    this.client, this.dbName, tableName, columns, offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                String line = ShellInfluxdbDataSqlUtil.toInsertSql(tableName, columns, record);
                if (StringUtil.isNotBlank(line)) {
                    this.fileWriter.writeLine(line);
                    this.processedIncr();
                }
            }
            offset += records.size();
            if (records.size() < this.queryLimit) {
                break;
            }
        }
    }

    @Override
    protected void writeHeader() throws IOException {
        this.fileWriter.writeLine("-- InfluxDB dump: " + this.database());
    }

    @Override
    protected void writeTail() throws IOException {
        this.fileWriter.writeLine("-- Dump finished");
    }
}
