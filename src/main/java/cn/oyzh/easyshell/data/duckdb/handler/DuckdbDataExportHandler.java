package cn.oyzh.easyshell.data.duckdb.handler;

import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecord;
import cn.oyzh.easyshell.duckdb.object.DuckdbRecordPrimaryKey;
import cn.oyzh.easyshell.data.duckdb.dto.DuckdbDataExportTable;
import cn.oyzh.easyshell.data.duckdb.file.DuckdbDataFileWriter;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;
import cn.oyzh.fx.db.param.DBRecordSelectParam;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Duckdb 数据导出处理器。
 * <p>
 * 查询导出直接写出查询结果记录；表/视图导出按分页从 Duckdb 读取记录写出。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbDataExportHandler extends DBDataExportHandler {

    private final ShellDuckdbClient client;

    private final DBDataExportConfig config;

    private List<DuckdbDataExportTable> tables;

    private final String schema;

    /**
     * 构造 DuckdbDataExportHandler 实例
     *
     * @param client 客户端
     * @param dbName 模式作用域（为空时使用 main）
     */
    public DuckdbDataExportHandler(ShellDuckdbClient client, String dbName) {
        super(DBDialect.DUCKDB);
        this.dbName = dbName;
        this.schema = cn.oyzh.common.util.StringUtil.isBlank(dbName) ? "main" : dbName;
        this.client = client;
        this.config = new DBDataExportConfig();
        this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        if (this.tables != null) {
            for (DuckdbDataExportTable table : this.tables) {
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
     * 执行表导出处理
     *
     * @param table 表
     * @throws Exception 异常
     */
    private void exportTable(DuckdbDataExportTable table) throws Exception {
        List<DuckdbColumn> columns = table.selectedColumns();
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Export table has no selected columns: " + table.getName());
        }
        this.config.rootNodeName(table.getName());
        this.config.itemNodeName("record");
        this.config.sheetName(table.getName());
        try (DuckdbDataFileWriter writer = new DuckdbDataFileWriter(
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
                    List<DuckdbRecord> records = this.selectRecords(table.getName(), columns, offset);
                    if (records.isEmpty()) {
                        break;
                    }
                    for (DuckdbRecord record : records) {
                        try {
                            writer.writeRecord(record.getValues());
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
     * 分页读取表记录
     *
     * @param tableName 表或视图名称
     * @param columns   字段列表
     * @param offset    起始位置
     * @return 记录列表
     */
    private List<DuckdbRecord> selectRecords(String tableName, List<DuckdbColumn> columns, long offset) {
        DBRecordSelectParam<DuckdbColumn, DuckdbRecordPrimaryKey> param =
                new DBRecordSelectParam<>(null, this.schema, tableName);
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
    public void setTables(List<DuckdbDataExportTable> tables) {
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
    public ShellDuckdbClient getClient() {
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
