package cn.oyzh.easyshell.data.hive.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.hive.ShellHiveDataSqlUtil;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.hive.generator.HiveDdlUtil;
import cn.oyzh.easyshell.hive.generator.view.HiveViewCreateSqlGenerator;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Hive 数据转储处理器。
 * <p>
 * 按表结构、记录、视图顺序输出当前数据库对象的可重放 SQL 脚本；
 * 表结构取自 SHOW CREATE TABLE 或按模型重建，记录按 Hive 字面量与分区规则生成 INSERT。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveDataDumpHandler extends DBDataDumpHandler {

    private final ShellHiveClient client;

    /**
     * 构造 ShellHiveDataDumpHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellHiveDataDumpHandler(ShellHiveClient client, String dbName) {
        super(DBDialect.HIVE);
        this.dbName = client.databaseName(dbName);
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
                    throw new IllegalArgumentException("Unsupported Hive dump type: " + this.dumpType);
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
     * 输出数据库
     *
     * @throws Exception 异常
     */
    private void dumpDatabase() throws Exception {
        String database = this.client.databaseName(this.dbName);
        DBTableSelectParam tableParam = new DBTableSelectParam(database, null);
        List<String> tableNames = new ArrayList<>();
        for (HiveTable table : this.client.<HiveTable>selectTables(tableParam)) {
            tableNames.add(table.getName());
        }
        List<String> views = new ArrayList<>();
        for (HiveView view : this.client.<HiveView>selectViews(new DBViewSelectParam(database, null, null))) {
            views.add(view.getName());
        }
        for (String view : views) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP VIEW IF EXISTS " + ShellHiveHelper.qualify(database, view) + ";");
        }
        for (String table : tableNames) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP TABLE IF EXISTS " + ShellHiveHelper.qualify(database, table) + ";");
        }
        for (String table : ShellHiveDataSqlUtil.sortByForeignKey(this.client, tableNames)) {
            this.checkInterrupt();
            try {
                this.dumpTable(table);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (String viewName : views) {
            this.checkInterrupt();
            try {
                this.dumpView(viewName);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 输出表
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpTable(String tableName) throws Exception {
        String database = this.client.databaseName(this.dbName);
        DBTableSelectParam tableParam = new DBTableSelectParam(database, null);
        tableParam.setTableName(tableName);
        tableParam.setFull(true);
        HiveTable table = this.client.selectTable(tableParam);
        if (table == null) {
            throw new IllegalArgumentException("Hive table does not exist: " + tableName);
        }
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        this.fileWriter.writeLine("DROP TABLE IF EXISTS " + ShellHiveHelper.qualify(database, tableName) + ";");
        this.fileWriter.writeLine(this.client.showCreateTable(table));
        this.processedIncr();
        if (this.isDumpRecord()) {
            this.dumpRecords(tableName);
        }
    }

    /**
     * 输出视图
     *
     * @param viewName 视图名称
     * @throws Exception 异常
     */
    private void dumpView(String viewName) throws Exception {
        String database = this.client.databaseName(this.dbName);
        HiveView view = this.client.selectView(new DBViewSelectParam(database, null, viewName));
        if (view == null) {
            return;
        }
        String sql = this.client.showCreateView(view);
        if (StringUtil.isBlank(sql)) {
            if (StringUtil.isBlank(view.getDefinition())) {
                return;
            }
            sql = HiveViewCreateSqlGenerator.createView(database, view.getName(), view.getDefinition());
        }
        this.fileWriter.writeLine(sql);
        this.processedIncr();
    }

    /**
     * 输出记录
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        String database = this.client.databaseName(this.dbName);
        List<HiveColumn> columns = this.client.selectColumns(new DBColumnSelectParam(database, null, tableName));
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records = ShellHiveDataSqlUtil.selectRecordValues(
                    this.client, database, tableName, columns, offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                this.checkInterrupt();
                for (String sql : ShellHiveDataSqlUtil.toInsertSql(database, tableName, columns, List.of(record))) {
                    boolean setStatement = sql.toUpperCase().startsWith("SET ");
                    if (!setStatement || !this.isSetWritten()) {
                        this.fileWriter.writeLine(sql);
                    }
                    if (setStatement) {
                        this.markSetWritten();
                    }
                }
                this.processedIncr();
            }
            offset += records.size();
            if (records.size() < this.queryLimit) {
                break;
            }
        }
    }

    private boolean setWritten;

    private boolean isSetWritten() {
        return this.setWritten;
    }

    private void markSetWritten() {
        this.setWritten = true;
    }

    @Override
    protected void writeHeader() throws IOException {
        this.fileWriter.writeLine("-- Hive dump");
    }

    @Override
    protected void writeTail() throws IOException {
        this.fileWriter.writeLine("-- Dump finished");
    }
}
