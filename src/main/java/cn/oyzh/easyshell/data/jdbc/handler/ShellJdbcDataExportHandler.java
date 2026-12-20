package cn.oyzh.easyshell.data.jdbc.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBCsvTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBExcelTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBHtmlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBJsonTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTxtTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBXmlTypeFileWriter;
import cn.oyzh.easyshell.data.jdbc.file.ShellJdbcDataFormatter;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.record.DBRecord;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 通用 JDBC 数据导出处理器。
 * <p>
 * 与具体数据库方言无关：按作用域（库或「库.模式」）读取表/视图记录，
 * 经通用文件写入器导出为 SQL、CSV、TXT、JSON、XML、HTML、Excel 等格式；
 * 查询结果导出直接使用结果记录，不再回表查询。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class ShellJdbcDataExportHandler extends DBDataExportHandler {

    /**
     * 客户端
     */
    private final ShellJdbcClient client;

    /**
     * 作用域库名称
     */
    private final String database;

    /**
     * 作用域模式名称
     */
    private final String schema;

    /**
     * 导出配置
     */
    private final DBDataExportConfig config;

    /**
     * 导出表列表
     */
    private List<? extends ShellDataExportTable> tables;

    /**
     * 构造通用 JDBC 数据导出处理器
     *
     * @param client 客户端
     * @param scope  作用域名称（库名或「库.模式」），可为空
     */
    public ShellJdbcDataExportHandler(ShellJdbcClient client, String scope) {
        super(DBDialect.JDBC);
        this.client = client;
        String[] parts = ShellJdbcHelper.scopeParts(client, scope);
        this.database = parts[0];
        this.schema = parts[1];
        this.config = new DBDataExportConfig();
        this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Export Starting");
        if (CollectionUtil.isNotEmpty(this.tables)) {
            for (ShellDataExportTable table : this.tables) {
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
     * 初始化写入器
     *
     * @param filePath  文件路径
     * @param columns   字段列表
     * @param formatter 格式化器
     * @return 类型文件写入器
     * @throws IOException IO异常
     */
    private ShellDBTypeFileWriter initWriter(String filePath, DBColumns<JdbcColumn> columns,
                                             ShellJdbcDataFormatter formatter) throws IOException {
        if (StringUtil.isBlank(this.fileType)) {
            throw new IllegalArgumentException("Export file type is not specified");
        }
        if (this.isSqlType()) {
            return new ShellDBSqlTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isExcelType()) {
            return new ShellDBExcelTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isHtmlType()) {
            return new ShellDBHtmlTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isJsonType()) {
            return new ShellDBJsonTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isXmlType()) {
            return new ShellDBXmlTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isCsvType()) {
            return new ShellDBCsvTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isTxtType()) {
            return new ShellDBTxtTypeFileWriter(filePath, this.config, columns, formatter);
        }
        throw new IllegalArgumentException("Unsupported export file type: " + this.fileType);
    }

    /**
     * 导出表或视图
     *
     * @param table 导出表
     * @throws Exception 异常
     */
    private void exportTable(ShellDataExportTable table) throws Exception {
        String tableName = table.getName();
        this.message("Exporting Table " + tableName);
        List<DBColumn> selected = table.selectedColumns();
        if (CollectionUtil.isEmpty(selected)) {
            throw new IllegalArgumentException("Export table has no selected columns: " + tableName);
        }
        List<JdbcColumn> columnList = new ArrayList<>();
        for (DBColumn column : selected) {
            if (column instanceof JdbcColumn jdbcColumn) {
                columnList.add(jdbcColumn);
            } else {
                throw new IllegalArgumentException("Unsupported export column: " + column.getName());
            }
        }
        DBColumns<JdbcColumn> columns = new DBColumns<>(columnList);
        this.config.rootNodeName(tableName);
        this.config.itemNodeName("record");
        this.config.sheetName(tableName);
        ShellJdbcDataFormatter formatter = new ShellJdbcDataFormatter(
                this.client, this.database, this.schema, tableName, this.config);
        try (ShellDBTypeFileWriter writer = this.initWriter(table.getFilePath(), columns, formatter)) {
            if (writer instanceof ShellDBSqlTypeFileWriter sqlWriter) {
                sqlWriter.setTable(tableName);
            }
            writer.writeHeader();
            Object records = table.getRecords();
            if (records != null) {
                // 查询结果导出：直接写结果记录，不再回表查询
                for (Object item : (List<?>) records) {
                    this.checkInterrupt();
                    try {
                        writer.writeRecord(this.toRow(columnList, item));
                        this.processedIncr();
                    } catch (Exception ex) {
                        this.handleFailure(ex, this.config.isContinueWithError());
                    }
                }
            } else {
                long start = 0;
                while (true) {
                    this.checkInterrupt();
                    DBRecordSelectParam<JdbcColumn, JdbcRecordPrimaryKey> param =
                            new DBRecordSelectParam<>(this.database, this.schema);
                    param.setTableName(tableName);
                    param.setColumns(columnList);
                    param.setStart(start);
                    param.setLimit((long) this.queryLimit);
                    param.setReadonly(true);
                    List<JdbcRecord> list = this.client.selectRecords(param);
                    if (CollectionUtil.isEmpty(list)) {
                        break;
                    }
                    for (JdbcRecord record : list) {
                        this.checkInterrupt();
                        try {
                            writer.writeRecord(this.toRow(columnList, record));
                            this.processedIncr();
                        } catch (Exception ex) {
                            this.handleFailure(ex, this.config.isContinueWithError());
                        }
                    }
                    if (list.size() < this.queryLimit) {
                        break;
                    }
                    start += list.size();
                }
            }
            writer.writeTrial();
            if (writer instanceof ShellDBSqlTypeFileWriter sqlWriter) {
                sqlWriter.setTable(null);
            }
            this.message("Exported " + tableName + " -> " + table.getFilePath());
        }
    }

    /**
     * 将记录对象转换为行映射（仅包含当前选中的字段）
     *
     * @param columns 字段列表
     * @param item    记录对象
     * @return 行数据
     */
    private Map<String, Object> toRow(List<JdbcColumn> columns, Object item) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (JdbcColumn column : columns) {
            Object value = null;
            if (item instanceof DBRecord record) {
                value = record.getValue(column.getName());
            } else if (item instanceof Map<?, ?> map) {
                if (map.containsKey(column.getName())) {
                    value = map.get(column.getName());
                } else {
                    for (Map.Entry<?, ?> entry : map.entrySet()) {
                        if (entry.getKey() != null
                                && StringUtil.equalsIgnoreCase(column.getName(), entry.getKey().toString())) {
                            value = entry.getValue();
                            break;
                        }
                    }
                }
            }
            row.put(column.getName(), value);
        }
        return row;
    }

    /**
     * 设置导出表列表
     *
     * @param tables 导出表列表
     */
    public void setTables(List<? extends ShellDataExportTable> tables) {
        this.tables = tables;
    }

    /**
     * 获取导出配置
     *
     * @return 导出配置
     */
    public DBDataExportConfig getConfig() {
        return this.config;
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellJdbcClient getClient() {
        return this.client;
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
     * 设置是否包含字段标题
     *
     * @param includeTitle 是否包含字段标题
     */
    public void includeTitle(boolean includeTitle) {
        this.config.setIncludeTitle(includeTitle);
    }

    /**
     * 设置字段作为属性
     *
     * @param fieldToAttr 字段作为属性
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
     * 设置字段分隔符
     *
     * @param fieldSeparator 字段分隔符
     */
    public void fieldSeparator(String fieldSeparator) {
        this.config.setFieldSeparator(fieldSeparator);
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
     * 设置文本识别符
     *
     * @param txtIdentifier 文本识别符
     */
    public void txtIdentifier(String txtIdentifier) {
        this.config.setTxtIdentifier(txtIdentifier);
    }

    /**
     * 设置遇到错误是否继续
     *
     * @param continueWithError 遇到错误是否继续
     */
    public void continueWithError(boolean continueWithError) {
        this.config.setContinueWithError(continueWithError);
    }
}
