package cn.oyzh.easyshell.data.trino.handler;

import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.data.trino.ShellTrinoDataSqlUtil;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.file.ShellDataJsonTypeFileReader;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataCsvTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataExcelTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTxtTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataXmlTypeFileReader;
import cn.oyzh.fx.db.data.handler.DBDataImportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * Trino 数据导入处理器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTrinoDataImportHandler extends DBDataImportHandler<String> {

    private final ShellTrinoClient client;

    private final DBDataImportConfig config;

    private List<ShellDataImportFile> files;

    /**
     * 构造 ShellTrinoDataImportHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称（Trino 忽略）
     */
    public ShellTrinoDataImportHandler(ShellTrinoClient client, String dbName) {
        super(DBDialect.TRINO);
        this.dbName = dbName;
        this.client = client;
        this.config = new DBDataImportConfig();
        this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Import Starting");
        if (this.files != null) {
            for (ShellDataImportFile file : this.files) {
                this.checkInterrupt();
                try {
                    this.importFile(file);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleFailure(ex, this.isContinueWithErrors());
                }
            }
        }
        this.doBatchInsert();
        this.message("Import Finished");
    }

    /**
     * 执行导入文件处理
     *
     * @param file 文件
     * @throws Exception 异常
     */
    private void importFile(ShellDataImportFile file) throws Exception {
        String tableName = file.getTargetTableName();
        String catalog = this.client.databaseName(this.dbName);
        String schema = this.client.schemaName(this.dbName, null);
        List<TrinoColumn> columns = this.client.selectColumns(new DBColumnSelectParam(catalog, schema, tableName));
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Trino target table has no columns: " + tableName);
        }
        if (this.config.isCopyMode()) {
            TrinoTable targetTable = new TrinoTable(tableName);
            targetTable.setDbName(catalog);
            targetTable.setSchema(schema);
            this.client.truncateTable(targetTable);
        }
        try (DBDataTypeFileReader reader = this.initReader(new File(file.getFilePath()))) {
            if (reader == null) {
                throw new IllegalArgumentException("Unsupported Trino import type: " + this.fileType);
            }
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = reader.readRecords(this.readLimit);
                if (records.isEmpty()) {
                    break;
                }
                this.addInsert(ShellTrinoDataSqlUtil.toInsertSql(this.dbName, tableName, columns, records));
            }
        }
    }

    /**
     * 初始化读取器
     *
     * @param file 文件
     * @return 处理结果
     * @throws Exception 异常
     */
    private DBDataTypeFileReader initReader(File file) throws Exception {
        if (this.isCsvType()) {
            return new DBDataCsvTypeFileReader(file, this.config);
        }
        if (this.isJsonType()) {
            return new ShellDataJsonTypeFileReader(file, this.config);
        }
        if (this.isXmlType()) {
            return new DBDataXmlTypeFileReader(file, this.config);
        }
        if (this.isExcelType() || "xls".equalsIgnoreCase(this.fileType) || "xlsx".equalsIgnoreCase(this.fileType)) {
            return new DBDataExcelTypeFileReader(file, this.config);
        }
        if (this.isTxtType()) {
            return new DBDataTxtTypeFileReader(file, this.config);
        }
        return null;
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        if (this.isContinueWithErrors()) {
            for (String sql : list) {
                try {
                    String catalog = this.client.databaseName(this.dbName);
                    String schema = this.client.schemaName(this.dbName, null);
                    int count = this.client.insertBatch(catalog, schema, List.of(sql), false);
                    this.processedIncr(count);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            String catalog = this.client.databaseName(this.dbName);
            String schema = this.client.schemaName(this.dbName, null);
            int count = this.client.insertBatch(catalog, schema, list, false);
            this.processedIncr(count);
        }
    }

    @Override
    public boolean enableParallel() {
        return false;
    }

    /**
     * 设置Files
     *
     * @param files 参数
     */
    public void setFiles(List<ShellDataImportFile> files) {
        this.files = files;
    }

    /**
     * 获取配置
     *
     * @return 获取到的配置
     */
    public DBDataImportConfig getConfig() {
        return this.config;
    }

    /**
     * 执行import模式处理
     *
     * @param value 值
     */
    public void importMode(String value) {
        this.config.setImportMode(value);
    }

    /**
     * 执行列索引处理
     *
     * @param value 值
     */
    public void columnIndex(int value) {
        this.config.setColumnIndex(value);
    }

    /**
     * 执行数据行Starts处理
     *
     * @param value 值
     */
    public void dataRowStarts(int value) {
        this.config.setDataRowStarts(value);
    }

    /**
     * 执行记录Label处理
     *
     * @param value 值
     */
    public void recordLabel(String value) {
        this.config.setRecordLabel(value);
    }

    /**
     * 将attr转换为列
     *
     * @param value 值
     */
    public void attrToColumn(boolean value) {
        this.config.setAttrToColumn(value);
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
     * 执行字段分隔符处理
     *
     * @param value 值
     */
    public void fieldSeparator(String value) {
        this.config.setFieldSeparator(value);
    }

    /**
     * 执行日期格式处理
     *
     * @param value 值
     */
    public void dateFormat(String value) {
        this.config.setDateFormat(value);
    }
}
