package cn.oyzh.easyshell.sqlite.data.handler;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.sqlite.data.dto.SQLiteDataExportTable;
import cn.oyzh.easyshell.sqlite.data.file.SQLiteDataFileWriter;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * SQLite 数据导出处理器。
 *
 * @since 2026-11-03
 */
public class SQLiteDataExportHandler extends DBDataExportHandler {

    private final ShellSqliteClient client;

    private final DBDataExportConfig config;

    private List<SQLiteDataExportTable> tables;

    /**
     * 构造SQLiteDataExportHandler实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public SQLiteDataExportHandler(ShellSqliteClient client, String dbName) {
        super(DBDialect.SQLITE);
        this.dbName = dbName;
        this.client = client;
        this.config = new DBDataExportConfig();
        this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        if (this.tables != null) {
            for (SQLiteDataExportTable table : this.tables) {
                this.checkInterrupt();
                try {
                    this.exportTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleFailure(ex, this.isContinueWithErrors());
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
    private void exportTable(SQLiteDataExportTable table) throws Exception {
        List<SQLiteColumn> columns = table.selectedColumns();
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Export table has no selected columns: " + table.getName());
        }
        this.config.rootNodeName(table.getName());
        this.config.itemNodeName("record");
        this.config.sheetName(table.getName());
        try (SQLiteDataFileWriter writer = new SQLiteDataFileWriter(
                table.getFilePath(), this.fileType, table.getName(), this.config, columns)) {
            writer.writeHeader();
            if (table.getRecords() != null) {
                for (Map<String, Object> record : table.getRecords()) {
                    this.checkInterrupt();
                    try {
                        writer.writeRecord(record);
                        this.processedIncr();
                    } catch (Exception ex) {
                        this.handleFailure(ex, this.isContinueWithErrors());
                    }
                }
            } else {
                long offset = 0;
                while (true) {
                    this.checkInterrupt();
                    List<Map<String, Object>> records =
                            this.client.selectRecords(this.dbName, null, table.getName(), columns, offset, this.queryLimit);
                    if (records.isEmpty()) {
                        break;
                    }
                    for (Map<String, Object> record : records) {
                        try {
                            writer.writeRecord(record);
                            this.processedIncr();
                        } catch (Exception ex) {
                            this.handleFailure(ex, this.isContinueWithErrors());
                        }
                    }
                    offset += records.size();
                    if (records.size() < this.queryLimit) {
                        break;
                    }
                }
            }
            writer.writeTrial();
        }
        this.message("Exported " + table.getName() + " -> " + table.getFilePath());
    }

    /**
     * 设置Tables
     *
     * @param tables 参数
     */
    public void setTables(List<SQLiteDataExportTable> tables) {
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
        this.config.setDateFormat(value);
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
}
