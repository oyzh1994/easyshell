package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.data.db.file.ShellDBCsvTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBJsonTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTxtTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBXmlTypeFileWriter;
import cn.oyzh.easyshell.data.postgresql.file.ShellPostgresqlDataFormatter;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataCsvTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataJsonTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTxtTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataXmlTypeFileReader;
import java.io.File;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * PostgresqlDataFormatRoundTripTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class PostgresqlDataFormatRoundTripTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 执行roundTripsStructuredDelimitedFormats处理
     *
     * @throws Exception 异常
     */
    @Test
    public void roundTripsStructuredAndDelimitedFormats() throws Exception {
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(List.of(
                column("c_json", "JSON"),
                column("c_jsonpath", "JSONPATH"),
                column("c_xml", "XML"),
                column("c_bytea", "BYTEA")
        ));
        Map<String, Object> values = values();

        assertRoundTrip(columns, values, "json", columns, (file, config) -> {
            try (ShellDBJsonTypeFileWriter writer = new ShellDBJsonTypeFileWriter(file, config, columns, new ShellPostgresqlDataFormatter())) {
                writer.writeHeader();
                writer.writeRecord(values);
                writer.writeTrial();
            }
            try (DBDataJsonTypeFileReader reader = new DBDataJsonTypeFileReader(new File(file), new DBDataImportConfig())) {
                return reader.readRecords(1).get(0);
            }
        });
        assertRoundTrip(columns, values, "csv", columns, (file, config) -> {
            try (ShellDBCsvTypeFileWriter writer = new ShellDBCsvTypeFileWriter(file, config, columns, new ShellPostgresqlDataFormatter())) {
                writer.writeHeader();
                writer.writeRecord(values);
            }
            try (DBDataCsvTypeFileReader reader = new DBDataCsvTypeFileReader(new File(file), new DBDataImportConfig())) {
                return reader.readRecords(1).get(0);
            }
        });
        assertRoundTrip(columns, values, "txt", columns, (file, config) -> {
            try (ShellDBTxtTypeFileWriter writer = new ShellDBTxtTypeFileWriter(file, config, columns, new ShellPostgresqlDataFormatter())) {
                writer.writeHeader();
                writer.writeRecord(values);
            }
            try (DBDataTxtTypeFileReader reader = new DBDataTxtTypeFileReader(new File(file), new DBDataImportConfig())) {
                return reader.readRecords(1).get(0);
            }
        });
        assertRoundTrip(columns, values, "xml", columns, (file, config) -> {
            try (ShellDBXmlTypeFileWriter writer = new ShellDBXmlTypeFileWriter(file, config, columns, new ShellPostgresqlDataFormatter())) {
                writer.writeHeader();
                writer.writeRecord(values);
                writer.writeTrial();
            }
            try (DBDataXmlTypeFileReader reader = new DBDataXmlTypeFileReader(new File(file), new DBDataImportConfig())) {
                return reader.readRecords(1).get(0);
            }
        });
    }

    /**
     * 执行SQLExportExcludesGeneratedColumns处理
     *
     * @throws Exception 异常
     */
    @Test
    public void sqlExportExcludesGeneratedColumns() throws Exception {
        PostgresqlColumn text = column("c_text", "TEXT");
        PostgresqlColumn upper = column("c_upper", "TEXT");
        upper.setGenerated(true);
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(List.of(text, upper));
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("c_text", "demo");
        values.put("c_upper", "DEMO");

        File file = File.createTempFile("postgresql-sql-export-", ".sql");
        try {
            DBDataExportConfig config = new DBDataExportConfig();
            try (ShellDBSqlTypeFileWriter writer = new ShellDBSqlTypeFileWriter(
                    file.getAbsolutePath(), config, columns,
                new ShellPostgresqlDataFormatter())) {
                writer.writeRecord(values);
            }
            String sql = Files.readString(file.toPath());
            assertTrue(sql, sql.contains("\"c_text\""));
            assertFalse(sql, sql.contains("\"c_upper\""));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    /**
     * 执行roundTripsXML属性处理
     *
     * @throws Exception 异常
     */
    @Test
    public void roundTripsXmlAttributes() throws Exception {
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(List.of(
                column("c_jsonpath", "JSONPATH"),
                column("c_xml", "XML")
        ));
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("c_jsonpath", "$.\"row1\".\"name\"");
        values.put("c_xml", "<row attr=\"x\">1 & 2</row>");
        File file = File.createTempFile("postgresql-xml-attr-", ".xml");
        try {
            DBDataExportConfig exportConfig = new DBDataExportConfig();
            exportConfig.setFieldToAttr(true);
            try (ShellDBXmlTypeFileWriter writer = new ShellDBXmlTypeFileWriter(
                    file.getAbsolutePath(), exportConfig, columns,
                new ShellPostgresqlDataFormatter())) {
                writer.writeHeader();
                writer.writeRecord(values);
                writer.writeTrial();
            }
            DBDataImportConfig importConfig = new DBDataImportConfig();
            importConfig.setAttrToColumn(true);
            try (DBDataXmlTypeFileReader reader = new DBDataXmlTypeFileReader(file, importConfig)) {
                Map<String, Object> imported = reader.readRecords(1).get(0);
                assertEquals(values.get("c_jsonpath"), imported.get("c_jsonpath"));
                assertEquals(values.get("c_xml"), imported.get("c_xml"));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    /**
     * 断言RoundTrip
     *
     * @param columns 参数
     * @param values 值列表
     * @param extension 参数
     * @param exportColumns exportColumns
     * @param roundTrip roundTrip
     * @throws Exception 异常
     */
    private void assertRoundTrip(DBColumns<PostgresqlColumn> columns, Map<String, Object> values, String extension,
                                 DBColumns<PostgresqlColumn> exportColumns, FormatRoundTrip roundTrip) throws Exception {
        File file = File.createTempFile("postgresql-format-", "." + extension);
        try {
            Map<String, Object> imported = roundTrip.run(file.getAbsolutePath(), new DBDataExportConfig());
            assertEquals(values.get("c_jsonpath"), imported.get("c_jsonpath"));
            assertEquals(values.get("c_xml"), imported.get("c_xml"));
            assertEquals(values.get("c_bytea"), imported.get("c_bytea"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    /**
     * 获取值列表
     *
     * @return 结果字符串
     */
    private Map<String, Object> values() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("c_json", "{\"id\":1}");
        values.put("c_jsonpath", "$.\"row1\".\"name\"");
        values.put("c_xml", "<row attr=\"x\">1 & 2</row>");
        values.put("c_bytea", "\\xD3D94468");
        return values;
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @return 处理结果
     */
    private PostgresqlColumn column(String name, String type) {
        PostgresqlColumn column = new PostgresqlColumn(name);
        column.setType(type);
        column.setSchema("demo");
        column.setTableName("dt_demo_misc");
        return column;
    }

    @FunctionalInterface
    private interface FormatRoundTrip {
        /**
         * 执行运行逻辑
         *
         * @param file 文件
         * @param config 配置
         * @return 结果字符串
         * @throws Exception 异常
         */
        Map<String, Object> run(String file, DBDataExportConfig config) throws Exception;
    }
}
