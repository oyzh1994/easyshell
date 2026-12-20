package cn.oyzh.easyshell.data.jdbc.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.file.ShellDataJsonTypeFileReader;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataCsvTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataExcelTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTxtTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataXmlTypeFileReader;
import cn.oyzh.fx.db.data.handler.DBDataImportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 通用 JDBC 数据导入处理器。
 * <p>
 * 与具体数据库方言无关：按作用域（库或「库.模式」）定位目标表，经通用文件读取器解析
 * JSON、XML、CSV、TXT、Excel 等文件，逐行通过 {@link ShellJdbcClient#insertRow} 参数化写入，
 * 绑定类型由字段元数据动态推导（日期、JSON、二进制、货币等无需方言字面量拼接）。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class ShellJdbcDataImportHandler extends DBDataImportHandler<ShellJdbcDataImportHandler.JdbcImportRow> {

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
     * 导入配置
     */
    private final DBDataImportConfig config;

    /**
     * 导入文件列表
     */
    private List<ShellDataImportFile> files;

    /**
     * 目标表字段缓存
     */
    private final Map<String, List<JdbcColumn>> columnsCache = new HashMap<>();

    /**
     * 构造通用 JDBC 数据导入处理器
     *
     * @param client 客户端
     * @param scope  作用域名称（库名或「库.模式」），可为空
     */
    public ShellJdbcDataImportHandler(ShellJdbcClient client, String scope) {
        super(DBDialect.JDBC);
        this.client = client;
        String[] parts = ShellJdbcHelper.scopeParts(client, scope);
        this.database = parts[0];
        this.schema = parts[1];
        this.config = new DBDataImportConfig();
        this.config.setDateFormat("yyyy-MM-dd HH:mm:ss");
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Import Starting");
        if (CollectionUtil.isNotEmpty(this.files)) {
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
     * 导入单个文件
     *
     * @param file 导入文件
     * @throws Exception 异常
     */
    private void importFile(ShellDataImportFile file) throws Exception {
        String tableName = file.getTargetTableName();
        if (StringUtil.isBlank(tableName)) {
            throw new IllegalArgumentException("Import target table is not specified");
        }
        List<JdbcColumn> columns = this.columns(tableName);
        if (CollectionUtil.isEmpty(columns)) {
            throw new IllegalArgumentException("Import target table has no columns: " + tableName);
        }
        File content = file.getFile();
        if (content == null) {
            throw new IllegalArgumentException("Import file is not specified");
        }
        this.message("Importing Table " + tableName);
        // 复制模式先清空目标表；方言级 TRUNCATE 在部分数据库受外键/权限限制，统一使用标准 DELETE
        if (this.config.isCopyMode()) {
            this.client.executeSqlSimple(this.database, this.schema,
                    "DELETE FROM " + this.client.qualifiedTableName(this.database, this.schema, tableName));
        }
        try (DBDataTypeFileReader reader = this.initReader(content)) {
            if (reader == null) {
                throw new IllegalArgumentException("Unsupported JDBC import file type: " + this.fileType);
            }
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = reader.readRecords(this.readLimit);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.checkInterrupt();
                    this.addInsert(new JdbcImportRow(tableName, columns, record));
                }
            }
        }
        this.message("Imported Table " + tableName + " From -> " + file.getFilePath());
    }

    /**
     * 获取目标表字段
     *
     * @param tableName 表名称
     * @return 字段列表
     */
    private List<JdbcColumn> columns(String tableName) {
        return this.columnsCache.computeIfAbsent(tableName, name ->
                this.client.selectColumns(new DBColumnSelectParam(this.database, this.schema, name)));
    }

    /**
     * 初始化读取器
     *
     * @param file 文件
     * @return 类型文件读取器，不支持的格式返回 null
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
    public void doBatchInsert(List<JdbcImportRow> list, boolean parallel) throws Exception {
        for (JdbcImportRow row : list) {
            this.checkInterrupt();
            try {
                long count = this.client.insertRow(this.database, this.schema,
                        row.tableName, row.columns, row.values);
                this.processedIncr(Math.max(1, count));
            } catch (Exception ex) {
                this.handleFailure(ex, this.isContinueWithErrors());
            }
        }
    }

    @Override
    public boolean enableParallel() {
        return false;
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
        return this.config;
    }

    /**
     * 设置日期格式
     *
     * @param value 日期格式
     */
    public void dateFormat(String value) {
        this.config.setDateFormat(StringUtil.isBlank(value) ? "yyyy-MM-dd HH:mm:ss" : value);
    }

    /**
     * 设置导入模式
     *
     * @param value 导入模式
     */
    public void importMode(String value) {
        if (StringUtil.isNotBlank(value)) {
            this.config.setImportMode(value);
        }
    }

    /**
     * 设置字段索引（0 基）
     *
     * @param value 字段索引
     */
    public void columnIndex(int value) {
        this.config.setColumnIndex(Math.max(0, value));
    }

    /**
     * 设置数据起始行索引（1 基）
     *
     * @param value 数据起始行索引
     */
    public void dataRowStarts(int value) {
        if (value > 0) {
            this.config.setDataRowStarts(value);
        }
    }

    /**
     * 设置记录标签
     *
     * @param value 记录标签
     */
    public void recordLabel(String value) {
        this.config.setRecordLabel(value);
    }

    /**
     * 设置属性作为字段
     *
     * @param value 属性作为字段
     */
    public void attrToColumn(boolean value) {
        this.config.setAttrToColumn(value);
    }

    /**
     * 设置记录分隔符
     *
     * @param value 记录分隔符
     */
    public void recordSeparator(String value) {
        if (StringUtil.isNotBlank(value)) {
            this.config.setRecordSeparator(value);
        }
    }

    /**
     * 设置文本识别符
     *
     * @param value 文本识别符
     */
    public void txtIdentifier(String value) {
        if (StringUtil.isNotBlank(value)) {
            this.config.setTxtIdentifier(value);
        }
    }

    /**
     * 设置字段分隔符
     *
     * @param value 字段分隔符
     */
    public void fieldSeparator(String value) {
        if (StringUtil.isNotBlank(value)) {
            this.config.setFieldSeparator(value);
        }
    }

    /**
     * 单行导入数据
     */
    public static final class JdbcImportRow {

        /**
         * 目标表名称
         */
        private final String tableName;

        /**
         * 目标表字段
         */
        private final List<JdbcColumn> columns;

        /**
         * 行数据
         */
        private final Map<String, Object> values;

        /**
         * 构造单行导入数据
         *
         * @param tableName 目标表名称
         * @param columns   目标表字段
         * @param values    行数据
         */
        public JdbcImportRow(String tableName, List<JdbcColumn> columns, Map<String, Object> values) {
            this.tableName = tableName;
            this.columns = columns;
            this.values = values;
        }
    }
}
