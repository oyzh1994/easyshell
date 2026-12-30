package cn.oyzh.easyshell.data.hsqldb.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.ShellDBDataExportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTypeFileWriter;
import cn.oyzh.easyshell.data.hsqldb.file.ShellHsqldbDataFormatter;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Hsqldb 数据导出处理器。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class ShellHsqldbDataExportHandler extends ShellDBDataExportHandler {

    private final ShellHsqldbClient client;

    private List<ShellDBDataExportTable> tables;

    /**
     * 构造 ShellHsqldbDataExportHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellHsqldbDataExportHandler(ShellHsqldbClient client, String dbName) {
        super(DBDialect.HSQLDB);
        this.dbName = dbName;
        this.client = client;
        this.schema = client.schemaName(dbName);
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
        // 表名可能来自用户输入，归一化为数据库中的实际名称，保证生成的 INSERT 语句可用
        String objectName = this.client.canonicalObjectName(this.schema, table.getName());
        List<HsqldbColumn> columnList = new ArrayList<>();
        for (DBColumn column : table.selectedColumns()) {
            HsqldbColumn hsqldbColumn = column instanceof HsqldbColumn item ? item : new HsqldbColumn();
            if (!(column instanceof HsqldbColumn)) {
                hsqldbColumn.copyColumn(column);
            }
            hsqldbColumn.setTableName(objectName);
            columnList.add(hsqldbColumn);
        }
        if (columnList.isEmpty()) {
            throw new IllegalArgumentException("Export table has no selected columns: " + objectName);
        }
        this.config.rootNodeName(objectName);
        this.config.itemNodeName("record");
        this.config.sheetName(objectName);
        DBColumns<HsqldbColumn> columns = new DBColumns<>(columnList);
        ShellDBTypeFileWriter writer = this.initWriter(table.getFilePath(), columns, new ShellHsqldbDataFormatter());
        if (writer == null) {
            throw new IllegalArgumentException("Unsupported Hsqldb export type: " + this.fileType);
        }
        try (writer) {
            if (writer instanceof ShellDBSqlTypeFileWriter sqlWriter) {
                sqlWriter.setTable(objectName);
            }
            writer.writeHeader();
            if (table.getRecords() != null) {
                List<HsqldbRecord> records = table.getRecordList();
                for (HsqldbRecord record : records) {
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
                            this.client.selectRecords(null, this.schema, objectName, columnList, offset, this.queryLimit);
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
        this.message("Exported " + objectName + " -> " + table.getFilePath());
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
    public ShellHsqldbClient getClient() {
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