package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.JdbcDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 通用 JDBC 兼容模式数据导入/导出实库测试。
 * <p>
 * 验证导出（CSV/SQL/查询结果）、导入（CSV/JSON、追加/复制、遇错继续）在
 * 库作用域（MySQL）与「库.模式」作用域（PostgreSQL）下的完整链路。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcDataWorkflowLiveTest {

    /**
     * 对象下拉框等适配器操作依赖 JavaFX 控件，先启动 toolkit
     */
    @BeforeClass
    public static void startToolkit() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 判断端口是否可达
     *
     * @param port 端口
     * @return 是否可达
     */
    private static boolean reachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 打开通用 JDBC 客户端
     *
     * @param driverId 驱动 ID
     * @param version  驱动版本
     * @param url      JDBC URL
     * @param user     用户
     * @param password 密码
     * @param database 默认库
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open(String driverId, String version, String url,
                                        String user, String password, String database) throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("data-workflow-jdbc-it-" + driverId);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        if (database != null) {
            connect.setDatabase(database);
        }
        ShellJdbcHelper.setUrl(connect, url);
        ShellDBProviderConfig.select(connect, driverId, version, "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * 读取指定表的全部记录
     *
     * @param client   客户端
     * @param database 库名
     * @param schema   模式名
     * @param table    表名
     * @return 记录列表
     */
    private static List<JdbcRecord> records(ShellJdbcClient client, String database,
                                            String schema, String table) {
        DBRecordSelectParam<DBColumn, cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey> param =
                new DBRecordSelectParam<>(database, schema, table);
        param.columns(client.selectColumns(new DBColumnSelectParam(database, schema, table)));
        return client.selectRecords(param);
    }

    /**
     * 按主键查找记录
     *
     * @param records 记录列表
     * @param id      主键值
     * @return 记录，未找到返回 null
     */
    private static JdbcRecord byId(List<JdbcRecord> records, int id) {
        for (JdbcRecord record : records) {
            Object value = record.getValue("id");
            if (value instanceof Number number && number.intValue() == id) {
                return record;
            }
        }
        return null;
    }

    /**
     * 构造导出参数
     *
     * @param fileType 文件类型
     * @return 导出参数
     */
    private static ShellDataExportOptions exportOptions(String fileType) {
        ShellDataExportOptions options = new ShellDataExportOptions();
        options.setFileType(fileType);
        options.setFieldSeparator(",");
        options.setRecordSeparator("\n");
        options.setTxtIdentifier("\"");
        options.setIncludeTitle(true);
        options.setContinueWithError(false);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        return options;
    }

    /**
     * 构造导入参数
     *
     * @param fileType         文件类型
     * @param importMode       导入模式
     * @param continueOnErrors 遇错是否继续
     * @return 导入参数
     */
    private static ShellDataImportOptions importOptions(String fileType, String importMode, boolean continueOnErrors) {
        ShellDataImportOptions options = new ShellDataImportOptions();
        options.setFileType(fileType);
        options.setFieldSeparator(",");
        options.setRecordSeparator("\n");
        options.setTxtIdentifier("\"");
        options.setImportMode(importMode);
        options.setColumnIndex(0);
        options.setDataRowStarts(2);
        options.setContinueWithErrors(continueOnErrors);
        options.setDateFormat("yyyy-MM-dd HH:mm:ss");
        return options;
    }

    /**
     * 导出表到文件
     *
     * @param adapter  适配器
     * @param client   客户端
     * @param scope    作用域
     * @param database 库名
     * @param schema   模式名
     * @param table    表名
     * @param fileType 文件类型
     * @param path     导出路径
     * @return 消息列表
     * @throws Exception 异常
     */
    private static List<String> exportTable(ShellDataAdapter adapter, ShellJdbcClient client, String scope,
                                            String database, String schema, String table,
                                            String fileType, Path path) throws Exception {
        ShellDataExportTable exportTable = new ShellDataExportTable();
        exportTable.setName(table);
        exportTable.setSelected(true);
        exportTable.setFilePath(path.toString());
        exportTable.columns(client.selectColumns(new DBColumnSelectParam(database, schema, table)));
        List<ShellDataExportTable> tables = List.of(exportTable);
        List<String> messages = new ArrayList<>();
        cn.oyzh.fx.db.data.handler.DataExportHandler handler =
                adapter.createExportHandler(client, scope);
        handler.setMessageHandler(messages::add);
        adapter.applyExportHandler(handler, tables, exportOptions(fileType));
        handler.doAction();
        return messages;
    }

    /**
     * 导入文件到表
     *
     * @param adapter  适配器
     * @param client   客户端
     * @param scope    作用域
     * @param table    目标表
     * @param path     导入文件
     * @param options  导入参数
     * @return 消息列表
     * @throws Exception 异常
     */
    private static List<String> importFile(ShellDataAdapter adapter, ShellJdbcClient client, String scope,
                                           String table, Path path, ShellDataImportOptions options) throws Exception {
        ShellDataImportFile importFile = adapter.createImportFile(client, scope);
        importFile.setFile(path.toFile());
        importFile.setTargetTableName(table);
        List<ShellDataImportFile> files = List.of(importFile);
        List<String> messages = new ArrayList<>();
        cn.oyzh.fx.db.data.handler.DataImportHandler handler =
                adapter.createImportHandler(client, scope);
        handler.setMessageHandler(messages::add);
        adapter.applyImportHandler(handler, files, options);
        handler.doAction();
        return messages;
    }

    /**
     * 查询结果导出
     *
     * @param adapter  适配器
     * @param client   客户端
     * @param scope    作用域
     * @param database 库名
     * @param query    查询语句
     * @param path     导出路径
     * @return 消息列表
     * @throws Exception 异常
     */
    private static List<String> exportQuery(ShellDataAdapter adapter, ShellJdbcClient client, String scope,
                                            String database, String query, Path path) throws Exception {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(database, null, query);
        assertTrue("查询应成功: " + results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getFirst();
        assertTrue("查询结果应成功", result.isSuccess());
        ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
        exportTable.setSelected(true);
        exportTable.setName("query_result");
        exportTable.setFilePath(path.toString());
        exportTable.columns(result.columnList());
        exportTable.setRecords(result.getRecords());
        List<String> messages = new ArrayList<>();
        cn.oyzh.fx.db.data.handler.DataExportHandler handler =
                adapter.createExportHandler(client, scope);
        handler.setMessageHandler(messages::add);
        adapter.applyExportHandler(handler, List.of(exportTable), exportOptions("csv"));
        handler.doAction();
        return messages;
    }

    /**
     * MySQL：库作用域下的导出、查询导出、导入、复制模式与遇错继续。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mysqlExportImportWorkflow() throws Throwable {
        Assume.assumeTrue("MySQL not reachable", reachable(33306));
        String database = "easyshell_jdbc_data_it";
        String src = "t_src";
        String dst = "t_dst";
        Path dir = Files.createTempDirectory("easyshell-jdbc-data-it-");
        try (ShellJdbcClient client = open("mysql-6-or-later", "26.10.0",
                "jdbc:mysql://127.0.0.1:33306/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8",
                "root", "mysql@2026", database)) {
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
            try {
                String ddl = " (id INT PRIMARY KEY, name VARCHAR(32), amount DECIMAL(10,2), created DATETIME, memo VARCHAR(64))";
                client.executeSqlSimple(database, null, "CREATE TABLE `" + src + "`" + ddl);
                client.executeSqlSimple(database, null, "CREATE TABLE `" + dst + "`" + ddl);
                client.executeSqlSimple(database, null,
                        "INSERT INTO `" + src + "` VALUES "
                                + "(1, 'a,b', 12.50, '2026-12-20 10:20:30', 'x''y'),"
                                + "(2, 'b', 3.00, '2026-12-21 09:00:00', NULL),"
                                + "(3, 'c', 4.75, '2026-12-22 23:59:59', 'memo')");

                ShellDataAdapter adapter = ShellDataAdapters.of(client);
                assertNotNull(adapter);
                assertTrue("适配器应为 JdbcDataAdapter", adapter instanceof JdbcDataAdapter);

                // 适配器元数据接口
                List<? extends cn.oyzh.fx.db.DBName> tables =
                        adapter.objects(client, database, ShellDataObjectType.TABLE);
                assertTrue("表列表应包含源表", tables.stream().anyMatch(t -> src.equals(t.getName())));
                List<? extends DBColumn> columns =
                        adapter.columns(client, database, src);
                assertEquals("字段列表应完整", 5, columns.size());
                AtomicReference<FXComboBox<String>> comboRef = new AtomicReference<>();
                FXUtil.runWait(() -> comboRef.set(adapter.createObjectComboBox(client, database, src)));
                assertTrue("对象下拉框应包含源表", comboRef.get().getItems().contains(src));
                ShellDataExportTable origin = new ShellDataExportTable();
                assertSame("导出对象应原样透传", origin, adapter.wrapExportTable(origin));
                try {
                    adapter.createDumpHandler(client, database);
                    fail("通用 JDBC 不应提供转储");
                } catch (UnsupportedOperationException ignored) {
                }
                try {
                    adapter.createTransportHandler();
                    fail("通用 JDBC 不应提供传输");
                } catch (UnsupportedOperationException ignored) {
                }

                // CSV 导出
                Path csv = dir.resolve("src.csv");
                List<String> exportMessages = exportTable(adapter, client, database, database, null, src, "csv", csv);
                assertTrue("导出应包含结束消息: " + exportMessages,
                        exportMessages.contains("Export Finished"));
                String csvText = Files.readString(csv, StandardCharsets.UTF_8);
                assertTrue("CSV 应包含表头: " + csvText, csvText.contains("id") && csvText.contains("memo"));
                assertTrue("CSV 应包含特殊字符值: " + csvText, csvText.contains("a,b"));
                assertTrue("CSV 应包含日期值: " + csvText, csvText.contains("2026-12-20 10:20:30"));
                assertEquals("CSV 应有表头+3行数据", 4, csvText.lines().count());

                // 查询结果导出（仅选中列）
                Path queryCsv = dir.resolve("query.csv");
                List<String> queryMessages = exportQuery(adapter, client, database, database,
                        "SELECT id, name FROM `" + src + "` ORDER BY id", queryCsv);
                assertTrue("查询导出应包含结束消息: " + queryMessages,
                        queryMessages.contains("Export Finished"));
                String queryText = Files.readString(queryCsv, StandardCharsets.UTF_8);
                assertEquals("查询导出应有表头+3行数据", 4, queryText.lines().count());
                assertTrue("查询导出应包含选中列", queryText.contains("id") && queryText.contains("name"));
                assertFalse("查询导出不应包含未选中列", queryText.contains("memo"));

                // SQL 导出并重新执行验证字面量
                Path sql = dir.resolve("src.sql");
                List<String> sqlMessages = exportTable(adapter, client, database, database, null, src, "sql", sql);
                assertTrue("SQL 导出应包含结束消息: " + sqlMessages, sqlMessages.contains("Export Finished"));
                String sqlText = Files.readString(sql, StandardCharsets.UTF_8);
                assertTrue("SQL 导出应包含 INSERT: " + sqlText, sqlText.contains("INSERT INTO"));
                assertTrue("SQL 导出应使用驱动引号: " + sqlText, sqlText.contains("`" + src + "`"));
                client.executeSqlSimple(database, null, "DELETE FROM `" + src + "`");
                client.executeSqlSimple(database, null, sqlText);
                assertEquals("SQL 导出脚本应可回放", 3, records(client, database, null, src).size());

                // 视图导出：视图对象列表与视图分页导出
                client.executeSqlSimple(database, null,
                        "CREATE VIEW `v_src` AS SELECT id, name FROM `" + src + "`");
                List<? extends cn.oyzh.fx.db.DBName> viewObjects = adapter.exportViewObjects(client, database);
                assertTrue("视图对象列表应包含视图",
                        viewObjects.stream().anyMatch(v -> "v_src".equals(v.getName())));
                Path viewCsv = dir.resolve("view.csv");
                List<String> viewMessages = exportTable(adapter, client, database, database, null, "v_src", "csv", viewCsv);
                assertTrue("视图导出应包含结束消息: " + viewMessages,
                        viewMessages.contains("Export Finished"));
                String viewText = Files.readString(viewCsv, StandardCharsets.UTF_8);
                assertEquals("视图导出应有表头+3行数据", 4, viewText.lines().count());
                assertTrue("视图导出应包含视图字段: " + viewText, viewText.contains("id") && viewText.contains("name"));

                // 作用域列表：库作用域驱动应给出库名
                List<String> scopes = adapter.scopes(client);
                assertTrue("作用域列表应包含当前库: " + scopes, scopes.contains(database));

                // CSV 追加导入
                List<String> importMessages = importFile(adapter, client, database, dst, csv,
                        importOptions("csv", "1", false));
                assertTrue("导入应包含结束消息: " + importMessages, importMessages.contains("Import Finished"));
                List<JdbcRecord> dsRows = records(client, database, null, dst);
                assertEquals("CSV 导入应有 3 行", 3, dsRows.size());
                JdbcRecord row1 = byId(dsRows, 1);
                assertNotNull("应导入 id=1", row1);
                assertEquals("a,b", row1.getValue("name"));
                assertEquals(0, new BigDecimal("12.50")
                        .compareTo(new BigDecimal(String.valueOf(row1.getValue("amount")))));
                assertTrue("日期应还原: " + row1.getValue("created"),
                        String.valueOf(row1.getValue("created")).startsWith("2026-12-20"));
                assertEquals("x'y", row1.getValue("memo"));
                assertNotNull("应导入 id=2", byId(dsRows, 2));
                assertNotNull("应导入 id=3", byId(dsRows, 3));

                // 复制模式再次导入应清空后写入
                importFile(adapter, client, database, dst, csv, importOptions("csv", "2", false));
                assertEquals("复制模式后仍应为 3 行", 3, records(client, database, null, dst).size());

                // JSON 复制导入
                Path json = dir.resolve("copy.json");
                Files.writeString(json,
                        "[{\"id\":10,\"name\":\"json\",\"amount\":1.25,"
                                + "\"created\":\"2026-12-21 11:00:00\",\"memo\":null}]",
                        StandardCharsets.UTF_8);
                importFile(adapter, client, database, dst, json, importOptions("json", "2", false));
                List<JdbcRecord> jsonRows = records(client, database, null, dst);
                assertEquals("JSON 复制导入应有 1 行", 1, jsonRows.size());
                assertEquals("json", jsonRows.getFirst().getValue("name"));
                assertEquals(0, new BigDecimal("1.25")
                        .compareTo(new BigDecimal(String.valueOf(jsonRows.getFirst().getValue("amount")))));

                // 遇错继续：重复主键失败不影响后续正常行
                Path errorCsv = dir.resolve("error.csv");
                Files.writeString(errorCsv,
                        "id,name,amount,created,memo\n"
                                + "11,ok11,1.00,2026-12-23 01:00:00,a\n"
                                + "10,dup,2.00,2026-12-23 02:00:00,b\n"
                                + "12,ok12,3.00,2026-12-23 03:00:00,c\n",
                        StandardCharsets.UTF_8);
                List<String> errorMessages = importFile(adapter, client, database, dst, errorCsv,
                        importOptions("csv", "1", true));
                assertTrue("遇错导入应包含结束消息: " + errorMessages,
                        errorMessages.contains("Import Finished"));
                assertTrue("应输出错误消息: " + errorMessages,
                        errorMessages.stream().anyMatch(m -> m != null && (m.toLowerCase(Locale.ROOT)
                                .contains("duplicate") || m.contains("10"))));
                List<JdbcRecord> merged = records(client, database, null, dst);
                assertEquals("遇错继续应写入后续正常行", 3, merged.size());
                assertNotNull("已存在的 id=10 应保留", byId(merged, 10));
                assertNotNull("应写入 id=11", byId(merged, 11));
                assertNotNull("应写入 id=12", byId(merged, 12));
            } finally {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                }
            }
        } finally {
            deleteQuietly(dir);
        }
    }

    /**
     * PostgreSQL：库+模式作用域下的导出与导入。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlExportImportWorkflow() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String database = "postgres";
        String schema = "jdbc_data_it";
        String scope = database + "." + schema;
        String src = "t_src";
        String dst = "t_dst";
        Path dir = Files.createTempDirectory("easyshell-jdbc-pg-data-it-");
        try (ShellJdbcClient client = open("postgresql-42", "42.7.15",
                "jdbc:postgresql://127.0.0.1:15432/postgres", "postgres", "postgres@2026", database)) {
            client.executeSqlSimple(database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
            client.executeSqlSimple(database, null, "CREATE SCHEMA " + schema);
            try {
                String ddl = " (id INT PRIMARY KEY, name VARCHAR(32), price NUMERIC(10,2), active BOOLEAN, created TIMESTAMP)";
                client.executeSqlSimple(database, null, "CREATE TABLE " + schema + "." + src + ddl);
                client.executeSqlSimple(database, null, "CREATE TABLE " + schema + "." + dst + ddl);
                client.executeSqlSimple(database, null,
                        "INSERT INTO " + schema + "." + src + " VALUES "
                                + "(1, 'p''q', 3.50, true, '2026-12-20 08:30:00'),"
                                + "(2, 'r', 4.75, false, '2026-12-21 09:45:00')");

                ShellDataAdapter adapter = ShellDataAdapters.of(client);
                // CSV 导出（库.模式作用域）
                Path csv = dir.resolve("pg.csv");
                List<String> exportMessages = exportTable(adapter, client, scope, database, schema, src, "csv", csv);
                assertTrue("导出应包含结束消息: " + exportMessages,
                        exportMessages.contains("Export Finished"));
                String csvText = Files.readString(csv, StandardCharsets.UTF_8);
                assertEquals("CSV 应有表头+2行数据", 3, csvText.lines().count());
                assertTrue("CSV 应包含单引号文本: " + csvText, csvText.contains("p'q"));

                // SQL 导出应带模式限定
                Path sql = dir.resolve("pg.sql");
                exportTable(adapter, client, scope, database, schema, src, "sql", sql);
                String sqlText = Files.readString(sql, StandardCharsets.UTF_8);
                assertTrue("SQL 导出应带模式限定: " + sqlText,
                        sqlText.contains("\"" + schema + "\".\"" + src + "\""));
                assertTrue("SQL 导出布尔应为 TRUE/FALSE: " + sqlText,
                        sqlText.contains("TRUE") && sqlText.contains("FALSE"));

                // CSV 导入到同模式的目标表
                List<String> importMessages = importFile(adapter, client, scope, dst, csv,
                        importOptions("csv", "2", false));
                assertTrue("导入应包含结束消息: " + importMessages, importMessages.contains("Import Finished"));
                List<JdbcRecord> rows = records(client, database, schema, dst);
                assertEquals("CSV 导入应有 2 行", 2, rows.size());
                JdbcRecord row1 = byId(rows, 1);
                assertNotNull("应导入 id=1", row1);
                assertEquals("p'q", row1.getValue("name"));
                assertEquals(Boolean.TRUE, row1.getValue("active"));
                assertEquals(0, new BigDecimal("3.50")
                        .compareTo(new BigDecimal(String.valueOf(row1.getValue("price")))));
                assertTrue("日期应还原: " + row1.getValue("created"),
                        String.valueOf(row1.getValue("created")).startsWith("2026-12-20"));
                assertEquals(Boolean.FALSE, byId(rows, 2).getValue("active"));

                // JSON 复制导入（覆盖清空）
                Path json = dir.resolve("pg.json");
                Files.writeString(json,
                        "[{\"id\":3,\"name\":\"json\",\"price\":5.5,"
                                + "\"active\":true,\"created\":\"2026-12-22 07:00:00\"}]",
                        StandardCharsets.UTF_8);
                importFile(adapter, client, scope, dst, json, importOptions("json", "2", false));
                List<JdbcRecord> jsonRows = records(client, database, schema, dst);
                assertEquals("JSON 复制导入应有 1 行", 1, jsonRows.size());
                assertEquals("json", jsonRows.getFirst().getValue("name"));
                assertEquals(Boolean.TRUE, jsonRows.getFirst().getValue("active"));
            } finally {
                try {
                    client.executeSqlSimple(database, null, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
                } catch (Exception ignored) {
                }
            }
        } finally {
            deleteQuietly(dir);
        }
    }

    /**
     * 递归清理临时目录
     *
     * @param dir 目录
     */
    private static void deleteQuietly(Path dir) {
        try (var stream = Files.walk(dir)) {
            stream.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception ignored) {
                }
            });
        } catch (Exception ignored) {
        }
    }
}
