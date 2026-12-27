package cn.oyzh.easyshell.data.mongo.handler;

import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataExportCollection;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoCsvTypeFileWriter;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoExcelTypeFileWriter;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoHtmlTypeFileWriter;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoJsTypeFileWriter;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoJsonTypeFileWriter;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoTxtTypeFileWriter;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoTypeFileWriter;
import cn.oyzh.easyshell.data.mongo.file.ShellMongoXmlTypeFileWriter;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Mongo数据导出处理器
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDataExportHandler extends DBDataExportHandler {

    /**
     * db客户端
     */
    private ShellMongoClient dbClient;

    /**
     * 导出表
     */
    private List<ShellMongoDataExportCollection> tables;

    /**
     * 导出配置
     */
    private final DBDataExportConfig config;

    /**
     * 构造 Mongo数据导出处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellMongoDataExportHandler(ShellMongoClient dbClient, String dbName) {
        super(DBDialect.MONGODB);
        this.dbName = dbName;
        this.dbClient = dbClient;
        this.config = new DBDataExportConfig();
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        if (CollectionUtil.isNotEmpty(this.tables)) {
            for (ShellMongoDataExportCollection table : this.tables) {
                this.checkInterrupt();
                this.exportTable(table);
                this.processedIncr();
            }
        }
        this.message("Export Finished");
    }

    /**
     * 初始化写入器
     *
     * @param filePath 文件路径
     * @param columns  字段列表
     * @return 类型文件写入器
     * @throws IOException IO异常
     */
    private ShellMongoTypeFileWriter initWriter(String filePath, DBColumns<MongoColumn> columns) throws IOException {
        if (this.isExcelType()) {
            return new ShellMongoExcelTypeFileWriter(filePath, this.config, columns);
        }
        if (this.isHtmlType()) {
            return new ShellMongoHtmlTypeFileWriter(filePath, this.config, columns);
        }
        if (this.isJsonType()) {
            return new ShellMongoJsonTypeFileWriter(filePath, this.config, columns);
        }
        if (this.isXmlType()) {
            return new ShellMongoXmlTypeFileWriter(filePath, this.config, columns);
        }
        if (this.isCsvType()) {
            return new ShellMongoCsvTypeFileWriter(filePath, this.config, columns);
        }
        if (this.isTxtType()) {
            return new ShellMongoTxtTypeFileWriter(filePath, this.config, columns);
        }
        if (this.isJsType()) {
            return new ShellMongoJsTypeFileWriter(filePath, this.config, columns);
        }
        return null;
    }

    /**
     * 导出表
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void exportTable(ShellMongoDataExportCollection table) throws Exception {
        String tableName = table.getName();
        this.message("Exporting Collection " + table.getName());
        this.message("Exporting Records of Collection " + table.getName());
        long start = 0;
        DBColumns<MongoColumn> columns = new DBColumns<>(table.selectedColumns());
        try (ShellMongoTypeFileWriter writer = this.initWriter(table.getFilePath(), columns)) {
            this.writeHeader(writer);
            if (!columns.isEmpty()) {
                boolean stop = false;
                while (!stop) {
                    this.checkInterrupt();
                    try {
                        List<MongoRecord> records;
                        // 正常导出
                        if (table.getRecords() == null) {
                            long start1 = System.currentTimeMillis();
                            DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName, null);
                            param.setStart(start);
                            param.setReadonly(true);
                            param.setColumns(columns);
                            param.setDbName(this.dbName);
                            param.setCollectionName(tableName);
                            param.setLimit((long) this.queryLimit);
                            records = this.dbClient.selectCollectionRecords(param);
                            if (CollectionUtil.isEmpty(records)) {
                                break;
                            }
                            long end1 = System.currentTimeMillis();
                            JulLog.info("Query elapsed: {} ms", (end1 - start1));
                        } else {// 查询导出
                            records = table.getRecords();
                            stop = true;
                        }
                        // 写入记录
                        long start2 = System.currentTimeMillis();
                        this.writeRecord(writer, records);
                        long end2 = System.currentTimeMillis();
                        JulLog.info("Write elapsed: {} ms", (end2 - start2));
                        start += this.queryLimit;
                        this.processed(records.size());
                    } catch (Exception ex) {
                        this.handleFailure(ex, this.config.isContinueWithError());
                        // 防御性兜底：遇错继续时推进分页，避免同一页反复失败导致死循环
                        if (table.getRecords() == null) {
                            start += this.queryLimit;
                        } else {
                            stop = true;
                        }
                    }
                }
            }
            this.writeTail(writer);
        } finally {
            this.message("Exporting Collection " + tableName + " To -> " + table.getFilePath());
        }
    }

    /**
     * 写入头
     *
     * @param writer 类型文件写入器
     * @throws Exception 异常
     */
    private void writeHeader(ShellMongoTypeFileWriter writer) throws Exception {
        writer.writeHeader();
    }

    /**
     * 写入记录
     *
     * @param writer  类型文件写入器
     * @param records 记录列表
     * @throws Exception 异常
     */
    private void writeRecord(ShellMongoTypeFileWriter writer, List<MongoRecord> records) throws Exception {
        List<Map<String, Object>> objects = new ArrayList<>();
        for (MongoRecord object : records) {
            objects.add(object.toMap());
        }
        writer.writeRecords(objects);
    }

    /**
     * 写入尾
     *
     * @param writer 类型文件写入器
     * @throws Exception 异常
     */
    private void writeTail(ShellMongoTypeFileWriter writer) throws Exception {
        writer.writeTrial();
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
     * 设置是否包含标题
     *
     * @param includeTitle 是否包含标题
     */
    public void includeTitle(boolean includeTitle) {
        this.config.setIncludeTitle(includeTitle);
    }

    /**
     * 设置属性作为字段
     *
     * @param fieldToAttr 属性作为字段
     */
    public void fieldToAttr(boolean fieldToAttr) {
        this.config.setFieldToAttr(fieldToAttr);
    }

    /**
     * 设置是否早期版本
     *
     * @param earlyVersion 是否早期版本
     */
    public void earlyVersion(boolean earlyVersion) {
        this.config.setEarlyVersion(earlyVersion);
    }

    /**
     * 设置是否遇错继续
     *
     * @param continueWithError 是否遇错继续
     */
    public void continueWithError(boolean continueWithError) {
        this.config.setContinueWithError(continueWithError);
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
     * 获取导出表列表
     *
     * @return 导出表列表
     */
    public List<ShellMongoDataExportCollection> getTables() {
        return tables;
    }

    /**
     * 设置导出表列表
     *
     * @param tables 导出表列表
     */
    public void setTables(List<ShellMongoDataExportCollection> tables) {
        this.tables = tables;
    }

    /**
     * 获取导出配置
     *
     * @return 导出配置
     */
    public DBDataExportConfig getConfig() {
        return config;
    }
}
