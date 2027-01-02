package cn.oyzh.easyshell.data.trino.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.trino.ShellTrinoDataSqlUtil;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.generator.view.TrinoViewCreateSqlGenerator;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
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
 * Trino 数据转储处理器。
 * <p>
 * 按表结构、记录、视图顺序输出当前数据库对象的可重放 SQL 脚本；
 * 表结构取自 SHOW CREATE TABLE 或按模型重建，记录按 Trino 字面量生成 INSERT。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTrinoDataDumpHandler extends DBDataDumpHandler {

    private final ShellTrinoClient client;

    /**
     * 构造 ShellTrinoDataDumpHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellTrinoDataDumpHandler(ShellTrinoClient client, String dbName) {
        super(DBDialect.TRINO);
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
                    if (this.tableExists(this.tableName)) {
                        this.dumpTable(this.tableName);
                    } else if (this.viewExists(this.tableName)) {
                        this.dumpView(this.tableName);
                    } else {
                        throw new IllegalArgumentException("Trino table or view does not exist: " + this.tableName);
                    }
                } else {
                    throw new IllegalArgumentException("Unsupported Trino dump type: " + this.dumpType);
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

    private boolean tableExists(String name) {
        String catalog = this.client.databaseName(this.dbName);
        String schema = this.client.schemaName(this.dbName, null);
        DBTableSelectParam param = new DBTableSelectParam(catalog, schema);
        param.setTableName(name);
        return this.client.selectTable(param) != null;
    }

    private boolean viewExists(String name) {
        String catalog = this.client.databaseName(this.dbName);
        String schema = this.client.schemaName(this.dbName, null);
        return this.client.selectView(new DBViewSelectParam(catalog, schema, name)) != null;
    }

    /**
     * 输出数据库
     *
     * @throws Exception 异常
     */
    private void dumpDatabase() throws Exception {
        String database = this.client.databaseName(this.dbName);
        String schema = this.client.schemaName(this.dbName, null);
        DBTableSelectParam tableParam = new DBTableSelectParam(database, schema);
        List<String> tableNames = new ArrayList<>();
        for (TrinoTable table : this.client.<TrinoTable>selectTables(tableParam)) {
            tableNames.add(table.getName());
        }
        List<String> views = new ArrayList<>();
        for (TrinoView view : this.client.<TrinoView>selectViews(new DBViewSelectParam(database, schema, null))) {
            views.add(view.getName());
        }
        for (String view : views) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP VIEW IF EXISTS " + ShellTrinoHelper.qualifyScope(this.dbName, view) + ";");
        }
        for (String table : tableNames) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP TABLE IF EXISTS " + ShellTrinoHelper.qualifyScope(this.dbName, table) + ";");
        }
        for (String table : ShellTrinoDataSqlUtil.sortByForeignKey(this.client, tableNames)) {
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
        String schema = this.client.schemaName(this.dbName, null);
        DBTableSelectParam tableParam = new DBTableSelectParam(database, schema);
        tableParam.setTableName(tableName);
        tableParam.setFull(true);
        TrinoTable table = this.client.selectTable(tableParam);
        if (table == null) {
            throw new IllegalArgumentException("Trino table does not exist: " + tableName);
        }
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        this.fileWriter.writeLine("DROP TABLE IF EXISTS " + ShellTrinoHelper.qualifyScope(this.dbName, tableName) + ";");
        String ddl = TrinoDdlUtil.qualifyShowCreateTable(this.client.showCreateTable(table), database, schema, tableName);
        this.fileWriter.writeLine(ddl);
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
        String schema = this.client.schemaName(this.dbName, null);
        TrinoView view = this.client.selectView(new DBViewSelectParam(database, schema, viewName));
        if (view == null) {
            return;
        }
        String definition = view.getDefinition();
        if (StringUtil.isBlank(definition)) {
            definition = TrinoDdlUtil.extractViewQuery(this.client.showCreateView(view));
        }
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Trino view definition is empty: " + viewName);
        }
        String sql = TrinoViewCreateSqlGenerator.createView(database, schema, view.getName(), definition);
        this.fileWriter.writeLine("DROP VIEW IF EXISTS " + ShellTrinoHelper.qualifyScope(this.dbName, viewName) + ";");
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
        String schema = this.client.schemaName(this.dbName, null);
        List<TrinoColumn> columns = this.client.selectColumns(new DBColumnSelectParam(database, schema, tableName));
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records = ShellTrinoDataSqlUtil.selectRecordValues(
                    this.client, this.dbName, tableName, columns, offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                this.checkInterrupt();
                for (String sql : ShellTrinoDataSqlUtil.toInsertSql(this.dbName, tableName, columns, List.of(record))) {
                    this.fileWriter.writeLine(sql);
                }
                this.processedIncr();
            }
            offset += records.size();
            if (records.size() < this.queryLimit) {
                break;
            }
        }
    }

    @Override
    protected void writeHeader() throws IOException {
        this.fileWriter.writeLine("-- Trino dump");
    }

    @Override
    protected void writeTail() throws IOException {
        this.fileWriter.writeLine("-- Dump finished");
    }
}
