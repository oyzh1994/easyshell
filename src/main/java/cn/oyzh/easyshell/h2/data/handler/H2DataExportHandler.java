package cn.oyzh.easyshell.h2.data.handler;

import cn.oyzh.easyshell.h2.data.dto.H2DataExportTable;
import cn.oyzh.easyshell.h2.data.file.H2DataFileWriter;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * H2 数据导出处理器。
 *
 * @since 2026-11-03
 */
public class H2DataExportHandler extends DBDataExportHandler {

    private final ShellH2Client client;

    private final DBDataExportConfig config;

    private List<H2DataExportTable> tables;

    /**
     * 构造H2DataExportHandler实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public H2DataExportHandler(ShellH2Client client, String dbName) {
        super(DBDialect.H2);
        this.dbName = dbName;
        this.client = client;
        this.schema = client.schemaName(dbName);
        this.config = new DBDataExportConfig();
        this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        if (this.tables != null) {
            for (H2DataExportTable table : this.tables) {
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
    private void exportTable(H2DataExportTable table) throws Exception {
        // 表名可能来自用户输入，归一化为数据库中的实际名称，保证生成的 INSERT 语句可用
        String objectName = this.client.canonicalObjectName(this.schema, table.getName());
        List<H2Column> columns = table.selectedColumns();
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Export table has no selected columns: " + objectName);
        }
        this.config.rootNodeName(objectName);
        this.config.itemNodeName("record");
        this.config.sheetName(objectName);
        try (H2DataFileWriter writer = new H2DataFileWriter(
                table.getFilePath(), this.fileType, objectName, this.config, columns)) {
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
                            this.client.selectRecords(
                                    null, this.schema, objectName, columns, offset, this.queryLimit);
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
        this.message("Exported " + objectName + " -> " + table.getFilePath());
    }

    /**
     * 设置Tables
     *
     * @param tables 参数
     */
    public void setTables(List<H2DataExportTable> tables) {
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
    public ShellH2Client getClient() {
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
