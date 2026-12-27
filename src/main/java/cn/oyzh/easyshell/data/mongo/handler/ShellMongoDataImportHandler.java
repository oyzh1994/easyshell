package cn.oyzh.easyshell.data.mongo.handler;

import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataImportFile;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataCsvTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataExcelTypeFileReader;
import cn.oyzh.easyshell.db.data.file.ShellDataJsonTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTxtTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataXmlTypeFileReader;
import cn.oyzh.fx.db.data.handler.DBDataImportHandler;
import org.bson.BsonValue;
import org.bson.Document;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mongo数据导入处理器
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDataImportHandler extends DBDataImportHandler<MongoRecord> {

    /**
     * mongodb客户端
     */
    private ShellMongoClient dbClient;

    /**
     * 导入文件
     */
    private List<ShellMongoDataImportFile> files;

    /**
     * 导入配置
     */
    private final DBDataImportConfig config;

    /**
     * 构造 Mongo数据导入处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellMongoDataImportHandler(ShellMongoClient dbClient, String dbName) {
        super(DBDialect.MONGODB);
        this.dbName = dbName;
        this.dbClient = dbClient;
        this.config = new DBDataImportConfig();
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Import Starting");
        if (CollectionUtil.isNotEmpty(this.files)) {
            for (ShellMongoDataImportFile file : files) {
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
    protected void importRecord(ShellMongoDataImportFile file) throws Exception {
        String tableName = file.getTargetTableName();
        try {
            this.message("Importing Collection " + tableName);
            this.message("Importing Records of Collection " + tableName);
            // 复制模式
            if (this.config.isCopyMode()) {
                this.dbClient.clearCollection(this.dbName, tableName);
            }
            try (DBDataTypeFileReader reader = this.initReader(file.getFile())) {
                // 获取数据库表字段
                while (true) {
                    this.checkInterrupt();
                    try {
                        long start1 = System.currentTimeMillis();
                        List<MongoRecord> records = this.readRecords(reader, this.readLimit, tableName);
                        if (CollectionUtil.isEmpty(records)) {
                            break;
                        }
                        long end1 = System.currentTimeMillis();
                        JulLog.info("Read elapsed: {} ms", (end1 - start1));
                        long start2 = System.currentTimeMillis();
                        this.addInsert(records);
                        long end2 = System.currentTimeMillis();
                        JulLog.info("Write elapsed: {} ms", (end2 - start2));
                        // this.processed(records.size());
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
            this.message("Importing Collection " + tableName + " From -> " + file.getFilePath());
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
        if (this.isJsonType()) {
            return new ShellDataJsonTypeFileReader(file, this.config);
        }
        if (this.isXmlType()) {
            return new DBDataXmlTypeFileReader(file, this.config);
        }
        if (this.isCsvType()) {
            return new DBDataCsvTypeFileReader(file, this.config);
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
     * @param collectionName collection名称
     * @return 记录列表
     * @throws Exception 异常
     */
    private List<MongoRecord> readRecords(DBDataTypeFileReader reader, int count,
                                          String collectionName) throws Exception {
        List<MongoRecord> records = new ArrayList<>();
        List<Map<String, Object>> list = reader.readRecords(count);
        for (Map<String, Object> objectMap : list) {
            objectMap = this.normalizeRecord(objectMap);
            DBColumns<MongoColumn> columns = new DBColumns<>();
            for (String s : objectMap.keySet()) {
                MongoColumn column = new MongoColumn();
                column.setName(s);
                column.setType(ShellMongoUtil.getType(objectMap.get(s)));
                column.setTableName(collectionName);
                columns.add(column);
            }
            MongoRecord record = new MongoRecord(columns);
            for (Map.Entry<String, Object> entry : objectMap.entrySet()) {
                record.putValue(entry.getKey(), entry.getValue());
            }
            records.add(record);
        }
        return records;
    }

    /**
     * JSON 导入使用扩展 JSON 还原 ObjectId、日期、Decimal128、二进制等 BSON 类型。
     *
     * @param objectMap 对象映射
     */
    private Map<String, Object> normalizeRecord(Map<String, Object> objectMap) {
        if (!this.isJsonType()) {
            return objectMap;
        }
        try {
            Document document = Document.parse(JSONUtil.toJson(objectMap));
            return new LinkedHashMap<>(document);
        } catch (Exception ignored) {
            return objectMap;
        }
    }

    @Override
    public void doBatchInsert(List<MongoRecord> list, boolean parallel) {
        try {
            for (MongoRecord record : list) {
                record.getColumns().forEach(c -> c.setDbName(this.dbName));
            }
            List<BsonValue> records = this.dbClient.insertCollectionRecord(list);
            this.processedIncr(records.size());
        } catch (Exception ex) {
            this.processedDecr(list.size());
            throw ex;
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
    public ShellMongoClient getDbClient() {
        return dbClient;
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellMongoClient dbClient) {
        this.dbClient = dbClient;
    }

    /**
     * 获取导入文件列表
     *
     * @return 导入文件列表
     */
    public List<ShellMongoDataImportFile> getFiles() {
        return files;
    }

    /**
     * 设置导入文件列表
     *
     * @param files 导入文件列表
     */
    public void setFiles(List<ShellMongoDataImportFile> files) {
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
}
