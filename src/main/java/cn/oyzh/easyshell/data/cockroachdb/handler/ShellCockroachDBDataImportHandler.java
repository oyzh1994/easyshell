package cn.oyzh.easyshell.data.cockroachdb.handler;

import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.data.cockroachdb.file.ShellCockroachDBDataImportHelper;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecord;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataCsvTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataExcelTypeFileReader;
import cn.oyzh.easyshell.db.data.file.ShellDataJsonTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTxtTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataXmlTypeFileReader;
import cn.oyzh.fx.db.data.handler.DBDataImportHandler;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CockroachDB数据导入处理器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBDataImportHandler extends DBDataImportHandler<String> {

    /**
     * db客户端
     */
    private final ShellCockroachDBClient dbClient;

    /**
     * 导入文件
     */
    private List<ShellDataImportFile> files;

    /**
     * 导入配置
     */
    private final DBDataImportConfig config;

    /**
     * 构造 CockroachDB数据导入处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellCockroachDBDataImportHandler(ShellCockroachDBClient dbClient, String schema) {
        this(dbClient, null, schema);
    }

    /**
     * 构造 CockroachDB数据导入处理器
     *
     * @param dbClient 数据库客户端
     * @param database 库名称
     * @param schema   模式名称
     */
    public ShellCockroachDBDataImportHandler(ShellCockroachDBClient dbClient, String database, String schema) {
        super(DBDialect.COCKROACHDB);
        this.schema = schema;
        this.dbName = database;
        this.dbClient = dbClient;
        this.config = new DBDataImportConfig();
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Import Starting");
        if (CollectionUtil.isNotEmpty(this.files)) {
            for (ShellDataImportFile file : files) {
                this.checkInterrupt();
                this.importRecord(file);
            }
            this.processed(files.size());
        }
        this.message("Import Finished");
    }

    /**
     * 导入表
     *
     * @param file 导入文件
     * @throws Exception 异常
     */
    protected void importRecord(ShellDataImportFile file) throws Exception {
        String tableName = file.getTargetTableName();
        try {
            this.message("Importing Table " + tableName);
            this.message("Importing Records of Table " + tableName);
            // 复制模式
            if (this.config.isCopyMode()) {
                this.dbClient.clearTable(this.dbClient.table(this.dbName, this.schema, tableName));
            }
            try (DBDataTypeFileReader reader = this.initReader(file.getFile())) {
                if (reader == null) {
                    return;
                }
                // 获取数据库表字段
                DBColumns<CockroachDBColumn> dbColumns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.dbName, this.schema, tableName)));
                if (!dbColumns.isEmpty()) {
                    while (true) {
                        this.checkInterrupt();
                        try {
                            long start1 = System.currentTimeMillis();
                            List<CockroachDBRecord> records = this.readRecords(reader, this.readLimit);
                            if (CollectionUtil.isEmpty(records)) {
                                break;
                            }
                            long end1 = System.currentTimeMillis();
                            JulLog.info("Read elapsed: {} ms", (end1 - start1));
                            long start2 = System.currentTimeMillis();
                            this.writeRecord(dbColumns, records);
                            long end2 = System.currentTimeMillis();
                            JulLog.info("Write elapsed: {} ms", (end2 - start2));
//                            this.processed(records.size());
                        } catch (Exception ex) {
                            if (this.isContinueWithErrors()) {
                                this.exception(ex);
                                this.processedDecr();
                                this.getInsertList().clear();
                            } else {
                                throw ex;
                            }
                        }
                    }
                }
                // 收尾批量插入
                this.doBatchInsert();
                // CockroachDB序列值重置
                for (String sql : ShellCockroachDBDataImportHelper.buildSequenceResetSql(dbColumns, this.schema)) {
                    this.dbClient.executeSqlSimple(this.dbName, this.schema, sql);
                }
            }
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
                this.getInsertList().clear();
            } else {
                throw ex;
            }
        } finally {
            this.insertList = null;
            this.message("Importing Table " + tableName + " From -> " + file.getFilePath());
        }
    }

    /**
     * 初始化读取器
     *
     * @param file 文件
     * @return 类型文件读取器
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
        if (this.isExcelType()) {
            return new DBDataExcelTypeFileReader(file, this.config);
        }
        if (this.isTxtType()) {
            return new DBDataTxtTypeFileReader(file, this.config);
        }
        return null;
    }

    /**
     * 读取记录
     *
     * @param reader 类型文件读取器
     * @param count  读取数量
     * @return 记录列表
     * @throws Exception 异常
     */
    private List<CockroachDBRecord> readRecords(DBDataTypeFileReader reader, int count) throws Exception {
        List<CockroachDBRecord> records = new ArrayList<>();
        List<Map<String, Object>> list = reader.readRecords(count);
        for (Map<String, Object> objectMap : list) {
            CockroachDBRecord record = new CockroachDBRecord(null);
            for (Map.Entry<String, Object> entry : objectMap.entrySet()) {
                record.putValue(entry.getKey(), entry.getValue());
            }
            records.add(record);
        }
        return records;
    }

    /**
     * 写入记录
     *
     * @param columns 字段列表
     * @param records 记录列表
     * @throws Exception 异常
     */
    private void writeRecord(DBColumns<CockroachDBColumn> columns, List<CockroachDBRecord> records) throws Exception {
        List<String> sqlList = ShellCockroachDBDataImportHelper.toInsertSql(columns, records, this.config);
         this.addInsert(sqlList);
    }

    //    /**
    //     * 添加插入sql
    //     *
    //     * @param sqlList 插入sql列表
    //     * @throws Exception 异常
    //     */
    //    private void addInsertSql(List<String> sqlList) throws Exception {
    //        if (CollectionUtil.isNotEmpty(sqlList)) {
    //            this.getInsertList().addAll(sqlList);
    //            if (this.getInsertList().size() >= this.batchLimit) {
    //                this.doBatchInsert();
    //            }
    //        }
    //    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) {
        try {
            int result = this.dbClient.insertBatch(this.dbName, this.schema, list, parallel);
            this.processedIncr(result);
        } catch (Exception ex) {
            if (!this.isContinueWithErrors()) {
                this.processedDecr(list.size());
                throw ex;
            }
            // 批量插入是单事务，任意一行失败会回滚整批；续跑模式下改为逐行重试，
            // 否则一条重复键会让它前后的正常行一起丢失。
            try {
                this.handleFailure(ex, true);
            } catch (Exception ignored) {
                // continueWithErrors=true 时 handleFailure 不会重新抛出
            }
            for (String sql : list) {
                try {
                    int result = this.dbClient.insertBatch(this.dbName, this.schema, List.of(sql), false);
                    this.processedIncr(result);
                } catch (Exception rowEx) {
                    try {
                        this.handleFailure(rowEx, true);
                    } catch (Exception ignored) {
                        // 同上
                    }
                }
            }
        }
    }

    /**
     * 设置日期格式
     *
     * @param dateFormat 日期格式
     */
    public void dateFormat(String dateFormat) {
        if (StringUtil.isBlank(dateFormat)) {
            this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
        } else {
            this.config.setDateFormat(dateFormat);
        }
    }

    /**
     * 设置导入模式
     *
     * @param importMode 导入模式
     */
    public void importMode(String importMode) {
        this.config.setImportMode(importMode);
    }

    /**
     * 设置字段索引
     *
     * @param columnIndex 字段索引
     */
    public void columnIndex(int columnIndex) {
        this.config.setColumnIndex(columnIndex);
    }

    /**
     * 设置数据起始行索引
     *
     * @param dataRowStarts 数据起始行索引
     */
    public void dataRowStarts(int dataRowStarts) {
        this.config.setDataRowStarts(dataRowStarts);
    }

    /**
     * 设置字段标签
     *
     * @param recordLabel 字段标签
     */
    public void recordLabel(String recordLabel) {
        this.config.setRecordLabel(recordLabel);
    }

    /**
     * 设置属性作为字段
     *
     * @param attrToColumn 属性作为字段
     */
    public void attrToColumn(boolean attrToColumn) {
        this.config.setAttrToColumn(attrToColumn);
    }

    /**
     * 设置记录分隔符
     *
     * @param recordSeparator 记录分隔符
     */
    public void recordSeparator(String recordSeparator) {
        this.config.setRecordSeparator(recordSeparator);
    }

    /**
     * 设置文本标识符
     *
     * @param txtIdentifier 文本标识符
     */
    public void txtIdentifier(String txtIdentifier) {
        this.config.setTxtIdentifier(txtIdentifier);
    }

    /**
     * 设置字段分隔符
     *
     * @param fieldSeparator 字段分隔符
     */
    public void fieldSeparator(String fieldSeparator) {
        this.config.setFieldSeparator(fieldSeparator);
    }

    /**
     * 获取数据库客户端
     *
     * @return 数据库客户端
     */
    public ShellCockroachDBClient getDbClient() {
        return dbClient;
    }

    /**
     * 获取导入文件列表
     *
     * @return 导入文件列表
     */
    public List<ShellDataImportFile> getFiles() {
        return files;
    }

    /**
     * 设置导入文件列表
     *
     * @param files 导入文件列表
     */
    public void setFiles(List<ShellDataImportFile> files) {
        this.files = files;
    }

    /**
     * 获取导入配置
     *
     * @return 导入配置
     */
    public DBDataImportConfig getConfig() {
        return config;
    }

    @Override
    public boolean enableParallel() {
        return false;
    }
}
