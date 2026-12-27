package cn.oyzh.easyshell.data.db2.handler;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db2.file.ShellDb2DataImportHelper;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataCsvTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataExcelTypeFileReader;
import cn.oyzh.easyshell.db.data.file.ShellDataJsonTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTxtTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataXmlTypeFileReader;
import cn.oyzh.fx.db.data.handler.DBDataImportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.util.DBDataUtil;

import java.io.File;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Db2数据导入处理器
 *
 * @author oyzh
 * @since 2025-11-26
 */
public class ShellDb2DataImportHandler extends DBDataImportHandler<String> {

    /**
     * db客户端
     */
    private final ShellDb2Client dbClient;

    /**
     * 导入文件
     */
    private List<ShellDataImportFile> files;

    /**
     * 导入配置
     */
    private final DBDataImportConfig config;

    /**
     * 构造 Db2数据导入处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellDb2DataImportHandler(ShellDb2Client dbClient, String schema) {
        super(DBDialect.DB2);
        this.schema = schema;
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
                this.dbClient.clearTable(this.dbClient.table(null, this.schema, tableName));
            }
            DBColumns<Db2Column> columns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(file.getScope(), file.getScope(), tableName)));
            try (DBDataTypeFileReader reader = this.initReader(file.getFile())) {
                if (reader == null) {
                    return;
                }
                // 获取数据库表字段
                DBColumns<Db2Column> dbColumns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.schema, this.schema, tableName)));
                if (!dbColumns.isEmpty()) {
                    while (true) {
                        this.checkInterrupt();
                        try {
                            long start1 = System.currentTimeMillis();
                            List<Db2Record> records = this.readRecords(
                                    reader, this.readLimit, dbColumns);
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
     * @param columns 参数
     * @return 记录列表
     * @throws Exception 异常
     */
    private List<Db2Record> readRecords(DBDataTypeFileReader reader, int count,
                                        DBColumns<Db2Column> columns) throws Exception {
        List<Db2Record> records = new ArrayList<>();
        List<Map<String, Object>> list = reader.readRecords(count);
        for (Map<String, Object> objectMap : list) {
            Db2Record record = new Db2Record(columns);
            for (Map.Entry<String, Object> entry : objectMap.entrySet()) {
                Db2Column column = columns.column(entry.getKey());
                if (column != null) {
                    record.putValue(column, entry.getValue());
                }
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
    private void writeRecord(DBColumns<Db2Column> columns, List<Db2Record> records) throws Exception {
        if (this.requiresBindingImport(columns)) {
            for (Db2Record record : records) {
                DBRecordData data = new DBRecordData();
                for (Db2Column column : columns) {
                    if (!column.isDmlWritable()) {
                        continue;
                    }
                    Object value = this.convertBindValue(
                            column, record.getValue(column.getName()));
                    data.put(column, value);
                }
                DBRecordInsertParam<?> param = new DBRecordInsertParam<>(this.dbName, this.schema);
                param.setSchema(this.schema);
                param.setTableName(columns.tableName());
                param.setRecord(data);
                try {
                    long count = this.dbClient.insertRecord(param);
                    this.processedIncr(count);
                } catch (Exception ex) {
                    if (!this.isContinueWithErrors()) {
                        throw ex;
                    }
                    // 绑定参数路径逐行执行，必须在行级捕获，否则同批后续行会被整批丢弃。
                    this.handleFailure(ex, true);
                }
            }
            return;
        }
        List<String> sqlList = ShellDb2DataImportHelper.toInsertSql(
                columns, this.decodeLiterals(columns, records), this.config);
        this.addInsert(sqlList);
    }

    /**
     * 解码文件格式自带的 NULL / 空字符串保留字。
     *
     * <p>XML 读取器用 {@code __EASYSHELL_NULL__} / {@code __EASYSHELL_EMPTY__} 区分 NULL 与空串，
     * 定界文本读取器用各自的保留字。走绑定参数的写入路径会解码，但本处理器的批量 SQL 路径
     * 直接把读取值拼进 INSERT，于是保留字被当成普通字符串写进数值列
     * （DB2 报 {@code SQLCODE=-420}）。这里按文件格式做一次解码，两条写入路径语义对齐。</p>
     *
     * @param columns 字段列表
     * @param records 记录列表
     * @return 解码后的记录列表
     */
    private List<Db2Record> decodeLiterals(DBColumns<Db2Column> columns, List<Db2Record> records) {
        for (Db2Record record : records) {
            for (Db2Column column : columns) {
                Object value = record.getValue(column.getName());
                if (!(value instanceof CharSequence)) {
                    continue;
                }
                Object decoded = this.isXmlType()
                        ? ShellDb2DataImportHelper.decodeXmlValue(value)
                        : ShellDb2DataImportHelper.decodeDelimitedValue(value);
                record.putValue(column, decoded);
            }
        }
        return records;
    }

    /**
     * 判断是否requiresBindingImport
     *
     * @param columns 参数
     * @return 是否满足条件
     */
    private boolean requiresBindingImport(DBColumns<Db2Column> columns) {
        for (Db2Column column : columns) {
            String type = column.getType() == null ? "" : column.getType().toUpperCase(Locale.ROOT);
            if (column.supportText() || column.supportBinary() || column.isComplexType()
                    || column.supportJson() || "VECTOR".equals(type)
                    || type.contains("INTERVAL") || column.supportTimestamp()
                    || column.isDateType()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 转换Bind值
     *
     * @param column 列
     * @param value 值
     * @return 处理结果
     */
    private Object convertBindValue(Db2Column column, Object value) {
        if ((this.isCsvType() || this.isTxtType() || this.isExcelType())
                && value instanceof String) {
            value = ShellDb2DataImportHelper.decodeDelimitedValue(value);
        }
        if (this.isXmlType() && value instanceof String) {
            value = ShellDb2DataImportHelper.decodeXmlValue(value);
        }
        if (value == null) {
            return null;
        }
        String text = value.toString();
        if (text.isEmpty()) {
            return column.supportString() || column.supportText() ? "" : null;
        }
        String type = column.getType() == null ? "" : column.getType().toUpperCase(Locale.ROOT);
        if (column.supportBinary()) {
            return value instanceof byte[] bytes ? bytes
                    : HexUtil.decodeHexStr(text.replaceFirst("^(?i)0x", ""));
        }
        if (column.supportBoolean()) {
            if (value instanceof Boolean bool) {
                return bool;
            }
            return "1".equals(text) || "true".equalsIgnoreCase(text);
        }
        if (column.supportJson()) {
            return DBDataUtil.normalizeJson(text);
        }
        // 文件读取层已按格式解码；这里再按文本转义反转义会把原始反斜杠序列当成控制字符。
        if (column.isDateType() || column.supportTimestamp()) {
            if (value instanceof java.util.Date || value instanceof java.time.temporal.Temporal) {
                return value;
            }
            if (type.contains("WITH TIME ZONE")) {
                return java.time.OffsetDateTime.parse(
                        text.replace(' ', 'T'));
            }
            return Timestamp.valueOf(text);
        }
        if (column.supportInteger() || column.supportDigits()) {
            try {
                return new BigDecimal(text.trim());
            } catch (NumberFormatException ignored) {
                return value;
            }
        }
        return text;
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
            int result = this.dbClient.insertBatch(this.getDbName(), this.getSchema(), list, parallel);
            this.processedIncr(result);
        } catch (Exception ex) {
            if (!this.isContinueWithErrors()) {
                this.processedDecr(list.size());
                throw ex;
            }
            // 批量插入失败会回滚整批；续跑模式改为逐行重试，避免一条坏行拖累同批正常行。
            try {
                this.handleFailure(ex, true);
            } catch (Exception ignored) {
                // continueWithErrors=true 时不会重抛
            }
            for (String sql : list) {
                try {
                    int result = this.dbClient.insertBatch(this.getDbName(), this.getSchema(), List.of(sql), false);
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
    public ShellDb2Client getDbClient() {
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
