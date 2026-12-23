package cn.oyzh.easyshell.data.duckdb.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.common.file.LineFileWriter;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.store.file.CsvFileWriter;
import cn.oyzh.store.file.ExcelTypeFileWriter;
import cn.oyzh.store.file.FileColumn;
import cn.oyzh.store.file.FileColumns;
import cn.oyzh.store.file.FileRecord;
import cn.oyzh.store.file.HtmlTypeFileWriter;
import cn.oyzh.store.file.JsonTypeFileWriter;
import cn.oyzh.store.file.TypeFileWriter;
import cn.oyzh.store.file.XmlTypeFileWriter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Duckdb 数据类型文件写入器。
 * <p>
 * SQL 使用 Duckdb 反引号标识符与字面量；CSV、TXT、JSON、XML、HTML、XLS/XLSX
 * 复用通用文件写入器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbDataFileWriter implements AutoCloseable {

    private final String fileType;

    private final String objectName;

    private final List<DuckdbColumn> columns;

    private final DBDataExportConfig config;

    private final TypeFileWriter<FileRecord> delegate;

    private final CsvFileWriter csvWriter;

    private final LineFileWriter sqlWriter;

    private boolean firstSqlRecord = true;

    /**
     * 构造 DuckdbDataFileWriter 实例
     *
     * @param filePath   文件路径
     * @param fileType   文件类型
     * @param objectName 对象名称
     * @param config     配置
     * @param columns    字段列表
     * @throws Exception 异常
     */
    public DuckdbDataFileWriter(String filePath, String fileType, String objectName,
                                DBDataExportConfig config, List<DuckdbColumn> columns) throws Exception {
        this.fileType = fileType.toLowerCase(Locale.ROOT);
        this.objectName = objectName;
        this.columns = List.copyOf(columns);
        this.config = config;
        this.config.setFilePath(filePath);
        FileColumns fileColumns = this.fileColumns();
        switch (this.fileType) {
            case "sql" -> {
                this.delegate = null;
                this.csvWriter = null;
                this.sqlWriter = LineFileWriter.create(filePath, config.getCharset());
            }
            case "csv", "txt" -> {
                this.delegate = null;
                this.sqlWriter = null;
                this.csvWriter = new CsvFileWriter(filePath, config, config.getFieldSeparator());
            }
            case "json" -> {
                this.delegate = new JsonTypeFileWriter(config, fileColumns);
                this.csvWriter = null;
                this.sqlWriter = null;
            }
            case "xml" -> {
                this.delegate = new XmlTypeFileWriter(config, fileColumns);
                this.csvWriter = null;
                this.sqlWriter = null;
            }
            case "html" -> {
                this.delegate = new HtmlTypeFileWriter(config, fileColumns);
                this.csvWriter = null;
                this.sqlWriter = null;
            }
            case "xls", "xlsx" -> {
                this.delegate = new ExcelTypeFileWriter(config, fileColumns);
                this.csvWriter = null;
                this.sqlWriter = null;
            }
            default -> throw new IllegalArgumentException("Unsupported Duckdb export type: " + fileType);
        }
    }

    /**
     * 写入头信息
     *
     * @throws Exception 异常
     */
    public void writeHeader() throws Exception {
        if (this.delegate != null) {
            this.delegate.writeHeader();
        } else if (this.csvWriter != null && config.isIncludeTitle()) {
            this.csvWriter.write(this.columns.stream().map(DuckdbColumn::getName).toList());
        }
    }

    /**
     * 写入记录
     *
     * @param record 记录
     * @throws Exception 异常
     */
    public void writeRecord(Map<String, Object> record) throws Exception {
        if (this.sqlWriter != null) {
            if (!this.firstSqlRecord) {
                this.sqlWriter.writeLine("");
            }
            this.sqlWriter.writeLine(this.insertSql(record));
            this.firstSqlRecord = false;
            return;
        }
        FileRecord fileRecord = new FileRecord();
        for (int index = 0; index < this.columns.size(); index++) {
            DuckdbColumn column = this.columns.get(index);
            Object value = normalize(column, record.get(column.getName()));
            if ("xml".equals(this.fileType) || "html".equals(this.fileType)) {
                value = escapeXml(value);
            }
            fileRecord.put(index, value);
        }
        if (this.delegate != null) {
            this.delegate.writeRecord(fileRecord);
        } else {
            this.csvWriter.write(fileRecord.values());
        }
    }

    /**
     * 写入Trial
     *
     * @throws Exception 异常
     */
    public void writeTrial() throws Exception {
        if (this.delegate != null) {
            this.delegate.writeTrial();
        }
    }

    /**
     * 生成插入 SQL
     *
     * @param record 记录
     * @return 插入 SQL
     */
    private String insertSql(Map<String, Object> record) {
        List<DuckdbColumn> insertColumns = this.columns.stream()
                .filter(column -> !column.isGenerated())
                .toList();
        StringBuilder sql = new StringBuilder("INSERT INTO ")
                .append(DBUtil.wrap(this.objectName, DBDialect.DUCKDB));
        if (insertColumns.isEmpty()) {
            return sql.append(" DEFAULT VALUES;").toString();
        }
        sql.append(" (");
        for (int index = 0; index < insertColumns.size(); index++) {
            if (index > 0) {
                sql.append(", ");
            }
            sql.append(DBUtil.wrap(insertColumns.get(index).getName(), DBDialect.DUCKDB));
        }
        sql.append(") VALUES (");
        for (int index = 0; index < insertColumns.size(); index++) {
            if (index > 0) {
                sql.append(", ");
            }
            DuckdbColumn column = insertColumns.get(index);
            sql.append(sqlLiteral(column, record.get(column.getName())));
        }
        return sql.append(");").toString();
    }

    /**
     * 生成 SQL 字面量
     *
     * @param column 列
     * @param value  值
     * @return SQL 字面量
     */
    private String sqlLiteral(DuckdbColumn column, Object value) {
        value = ShellDuckdbDataUtil.valueStandardization(value);
        if (value instanceof byte[] bytes) {
            return "X'" + HexFormat.of().formatHex(bytes) + "'";
        }
        if (value != null && !(value instanceof Number) && !(value instanceof Boolean)) {
            Object normalized = normalizeTemporal(value);
            if (normalized != value) {
                value = normalized;
            }
        }
        return ShellDuckdbDataUtil.literal(value);
    }

    /**
     * 获取文件Columns
     *
     * @return 处理结果
     */
    private FileColumns fileColumns() {
        FileColumns fileColumns = new FileColumns();
        for (int index = 0; index < this.columns.size(); index++) {
            DuckdbColumn column = this.columns.get(index);
            fileColumns.addColumn(column.getName(), index);
            FileColumn fileColumn = fileColumns.column(column.getName());
            fileColumn.setDesc(column.getName());
        }
        return fileColumns;
    }

    /**
     * 规范化
     *
     * @param column 列
     * @param value  值
     * @return 处理结果
     */
    private Object normalize(DuckdbColumn column, Object value) {
        value = ShellDuckdbDataUtil.valueStandardization(value);
        if (value == null) {
            return null;
        }
        if (value instanceof byte[] bytes) {
            return HexFormat.of().formatHex(bytes);
        }
        return this.normalizeTemporal(value);
    }

    /**
     * 时间值按日期格式转换
     *
     * @param value 值
     * @return 转换后的值
     */
    private Object normalizeTemporal(Object value) {
        String format = this.config.getDateFormat();
        if (format == null) {
            return value;
        }
        if (value instanceof Date date) {
            return DateUtil.format(date, format);
        }
        if (value instanceof LocalDateTime date) {
            return DateUtil.format(date, format);
        }
        if (value instanceof OffsetDateTime date) {
            return DateTimeFormatter.ofPattern(format + "XXX", Locale.ROOT).format(date);
        }
        if (value instanceof Temporal temporal) {
            return DateTimeFormatter.ofPattern(format, Locale.ROOT).format(temporal);
        }
        return value;
    }

    /**
     * 转义XML
     *
     * @param value 值
     * @return 处理结果
     */
    private Object escapeXml(Object value) {
        if (value == null) {
            return null;
        }
        return String.valueOf(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    @Override
    public void close() throws IOException {
        try {
            if (this.delegate != null) {
                this.delegate.close();
            }
            if (this.csvWriter != null) {
                this.csvWriter.close();
            }
            if (this.sqlWriter != null) {
                this.sqlWriter.close();
            }
        } finally {
            this.config.setFilePath(null);
        }
    }
}
