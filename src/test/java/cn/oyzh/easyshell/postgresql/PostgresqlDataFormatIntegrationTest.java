package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.data.db.file.ShellDBCsvTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBExcelTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBJsonTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTxtTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBXmlTypeFileWriter;
import cn.oyzh.easyshell.data.postgresql.file.ShellPostgresqlDataFormatter;
import cn.oyzh.easyshell.data.postgresql.file.ShellPostgresqlDataImportHelper;
import cn.oyzh.easyshell.data.postgresql.handler.ShellPostgresqlDataImportHandler;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordPrimaryKey;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataCsvTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataExcelTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataJsonTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataTxtTypeFileReader;
import cn.oyzh.fx.db.data.file.DBDataXmlTypeFileReader;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * PostgresqlDataFormatIntegrationTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class PostgresqlDataFormatIntegrationTest {

    private static String host;
    private static int port;
    private static String sourceSchema;
    private static String sourceTable;
    private static ShellPostgresqlClient client;
    private static DBColumns<PostgresqlColumn> columns;
    private static List<PostgresqlRecord> records;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
        host = System.getProperty("pg.host", System.getenv().getOrDefault("PG_HOST", "127.0.0.1"));
        port = Integer.parseInt(System.getProperty("pg.port", System.getenv().getOrDefault("PG_PORT", "15432")));
        String user = System.getProperty("pg.user", System.getenv().getOrDefault("PG_USER", "postgres"));
        String password = System.getProperty("pg.password", System.getenv().getOrDefault("PG_PASSWORD", "postgres@2026"));
        sourceSchema = System.getProperty("pg.schema", "demo");
        sourceTable = System.getProperty("pg.table", "dt_demo_misc");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable());
        Assume.assumeFalse("PostgreSQL password was not provided", password.isBlank());
        ShellJdbcDriverContext.initialize();

        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        client = new ShellPostgresqlClient(connect);
        client.start(5000);
        Assume.assumeTrue("Source table does not exist", client.selectTable(client.tableParam(null, sourceSchema, sourceTable)) != null);
        columns = new DBColumns<>(client.selectColumns(new DBColumnSelectParam(null, sourceSchema, sourceTable)));
        DBRecordSelectParam<PostgresqlColumn, PostgresqlRecordPrimaryKey> param = new DBRecordSelectParam<>(null, sourceSchema);
        param.setSchema(sourceSchema);
        param.setTableName(sourceTable);
        param.setColumns(columns);
        param.setLimit(10_000L);
        param.setReadonly(true);
        records = client.selectRecords(param);
        Assume.assumeFalse("Source table has no records", records.isEmpty());
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    /**
     * 执行importsRealRecordsInEvery数据格式处理
     *
     * @throws Exception 异常
     */
    @Test
    public void importsRealRecordsInEveryDataFormat() throws Exception {
        for (String[] format : List.of(
                new String[]{"json", "json"},
                new String[]{"csv", "csv"},
                new String[]{"txt", "txt"},
                new String[]{"xml", "xml"},
                new String[]{"excel", "xlsx"})) {
            verifyFormat(format[0], format[1]);
        }
    }

    /**
     * 验证格式
     *
     * @param format 格式
     * @param extension 参数
     * @throws Exception 异常
     */
    private void verifyFormat(String format, String extension) throws Exception {
        String targetSchema = "easyshell_it_" + format;
        Connection connection = client.getConnManager().connection();
        File file = File.createTempFile("postgresql-it-" + format + "-", "." + extension);
        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS \"" + targetSchema + "\" CASCADE");
            statement.execute("CREATE SCHEMA \"" + targetSchema + "\"");
            for (String sql : ShellPostgresqlDataImportHelper.splitSql(
                    ShellPostgresqlUtil.replaceSchema(
                    client.showCreateTable(client.table(null, sourceSchema, sourceTable)), sourceSchema, targetSchema))) {
                statement.execute(sql);
            }

            DBDataExportConfig config = new DBDataExportConfig();
            ShellDBTypeFileWriter writer = switch (format) {
                case "json" -> new ShellDBJsonTypeFileWriter(file.getAbsolutePath(), config, columns, new ShellPostgresqlDataFormatter());
                case "csv" -> new ShellDBCsvTypeFileWriter(file.getAbsolutePath(), config, columns, new ShellPostgresqlDataFormatter());
                case "txt" -> new ShellDBTxtTypeFileWriter(file.getAbsolutePath(), config, columns, new ShellPostgresqlDataFormatter());
                case "xml" -> new ShellDBXmlTypeFileWriter(file.getAbsolutePath(), config, columns, new ShellPostgresqlDataFormatter());
                case "excel" -> new ShellDBExcelTypeFileWriter(file.getAbsolutePath(), config, columns, new ShellPostgresqlDataFormatter());
                default -> throw new IllegalArgumentException(format);
            };
            writer.writeHeader();
            for (PostgresqlRecord record : records) {
                writer.writeRecord(record.toMap());
            }
            writer.writeTrial();
            writer.close();

            assertEquals(format, "$.\"row1\".\"name\"", firstValue(format, file, "c_jsonpath"));
            List<Map<String, Object>> importedRows = allValues(format, file);
            // 源数据内 c_jsonpath 本身存在 NULL 行，非 NULL 行必须是未二次转义的原始 JSON 文本
            for (Map<String, Object> importedRow : importedRows) {
                Object value = importedRow.get("c_jsonpath");
                if (PostgresqlDataFormatIntegrationTest.isNullish(value)) {
                    continue;
                }
                assertTrue(format + ":" + value, String.valueOf(value).endsWith("\""));
            }
            // JSON 是结构化格式，源 NULL 必须被完整保留；文本格式无法区分 NULL 与空串，不做该断言
            if ("json".equals(format)) {
                long sourceNulls = records.stream().filter(record -> record.toMap().get("c_jsonpath") == null).count();
                long importedNulls = importedRows.stream().filter(row -> PostgresqlDataFormatIntegrationTest.isNullish(row.get("c_jsonpath"))).count();
                assertEquals(format, sourceNulls, importedNulls);
            }

            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setScope(targetSchema);
            importFile.setClient(client);
            importFile.setFile(file);
            importFile.setTargetTableName(sourceTable);
            ShellPostgresqlDataImportHandler handler = new ShellPostgresqlDataImportHandler(client, targetSchema);
            handler.setFiles(List.of(importFile));
            handler.setFileType(format);
            handler.doAction();

            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT COUNT(*), MAX(CASE WHEN \"id\" = 1 THEN \"c_jsonpath\"::text END), "
                            + "MAX(CASE WHEN \"id\" = 1 THEN \"c_xml\"::text END) FROM \""
                            + targetSchema + "\".\"" + sourceTable + "\"")) {
                resultSet.next();
                assertEquals(format, records.size(), resultSet.getInt(1));
                assertEquals(format, "$.\"row1\".\"name\"", resultSet.getString(2));
                assertEquals(format, "<row><id>1</id><val>10</val></row>", resultSet.getString(3));
            }
        } finally {
            try (Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA IF EXISTS \"" + targetSchema + "\" CASCADE");
            }
            Files.deleteIfExists(file.toPath());
        }
    }

    /**
     * 获取first值
     *
     * @param format 格式
     * @param file 文件
     * @param column 列
     * @return 处理结果
     * @throws Exception 异常
     */
    private Object firstValue(String format, File file, String column) throws Exception {
        return allValues(format, file).get(0).get(column);
    }

    /**
     * 判定导入值是否等价于空值，文本格式（csv/txt）无法区分 NULL 与空串，会读回空串。
     *
     * @param value 值
     */
    private static boolean isNullish(Object value) {
        if (value == null) {
            return true;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() || "null".equalsIgnoreCase(text);
    }

    /**
     * 获取all值列表
     *
     * @param format 格式
     * @param file 文件
     * @return 结果字符串
     * @throws Exception 异常
     */
    private List<Map<String, Object>> allValues(String format, File file) throws Exception {
        DBDataImportConfig config = new DBDataImportConfig();
        return switch (format) {
            case "json" -> {
                try (DBDataJsonTypeFileReader reader = new DBDataJsonTypeFileReader(file, config)) {
                    yield reader.readRecords(10_000);
                }
            }
            case "csv" -> {
                try (DBDataCsvTypeFileReader reader = new DBDataCsvTypeFileReader(file, config)) {
                    yield reader.readRecords(10_000);
                }
            }
            case "txt" -> {
                try (DBDataTxtTypeFileReader reader = new DBDataTxtTypeFileReader(file, config)) {
                    yield reader.readRecords(10_000);
                }
            }
            case "xml" -> {
                try (DBDataXmlTypeFileReader reader = new DBDataXmlTypeFileReader(file, config)) {
                    yield reader.readRecords(10_000);
                }
            }
            case "excel" -> {
                try (DBDataExcelTypeFileReader reader = new DBDataExcelTypeFileReader(file, config)) {
                    yield reader.readRecords(10_000);
                }
            }
            default -> throw new IllegalArgumentException(format);
        };
    }

    /**
     * 判断是否为Reachable
     *
     * @return 是否满足条件
     */
    private static boolean isReachable() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
