package cn.oyzh.easyshell.data.cockroachdb.handler;

import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTypeFileWriter;
import cn.oyzh.easyshell.data.cockroachdb.file.ShellCockroachDBDataFormatter;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecord;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordPrimaryKey;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.easyshell.data.db.ShellDBDataExportHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CockroachDB数据导出处理器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBDataExportHandler extends ShellDBDataExportHandler {

    /**
     * db客户端
     */
    private ShellCockroachDBClient dbClient;

    /**
     * 导出表
     */
    private List<ShellDBDataExportTable> tables;

    /**
     * 构造 CockroachDB数据导出处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellCockroachDBDataExportHandler(ShellCockroachDBClient dbClient, String schema) {
        this(dbClient, null, schema);
    }

    /**
     * 构造 CockroachDB数据导出处理器
     *
     * @param dbClient 数据库客户端
     * @param database 库名称
     * @param schema   模式名称
     */
    public ShellCockroachDBDataExportHandler(ShellCockroachDBClient dbClient, String database, String schema) {
        super(DBDialect.COCKROACHDB);
        this.schema = schema;
        this.dbName = database;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        if (CollectionUtil.isNotEmpty(this.tables)) {
            for (ShellDBDataExportTable table : this.tables) {
                this.checkInterrupt();
                this.exportTable(table);
                this.processedIncr();
            }
        }
        this.message("Export Finished");
    }

    /**
     * 导出表
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void exportTable(ShellDBDataExportTable table) throws Exception {
        String tableName = table.getName();
        this.message("Exporting Table " + table.getName());
        this.message("Exporting Records of Table " + table.getName());
        long start = 0;
        List<CockroachDBColumn> columnList = new ArrayList<>();
        for (DBColumn column : table.selectedColumns()) {
            columnList.add((CockroachDBColumn) column);
        }
        DBColumns<CockroachDBColumn> columns = new DBColumns<>(columnList);
        try (ShellDBTypeFileWriter writer = this.initWriter(table.getFilePath(), columns, new ShellCockroachDBDataFormatter())) {
            this.writeHeader(writer, table, columns);
            if (!columns.isEmpty()) {
                boolean stop = false;
                while (!stop) {
                    this.checkInterrupt();
                    try {
                        List<CockroachDBRecord> records;
                        // 正常导出
                        if (table.getRecords() == null) {
                            long start1 = System.currentTimeMillis();
                            DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName, this.schema);
                            param.setStart(start);
                            param.setReadonly(true);
                            param.setColumns(columns);
                            param.setDbName(this.dbName);
                            param.setSchema(this.schema);
                            param.setTableName(tableName);
                            param.setLimit((long) this.queryLimit);
                            records = this.dbClient.selectRecords(param);
                            if (CollectionUtil.isEmpty(records)) {
                                break;
                            }
                            long end1 = System.currentTimeMillis();
                            JulLog.info("Query elapsed: {} ms", (end1 - start1));
                        } else {// 查询导出
                            records = table.getRecordList();
                            stop = true;
                        }
                        // 写入记录
                        long start2 = System.currentTimeMillis();
                        this.writeRecord(writer, table, columns, records);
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
            this.message("Exporting Table " + tableName + " To -> " + table.getFilePath());
        }
    }

    /**
     * 写入头
     *
     * @param writer  类型文件写入器
     * @param table   导出表
     * @param columns 字段列表
     * @throws Exception 异常
     */
    private void writeHeader(ShellDBTypeFileWriter writer, ShellDBDataExportTable table, DBColumns<CockroachDBColumn> columns) throws Exception {
        if (writer instanceof ShellDBSqlTypeFileWriter sqlTypeFileWriter) {
            sqlTypeFileWriter.setTable(table.getName());
        }
        writer.writeHeader();
    }

    /**
     * 写入尾
     *
     * @param writer 类型文件写入器
     * @throws Exception 异常
     */
    private void writeTail(ShellDBTypeFileWriter writer) throws Exception {
        writer.writeTrial();
        if (writer instanceof ShellDBSqlTypeFileWriter sqlTypeFileWriter) {
            sqlTypeFileWriter.setTable(null);
        }
    }

    /**
     * 写入记录
     *
     * @param writer  类型文件写入器
     * @param table   导出表
     * @param columns 字段列表
     * @param records 记录列表
     * @throws Exception 异常
     */
    private void writeRecord(ShellDBTypeFileWriter writer, ShellDBDataExportTable table, DBColumns<CockroachDBColumn> columns, List<CockroachDBRecord> records) throws Exception {
        List<Map<String, Object>> objects = new ArrayList<>();
        for (CockroachDBRecord object : records) {
            objects.add(object.toMap());
        }
        // 规整化值
        for (Map<String, Object> object : objects) {
            for (Map.Entry<String, Object> entry : object.entrySet()) {
                entry.setValue(ShellCockroachDBDataUtil.valueStandardization(entry.getValue()));
            }
        }
        writer.writeRecords(objects);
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
    public ShellCockroachDBClient getDbClient() {
        return dbClient;
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellCockroachDBClient dbClient) {
        this.dbClient = dbClient;
    }

    /**
     * 获取导出表列表
     *
     * @return 导出表列表
     */
    public List<ShellDBDataExportTable> getTables() {
        return tables;
    }

    /**
     * 设置导出表列表
     *
     * @param tables 导出表列表
     */
    public void setTables(List<ShellDBDataExportTable> tables) {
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
