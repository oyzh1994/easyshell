package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据导入 / 导出极端矩阵共用夹具。
 *
 * <p>全部操作从 UI 实际使用的 {@link ShellDataAdapter} 入口创建处理器，断言落在真实库回读值上。
 * 复杂表刻意包含引号、分隔符、控制字符、Unicode、高精度数值、NULL、空串、时间与日期边界。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class DataImportExportSupport {

    /** 复杂源表前缀。 */
    public static final String TABLE = "qa_ie_complex";

    /** 旁表前缀，用于多表批次与隔离断言。 */
    public static final String OTHER_TABLE = "qa_ie_other";

    /** 中文与其他方言都具备的通用字段分隔符。 */
    public static final String FIELD_SEPARATOR = "|";

    /** 记录分隔符。 */
    public static final String RECORD_SEPARATOR = "\n";

    /** 文本识别符。 */
    public static final String TEXT_IDENTIFIER = "\"";

    /** 日期格式。 */
    public static final String DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";

    private DataImportExportSupport() {
    }

    /** 极端行。 */
    public static final class Row {
        private final int id;
        private final String text;
        private final String longText;
        private final String number;
        private final String timestamp;
        private final String date;
        private final int flag;

        public Row(int id, String text, String longText, String number,
                   String timestamp, String date, int flag) {
            this.id = id;
            this.text = text;
            this.longText = longText;
            this.number = number;
            this.timestamp = timestamp;
            this.date = date;
            this.flag = flag;
        }

        public int id() {
            return id;
        }

        public String text() {
            return text;
        }

        public String longText() {
            return longText;
        }

        public String number() {
            return number;
        }

        public String timestamp() {
            return timestamp;
        }

        public String date() {
            return date;
        }

        public int flag() {
            return flag;
        }
    }

    /** 构造固定极端行集合。 */
    public static List<Row> extremeRows() {
        return extremeRows(null);
    }

    public static List<Row> extremeRows(DbDriver driver) {
        boolean iris = driver != null && driver.dialect() == DBDialect.IRIS;
        return List.of(
                new Row(1, DataExtremeSupport.EXTREME_TEXT, DataExtremeSupport.LONG_TEXT,
                        DataExtremeSupport.numericText(driver), "2026-12-12 23:59:59", "2026-12-12", 1),
                new Row(2, null, "", "-0.0000000001", "1970-01-02 00:00:00", "1970-01-01", 0),
                new Row(3, "   ", DataExtremeSupport.DELIMITER_TEXT, "0", null, null, 1),
                new Row(4, "中文😀;逗号,分号\"引号'单引号\\反斜杠", "边界",
                        iris ? "654321.1234567890" : "9999999999999999.9999999999",
                        "2038-01-18 00:00:00", "2038-01-18", 0));
    }

    /** 构造压力行，值可预测且逐行唯一。 */
    public static Row stressRow(int i) {
        String day = String.format("%02d", (i % 28) + 1);
        return new Row(i, "row-" + i + "-中文😀", "长文本-" + i,
                i + ".1234567890", "2026-12-12 23:59:59", "2026-01-" + day, i % 2);
    }

    /** 构造压力行列表。 */
    public static List<Row> stressRows(int count) {
        List<Row> rows = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            rows.add(stressRow(i));
        }
        return rows;
    }

    /** 生成限定对象名。 */
    public static String qname(DbDriver driver, String schema, String name) {
        return DataExtremeSupport.qname(driver, schema, name);
    }

    private static String sqlDateLiteral(DbDriver driver, String value) {
        if (driver.dialect() == DBDialect.ORACLE) {
            return "DATE '" + value + "'";
        }
        return DataExtremeSupport.sqlLiteral(driver, value, false);
    }

    private static String nullableLiteral(DbDriver driver, String value, boolean escapeBackslash) {
        if (value == null) {
            return "NULL";
        }
        return DataExtremeSupport.sqlLiteral(driver, value, escapeBackslash);
    }

    /** 建复杂表：通用类型 + 显式主键 + CHECK + 索引，九种方言都能执行。 */
    public static void createComplexTable(DbDriver driver, String schema, String table, boolean dropFirst) {
        String name = qname(driver, schema, table);
        if (dropFirst) {
            driver.execute("DROP TABLE IF EXISTS " + name);
        }
        boolean sqlServer = driver.dialect() == DBDialect.SQLSERVER;
        boolean db2 = driver.dialect() == DBDialect.DB2;
        String textType = sqlServer ? "NVARCHAR(4000)" : "VARCHAR(4000)";
        boolean iris = driver.dialect() == DBDialect.IRIS;
        String numberType = iris ? "NUMERIC(16,10)" : db2 ? "DECIMAL(31,10)" : "DECIMAL(38,10)";
        String timestampType = sqlServer ? "DATETIME2"
                : driver.dialect() == DBDialect.KINGBASE ? "DATETIME" : "TIMESTAMP";
        String checkClause = iris ? ""
                : ", CONSTRAINT " + driver.quote("ck_" + table) + " CHECK ("
                        + driver.quote("ID") + " > 0)";
        driver.execute("CREATE TABLE " + name + " ("
                + driver.quote("ID") + " INTEGER NOT NULL, "
                + driver.quote("C_TEXT") + " " + textType + ", "
                + driver.quote("C_LONG") + " " + textType + ", "
                + driver.quote("C_NUM") + " " + numberType + ", "
                + driver.quote("C_TS") + " " + timestampType + ", "
                + driver.quote("C_DATE") + " DATE, "
                + driver.quote("C_FLAG") + " INTEGER, "
                + driver.quote("C_NULL") + " VARCHAR(64), "
                + "CONSTRAINT " + driver.quote("pk_" + table) + " PRIMARY KEY ("
                + driver.quote("ID") + ")" + checkClause + ")");
        // 索引名不能带模式前缀（PostgreSQL 会直接语法报错），由表所在 schema 决定归属。
        // 索引用定长整数列，避免 MySQL/MariaDB utf8mb4 长文本前缀超限与 DB2 索引键长度限制。
        driver.execute("CREATE INDEX " + driver.quote("ix_" + table)
                + " ON " + name + " (" + driver.quote("C_FLAG") + ")");
    }

    /** 插入极端行。 */
    public static void insertRows(DbDriver driver, String schema, String table,
                                  List<Row> rows, boolean escapeBackslash) {
        String name = qname(driver, schema, table);
        for (Row row : rows) {
            String timestamp = row.timestamp() == null
                    ? "NULL"
                    : DataExtremeSupport.sqlTimestampLiteral(driver, row.timestamp());
            String date = row.date() == null ? "NULL" : sqlDateLiteral(driver, row.date());
            driver.execute("INSERT INTO " + name + " ("
                    + driver.quote("ID") + "," + driver.quote("C_TEXT") + ","
                    + driver.quote("C_LONG") + "," + driver.quote("C_NUM") + ","
                    + driver.quote("C_TS") + "," + driver.quote("C_DATE") + ","
                    + driver.quote("C_FLAG") + "," + driver.quote("C_NULL") + ") VALUES ("
                    + row.id() + ","
                    + nullableLiteral(driver, row.text(), escapeBackslash) + ","
                    + nullableLiteral(driver, row.longText(), escapeBackslash) + ","
                    + row.number() + "," + timestamp + "," + date + ","
                    + row.flag() + ",NULL)");
        }
    }

    /** 导出参数。 */
    public static ShellDataExportOptions exportOptions(String format,
                                                       String fieldSeparator,
                                                       String recordSeparator,
                                                       String textIdentifier,
                                                       boolean includeTitle) {
        ShellDataExportOptions options = new ShellDataExportOptions();
        options.setFileType(format);
        options.setDateFormat(DATE_FORMAT);
        options.setFieldSeparator(fieldSeparator);
        options.setRecordSeparator(recordSeparator);
        options.setTxtIdentifier(textIdentifier);
        options.setIncludeTitle(includeTitle);
        options.setContinueWithError(false);
        return options;
    }

    /** 默认导出参数，与页面默认值一致。 */
    public static ShellDataExportOptions exportOptions(String format) {
        return exportOptions(format, FIELD_SEPARATOR, RECORD_SEPARATOR, TEXT_IDENTIFIER, true);
    }

    /** 导入参数。 */
    public static ShellDataImportOptions importOptions(String format,
                                                       String fieldSeparator,
                                                       String recordSeparator,
                                                       String textIdentifier,
                                                       boolean continueWithErrors) {
        ShellDataImportOptions options = new ShellDataImportOptions();
        options.setFileType(format);
        options.setDateFormat(DATE_FORMAT);
        options.setFieldSeparator(fieldSeparator);
        options.setRecordSeparator(recordSeparator);
        options.setTxtIdentifier(textIdentifier);
        options.setImportMode("insert");
        options.setColumnIndex(0);
        options.setDataRowStarts(2);
        options.setContinueWithErrors(continueWithErrors);
        return options;
    }

    /** 默认导入参数。 */
    public static ShellDataImportOptions importOptions(String format) {
        return importOptions(format, FIELD_SEPARATOR, RECORD_SEPARATOR, TEXT_IDENTIFIER, false);
    }

    /** 导入格式对应的导出文件后缀。 */
    public static String exportFormatForImport(String format) {
        return "excel".equalsIgnoreCase(format) ? "xlsx" : format;
    }

    /** 通过适配器执行导出。 */
    public static void export(ShellDataAdapter adapter, Object client, String scope,
                              String name, Path file, String format,
                              List<String> selectedColumns) throws Exception {
        ShellDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        table.setSelected(true);
        table.setExtension(FXChooserHelper.extensionFilter(format));
        table.setFilePath(file.toString());
        List<DBColumn> columns = new ArrayList<>();
        for (DBColumn column : adapter.columns(client, scope, name)) {
            if (selectedColumns == null || selectedColumns.contains(column.getName())) {
                columns.add(column);
            }
        }
        ScenarioAssert.isTrue(!columns.isEmpty(), "导出字段不能为空: " + name + ":" + format);
        table.columns(columns);
        table.setColumnSelected(new ArrayList<>(java.util.Collections.nCopies(columns.size(), true)));
        DataExportHandler handler = adapter.createExportHandler(client, scope);
        adapter.applyExportHandler(handler, List.of(table), exportOptions(format));
        handler.doAction();
    }

    /** 通过适配器批量导出多个表。 */
    public static void exportAll(ShellDataAdapter adapter, Object client, String scope,
                                 List<String> names, Path directory, String format) throws Exception {
        List<ShellDataExportTable> tables = new ArrayList<>();
        for (String name : names) {
            ShellDataExportTable table = new ShellDBDataExportTable();
            table.setName(name);
            table.setSelected(true);
            table.setExtension(FXChooserHelper.extensionFilter(format));
            table.setFilePath(directory.resolve(name + "." + format).toString());
            List<DBColumn> columns = new ArrayList<>(adapter.columns(client, scope, name));
            table.columns(columns);
            table.setColumnSelected(new ArrayList<>(java.util.Collections.nCopies(columns.size(), true)));
            tables.add(table);
        }
        DataExportHandler handler = adapter.createExportHandler(client, scope);
        adapter.applyExportHandler(handler, tables, exportOptions(format));
        handler.doAction();
    }

    /** 通过适配器执行导入。 */
    public static void importFile(ShellDataAdapter adapter, Object client, String scope,
                                  Path file, String target, String format,
                                  boolean continueWithErrors,
                                  String fieldSeparator,
                                  String recordSeparator,
                                  String textIdentifier) throws Exception {
        ShellDataImportFile importFile = adapter.createImportFile(client, scope);
        importFile.setFile(file.toFile());
        importFile.setTargetTableName(target);
        DataImportHandler handler = adapter.createImportHandler(client, scope);
        adapter.applyImportHandler(handler, List.of(importFile),
                importOptions(format, fieldSeparator, recordSeparator, textIdentifier,
                        continueWithErrors));
        handler.doAction();
    }

    /** 默认参数导入。 */
    public static void importFile(ShellDataAdapter adapter, Object client, String scope,
                                  Path file, String target, String format) throws Exception {
        importFile(adapter, client, scope, file, target, format, false,
                FIELD_SEPARATOR, RECORD_SEPARATOR, TEXT_IDENTIFIER);
    }

    /** 批量导入多个文件。 */
    public static void importAll(ShellDataAdapter adapter, Object client, String scope,
                                 List<Path> files, List<String> targets, String format) throws Exception {
        List<ShellDataImportFile> importFiles = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            ShellDataImportFile importFile = adapter.createImportFile(client, scope);
            importFile.setFile(files.get(i).toFile());
            importFile.setTargetTableName(targets.get(i));
            importFiles.add(importFile);
        }
        DataImportHandler handler = adapter.createImportHandler(client, scope);
        adapter.applyImportHandler(handler, importFiles, importOptions(format));
        handler.doAction();
    }

    /** 查询标量值。 */
    public static String scalar(DbDriver driver, String sql) {
        return ScenarioAssert.queryString(driver, sql);
    }

    private static String column(DbDriver driver, String schema, String table, int id, String column) {
        return scalar(driver, "SELECT " + driver.quote(column) + " AS V FROM "
                + qname(driver, schema, table) + " WHERE " + driver.quote("ID") + " = " + id);
    }

    /** 逐行逐列断言回读值。 */
    public static void assertRows(DbDriver driver, String schema, String table, List<Row> rows) {
        assertRows(driver, schema, table, rows, false, false);
    }

    /**
     * 逐行逐列断言回读值。XML 1.0 解析器会把 CR/CRLF 规范为 LF；
     * CSV/TXT/Excel/XML 等文本格式无法区分 NULL 与空字段，按 nullAsEmpty 接受空串。
     */
    public static void assertRows(DbDriver driver, String schema, String table,
                                  List<Row> rows, boolean xmlNormalized, boolean nullAsEmpty) {
        assertRows(driver, schema, table, rows, xmlNormalized, nullAsEmpty,
                driver.dialect() != DBDialect.SQLITE);
    }

    /** 逐行逐列断言回读值，exactDecimal=false 时只断言数值非空。 */
    public static void assertRows(DbDriver driver, String schema, String table,
                                  List<Row> rows, boolean xmlNormalized, boolean nullAsEmpty,
                                  boolean exactDecimal) {
        ScenarioAssert.equals(String.valueOf(rows.size()),
                scalar(driver, "SELECT COUNT(*) AS V FROM " + qname(driver, schema, table)),
                "导入行数必须一致");
        for (Row expected : rows) {
            int id = expected.id();
            String expectedText = normalizeXml(expected.text(), xmlNormalized);
            String expectedLongText = normalizeXml(expected.longText(), xmlNormalized);
            assertNullable(expectedText, column(driver, schema, table, id, "C_TEXT"),
                    nullAsEmpty, "C_TEXT 回读不一致: id=" + id);
            assertNullable(expectedLongText, column(driver, schema, table, id, "C_LONG"),
                    nullAsEmpty, "C_LONG 回读不一致: id=" + id);
            String actualNumber = column(driver, schema, table, id, "C_NUM");
            ScenarioAssert.isTrue(actualNumber != null, "C_NUM 回读为空: id=" + id);
            if (exactDecimal) {
                ScenarioAssert.equals(new BigDecimal(expected.number()).stripTrailingZeros(),
                        new BigDecimal(actualNumber).stripTrailingZeros(),
                        "C_NUM 回读不一致: id=" + id);
            }
            String actualTimestamp = column(driver, schema, table, id, "C_TS");
            if (expected.timestamp() == null) {
                assertNullable(null, actualTimestamp, nullAsEmpty, "C_TS 应为 NULL: id=" + id);
            } else {
                ScenarioAssert.isTrue(actualTimestamp != null
                                && actualTimestamp.startsWith(expected.timestamp()),
                        "C_TS 回读不一致: id=" + id + ", value=" + actualTimestamp);
            }
            String actualDate = column(driver, schema, table, id, "C_DATE");
            if (expected.date() == null) {
                assertNullable(null, actualDate, nullAsEmpty, "C_DATE 应为 NULL: id=" + id);
            } else {
                ScenarioAssert.isTrue(actualDate != null && actualDate.startsWith(expected.date()),
                        "C_DATE 回读不一致: id=" + id + ", value=" + actualDate);
            }
            ScenarioAssert.equals(String.valueOf(expected.flag()),
                    column(driver, schema, table, id, "C_FLAG"), "C_FLAG 回读不一致: id=" + id);
            assertNullable(null, column(driver, schema, table, id, "C_NULL"),
                    nullAsEmpty, "C_NULL 必须为 NULL: id=" + id);
        }
    }

    /** 只断言 COUNT 与抽样 ID 的 C_TEXT，避免压力场景逐行查询过慢。 */
    public static void assertStressSample(DbDriver driver, String schema, String table, int count) {
        ScenarioAssert.equals(String.valueOf(count),
                scalar(driver, "SELECT COUNT(*) AS V FROM " + qname(driver, schema, table)),
                "压力导入行数必须一致");
        for (int id : new int[]{1, count / 2, count}) {
            Row expected = stressRow(id);
            ScenarioAssert.equals(expected.text(), column(driver, schema, table, id, "C_TEXT"),
                    "压力样本 C_TEXT 不一致: id=" + id);
            ScenarioAssert.equals(String.valueOf(expected.flag()),
                    column(driver, schema, table, id, "C_FLAG"),
                    "压力样本 C_FLAG 不一致: id=" + id);
        }
    }

    private static String normalizeXml(String value, boolean enabled) {
        if (!enabled || value == null) {
            return value;
        }
        return value.replace("\r\n", "\n").replace('\r', '\n');
    }

    /** 断言可空值；文本格式导入后空串可等价 NULL。 */
    public static void assertNullable(String expected, String actual,
                                      boolean nullAsEmpty, String message) {
        if (nullAsEmpty && expected != null && expected.isEmpty()) {
            ScenarioAssert.isTrue(actual == null || actual.isEmpty(),
                    message + "，期望=空串/NULL 实际=" + actual);
            return;
        }
        if (expected != null) {
            ScenarioAssert.equals(expected, actual, message);
            return;
        }
        boolean emptyAsNull = nullAsEmpty && actual != null && actual.isEmpty();
        ScenarioAssert.isTrue(actual == null || emptyAsNull,
                message + "，期望=NULL 实际=" + actual);
    }

    /** 写入含重复主键的 CSV，用于验证导入错误停止/续跑语义。 */
    public static void writeDuplicateCsv(Path file, DbDriver driver, String schema, String table) throws Exception {
        String sep = FIELD_SEPARATOR;
        String header = String.join(sep,
                "ID", "C_TEXT", "C_LONG", "C_NUM", "C_TS", "C_DATE", "C_FLAG", "C_NULL");
        java.util.function.Function<Integer, String> line = id -> String.join(sep,
                String.valueOf(id), "text-" + id, "long-" + id,
                id + ".0000000000", "2026-12-12 23:59:59", "2026-12-12 00:00:00", "1", "");
        Files.writeString(file, header + "\n"
                + line.apply(1) + "\n"
                + line.apply(1) + "\n"
                + line.apply(2) + "\n", StandardCharsets.UTF_8);
    }

    /**
     * 执行完整导入导出场景集合。所有方言共用同一套场景，能力差异只在断言层显式 SKIP。
     */
    public static void runMatrix(DbDriver driver, ShellDataAdapter adapter, CoverageMatrix matrix,
                                 Path work, String id, String scope, String schema, String suffix,
                                 boolean escapeBackslash, int stressCount) throws Throwable {
        String source = TABLE + "_" + suffix;
        String second = OTHER_TABLE + "_" + suffix;
        List<Row> extremeRows = extremeRows(driver);
        if (driver.dialect() == DBDialect.SQLITE) {
            ScenarioAssert.skip(driver, matrix, "exact-decimal", "all-formats",
                    "SQLite DECIMAL 存储为 REAL，高精度小数不可逐位保证");
        }
        ScenarioAssert.skip(driver, matrix, "null-vs-empty", "text-formats",
                "CSV/TXT/Excel/XML 的 NULL 导出为空字段，导入后按空串接受");
        ScenarioAssert.skip(driver, matrix, "exact-decimal", "excel",
                "Excel 单元格以 IEEE-754 双精度存储数值，高精度 DECIMAL 不可逐位保证");
        if (driver.dialect() == DBDialect.ORACLE) {
            ScenarioAssert.skip(driver, matrix, "empty-string", "oracle",
                    "Oracle 将空字符串存储为 NULL，无法逐值区分空串与 NULL");
        }

        createComplexTable(driver, schema, source, false);
        insertRows(driver, schema, source, extremeRows, escapeBackslash);

        // 1. 所有导出格式
        for (String format : adapter.capabilities().exportFormats()) {
            String current = format;
            ScenarioAssert.check(driver, matrix, "all-export-formats-extreme", current, () -> {
                try {
                    Path file = work.resolve("extreme-" + current + "." + current);
                    export(adapter, driver.client(), scope, source, file, current, null);
                    ScenarioAssert.isTrue(Files.exists(file) && Files.size(file) > 0,
                            "导出文件必须存在且非空: " + file);
                    if (List.of("sql", "json", "xml", "csv", "txt", "html").contains(current)) {
                        String content = Files.readString(file);
                        ScenarioAssert.isTrue(content.contains("前缀") || content.contains("中文"),
                                "导出内容必须包含极端数据: " + current);
                    }
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
        }

        // 2. 所有导入格式往返
        for (String format : adapter.capabilities().importFormats()) {
            String current = format;
            ScenarioAssert.check(driver, matrix, "all-import-formats-roundtrip", current, () -> {
                try {
                    String exportFormat = exportFormatForImport(current);
                    Path file = work.resolve("roundtrip-" + current + "." + exportFormat);
                    String target = "qa_ie_t_" + current + "_" + suffix;
                    export(adapter, driver.client(), scope, source, file, exportFormat, null);
                    createComplexTable(driver, schema, target, false);
                    importFile(adapter, driver.client(), scope, file, target, current);
                    // openGauss 默认 A 兼容模式与 Oracle 一样将空串视为 NULL，JSON 往返不能要求空串精确保留
                    assertRows(driver, schema, target, extremeRows,
                            "xml".equalsIgnoreCase(current),
                            !"json".equalsIgnoreCase(current) || driver.dialect() == DBDialect.ORACLE
                                    || driver.dialect() == DBDialect.OPENGAUSS,
                            driver.dialect() != DBDialect.SQLITE && !"excel".equalsIgnoreCase(current));
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
        }

        // 3. xls 必须通过 excel 导入通道回读
        ScenarioAssert.check(driver, matrix, "xls-import-roundtrip", "excel", () -> {
            try {
                Path file = work.resolve("roundtrip.xls");
                String target = "qa_ie_xls_" + suffix;
                export(adapter, driver.client(), scope, source, file, "xls", null);
                createComplexTable(driver, schema, target, false);
                importFile(adapter, driver.client(), scope, file, target, "excel");
                assertRows(driver, schema, target, extremeRows, false, true, false);
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });

        // 4. 自定义分隔符与 CRLF 记录分隔
        for (String format : List.of("csv", "txt")) {
            String current = format;
            ScenarioAssert.check(driver, matrix, "custom-delimiters-roundtrip", current, () -> {
                try {
                    Path file = work.resolve("custom-" + current + "." + current);
                    String target = "qa_ie_custom_" + current + "_" + suffix;
                    DataExportHandler exportHandler = adapter.createExportHandler(driver.client(), scope);
                    ShellDataExportTable table = new ShellDBDataExportTable();
                    table.setName(source);
                    table.setSelected(true);
                    table.setExtension(FXChooserHelper.extensionFilter(current));
                    table.setFilePath(file.toString());
                    table.columns(new ArrayList<>(adapter.columns(driver.client(), scope, source)));
                    table.setColumnSelected(new ArrayList<>(
                            java.util.Collections.nCopies(table.getColumns().size(), true)));
                    adapter.applyExportHandler(exportHandler, List.of(table),
                            exportOptions(current, "~", "\r\n", "\"", true));
                    exportHandler.doAction();
                    createComplexTable(driver, schema, target, false);
                    importFile(adapter, driver.client(), scope, file, target,
                            current, false, "~", "\r\n", "\"");
                    assertRows(driver, schema, target, extremeRows, false, true);
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
        }

        // 5. 只导出部分字段，目标库其余字段保持 NULL
        ScenarioAssert.check(driver, matrix, "partial-columns-export-import", "csv", () -> {
            try {
                Path file = work.resolve("partial.csv");
                String target = "qa_ie_partial_" + suffix;
                String textType = driver.dialect() == DBDialect.SQLSERVER
                        ? "NVARCHAR(4000)" : "VARCHAR(4000)";
                driver.execute("CREATE TABLE " + qname(driver, schema, target) + " ("
                        + driver.quote("ID") + " INTEGER NOT NULL, "
                        + driver.quote("C_TEXT") + " " + textType + ", "
                        + driver.quote("C_LONG") + " " + textType + ", "
                        + "CONSTRAINT " + driver.quote("pk_" + target)
                        + " PRIMARY KEY (" + driver.quote("ID") + "))");
                export(adapter, driver.client(), scope, source, file, "csv",
                        List.of("ID", "C_TEXT", "C_LONG"));
                importFile(adapter, driver.client(), scope, file, target, "csv");
                String qname = qname(driver, schema, target);
                ScenarioAssert.equals("4", scalar(driver,
                        "SELECT COUNT(*) AS V FROM " + qname), "部分字段导入行数必须一致");
                for (Row row : extremeRows) {
                    String sql = "SELECT " + driver.quote("C_TEXT") + " AS V FROM " + qname
                            + " WHERE " + driver.quote("ID") + " = " + row.id();
                    assertNullable(row.text(), scalar(driver, sql), true,
                            "部分字段 C_TEXT 回读不一致: id=" + row.id());
                }
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });

        // 6. 一次导出/导入多表
        ScenarioAssert.check(driver, matrix, "multi-table-batch-export-import", "csv", () -> {
            try {
                createComplexTable(driver, schema, second, false);
                List<Row> shifted = new ArrayList<>();
                for (Row row : extremeRows) {
                    shifted.add(new Row(row.id() + 100, row.text(), row.longText(),
                            row.number(), row.timestamp(), row.date(), row.flag()));
                }
                insertRows(driver, schema, second, shifted, escapeBackslash);
                exportAll(adapter, driver.client(), scope, List.of(source, second), work, "csv");
                String target1 = "qa_ie_batch1_" + suffix;
                String target2 = "qa_ie_batch2_" + suffix;
                createComplexTable(driver, schema, target1, false);
                createComplexTable(driver, schema, target2, false);
                importAll(adapter, driver.client(), scope,
                        List.of(work.resolve(source + ".csv"), work.resolve(second + ".csv")),
                        List.of(target1, target2), "csv");
                assertRows(driver, schema, target1, extremeRows, false, true);
                assertRows(driver, schema, target2, shifted, false, true);
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });

        // 7/8. 压力导入：OceanBase 仿真容器并发批次写入后 COUNT 查询阻塞超时，显式 SKIP
        if (driver.id().startsWith("oceanbase")) {
            ScenarioAssert.skip(driver, matrix, "stress-csv-roundtrip", stressCount + "-rows",
                    "仿真容器并发批次写入后 COUNT 查询阻塞超时，属运行环境性能限制");
            ScenarioAssert.skip(driver, matrix, "stress-xlsx-roundtrip", stressCount + "-rows",
                    "仿真容器并发批次写入后 COUNT 查询阻塞超时，属运行环境性能限制");
        } else {
            ScenarioAssert.check(driver, matrix, "stress-csv-roundtrip", stressCount + "-rows", () -> {
                try {
                    runStress(driver, adapter, scope, schema, suffix, "csv", "csv",
                            stressCount, escapeBackslash, work);
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
            ScenarioAssert.check(driver, matrix, "stress-xlsx-roundtrip", stressCount + "-rows", () -> {
                try {
                    runStress(driver, adapter, scope, schema, suffix, "xlsx", "excel",
                            stressCount, escapeBackslash, work);
                } catch (Exception ex) {
                    throw new AssertionError(ex);
                }
            });
        }

        // 9/10. 错误停止与续跑
        String stopTarget = "qa_ie_stop_" + suffix;
        String continueTarget = "qa_ie_continue_" + suffix;
        Path stopFile = work.resolve("duplicate-stop.csv");
        Path continueFile = work.resolve("duplicate-continue.csv");
        createComplexTable(driver, schema, stopTarget, false);
        createComplexTable(driver, schema, continueTarget, false);
        writeDuplicateCsv(stopFile, driver, schema, stopTarget);
        writeDuplicateCsv(continueFile, driver, schema, continueTarget);
        ScenarioAssert.check(driver, matrix, "import-error-stop", "duplicate-key", () -> {
            try {
                importFile(adapter, driver.client(), scope, stopFile, stopTarget, "csv");
            } catch (Exception ignored) {
                // 停止语义下处理器可以抛错，只要没有把重复主键全部写入。
            }
            String count = scalar(driver, "SELECT COUNT(*) AS V FROM " + qname(driver, schema, stopTarget));
            ScenarioAssert.isTrue(Integer.parseInt(count) < 3,
                    "停止模式下重复主键不得全部导入: " + count);
        });
        ScenarioAssert.check(driver, matrix, "import-error-continue", "duplicate-key", () -> {
            try {
                importFile(adapter, driver.client(), scope, continueFile, continueTarget,
                        "csv", true, FIELD_SEPARATOR, RECORD_SEPARATOR, TEXT_IDENTIFIER);
                ScenarioAssert.equals("2", scalar(driver,
                        "SELECT COUNT(*) AS V FROM " + qname(driver, schema, continueTarget)),
                        "续跑模式必须跳过重复行并继续导入后续行");
            } catch (Exception ex) {
                throw new AssertionError(ex);
            }
        });
    }

    /** 压力数据导出导入往返，只抽样回读避免逐行查询过慢。 */
    private static void runStress(DbDriver driver, ShellDataAdapter adapter, String scope,
                                  String schema, String suffix, String exportFormat,
                                  String importFormat, int count, boolean escapeBackslash,
                                  Path work) throws Exception {
        String source = "qa_ie_stress_" + exportFormat + "_" + suffix;
        String target = "qa_ie_stress_t_" + exportFormat + "_" + suffix;
        createComplexTable(driver, schema, source, false);
        insertRows(driver, schema, source, stressRows(count), escapeBackslash);
        Path file = work.resolve("stress-" + exportFormat + "." + exportFormat);
        export(adapter, driver.client(), scope, source, file, exportFormat, null);
        createComplexTable(driver, schema, target, false);
        importFile(adapter, driver.client(), scope, file, target, importFormat);
        assertStressSample(driver, schema, target, count);
    }
}
