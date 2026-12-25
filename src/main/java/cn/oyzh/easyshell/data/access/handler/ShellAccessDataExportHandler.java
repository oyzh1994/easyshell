package cn.oyzh.easyshell.data.access.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.access.object.AccessRecordPrimaryKey;
import cn.oyzh.easyshell.data.access.file.ShellAccessDataFormatter;
import cn.oyzh.easyshell.data.db.ShellDBDataExportHandler;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTypeFileWriter;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.param.DBRecordSelectParam;

import java.util.ArrayList;
import java.util.List;

/**
 * Access 数据导出处理器。
 * <p>
 * 查询导出直接写出查询结果记录；表/视图导出按分页从 Access 读取记录写出。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessDataExportHandler extends ShellDBDataExportHandler {

    private final ShellAccessClient client;

    private List<ShellDBDataExportTable> tables;

    /**
     * 构造 ShellAccessDataExportHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称（Access 忽略）
     */
    public ShellAccessDataExportHandler(ShellAccessClient client, String dbName) {
        super(DBDialect.ACCESS);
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
     * 执行表导出处理
     *
     * @param table 表
     * @throws Exception 异常
     */
    private void exportTable(ShellDBDataExportTable table) throws Exception {
        String tableName = table.getName();
        List<AccessColumn> columnList = new ArrayList<>();
        for (DBColumn column : table.selectedColumns()) {
            AccessColumn accessColumn = column instanceof AccessColumn item ? item : new AccessColumn();
            if (!(column instanceof AccessColumn)) {
                accessColumn.copyColumn(column);
            }
            accessColumn.setTableName(tableName);
            columnList.add(accessColumn);
        }
        if (columnList.isEmpty()) {
            throw new IllegalArgumentException("Export table has no selected columns: " + tableName);
        }
        this.config.rootNodeName(tableName);
        this.config.itemNodeName("record");
        this.config.sheetName(tableName);
        DBColumns<AccessColumn> columns = new DBColumns<>(columnList);
        ShellDBTypeFileWriter writer = this.initWriter(table.getFilePath(), columns,
                new ShellAccessDataFormatter().config(this.config));
        if (writer == null) {
            throw new IllegalArgumentException("Unsupported Access export type: " + this.fileType);
        }
        try (writer) {
            if (writer instanceof ShellDBSqlTypeFileWriter sqlWriter) {
                sqlWriter.setTable(tableName);
            }
            writer.writeHeader();
            if (table.getRecords() != null) {
                List<AccessRecord> records = table.getRecordList();
                for (AccessRecord record : records) {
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
                    List<AccessRecord> records = this.selectRecords(tableName, columnList, offset);
                    if (records.isEmpty()) {
                        break;
                    }
                    for (AccessRecord record : records) {
                        try {
                            writer.writeRecord(record.getValues());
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
     * 分页读取表记录
     *
     * @param tableName 表或视图名称
     * @param columns   字段列表
     * @param offset    起始位置
     * @return 记录列表
     */
    private List<AccessRecord> selectRecords(String tableName, List<AccessColumn> columns, long offset) {
        DBRecordSelectParam<AccessColumn, AccessRecordPrimaryKey> param =
                new DBRecordSelectParam<>(null, null, tableName);
        param.setColumns(new ArrayList<>(columns));
        param.setStart(offset);
        param.setLimit((long) this.queryLimit);
        param.setReadonly(true);
        return this.client.selectRecords(param);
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
    public ShellAccessClient getClient() {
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