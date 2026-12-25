package cn.oyzh.easyshell.data.sqlite.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.ShellDBDataExportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTypeFileWriter;
import cn.oyzh.easyshell.data.sqlite.file.ShellSqliteDataFormatter;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * SQLite 数据导出处理器。
 *
 * @since 2026-11-03
 */
public class ShellSqliteDataExportHandler extends ShellDBDataExportHandler {

    private final ShellSqliteClient client;

    private List<ShellDBDataExportTable> tables;

    /**
     * 构造 ShellSqliteDataExportHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellSqliteDataExportHandler(ShellSqliteClient client, String dbName) {
        super(DBDialect.SQLITE);
        this.dbName = dbName;
        this.client = client;
        this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        if (CollectionUtil.isNotEmpty(this.tables)) {
            for (ShellDBDataExportTable table : this.tables) {
                this.checkInterrupt();
                try {
                    this.exportTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleFailure(ex, this.config.isContinueWithError());
                }
            }
        }
        this.message("Export Finished");
    }

    /**
     * 执行export表处理
     *
     * @param table 表
     * @throws Exception 异常
     */
    private void exportTable(ShellDBDataExportTable table) throws Exception {
        String tableName = table.getName();
        List<SQLiteColumn> columnList = new ArrayList<>();
        for (DBColumn column : table.selectedColumns()) {
            SQLiteColumn sqliteColumn = column instanceof SQLiteColumn item ? item : new SQLiteColumn();
            if (!(column instanceof SQLiteColumn)) {
                sqliteColumn.copyColumn(column);
            }
            sqliteColumn.setTableName(tableName);
            columnList.add(sqliteColumn);
        }
        if (columnList.isEmpty()) {
            throw new IllegalArgumentException("Export table has no selected columns: " + tableName);
        }
        this.config.rootNodeName(tableName);
        this.config.itemNodeName("record");
        this.config.sheetName(tableName);
        DBColumns<SQLiteColumn> columns = new DBColumns<>(columnList);
        ShellDBTypeFileWriter writer = this.initWriter(table.getFilePath(), columns, new ShellSqliteDataFormatter());
        if (writer == null) {
            throw new IllegalArgumentException("Unsupported SQLite export type: " + this.fileType);
        }
        try (writer) {
            if (writer instanceof ShellDBSqlTypeFileWriter sqlWriter) {
                sqlWriter.setTable(tableName);
            }
            writer.writeHeader();
            if (table.getRecords() != null) {
                List<SQLiteRecord> records = (List<SQLiteRecord>) (List<?>) table.getRecordList();
                for (SQLiteRecord record : records) {
                    this.checkInterrupt();
                    try {
                        writer.writeRecord(record.getValues());
                        this.processedIncr();
                    } catch (Exception ex) {
                        this.handleFailure(ex, this.config.isContinueWithError());
                    }
                }
            } else {
                long offset = 0;
                while (true) {
                    this.checkInterrupt();
                    List<Map<String, Object>> records =
                            this.client.selectRecords(this.dbName, null, tableName, columnList, offset, this.queryLimit);
                    if (records.isEmpty()) {
                        break;
                    }
                    for (Map<String, Object> record : records) {
                        try {
                            writer.writeRecord(record);
                            this.processedIncr();
                        } catch (Exception ex) {
                            this.handleFailure(ex, this.config.isContinueWithError());
                        }
                    }
                    offset += records.size();
                    if (records.size() < this.queryLimit) {
                        break;
                    }
                }
            }
            writer.writeTrial();
            if (writer instanceof ShellDBSqlTypeFileWriter sqlWriter) {
                sqlWriter.setTable(null);
            }
        }
        this.message("Exported " + tableName + " -> " + table.getFilePath());
    }

    /**
     * 设置Tables
     *
     * @param tables 参数
     */
    public void setTables(List<ShellDBDataExportTable> tables) {
        this.tables = tables;
    }

    /**
     * 获取配置
     *
     * @return 获取到的配置
     */
    public DBDataExportConfig getConfig() {
        return this.config;
    }

    /**
     * 获取客户端
     *
     * @return 获取到的客户端
     */
    public ShellSqliteClient getClient() {
        return this.client;
    }

    /**
     * 执行日期格式处理
     *
     * @param value 值
     */
    public void dateFormat(String value) {
        if (StringUtil.isBlank(value)) {
            this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
        } else {
            this.config.setDateFormat(value);
        }
    }

    /**
     * 执行includeTitle处理
     *
     * @param value 值
     */
    public void includeTitle(boolean value) {
        this.config.setIncludeTitle(value);
    }

    /**
     * 将字段转换为Attr
     *
     * @param value 值
     */
    public void fieldToAttr(boolean value) {
        this.config.setFieldToAttr(value);
    }

    /**
     * 执行early版本处理
     *
     * @param value 值
     */
    public void earlyVersion(boolean value) {
        this.config.setEarlyVersion(value);
    }

    /**
     * 执行字段分隔符处理
     *
     * @param value 值
     */
    public void fieldSeparator(String value) {
        this.config.setFieldSeparator(value);
    }

    /**
     * 执行记录分隔符处理
     *
     * @param value 值
     */
    public void recordSeparator(String value) {
        this.config.setRecordSeparator(value);
    }

    /**
     * 执行txtIdentifier处理
     *
     * @param value 值
     */
    public void txtIdentifier(String value) {
        this.config.setTxtIdentifier(value);
    }

    /**
     * 执行字符集处理
     *
     * @param value 值
     */
    public void charset(String value) {
        this.config.setCharset(value);
    }

    /**
     * 执行错误继续处理
     *
     * @param value 值
     */
    public void continueWithError(boolean value) {
        this.config.setContinueWithError(value);
    }
}