package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.data.h2.handler.ShellH2DataDumpHandler;
import cn.oyzh.easyshell.data.h2.handler.ShellH2DataExportHandler;
import cn.oyzh.easyshell.data.h2.handler.ShellH2DataImportHandler;
import cn.oyzh.easyshell.data.h2.handler.ShellH2DataRunSqlFileHandler;
import cn.oyzh.easyshell.data.h2.handler.ShellH2DataTransportHandler;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.h2.ShellH2ExecuteResult;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;

/**
 * H2 设计器与数据工具集成测试：ALTER 序列、克隆、导出、导入、dump、SQL 文件执行。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class H2DesignAndDataTest {

    static {
        // 单个测试类运行时不会经过应用启动流程，需手动初始化 JDBC Provider
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
    }

    private Path tempDir;

    /**
     * 初始化测试环境
     *
     * @throws Exception 异常
     */
    @Before
    public void setUp() throws Exception {
        this.tempDir = Files.createTempDirectory("easyshell-h2-data-test-");
    }

    /**
     * 清理测试环境
     *
     * @throws Exception 异常
     */
    @After
    public void tearDown() throws Exception {
        if (this.tempDir != null && Files.exists(this.tempDir)) {
            Files.walk(this.tempDir).sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    /**
     * 连接
     *
     * @param file 文件
     * @return 处理结果
     */
    private ShellConnect connect(Path file) {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        return connect;
    }

    /**
     * 表设计：建表 DDL、ALTER 序列（加列/改列/删列/重命名列）。
     */
    @Test
    public void testTableDesignAlter() throws Throwable {
        ShellH2Client client = new ShellH2Client(this.connect(this.tempDir.resolve("design")));
        client.start();
        try {
            client.executeSql(null, client.schema(), "CREATE TABLE t(id INT PRIMARY KEY, name VARCHAR(20))");
            client.executeSql(null, client.schema(), "ALTER TABLE t ADD COLUMN age INT");
            client.executeSql(null, client.schema(), "ALTER TABLE t ADD COLUMN score DECIMAL(10,2) DEFAULT 0");
            List<H2Column> columns = client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "t"));
            Assert.assertEquals(4, columns.size());

            client.executeSql(null, client.schema(), "ALTER TABLE t DROP COLUMN age");
            Assert.assertEquals(3, client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "t")).size());

            client.executeSql(null, client.schema(), "ALTER TABLE t RENAME COLUMN name TO full_name");
            List<String> names = client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "t")).stream().map(H2Column::getName).toList();
            // H2 未加引号标识符自动转为大写
            Assert.assertTrue(names.contains("FULL_NAME"));

            // CHECK 约束表
            client.executeSql(null, client.schema(), "CREATE TABLE ck(id INT PRIMARY KEY, v INT CHECK (v >= 0))");
            client.executeSql(null, client.schema(), "INSERT INTO ck VALUES(1, 1)");
            DBQueryResults<ShellH2ExecuteResult> violation = client.executeSql(null, client.schema(), "INSERT INTO ck VALUES(2, -1)");
            Assert.assertFalse(violation.isSuccess());
        } finally {
            client.close();
        }
    }

    /**
     * 导出、导入、dump、SQL 文件执行端到端。
     */
    @Test
    public void testExportImportDumpAndRunSqlFile() throws Throwable {
        ShellH2Client client = new ShellH2Client(this.connect(this.tempDir.resolve("data")));
        client.start();
        try {
            client.executeSql(null, client.schema(), "CREATE TABLE item (id INT PRIMARY KEY, name VARCHAR(20) NOT NULL)");
            client.executeSql(null, client.schema(), "CREATE INDEX idx_item_name ON item(name)");
            client.executeSql(null, client.schema(), "CREATE VIEW \"item_view\" AS SELECT \"ID\", \"NAME\" FROM item");
            client.executeSql(null, client.schema(), "INSERT INTO item VALUES(1, 'one'),(2, 'two')");
            Path directory = this.tempDir.resolve("out");
            Files.createDirectories(directory);

            // SQL 导出
            ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
            exportTable.setName("item");
            exportTable.columns(client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "item")));
            exportTable.setFilePath(directory.resolve("item.sql").toString());
            ShellH2DataExportHandler exportHandler = new ShellH2DataExportHandler(client, client.defaultDatabaseName());
            exportHandler.setFileType("sql");
            exportHandler.setTables(List.of(exportTable));
            exportHandler.doAction();
            Assert.assertTrue(Files.readString(directory.resolve("item.sql")).contains("INSERT INTO"));

            // CSV 导出
            exportTable.setFilePath(directory.resolve("item.csv").toString());
            exportHandler.setFileType("csv");
            exportHandler.doAction();
            Assert.assertTrue(Files.readString(directory.resolve("item.csv")).contains("one"));

            // 视图 CSV 导出
            ShellDBDataExportTable viewExportTable = new ShellDBDataExportTable();
            viewExportTable.setName("item_view");
            viewExportTable.columns(client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "item_view")));
            viewExportTable.setFilePath(directory.resolve("item-view.csv").toString());
            ShellH2DataExportHandler viewExportHandler = new ShellH2DataExportHandler(client, client.defaultDatabaseName());
            viewExportHandler.setFileType("csv");
            viewExportHandler.setTables(List.of(viewExportTable));
            viewExportHandler.doAction();
            Assert.assertTrue(Files.readString(directory.resolve("item-view.csv")).contains("one"));

            // CSV 导入
            client.executeSql(null, client.schema(), "CREATE TABLE imported (id INT PRIMARY KEY, name VARCHAR(20))");
            Path csv = directory.resolve("import.csv");
            Files.writeString(csv, "id,name\n3,three\n");
            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setClient(client);
            importFile.setFile(csv.toFile());
            importFile.setTargetTableName("imported");
            ShellH2DataImportHandler importHandler = new ShellH2DataImportHandler(client, client.defaultDatabaseName());
            importHandler.setContinueWithErrors(false);
            importHandler.setFileType("csv");
            importHandler.setFiles(List.of(importFile));
            importHandler.importMode("insert");
            importHandler.columnIndex(0);
            importHandler.dataRowStarts(1);
            importHandler.fieldSeparator(",");
            importHandler.doAction();
            Assert.assertEquals(1, client.selectRowCount("imported"));

            // dump 全库并恢复
            Path dump = directory.resolve("dump.sql");
            ShellH2DataDumpHandler dumpHandler = new ShellH2DataDumpHandler(client, client.defaultDatabaseName());
            dumpHandler.dumpFile(dump.toFile()).setDumpType((byte) 1).setDataType((byte) 0);
            dumpHandler.doAction();
            String dumpSql = Files.readString(dump);
            Assert.assertTrue(dumpSql.contains("CREATE "));
            Assert.assertTrue(dumpSql.contains(" TABLE "));

            Path restoreFile = this.tempDir.resolve("restore");
            ShellH2Client restore = new ShellH2Client(this.connect(restoreFile));
            restore.start();
            try {
                DBQueryResults<ShellH2ExecuteResult> restoreResults = restore.executeSql(null, restore.schema(), dumpSql);
                Assert.assertTrue("restore dump failed: " + restoreResults.getErrMsg(),
                        restoreResults.isSuccess());
                Assert.assertEquals(2, restore.selectRowCount("item"));
                Assert.assertNotNull(restore.selectView(restore.viewParam(null, null, "item_view")));
            } finally {
                restore.close();
            }

            // SQL 文件执行（IDENTITY 主键在省略 id 时自动生成）
            Path script = directory.resolve("run.sql");
            Files.writeString(script, "CREATE TABLE run_sql_table (id IDENTITY PRIMARY KEY, name VARCHAR(20));"
                    + "INSERT INTO run_sql_table(name) VALUES ('from script');"
                    + "INSERT INTO run_sql_table(name) VALUES ('from script 2');");
            ShellH2DataRunSqlFileHandler runHandler = new ShellH2DataRunSqlFileHandler(client, client.defaultDatabaseName());
            List<String> messages = new ArrayList<>();
            runHandler.setMessageHandler(messages::add);
            runHandler.file(script.toFile());
            runHandler.doAction();
            Assert.assertNotNull(client.selectTable(client.tableParam(null, null, "run_sql_table")));
            Assert.assertEquals(2, client.selectRowCount("run_sql_table"));
        } finally {
            client.close();
        }
    }

    /**
     * 测试JSON日期时间RoundTrip
     *
     * @throws Throwable 异常
     */
    @Test
    public void testJsonDateAndTimeRoundTrip() throws Throwable {
        ShellH2Client client = new ShellH2Client(
                this.connect(this.tempDir.resolve("json-date-time")));
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), """
                    CREATE TABLE JSON_SOURCE(
                        ID INT PRIMARY KEY,
                        EFFECTIVE_DATE DATE,
                        EFFECTIVE_TIME TIME,
                        CREATED_AT TIMESTAMP,
                        TIMEZONE_AT TIMESTAMP WITH TIME ZONE,
                        ENABLED BOOLEAN,
                        JSON_DATA JSON)
                    """);
            client.executeSqlSimple(null, client.schema(), """
                    INSERT INTO JSON_SOURCE VALUES(
                        1, DATE '2026-01-15', TIME '09:30:00',
                        TIMESTAMP '2026-11-28 19:11:29',
                        TIMESTAMP WITH TIME ZONE '2026-11-28 19:11:29+08:00',
                        TRUE, JSON '{"a":1}'),
                    (
                        2, NULL, NULL, NULL, NULL, FALSE, NULL)
                    """);
            Path json = this.tempDir.resolve("JSON_SOURCE.json");
            ShellDBDataExportTable exportTable = new ShellDBDataExportTable();
            exportTable.setName("JSON_SOURCE");
            exportTable.columns(client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "JSON_SOURCE")));
            exportTable.setFilePath(json.toString());
            ShellH2DataExportHandler export = new ShellH2DataExportHandler(client, "PUBLIC");
            export.setFileType("json");
            export.setTables(List.of(exportTable));
            export.doAction();
            String content = Files.readString(json);
            Assert.assertTrue(content, content.contains("\"2026-01-15\""));
            Assert.assertTrue(content, content.contains("\"09:30:00\""));
            Assert.assertTrue(content, content.contains("\"ENABLED\" : true"));
            Assert.assertTrue(content, content.contains("\"JSON_DATA\" : null"));

            client.executeSqlSimple(null, client.schema(), """
                    CREATE TABLE JSON_TARGET(
                        ID INT PRIMARY KEY,
                        EFFECTIVE_DATE DATE,
                        EFFECTIVE_TIME TIME,
                        CREATED_AT TIMESTAMP,
                        TIMEZONE_AT TIMESTAMP WITH TIME ZONE,
                        ENABLED BOOLEAN,
                        JSON_DATA JSON)
                    """);
            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setFile(json.toFile());
            importFile.setTargetTableName("JSON_TARGET");
            ShellH2DataImportHandler importHandler = new ShellH2DataImportHandler(client, "PUBLIC");
            importHandler.setFileType("json");
            importHandler.setFiles(List.of(importFile));
            importHandler.importMode("2");
            importHandler.doAction();

            DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, "PUBLIC");
            param.setDbName("PUBLIC");
            param.setTableName("JSON_TARGET");
            Assert.assertEquals(2, client.selectRecords(param).size());

            Path xml = this.tempDir.resolve("JSON_SOURCE.xml");
            ShellDBDataExportTable xmlExportTable = new ShellDBDataExportTable();
            xmlExportTable.setName("JSON_SOURCE");
            xmlExportTable.columns(client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "JSON_SOURCE")));
            xmlExportTable.setFilePath(xml.toString());
            ShellH2DataExportHandler xmlExport = new ShellH2DataExportHandler(client, "PUBLIC");
            xmlExport.setFileType("xml");
            xmlExport.setTables(List.of(xmlExportTable));
            xmlExport.doAction();

            client.executeSqlSimple(null, client.schema(), """
                    CREATE TABLE XML_TARGET(
                        ID INT PRIMARY KEY,
                        EFFECTIVE_DATE DATE,
                        EFFECTIVE_TIME TIME,
                        CREATED_AT TIMESTAMP,
                        TIMEZONE_AT TIMESTAMP WITH TIME ZONE,
                        ENABLED BOOLEAN,
                        JSON_DATA JSON)
                    """);
            ShellDataImportFile xmlImportFile = new ShellDataImportFile();
            xmlImportFile.setFile(xml.toFile());
            xmlImportFile.setTargetTableName("XML_TARGET");
            ShellH2DataImportHandler xmlImport = new ShellH2DataImportHandler(client, "PUBLIC");
            xmlImport.setFileType("xml");
            xmlImport.setFiles(List.of(xmlImportFile));
            xmlImport.importMode("2");
            xmlImport.doAction();
            param.setTableName("XML_TARGET");
            Assert.assertEquals(2, client.selectRecords(param).size());
        } finally {
            client.close();
        }
    }

    /**
     * 模式菜单对应的转储、SQL 文件执行与数据传输必须保持模式作用域。
     */
    @Test
    public void testSchemaScopedDumpRunAndTransport() throws Throwable {
        ShellH2Client source = new ShellH2Client(this.connect(this.tempDir.resolve("schema-source")));
        source.start();
        try {
            source.executeSqlSimple(null, source.schema(), "CREATE SCHEMA SRC");
            source.executeSqlSimple(null, source.schema(), "CREATE TABLE SRC.ITEM("
                    + "ID INT PRIMARY KEY, NAME VARCHAR(20) NOT NULL, QUANTITY BIGINT)");
            source.executeSqlSimple(null, source.schema(), "CREATE INDEX SRC.IDX_ITEM_NAME ON SRC.ITEM(NAME)");
            source.executeSqlSimple(null, source.schema(), "CREATE VIEW SRC.ITEM_VIEW AS "
                    + "SELECT \"E\".\"ID\", \"E\".\"NAME\" FROM SRC.ITEM \"E\"");
            source.executeSqlSimple(null, source.schema(), "INSERT INTO SRC.ITEM VALUES(1, 'one', 10)");
            H2Trigger trigger = new H2Trigger("TRG_SRC_ITEM");
            trigger.setPolicy("BEFORE INSERT");
            trigger.setDefinition("SELECT 1;");
            source.executeSqlSimple(null, "SRC", trigger.toCreateSql("ITEM"));

            Path dumpFile = this.tempDir.resolve("schema-dump.sql");
            ShellH2DataDumpHandler dumpHandler = new ShellH2DataDumpHandler(source, "SRC");
            dumpHandler.dumpFile(dumpFile.toFile()).setDumpType((byte) 1).setDataType((byte) 0);
            dumpHandler.doAction();
            String dumpSql = Files.readString(dumpFile);
            Assert.assertTrue(dumpSql, dumpSql.contains("CREATE SCHEMA IF NOT EXISTS \"SRC\""));
            Assert.assertTrue(dumpSql, dumpSql.contains("\"SRC\".\"ITEM\""));
            Assert.assertTrue(dumpSql, dumpSql.contains("INSERT INTO \"SRC\".\"ITEM\""));

            Path restoreFile = this.tempDir.resolve("schema-restore");
            ShellH2Client restore = new ShellH2Client(this.connect(restoreFile));
            restore.start();
            try {
                DBQueryResults<ShellH2ExecuteResult> restored = restore.executeSql(null, restore.schema(), dumpSql);
                Assert.assertTrue(restored.getErrMsg(), restored.isSuccess());
                DBRecordSelectParam<H2Column, H2RecordPrimaryKey> restoreParam =
                        new DBRecordSelectParam<H2Column, H2RecordPrimaryKey>("SRC", null);
                restoreParam.setTableName("ITEM");
                Assert.assertEquals(1, restore.selectRecords(restoreParam).size());
                Assert.assertNotNull(restore.selectView(restore.viewParam("SRC", null, "ITEM_VIEW")));
            } finally {
                restore.close();
            }

            Path script = this.tempDir.resolve("schema-run.sql");
            Files.writeString(script, "CREATE TABLE FROM_SCRIPT(ID INT PRIMARY KEY);"
                    + "INSERT INTO FROM_SCRIPT VALUES(2);");
            ShellH2DataRunSqlFileHandler runHandler = new ShellH2DataRunSqlFileHandler(source, "SRC");
            runHandler.file(script.toFile());
            runHandler.doAction();
            Assert.assertNotNull(source.selectTable(source.tableParam("SRC", null, "FROM_SCRIPT")));
            Assert.assertNull(source.selectTable(source.tableParam("PUBLIC", null, "FROM_SCRIPT")));

            Path targetFile = this.tempDir.resolve("schema-target");
            ShellH2Client target = new ShellH2Client(this.connect(targetFile));
            target.start();
            try {
                target.executeSqlSimple(null, target.schema(), "CREATE SCHEMA TGT");
                ShellH2DataTransportHandler transport = new ShellH2DataTransportHandler();
                transport.setSourceClient(source);
                transport.setTargetClient(target);
                transport.setSourceDatabase("SRC");
                transport.setTargetDatabase("TGT");
                DBDataTransportObject table = new DBDataTransportObject();
                table.setName("ITEM");
                transport.setTables(List.of(table));
                DBDataTransportObject view = new DBDataTransportObject();
                view.setName("ITEM_VIEW");
                transport.setViews(List.of(view));
                transport.doAction();
                DBRecordSelectParam<H2Column, H2RecordPrimaryKey> targetParam =
                        new DBRecordSelectParam<H2Column, H2RecordPrimaryKey>("TGT", null);
                targetParam.setTableName("ITEM");
                Assert.assertEquals(1, target.selectRecords(targetParam).size());
                Assert.assertNotNull(target.selectView(target.viewParam("TGT", null, "ITEM_VIEW")));
                Assert.assertEquals(1, target.selectTriggers(DBTriggerSelectParam.of("TGT", null, "ITEM")).size());
                DBQueryResults<ShellH2ExecuteResult> viewResult =
                        target.executeSql(null, target.schema(), "SELECT * FROM TGT.ITEM_VIEW");
                Assert.assertTrue(viewResult.getErrMsg(), viewResult.isSuccess());
                Assert.assertEquals(1, viewResult.getResults().getFirst()
                        .getRecords().size());
            } finally {
                target.close();
            }
        } finally {
            source.close();
        }
    }

    /**
     * 测试RunDumpInto目标SchemaRewrites来源Schema
     *
     * @throws Throwable 异常
     */
    @Test
    public void testRunDumpIntoTargetSchemaRewritesSourceSchema() throws Throwable {
        ShellH2Client client = new ShellH2Client(
                this.connect(this.tempDir.resolve("schema-rewrite")));
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA SRC");
            client.executeSqlSimple(null, client.schema(),
                    "CREATE TABLE SRC.ITEM(ID INT PRIMARY KEY, NAME VARCHAR(20))");
            client.executeSqlSimple(null, client.schema(), "INSERT INTO SRC.ITEM VALUES(1, 'public-value')");
            client.executeSqlSimple(null, client.schema(),
                    "CREATE VIEW SRC.ITEM_VIEW AS SELECT ID, NAME FROM SRC.ITEM");
            H2Trigger sourceTrigger = new H2Trigger("TRG_SRC_ITEM");
            sourceTrigger.setPolicy("BEFORE INSERT");
            sourceTrigger.setDefinition("SELECT 1;");
            client.executeSqlSimple(null, "SRC", sourceTrigger.toCreateSql("ITEM"));

            Path dumpFile = this.tempDir.resolve("source-schema.sql");
            ShellH2DataDumpHandler dump = new ShellH2DataDumpHandler(client, "SRC");
            dump.dumpFile(dumpFile.toFile()).setDumpType((byte) 1).setDataType((byte) 0);
            dump.doAction();
            String dumpSql = Files.readString(dumpFile);
            Assert.assertTrue(dumpSql, dumpSql.contains(
                    "-- EasyShell H2 source schema: \"SRC\""));
            Assert.assertTrue(dumpSql, dumpSql.contains("\"SRC\".\"ITEM\""));

            ShellH2DataRunSqlFileHandler run = new ShellH2DataRunSqlFileHandler(client, "TGT");
            run.file(dumpFile.toFile());
            run.doAction();

            DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, "TGT");
            param.setDbName("TGT");
            param.setTableName("ITEM");
            Assert.assertEquals(1, client.selectRecords(param).size());
            Assert.assertNotNull(client.selectView(client.viewParam("TGT", null, "ITEM_VIEW")));
            Assert.assertEquals(1, client.selectTriggers(DBTriggerSelectParam.of("TGT", null, "ITEM")).size());
            Assert.assertNull(client.selectTable(client.tableParam("PUBLIC", null, "ITEM")));
        } finally {
            client.close();
        }
    }

    /**
     * 测试RunSQL文件ReplacesExistingTrigger
     *
     * @throws Throwable 异常
     */
    @Test
    public void testRunSqlFileReplacesExistingTrigger() throws Throwable {
        ShellH2Client client = new ShellH2Client(
                this.connect(this.tempDir.resolve("trigger-rerun")));
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA TGT");
            client.executeSqlSimple(null, client.schema(),
                    "CREATE TABLE TGT.ITEM(ID INT PRIMARY KEY)");
            H2Trigger trigger = new H2Trigger("TRG_ITEM");
            trigger.setPolicy("BEFORE INSERT");
            trigger.setDefinition("SELECT 1;");
            String triggerSql = trigger.toCreateSql("ITEM");
            client.executeSqlSimple(null, "TGT", triggerSql);

            Path script = this.tempDir.resolve("trigger.sql");
            Files.writeString(script, triggerSql);
            ShellH2DataRunSqlFileHandler run = new ShellH2DataRunSqlFileHandler(client, "TGT");
            List<String> messages = new ArrayList<>();
            run.setMessageHandler(messages::add);
            run.file(script.toFile());
            run.doAction();

            Assert.assertEquals(1, client.selectTriggers(DBTriggerSelectParam.of("TGT", null, "ITEM")).size());
            Assert.assertFalse(messages.toString(),
                    messages.stream().anyMatch(item -> item.contains("already exists")));
        } finally {
            client.close();
        }
    }

    /**
     * 测试ImportFailureIncrementsFailure数量
     *
     * @throws Throwable 异常
     */
    @Test
    public void testImportFailureIncrementsFailureCount() throws Throwable {
        ShellH2Client client = new ShellH2Client(
                this.connect(this.tempDir.resolve("import-failure-count")));
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE TABLE IMPORT_TARGET(ID INT PRIMARY KEY)");
            client.executeSqlSimple(null, client.schema(), "INSERT INTO IMPORT_TARGET VALUES(1)");
            Path json = this.tempDir.resolve("IMPORT_TARGET.json");
            Files.writeString(json, "[{\"ID\":1}]");
            ShellDataImportFile importFile = new ShellDataImportFile();
            importFile.setFile(json.toFile());
            importFile.setTargetTableName("IMPORT_TARGET");

            List<Long> counts = java.util.Collections.synchronizedList(new ArrayList<>());
            ShellH2DataImportHandler importHandler = new ShellH2DataImportHandler(client, "PUBLIC") {
                @Override
                public void processed(long processed) {
                    counts.add(processed);
                }
            };
            importHandler.setFileType("json");
            importHandler.setFiles(List.of(importFile));
            importHandler.importMode("1");
            importHandler.setContinueWithErrors(true);
            importHandler.doAction();

            Assert.assertTrue(counts.toString(), counts.contains(-1L));
        } finally {
            client.close();
        }
    }

    /**
     * 测试TransportTriggerBetweenSchemasInSame数据库
     *
     * @throws Throwable 异常
     */
    @Test
    public void testTransportTriggerBetweenSchemasInSameDatabase() throws Throwable {
        ShellH2Client client = new ShellH2Client(
                this.connect(this.tempDir.resolve("same-database-transport")));
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA SRC");
            client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA TGT");
            client.executeSqlSimple(null, client.schema(),
                    "CREATE TABLE SRC.ITEM(ID INT PRIMARY KEY, NAME VARCHAR(20))");
            client.executeSqlSimple(null, client.schema(), "INSERT INTO SRC.ITEM VALUES(1, 'one')");
            H2Trigger trigger = new H2Trigger("TRG_ITEM");
            trigger.setPolicy("BEFORE INSERT");
            trigger.setDefinition("SELECT 1;");
            client.executeSqlSimple(null, "SRC", trigger.toCreateSql("ITEM"));

            ShellH2DataTransportHandler transport = new ShellH2DataTransportHandler();
            transport.setSourceClient(client);
            transport.setTargetClient(client);
            transport.setSourceDatabase("SRC");
            transport.setTargetDatabase("TGT");
            DBDataTransportObject table = new DBDataTransportObject();
            table.setName("ITEM");
            transport.setTables(List.of(table));
            transport.doAction();

            DBRecordSelectParam<H2Column, H2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, "TGT");
            param.setDbName("TGT");
            param.setTableName("ITEM");
            Assert.assertEquals(1, client.selectRecords(param).size());
            Assert.assertEquals(1, client.selectTriggers(DBTriggerSelectParam.of("TGT", null, "ITEM")).size());
        } finally {
            client.close();
        }
    }

    /**
     * 表克隆保留结构与数据。
     */
    @Test
    public void testCloneAndRename() throws Throwable {
        ShellH2Client client = new ShellH2Client(this.connect(this.tempDir.resolve("clone")));
        client.start();
        try {
            client.executeSql(null, client.schema(), "CREATE TABLE src(id INT PRIMARY KEY, name VARCHAR(20))");
            client.executeSql(null, client.schema(), "CREATE INDEX idx_src_name ON src(name)");
            client.executeSql(null, client.schema(), "INSERT INTO src VALUES(1, 'a'),(2, 'b')");

            client.cloneTable(new DBCloneParam(null, client.schema(), "src", "dst", true));
            Assert.assertEquals(2, client.selectRowCount("dst"));
            H2Table dst = client.selectTable(client.tableParam(null, null, "dst"));
            Assert.assertNotNull(dst);
            Assert.assertNotNull(client.selectTable(client.tableParam(null, null, "dst")));

            client.renameTable(new DBRenameParam(null, null, "dst", "dst2"));
            Assert.assertNotNull(client.selectTable(client.tableParam(null, null, "dst2")));
            Assert.assertNull(client.selectTable(client.tableParam(null, null, "dst")));
        } finally {
            client.close();
        }
    }

    /**
     * H2 表设计：索引变更随 alterTable 一起提交，CREATE 失败时旧索引必须保留。
     */
    @Test
    public void testIndexPreservedWhenAlertFails() throws Throwable {
        ShellH2Client client = new ShellH2Client(this.connect(this.tempDir.resolve("alert-index")));
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE TABLE t(id INT PRIMARY KEY, name VARCHAR(20))");
            client.executeSqlSimple(null, client.schema(), "CREATE INDEX idx_name ON t(name)");
            client.executeSqlSimple(null, client.schema(), "INSERT INTO t(id, name) VALUES (1, 'dup'), (2, 'dup')");
            Assert.assertEquals(1, client.selectIndexes(client.indexesParam(null, client.schema(), "t")).size());

            H2Index index = new H2Index();
            index.setName("idx_name");
            index.setOriginalName("idx_name");
            index.setOriginalDefinition("CREATE INDEX idx_name ON t(name)");
            index.setDefinition("CREATE UNIQUE INDEX idx_name ON t(name)");

            H2Table target = new H2Table();
            target.setName("t");
            target.setSchema(client.schema());
            target.setOriginalName("t");
            DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(target);
            param.setTable(target);
            param.setColumns(DBColumns.of(client.selectColumns(new DBColumnSelectParam(null, client.schema(), "t"))));
            param.setIndexes(DBIndexs.of(List.of(index)));

            try {
                client.alertTable(param);
                Assert.fail("重复数据下创建唯一索引应当失败");
            } catch (Exception expected) {
                // 预期失败
            }
            Assert.assertEquals("修改失败不应导致索引丢失", 1,
                    client.selectIndexes(client.indexesParam(null, client.schema(), "t")).size());
        } finally {
            client.close();
        }
    }
}
