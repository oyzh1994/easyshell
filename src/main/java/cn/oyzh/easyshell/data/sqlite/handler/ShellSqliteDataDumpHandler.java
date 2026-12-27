package cn.oyzh.easyshell.data.sqlite.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.generator.record.SQLiteRecordSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;

import java.util.List;
import java.util.Map;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

/**
 * SQLite 数据转储处理器。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class ShellSqliteDataDumpHandler extends DBDataDumpHandler {

    private final ShellSqliteClient client;

    /**
     * 构造SQLiteDataDumpHandler实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellSqliteDataDumpHandler(ShellSqliteClient client, String dbName) {
        super(DBDialect.SQLITE);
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
                    throw new IllegalArgumentException("Unsupported SQLite dump type: " + this.dumpType);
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
        for (SQLiteTable table : this.client.<SQLiteTable>selectTables(this.dbName, null)) {
            this.checkInterrupt();
            try {
                this.dumpTable(table.getName(), false);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (SQLiteIndex index : this.client.selectIndexes(this.client.indexesParam(this.dbName, null, null))) {
            if (StringUtil.isBlank(index.getDefinition())) {
                continue;
            }
            this.checkInterrupt();
            try {
                this.fileWriter.writeLine(index.getDefinition() + ";");
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (SQLiteView view : this.client.<SQLiteView>selectViewsSimple(this.dbName, null)) {
            this.checkInterrupt();
            try {
                String definition = this.client.showCreate(this.dbName, view.getName());
                if (StringUtil.isBlank(definition)) {
                    continue;
                }
                this.fileWriter.writeLine(definition + ";");
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (SQLiteTrigger trigger : this.client.<SQLiteTrigger>selectTriggers(DBTriggerSelectParam.of(this.dbName, null, null))) {
            if (StringUtil.isBlank(trigger.getCreateDefinition())) {
                continue;
            }
            this.checkInterrupt();
            try {
                this.fileWriter.writeLine(trigger.getCreateDefinition() + ";");
                this.processedIncr();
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
        this.dumpTable(tableName, true);
    }

    /**
     * 输出表
     *
     * @param tableName 表名称
     * @param writeDependencies 写入Dependencies
     * @throws Exception 异常
     */
    private void dumpTable(String tableName, boolean writeDependencies) throws Exception {
        SQLiteTable table = this.client.selectTable(this.client.tableParam(this.dbName, null, tableName));
        if (table == null) {
            throw new IllegalArgumentException("SQLite table does not exist: " + tableName);
        }
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        this.fileWriter.writeLine(table.getDefinition() + ";");
        this.processedIncr();
        if (this.isDumpRecord()) {
            this.dumpRecords(tableName);
        }
        if (writeDependencies) {
            this.dumpTableIndexes(tableName);
            this.dumpTableTriggers(tableName);
        }
    }

    /**
     * 转储指定表的索引
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpTableIndexes(String tableName) throws Exception {
        for (SQLiteIndex index : this.client.selectIndexes(this.client.indexesParam(this.dbName, null, tableName))) {
            if (StringUtil.isBlank(index.getDefinition())) {
                continue;
            }
            this.checkInterrupt();
            this.fileWriter.writeLine(index.getDefinition() + ";");
            this.processedIncr();
        }
    }

    /**
     * 转储指定表的触发器
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpTableTriggers(String tableName) throws Exception {
        for (SQLiteTrigger trigger : this.client.<SQLiteTrigger>selectTriggers(DBTriggerSelectParam.of(this.dbName, null, tableName))) {
            if (StringUtil.isBlank(trigger.getCreateDefinition())) {
                continue;
            }
            this.checkInterrupt();
            this.fileWriter.writeLine(trigger.getCreateDefinition() + ";");
            this.processedIncr();
        }
    }

    /**
     * 输出Records
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        List<SQLiteColumn> columns = this.client.selectColumns(new DBColumnSelectParam(this.dbName, null, tableName)).stream()
                .filter(column -> !column.isGenerated())
                .toList();
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records =
                    this.client.selectRecords(this.dbName, null, tableName, columns, offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                this.fileWriter.writeLine(SQLiteRecordSqlGenerator.insert(tableName,
                        columns.stream().map(SQLiteColumn::getName).toList(), record));
                this.processedIncr();
            }
            offset += records.size();
            if (records.size() < this.queryLimit) {
                break;
            }
        }
    }

    @Override
    protected void writeHeader() throws java.io.IOException {
        this.fileWriter.writeLine("PRAGMA foreign_keys=OFF;");
        this.fileWriter.writeLine("BEGIN;");
        this.fileWriter.writeLine("PRAGMA defer_foreign_keys=ON;");
    }

    @Override
    protected void writeTail() throws java.io.IOException {
        this.fileWriter.writeLine("COMMIT;");
        this.fileWriter.writeLine("PRAGMA foreign_keys=ON;");
    }
}
