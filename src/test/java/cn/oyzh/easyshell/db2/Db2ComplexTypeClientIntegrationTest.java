package cn.oyzh.easyshell.db2;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataExportHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataImportHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataRunSqlFileHandler;
import cn.oyzh.easyshell.data.db2.handler.ShellDb2DataTransportHandler;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.db2.object.Db2TypeDefinition;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * DB2 复杂类型完整数据库能力集成测试。
 *
 * <p>所有表数据操作都从 {@link ShellDb2Client} 公共入口发起，覆盖查询、视图、
 * 记录新增/修改/删除、各格式导入导出和跨模式传输。</p>
 *
 * @author oyzh
 * @since 2026-11-30
 */
public class Db2ComplexTypeClientIntegrationTest {

    private static JdbcDriver testDriver;

    private static final String HOST = property("db2.host", "DB2_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("db2.port", "DB2_PORT", "15000"));
    private static final String DATABASE = property("db2.database", "DB2_DATABASE", "TESTDB");
    private static final String USER = property("db2.user", "DB2_USER", "db2inst1");
    private static final String PASSWORD = property("db2.password", "DB2_PASSWORD", "easyshell");
    private static final String SOURCE_SCHEMA = "ESDB2SRC";
    private static final String TARGET_SCHEMA = "ESDB2DST";
    private static final String TABLE = "COMPLEX_TYPES";
    private static final String VIEW = "COMPLEX_TYPES_VIEW";

    private static ShellDb2Client sourceClient;
    private static ShellDb2Client targetClient;
    private static JdbcDriverManager testDriverManager;
    private static Path workDirectory;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(HOST, PORT));
        ShellDb2ColumnUtil.init();

        Path driverJar = Path.of(Class.forName("com.ibm.db2.jcc.DB2Driver")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        Path driverRoot = Files.createTempDirectory("easyshell-db2-provider-");
        JdbcDriverRegistry registry = new JdbcDriverRegistry(
                driverRoot.resolve("drivers"), ShellJdbcDriverContext.SEED_RESOURCE);
        testDriverManager = new JdbcDriverManager(registry);
        JdbcDriver driver = testDriverManager.importCustom(
                "DB2 integration driver", driverJar, "com.ibm.db2.jcc.DB2Driver", "DB2");
        assertNotNull(driver);
        testDriver = driver;
        DBConnManager.configureProvider(testDriverManager, ignored -> {
        });

        sourceClient = openClient();
        targetClient = openClient();
        createSchema(sourceClient, SOURCE_SCHEMA);
        createSchema(targetClient, TARGET_SCHEMA);
        workDirectory = Files.createTempDirectory("easyshell-db2-complex-");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (sourceClient != null) {
                dropObject(sourceClient, SOURCE_SCHEMA, VIEW, "VIEW");
                dropObject(sourceClient, SOURCE_SCHEMA, TABLE, "TABLE");
                dropSchema(sourceClient, SOURCE_SCHEMA);
                sourceClient.close();
            }
            if (targetClient != null) {
                dropObject(targetClient, TARGET_SCHEMA, VIEW, "VIEW");
                dropObject(targetClient, TARGET_SCHEMA, TABLE, "TABLE");
                dropSchema(targetClient, TARGET_SCHEMA);
                targetClient.close();
            }
        } finally {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        }
    }

    /**
     * 重置Tables
     */
    @Before
    public void resetTables() {
        resetComplexTable(sourceClient, SOURCE_SCHEMA, true);
        resetComplexTable(targetClient, TARGET_SCHEMA, false);
    }

    /**
     * 执行queriesSearchesComplex表视图Through客户端条目处理
     */
    @Test
    public void queriesAndSearchesComplexTableAndViewThroughClientEntry() {
        Db2Record inserted = insertSeed(sourceClient, SOURCE_SCHEMA);
        long id = number(inserted.getValue("ID")).longValue();

        DBQueryResults<ShellDb2ExecuteResult> results = sourceClient.executeSql(null,
                SOURCE_SCHEMA,
                "SELECT * FROM \"" + SOURCE_SCHEMA + "\".\"" + TABLE + "\" ORDER BY \"ID\"");
        assertTrue(results.getErrMsg(), results.isSuccess());
        ShellDb2ExecuteResult queryResult = results.getResults().getFirst();
        assertTrue(queryResult.isSuccess());
        assertEquals(1, queryResult.getCount());
        assertEquals(TABLE, queryResult.tableName());
        assertTrue(queryResult.isUpdatable());
        assertValues(seedValues(), queryResult.getRecords().getFirst());
        assertGeneratedColumn(queryResult.getRecords().getFirst());
        assertVirtualText(queryResult.getRecords().getFirst(), "alpha O'Reilly 中文 😀");

        DBColumns<Db2Column> viewColumns = DBColumns.of(
                sourceClient.viewColumns(new DBColumnSelectParam(null, SOURCE_SCHEMA, VIEW)));
        assertNotNull(viewColumns.column("CLOB_VALUE"));
        assertNotNull(viewColumns.column("BLOB_VALUE"));
        assertTrue(viewColumns.column("XML_VALUE").isXmlType());
        assertEquals(1, viewColumns.primaryKeys().size());
        assertTrue(viewColumns.column("ID").isPrimaryKey());
        assertTrue(viewColumns.column("VIRTUAL_TEXT").isGenerated());
        assertFalse(viewColumns.column("VIRTUAL_TEXT").isDmlWritable());
        assertNotNull(viewColumns.column("VIRTUAL_TEXT").getGeneratedExpression());
        assertEquals(18, viewColumns.column("DECIMAL_VALUE").getSize().intValue());
        assertEquals(4, viewColumns.column("DECIMAL_VALUE").getDigits().intValue());
        assertTrue(viewColumns.column("DECIMAL_VALUE").supportDigits());
        assertFalse(viewColumns.column("DECIMAL_VALUE").supportInteger());
        assertEquals(16, viewColumns.column("DECFLOAT_VALUE").getSize().intValue());
        assertNull(viewColumns.column("DECFLOAT_VALUE").getDigits());
        assertTrue(viewColumns.column("DECFLOAT_VALUE").supportDigits());
        assertFalse(viewColumns.column("DECFLOAT_VALUE").supportInteger());
        List<Db2Record> viewRecords = viewRecords(sourceClient,
                SOURCE_SCHEMA, VIEW, 0L, 10L, null, viewColumns);
        assertEquals(1, viewRecords.size());
        assertEquals(id, number(viewRecords.getFirst().getValue("ID")).longValue());
        assertValues(seedValues(), viewRecords.getFirst());
        assertVirtualText(viewRecords.getFirst(), "alpha O'Reilly 中文 😀");

        DBQueryResults<ShellDb2ExecuteResult> viewQuery = sourceClient.executeSql(null,
                SOURCE_SCHEMA,
                "SELECT * FROM \"" + SOURCE_SCHEMA + "\".\"" + VIEW + "\"");
        assertTrue(viewQuery.getErrMsg(), viewQuery.isSuccess());
        assertEquals(1, viewQuery.getResults().getFirst().getCount());
        assertValues(seedValues(), viewQuery.getResults().getFirst().getRecords().getFirst());
        assertVirtualText(viewQuery.getResults().getFirst().getRecords().getFirst(),
                "alpha O'Reilly 中文 😀");
    }

    /**
     * 执行editsEveryComplex列Through客户端条目处理
     */
    @Test
    public void editsEveryComplexColumnThroughClientEntry() {
        Db2Record inserted = insertSeed(sourceClient, SOURCE_SCHEMA);
        long id = number(inserted.getValue("ID")).longValue();
        Db2Record editable = loadSingle(sourceClient, SOURCE_SCHEMA, id);

        Map<String, Object> updatedValues = updatedValues();
        for (Map.Entry<String, Object> entry : updatedValues.entrySet()) {
            Db2Column column = editable.getColumns().column(entry.getKey());
            assertNotNull(entry.getKey(), column);
            assertTrue(entry.getKey(), column.isDmlWritable());
            editable.putValue(column, entry.getValue());
            editable.getProperty(entry.getKey()).setChanged(true);
        }

        Db2RecordPrimaryKey primaryKey = primaryKey(editable, id);
        DBRecordUpdateParam<Db2RecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(null, SOURCE_SCHEMA);
        updateParam.setSchema(SOURCE_SCHEMA);
        updateParam.setTableName(TABLE);
        updateParam.setRecord(editable.getOriginalRecordData());
        updateParam.setUpdateRecord(editable.getChangedRecordData());
        updateParam.setPrimaryKey(primaryKey);
        assertEquals(1, sourceClient.updateRecord(updateParam));

        Db2Record updated = loadSingle(sourceClient, SOURCE_SCHEMA, id);
        assertValues(updatedValues, updated);
        assertGeneratedColumn(updated);
        assertVirtualText(updated, "beta O'Reilly 更新 😀");

        Db2RecordPrimaryKey refreshPrimaryKey = primaryKey(updated, id);
        refreshPrimaryKey.setData(java.math.BigInteger.valueOf(id));
        DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> refreshParam = new DBRecordSelectParam<>(null, SOURCE_SCHEMA);
        refreshParam.setSchema(SOURCE_SCHEMA);
        refreshParam.setTableName(TABLE);
        refreshParam.setPrimaryKey(refreshPrimaryKey);
        assertValues(updatedValues, sourceClient.selectRecord(refreshParam));

        Db2Record binaryEditable = loadSingle(sourceClient, SOURCE_SCHEMA, id);
        Db2Column binaryColumn = binaryEditable.getColumns().column("BINARY_VALUE");
        binaryEditable.putValue(binaryColumn, new byte[]{1, 2});
        binaryEditable.getProperty("BINARY_VALUE").setChanged(true);
        Db2RecordPrimaryKey binaryPrimaryKey = primaryKey(binaryEditable, id);
        DBRecordUpdateParam<Db2RecordPrimaryKey> binaryUpdate = new DBRecordUpdateParam<>(null, SOURCE_SCHEMA);
        binaryUpdate.setSchema(SOURCE_SCHEMA);
        binaryUpdate.setTableName(TABLE);
        binaryUpdate.setUpdateRecord(binaryEditable.getChangedRecordData());
        binaryUpdate.setPrimaryKey(binaryPrimaryKey);
        assertEquals(1, sourceClient.updateRecord(binaryUpdate));
        assertArrayEquals(new byte[]{1, 2, 0, 0, 0, 0, 0, 0},
                (byte[]) loadSingle(sourceClient, SOURCE_SCHEMA, id).getValue("BINARY_VALUE"));

        Db2Record oversized = loadSingle(sourceClient, SOURCE_SCHEMA, id);
        oversized.putValue("BINARY_VALUE", new byte[]{1, 2, 3, 4, 5, 6, 7, 8, 9});
        oversized.getProperty("BINARY_VALUE").setChanged(true);
        DBRecordUpdateParam<Db2RecordPrimaryKey> oversizedUpdate = new DBRecordUpdateParam<>(null, SOURCE_SCHEMA);
        oversizedUpdate.setSchema(SOURCE_SCHEMA);
        oversizedUpdate.setTableName(TABLE);
        oversizedUpdate.setUpdateRecord(oversized.getChangedRecordData());
        oversizedUpdate.setPrimaryKey(primaryKey(oversized, id));
        try {
            sourceClient.updateRecord(oversizedUpdate);
            throw new AssertionError("oversized BINARY value should fail before SQL execution");
        } catch (ShellException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains("BINARY_VALUE"));
            assertTrue(ex.getMessage(), ex.getMessage().contains("BINARY(8)"));
        }

        DBRecordDeleteParam<Db2RecordPrimaryKey> deleteParam = new DBRecordDeleteParam<>(null, SOURCE_SCHEMA);
        deleteParam.setSchema(SOURCE_SCHEMA);
        deleteParam.setTableName(TABLE);
        deleteParam.setPrimaryKey(primaryKey(updated, id));
        assertEquals(1, sourceClient.deleteRecord(deleteParam));
        assertTrue(selectRows(sourceClient, SOURCE_SCHEMA).isEmpty());
    }

    /**
     * 执行rejectsOut范围DecimalThrough视图BeforeJdbcConversion处理
     */
    @Test
    public void rejectsOutOfRangeDecimalThroughViewBeforeJdbcConversion() {
        Db2Record inserted = insertSeed(sourceClient, SOURCE_SCHEMA);
        long id = number(inserted.getValue("ID")).longValue();
        DBColumns<Db2Column> viewColumns = DBColumns.of(
                sourceClient.viewColumns(new DBColumnSelectParam(null, SOURCE_SCHEMA, VIEW)));

        Db2Record invalid = viewRecords(sourceClient,
                SOURCE_SCHEMA, VIEW, 0L, 10L, null, viewColumns).getFirst();
        invalid.putValue("DECIMAL_VALUE", new BigDecimal("-1.0E14"));
        invalid.getProperty("DECIMAL_VALUE").setChanged(true);
        DBRecordUpdateParam<Db2RecordPrimaryKey> invalidUpdate = new DBRecordUpdateParam<>(null, SOURCE_SCHEMA);
        invalidUpdate.setSchema(SOURCE_SCHEMA);
        invalidUpdate.setTableName(VIEW);
        invalidUpdate.setUpdateRecord(invalid.getChangedRecordData());
        invalidUpdate.setPrimaryKey(primaryKey(invalid, id));
        try {
            sourceClient.updateRecord(invalidUpdate);
            throw new AssertionError("out-of-range DECIMAL should fail before JDBC binding");
        } catch (ShellException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("DECIMAL_VALUE"));
            assertTrue(expected.getMessage(), expected.getMessage().contains("DECIMAL(18,4)"));
            assertFalse(expected.getMessage(), expected.getMessage().contains("-4220"));
        }

        Db2Record boundary = viewRecords(sourceClient,
                SOURCE_SCHEMA, VIEW, 0L, 10L, null, viewColumns).getFirst();
        BigDecimal boundaryValue = new BigDecimal("-99999999999999.9999");
        boundary.putValue("DECIMAL_VALUE", boundaryValue);
        boundary.getProperty("DECIMAL_VALUE").setChanged(true);
        DBRecordUpdateParam<Db2RecordPrimaryKey> boundaryUpdate = new DBRecordUpdateParam<>(null, SOURCE_SCHEMA);
        boundaryUpdate.setSchema(SOURCE_SCHEMA);
        boundaryUpdate.setTableName(VIEW);
        boundaryUpdate.setUpdateRecord(boundary.getChangedRecordData());
        boundaryUpdate.setPrimaryKey(primaryKey(boundary, id));
        assertEquals(1, sourceClient.updateRecord(boundaryUpdate));
        assertEquals(0, boundaryValue.compareTo((BigDecimal) viewRecords(sourceClient,
                SOURCE_SCHEMA, VIEW, 0L, 10L, null, viewColumns)
                .getFirst().getValue("DECIMAL_VALUE")));
    }

    /**
     * 执行insertsUiStyle记录UsingMaterialized列Defaults处理
     */
    @Test
    public void insertsUiStyleRecordUsingMaterializedColumnDefaults() {
        DBColumns<Db2Column> columns = new DBColumns<>(sourceClient.selectColumns(
                new DBColumnSelectParam(SOURCE_SCHEMA, SOURCE_SCHEMA, TABLE)));
        Db2Column emptyString = columns.column("EMPTY_STRING");
        Db2Column createdAt = columns.column("CREATED_AT");
        assertFalse(emptyString.getDefaultValue() instanceof java.sql.Clob);
        assertFalse(createdAt.getDefaultValue() instanceof java.sql.Clob);
        assertEquals("", emptyString.getDefaultValue());
        assertTrue(createdAt.getDefaultValue().toString().contains("CURRENT TIMESTAMP"));

        // 复现记录页 addRecord 的行为：新建记录取字段默认值，然后仅填写普通字段。
        Db2Record record = new Db2Record(columns);
        for (Db2Column column : columns) {
            Object value = null;
            if (column.supportDefaultValue() && !column.isAutoIncrement()
                    && !column.isDefaultValueSequence()) {
                value = column.getDefaultValue();
            }
            record.putValue(column, value);
        }
        record.putValue("VARCHAR_VALUE", "ui-default-row");

        Db2RecordPrimaryKey primaryKey = new Db2RecordPrimaryKey();
        primaryKey.init(columns.column("ID"), record);
        DBRecordInsertParam<Db2RecordPrimaryKey> param = new DBRecordInsertParam<>(null, SOURCE_SCHEMA);
        param.setSchema(SOURCE_SCHEMA);
        param.setTableName(TABLE);
        param.setRecord(record.getRecordData());
        param.setPrimaryKey(primaryKey);
        assertEquals(1, sourceClient.insertRecord(param));

        assertNotNull(primaryKey.getReturnData());
        Db2Record inserted = loadSingle(sourceClient, SOURCE_SCHEMA,
                number(primaryKey.getReturnData()).longValue());
        assertEquals("ui-default-row", inserted.getValue("VARCHAR_VALUE"));
        assertEquals("", inserted.getValue("EMPTY_STRING"));
        assertNull(inserted.getValue("CLOB_VALUE"));
        assertGeneratedColumn(inserted);
        assertVirtualText(inserted, "ui-default-row");
    }

    /**
     * 执行insertsUiStyle记录Through视图UsingInheritedDefaults处理
     */
    @Test
    public void insertsUiStyleRecordThroughViewUsingInheritedDefaults() {
        DBColumns<Db2Column> columns = DBColumns.of(
                sourceClient.viewColumns(new DBColumnSelectParam(null, SOURCE_SCHEMA, VIEW)));
        assertEquals("CURRENT TIMESTAMP", columns.column("CREATED_AT").getDefaultValue());
        assertTrue(columns.column("ID").isAutoIncrement());

        Db2Record record = new Db2Record(columns);
        for (Db2Column column : columns) {
            Object value = null;
            if (column.supportDefaultValue() && !column.isAutoIncrement()
                    && !column.isDefaultValueSequence()) {
                value = column.getDefaultValue();
            }
            record.putValue(column, value);
        }
        record.putValue("VARCHAR_VALUE", "view-default-row");

        Db2RecordPrimaryKey primaryKey = new Db2RecordPrimaryKey();
        primaryKey.init(columns.column("ID"), record);
        DBRecordInsertParam<Db2RecordPrimaryKey> param = new DBRecordInsertParam<>(null, SOURCE_SCHEMA);
        param.setSchema(SOURCE_SCHEMA);
        param.setTableName(VIEW);
        param.setRecord(record.getRecordData());
        param.setPrimaryKey(primaryKey);
        assertEquals(1, sourceClient.insertRecord(param));
        assertNotNull(primaryKey.getReturnData());

        Db2Record inserted = loadSingle(sourceClient, SOURCE_SCHEMA,
                number(primaryKey.getReturnData()).longValue());
        assertEquals("view-default-row", inserted.getValue("VARCHAR_VALUE"));
        assertNotNull(inserted.getValue("CREATED_AT"));
        assertGeneratedColumn(inserted);
        assertVirtualText(inserted, "view-default-row");
    }

    /**
     * 执行createsGenerated列表Through客户端条目处理
     */
    @Test
    public void createsGeneratedColumnTableThroughClientEntry() {
        String tableName = "GENERATED_TYPES";
        dropObject(sourceClient, SOURCE_SCHEMA, tableName, "TABLE");
        try {
            Db2Table table = new Db2Table();
            table.setSchema(SOURCE_SCHEMA);
            table.setName(tableName);

            Db2Column id = new Db2Column("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setAutoIncrement(true);
            id.setAutoIncrementType("IDENTITY");
            id.setNullable(false);

            Db2Column a = new Db2Column("a");
            a.setType("VARCHAR");
            a.setSize(255);
            a.setNullable(true);
            Db2Column b = new Db2Column("b");
            b.setType("VARCHAR");
            b.setSize(255);
            b.setNullable(true);
            Db2Column ab = new Db2Column("ab");
            ab.setType("VARCHAR");
            ab.setSize(255);
            ab.setNullable(true);
            ab.setGenerated(true);
            ab.setGeneratedExpression("concat(a,b)");

            DBTableCreateParam<Db2Table> param = new DBTableCreateParam<>(table);
            param.setTable(table);
            param.setColumns(DBColumns.of(List.of(id, a, b, ab)));
            sourceClient.createTable(param);

            DBColumns<Db2Column> createdColumns = new DBColumns<>(sourceClient.selectColumns(
                    new DBColumnSelectParam(SOURCE_SCHEMA, SOURCE_SCHEMA, tableName)));
            assertTrue(createdColumns.column("ab").isGenerated());
            assertTrue(createdColumns.column("ab").getGeneratedExpression()
                    .toLowerCase(Locale.ROOT).contains("concat"));

            Db2Record generatedRecord = new Db2Record(createdColumns);
            generatedRecord.putValue("a", "left");
            generatedRecord.putValue("b", "right");
            Db2RecordPrimaryKey generatedPrimaryKey = new Db2RecordPrimaryKey();
            generatedPrimaryKey.init(createdColumns.column("id"), generatedRecord);
            DBRecordData generatedData = new DBRecordData();
            generatedData.put(createdColumns.column("a"), "left");
            generatedData.put(createdColumns.column("b"), "right");
            DBRecordInsertParam<Db2RecordPrimaryKey> insertParam = new DBRecordInsertParam<>(null, SOURCE_SCHEMA);
            insertParam.setSchema(SOURCE_SCHEMA);
            insertParam.setTableName(tableName);
            insertParam.setRecord(generatedData);
            insertParam.setPrimaryKey(generatedPrimaryKey);
            assertEquals(1, sourceClient.insertRecord(insertParam));
            long generatedId = number(generatedPrimaryKey.getReturnData()).longValue();

            DBQueryResults<ShellDb2ExecuteResult> result = sourceClient.executeSql(null, SOURCE_SCHEMA,
                    "SELECT \"ab\" FROM \"" + SOURCE_SCHEMA + "\".\"" + tableName
                            + "\" WHERE \"id\" = " + generatedId);
            assertTrue(result.isSuccess());
            assertEquals("leftright", result.getResults().getFirst()
                    .getRecords().getFirst().getValue("ab"));
        } finally {
            dropObject(sourceClient, SOURCE_SCHEMA, tableName, "TABLE");
        }
    }

    /**
     * 将convertsExisting列转换为IdentityThrough客户端条目
     */
    @Test
    public void convertsExistingColumnToIdentityThroughClientEntry() {
        String tableName = "DESIGN_IDENTITY";
        dropObject(sourceClient, SOURCE_SCHEMA, tableName, "TABLE");
        try {
            Db2Table table = new Db2Table();
            table.setSchema(SOURCE_SCHEMA);
            table.setName(tableName);
            Db2Column id = new Db2Column("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setNullable(false);
            Db2Column name = new Db2Column("name");
            name.setType("VARCHAR");
            name.setSize(64);
            name.setNullable(true);

            DBTableCreateParam<Db2Table> createParam = new DBTableCreateParam<>(table);
            createParam.setTable(table);
            createParam.setColumns(DBColumns.of(List.of(id, name)));
            sourceClient.createTable(createParam);

            DBColumns<Db2Column> columns = new DBColumns<>(sourceClient.selectColumns(
                    new DBColumnSelectParam(SOURCE_SCHEMA, SOURCE_SCHEMA, tableName)));
            Db2Column existingId = columns.column("id");
            assertFalse(existingId.isAutoIncrement());
            existingId.setAutoIncrement(true);
            // 覆盖旧版表设计器默认值，确认预览和保存都会生成原生 IDENTITY DDL。
            existingId.setAutoIncrementType("SEQUENCE_TRIGGER");

            DBTableAlertParam<Db2Table> alterParam = new DBTableAlertParam<>(table);
            alterParam.setTable(table);
            alterParam.setColumns(columns);
            sourceClient.alertTable(alterParam);

            DBColumns<Db2Column> alteredColumns = new DBColumns<>(sourceClient.selectColumns(
                    new DBColumnSelectParam(SOURCE_SCHEMA, SOURCE_SCHEMA, tableName)));
            assertTrue(alteredColumns.column("id").isAutoIncrement());
            assertEquals("IDENTITY", alteredColumns.column("id").getAutoIncrementType());

            Db2Record draft = new Db2Record(alteredColumns);
            draft.putValue("name", "generated");
            Db2RecordPrimaryKey primaryKey = new Db2RecordPrimaryKey();
            primaryKey.init(alteredColumns.column("id"), draft);
            DBRecordInsertParam<Db2RecordPrimaryKey> insertParam = new DBRecordInsertParam<>(null, SOURCE_SCHEMA);
            insertParam.setSchema(SOURCE_SCHEMA);
            insertParam.setTableName(tableName);
            insertParam.setRecord(draft.getRecordData());
            insertParam.setPrimaryKey(primaryKey);
            assertEquals(1, sourceClient.insertRecord(insertParam));
            assertNotNull(primaryKey.getReturnData());
        } finally {
            dropObject(sourceClient, SOURCE_SCHEMA, tableName, "TABLE");
        }
    }

    /**
     * 执行createsTriggerWithoutTrailingSemicolonThrough客户端条目处理
     */
    @Test
    public void createsTriggerWithoutTrailingSemicolonThroughClientEntry() {
        String sourceTable = "TRIGGER_SOURCE";
        String targetTable = "TRIGGER_TARGET";
        dropObject(sourceClient, SOURCE_SCHEMA, sourceTable, "TABLE");
        dropObject(sourceClient, SOURCE_SCHEMA, targetTable, "TABLE");
        try {
            DBTableCreateParam<Db2Table> targetParam = simpleTableParam(targetTable);
            sourceClient.createTable(targetParam);

            DBTableCreateParam<Db2Table> sourceParam = simpleTableParam(sourceTable);
            Db2Trigger trigger = new Db2Trigger();
            trigger.setCreated(true);
            trigger.setName("TRIGGER_SOURCE_INSERT");
            trigger.setPolicy("BEFORE INSERT");
            trigger.setDefinition("INSERT INTO \"" + SOURCE_SCHEMA + "\".\""
                    + targetTable + "\"(\"name\") VALUES ('triggered')");
            sourceParam.setTriggers(DBTriggers.of(List.of(trigger)));
            sourceClient.createTable(sourceParam);

            DBQueryResults<ShellDb2ExecuteResult> insert = sourceClient.executeSql(null,
                    SOURCE_SCHEMA, "INSERT INTO \"" + SOURCE_SCHEMA + "\".\""
                            + sourceTable + "\"(\"name\") VALUES ('source')");
            assertTrue(insert.getErrMsg(), insert.isSuccess());

            DBQueryResults<ShellDb2ExecuteResult> result = sourceClient.executeSql(null,
                    SOURCE_SCHEMA, "SELECT \"name\" FROM \"" + SOURCE_SCHEMA + "\".\""
                            + targetTable + "\"");
            assertTrue(result.getErrMsg(), result.isSuccess());
            assertEquals(1, result.getResults().getFirst().getCount());
            assertEquals("triggered", result.getResults().getFirst()
                    .getRecords().getFirst().getValue("name"));
        } finally {
            dropObject(sourceClient, SOURCE_SCHEMA, sourceTable, "TABLE");
            dropObject(sourceClient, SOURCE_SCHEMA, targetTable, "TABLE");
        }
    }

    /**
     * 执行insertsMultipleTriggersGenerated键Through客户端条目处理
     */
    @Test
    public void insertsWithMultipleTriggersAndGeneratedKeyThroughClientEntry() {
        String sourceTable = "MULTI_TRIGGER_SOURCE";
        String targetTable = "MULTI_TRIGGER_TARGET";
        dropObject(sourceClient, SOURCE_SCHEMA, sourceTable, "TABLE");
        dropObject(sourceClient, SOURCE_SCHEMA, targetTable, "TABLE");
        try {
            sourceClient.createTable(simpleTableParam(targetTable));

            DBTableCreateParam<Db2Table> sourceParam = simpleTableParam(sourceTable);
            Db2Trigger before = new Db2Trigger();
            before.setCreated(true);
            before.setName("TRIGGER_BEFORE_INSERT");
            before.setPolicy("BEFORE INSERT");
            before.setDefinition("INSERT INTO \"" + SOURCE_SCHEMA + "\".\""
                    + targetTable + "\"(\"name\") VALUES ('before')");
            Db2Trigger after = new Db2Trigger();
            after.setCreated(true);
            after.setName("TRIGGER_AFTER_INSERT");
            after.setPolicy("AFTER INSERT");
            after.setDefinition("INSERT INTO \"" + SOURCE_SCHEMA + "\".\""
                    + targetTable + "\"(\"name\") VALUES ('after')");
            sourceParam.setTriggers(DBTriggers.of(List.of(before, after)));
            sourceClient.createTable(sourceParam);

            DBColumns<Db2Column> sourceColumns = new DBColumns<>(sourceClient.selectColumns(
                    new DBColumnSelectParam(SOURCE_SCHEMA, SOURCE_SCHEMA, sourceTable)));
            Db2Record draft = new Db2Record(sourceColumns);
            draft.putValue("name", "source");
            Db2RecordPrimaryKey primaryKey = new Db2RecordPrimaryKey();
            primaryKey.init(sourceColumns.column("id"), draft);
            DBRecordInsertParam<Db2RecordPrimaryKey> insertParam = new DBRecordInsertParam<>(null, SOURCE_SCHEMA);
            insertParam.setSchema(SOURCE_SCHEMA);
            insertParam.setTableName(sourceTable);
            insertParam.setRecord(draft.getRecordData());
            insertParam.setPrimaryKey(primaryKey);
            assertEquals(1, sourceClient.insertRecord(insertParam));
            assertNotNull(primaryKey.getReturnData());

            DBQueryResults<ShellDb2ExecuteResult> sourceResult = sourceClient.executeSql(null,
                    SOURCE_SCHEMA, "SELECT \"id\", \"name\" FROM \"" + SOURCE_SCHEMA
                            + "\".\"" + sourceTable + "\"");
            assertTrue(sourceResult.getErrMsg(), sourceResult.isSuccess());
            assertEquals(number(primaryKey.getReturnData()).longValue(),
                    number(sourceResult.getResults().getFirst().getRecords()
                            .getFirst().getValue("id")).longValue());

            DBQueryResults<ShellDb2ExecuteResult> targetResult = sourceClient.executeSql(null,
                    SOURCE_SCHEMA, "SELECT \"name\" FROM \"" + SOURCE_SCHEMA
                            + "\".\"" + targetTable + "\" ORDER BY \"id\"");
            assertTrue(targetResult.getErrMsg(), targetResult.isSuccess());
            assertEquals(2, targetResult.getResults().getFirst().getCount());
            assertEquals("before", targetResult.getResults().getFirst()
                    .getRecords().get(0).getValue("name"));
            assertEquals("after", targetResult.getResults().getFirst()
                    .getRecords().get(1).getValue("name"));
        } finally {
            dropObject(sourceClient, SOURCE_SCHEMA, sourceTable, "TABLE");
            dropObject(sourceClient, SOURCE_SCHEMA, targetTable, "TABLE");
        }
    }

    /**
     * 执行altersIndexed列类型Through客户端条目处理
     */
    @Test
    public void altersIndexedColumnTypeThroughClientEntry() {
        String tableName = "INDEXED_COLUMN";
        dropObject(sourceClient, SOURCE_SCHEMA, tableName, "TABLE");
        try {
            Db2Table table = new Db2Table();
            table.setSchema(SOURCE_SCHEMA);
            table.setName(tableName);
            Db2Column id = new Db2Column("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setAutoIncrement(true);
            id.setAutoIncrementType("IDENTITY");
            id.setNullable(false);
            Db2Column name = new Db2Column("name");
            name.setType("INTEGER");
            name.setSize(4);
            name.setNullable(true);

            Db2Index nameIndex = new Db2Index();
            nameIndex.setCreated(true);
            nameIndex.setName("index_name");
            nameIndex.setColumns(List.of(new DBIndexColumn("name")));
            Db2Index uniqueIndex = new Db2Index();
            uniqueIndex.setCreated(true);
            uniqueIndex.setName("index_id_name");
            uniqueIndex.setUnique(true);
            uniqueIndex.setColumns(List.of(
                    new DBIndexColumn("id"),
                    new DBIndexColumn("name")));
            DBTableCreateParam<Db2Table> createParam = new DBTableCreateParam<>(table);
            createParam.setTable(table);
            createParam.setColumns(DBColumns.of(List.of(id, name)));
            createParam.setIndexes(DBIndexs.of(List.of(nameIndex, uniqueIndex)));
            sourceClient.createTable(createParam);

            DBColumns<Db2Column> columns = new DBColumns<>(sourceClient.selectColumns(
                    new DBColumnSelectParam(SOURCE_SCHEMA, SOURCE_SCHEMA, tableName)));
            Db2Column existingName = columns.column("name");
            existingName.setType("VARCHAR");
            existingName.setSize(4);
            DBTableAlertParam<Db2Table> alterParam = new DBTableAlertParam<>(table);
            alterParam.setTable(table);
            alterParam.setColumns(columns);
            alterParam.setIndexes(DBIndexs.of(
                    sourceClient.selectIndexes(sourceClient.indexesParam(null, SOURCE_SCHEMA, tableName))));
            sourceClient.alertTable(alterParam);

            DBColumns<Db2Column> alteredColumns = new DBColumns<>(sourceClient.selectColumns(
                    new DBColumnSelectParam(SOURCE_SCHEMA, SOURCE_SCHEMA, tableName)));
            assertEquals("VARCHAR", alteredColumns.column("name").getType());
            assertEquals(Integer.valueOf(4), alteredColumns.column("name").getSize());
            List<String> indexNames = sourceClient.selectIndexes(sourceClient.indexesParam(null, SOURCE_SCHEMA, tableName))
                    .stream().map(Db2Index::getName).toList();
            assertTrue(indexNames.contains("index_name"));
            assertTrue(indexNames.contains("index_id_name"));

            DBQueryResults<ShellDb2ExecuteResult> insert = sourceClient.executeSql(null,
                    SOURCE_SCHEMA, "INSERT INTO \"" + SOURCE_SCHEMA + "\".\""
                            + tableName + "\"(\"name\") VALUES ('abc')");
            assertTrue(insert.getErrMsg(), insert.isSuccess());
        } finally {
            dropObject(sourceClient, SOURCE_SCHEMA, tableName, "TABLE");
        }
    }

    /**
     * 执行exportsImportsComplex表InEverySupported格式处理
     *
     * @throws Exception 异常
     */
    @Test
    public void exportsAndImportsComplexTableInEverySupportedFormat() throws Exception {
        insertSeed(sourceClient, SOURCE_SCHEMA);
        for (String format : List.of("csv", "json", "xml", "txt", "xlsx", "sql", "html")) {
            Path file = workDirectory.resolve(TABLE + "." + format);
            exportTable(sourceClient, SOURCE_SCHEMA, TABLE, format, file);
            assertTrue(format + " export is empty", Files.size(file) > 0);

            if ("html".equals(format)) {
                String html = Files.readString(file);
                assertTrue(html.contains("<!DOCTYPE html>"));
                // HTML 写入器沿用 XML 转义规则，单引号会输出为 &apos;
                assertTrue(html.contains("alpha O&apos;Reilly"));
                continue;
            }

            resetComplexTable(targetClient, TARGET_SCHEMA, false);
            if ("sql".equals(format)) {
                ShellDb2DataRunSqlFileHandler handler =
                        new ShellDb2DataRunSqlFileHandler(targetClient, TARGET_SCHEMA);
                handler.setContinueWithErrors(false);
                handler.file(file.toFile());
                handler.doAction();
            } else {
                importTable(TARGET_SCHEMA, TABLE, format, file);
            }

            List<Db2Record> records = selectRows(targetClient, TARGET_SCHEMA);
            assertEquals(format + " imported row count", 1, records.size());
            try {
                assertValues(seedValues(), records.getFirst());
                assertGeneratedColumn(records.getFirst());
                assertVirtualText(records.getFirst(), "alpha O'Reilly 中文 😀");
            } catch (AssertionError error) {
                throw new AssertionError(format + " import mismatch: " + error.getMessage(), error);
            }
        }
    }

    /**
     * 执行transportsComplex表Its视图BetweenSchemas处理
     *
     * @throws Exception 异常
     */
    @Test
    public void transportsComplexTableAndItsViewBetweenSchemas() throws Exception {
        insertSeed(sourceClient, SOURCE_SCHEMA);
        DBDataTransportObject table = new DBDataTransportObject();
        table.setName(TABLE);
        DBDataTransportObject view = new DBDataTransportObject();
        view.setName(VIEW);

        List<String> messages = new ArrayList<>();
        ShellDb2DataTransportHandler handler = new ShellDb2DataTransportHandler();
        handler.setMessageHandler(messages::add);
        handler.setContinueWithErrors(false);
        handler.setSourceClient(sourceClient);
        handler.setTargetClient(targetClient);
        handler.setSourceSchema(SOURCE_SCHEMA);
        handler.setTargetSchema(TARGET_SCHEMA);
        handler.setTables(List.of(table));
        handler.setViews(List.of(view));
        handler.setSelectLimit(1);
        handler.setInsertLimit(1);
        handler.setDataType(0);
        handler.doAction();

        List<Db2Record> targetRecords = selectRows(targetClient, TARGET_SCHEMA);
        assertEquals(messages.toString(), 1, targetRecords.size());
        assertValues(seedValues(), targetRecords.getFirst());
        assertGeneratedColumn(targetRecords.getFirst());
        assertVirtualText(targetRecords.getFirst(), "alpha O'Reilly 中文 😀");

        DBColumns<Db2Column> targetViewColumns = DBColumns.of(
                targetClient.viewColumns(new DBColumnSelectParam(null, TARGET_SCHEMA, VIEW)));
        List<Db2Record> targetViewRecords = viewRecords(targetClient,
                TARGET_SCHEMA, VIEW, 0L, 10L, null, targetViewColumns);
        assertEquals(messages.toString(), 1, targetViewRecords.size());
        assertValues(seedValues(), targetViewRecords.getFirst());
        assertVirtualText(targetViewRecords.getFirst(), "alpha O'Reilly 中文 😀");
    }

    /**
     * 执行transportsOnlyExplicitlySelectedCustomTypes处理
     *
     * @throws Exception 异常
     */
    @Test
    public void transportsOnlyExplicitlySelectedCustomTypes() throws Exception {
        String selectedName = "TRANSPORT_SELECTED_TYPE";
        String omittedName = "TRANSPORT_OMITTED_TYPE";
        dropType(sourceClient, SOURCE_SCHEMA, selectedName);
        dropType(sourceClient, SOURCE_SCHEMA, omittedName);
        dropType(targetClient, TARGET_SCHEMA, selectedName);
        dropType(targetClient, TARGET_SCHEMA, omittedName);
        try {
            sourceClient.createType(typeInSchema(SOURCE_SCHEMA, db2Type(selectedName, "INTEGER")));
            sourceClient.createType(typeInSchema(SOURCE_SCHEMA, db2Type(omittedName, "BIGINT")));
            DBDataTransportObject selected = new DBDataTransportObject();
            selected.setName(selectedName);

            ShellDb2DataTransportHandler handler = new ShellDb2DataTransportHandler();
            handler.setContinueWithErrors(false);
            handler.setSourceClient(sourceClient);
            handler.setTargetClient(targetClient);
            handler.setSourceSchema(SOURCE_SCHEMA);
            handler.setTargetSchema(TARGET_SCHEMA);
            handler.setTypes(List.of(selected));
            handler.doAction();

            List<Db2TypeDefinition> targetTypes = targetClient.selectTypes(new DBTypeSelectParam(null, TARGET_SCHEMA));
            assertTrue(targetTypes.stream().anyMatch(type -> selectedName.equals(type.getName())));
            assertFalse(targetTypes.stream().anyMatch(type -> omittedName.equals(type.getName())));

            var selectedType = targetClient.type(null, TARGET_SCHEMA, selectedName);
            selectedType.setObjectType("T");
            targetClient.dropType(selectedType);
            handler = new ShellDb2DataTransportHandler();
            handler.setContinueWithErrors(false);
            handler.setSourceClient(sourceClient);
            handler.setTargetClient(targetClient);
            handler.setSourceSchema(SOURCE_SCHEMA);
            handler.setTargetSchema(TARGET_SCHEMA);
            handler.setTypes(List.of());
            handler.doAction();

            assertFalse(targetClient.existType(targetClient.type(null, TARGET_SCHEMA, selectedName)));
            assertFalse(targetClient.existType(targetClient.type(null, TARGET_SCHEMA, omittedName)));
        } finally {
            dropType(sourceClient, SOURCE_SCHEMA, selectedName);
            dropType(sourceClient, SOURCE_SCHEMA, omittedName);
            dropType(targetClient, TARGET_SCHEMA, selectedName);
            dropType(targetClient, TARGET_SCHEMA, omittedName);
        }
    }

    /**
     * 打开客户端
     *
     * @return 处理结果
     * @throws Throwable 异常
     */
    private static ShellDb2Client openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        if (testDriver != null) {
            var driverVersions = testDriver.getVersions();
            var driverVersion = driverVersions == null || driverVersions.isEmpty()
                    ? null : driverVersions.get(0);
            ShellDBProviderConfig.select(connect, testDriver.getId(),
                    driverVersion == null ? null : driverVersion.getVersion(),
                    driverVersion == null ? null : driverVersion.getSource());
        }
        connect.setType(ShellPrototype.DB2);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDb2Client client = new ShellDb2Client(connect);
        client.start(10_000);
        assertTrue(client.isConnected());
        return client;
    }

    /**
     * 获取simple表参数
     *
     * @param tableName 表名称
     * @return 处理结果
     */
    private static DBTableCreateParam<Db2Table> simpleTableParam(String tableName) {
        Db2Table table = new Db2Table();
        table.setSchema(SOURCE_SCHEMA);
        table.setName(tableName);
        Db2Column id = new Db2Column("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("IDENTITY");
        id.setNullable(false);
        Db2Column name = new Db2Column("name");
        name.setType("VARCHAR");
        name.setSize(64);
        name.setNullable(true);
        DBTableCreateParam<Db2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id, name)));
        return param;
    }

    /**
     * 创建Schema
     *
     * @param client 客户端
     * @param schema 参数
     */
    private static void createSchema(ShellDb2Client client, String schema) {
        if (!client.existSchema(schema)) {
            Db2Schema db2Schema = new Db2Schema();
            db2Schema.setName(schema);
            client.createSchema(db2Schema);
        }
    }

    /**
     * 执行dropSchema处理
     *
     * @param client 客户端
     * @param schema 参数
     */
    private static void dropSchema(ShellDb2Client client, String schema) {
        try {
            for (Connection connection : client.getConnManager().getConnections().values()) {
                if (!connection.getAutoCommit()) {
                    connection.setAutoCommit(true);
                }
            }
            for (Db2Trigger trigger : client.<Db2Trigger>selectTriggers(DBTriggerSelectParam.of(null, schema, null))) {
                { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(schema); t.setName(trigger.getName()); t.setTableName(trigger.getTableName()); client.dropTrigger(t); }
            }
            if (client.existSchema(schema)) {
                client.dropSchema(null, schema);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 重置Complex表
     *
     * @param client 客户端
     * @param schema 参数
     * @param createView 创建视图
     */
    private static void resetComplexTable(ShellDb2Client client, String schema, boolean createView) {
        dropObject(client, schema, VIEW, "VIEW");
        dropObject(client, schema, TABLE, "TABLE");
        client.executeSqlSimple(null, schema, """
                CREATE TABLE "%s"."%s" (
                    "ID" INTEGER NOT NULL GENERATED BY DEFAULT AS IDENTITY,
                    "SMALLINT_VALUE" SMALLINT,
                    "INTEGER_VALUE" INTEGER,
                    "BIGINT_VALUE" BIGINT,
                    "DECIMAL_VALUE" DECIMAL(18,4),
                    "DECFLOAT_VALUE" DECFLOAT(16),
                    "REAL_VALUE" REAL,
                    "DOUBLE_VALUE" DOUBLE,
                    "CHAR_VALUE" CHAR(8),
                    "VARCHAR_VALUE" VARCHAR(128),
                    "EMPTY_STRING" VARCHAR(32) DEFAULT '',
                    "NULL_STRING" VARCHAR(32),
                    "CLOB_VALUE" CLOB(64K),
                    "BINARY_VALUE" BINARY(8),
                    "VARBINARY_VALUE" VARBINARY(64),
                    "BLOB_VALUE" BLOB(64K),
                    "DATE_VALUE" DATE,
                    "TIME_VALUE" TIME,
                    "TIMESTAMP_VALUE" TIMESTAMP(6),
                    "XML_VALUE" XML,
                "VIRTUAL_TEXT" VARCHAR(300) GENERATED ALWAYS AS ("VARCHAR_VALUE" || '-virtual'),
                    "CREATED_AT" TIMESTAMP(6) NOT NULL DEFAULT CURRENT TIMESTAMP,
                    CONSTRAINT "PK_COMPLEX_TYPES" PRIMARY KEY ("ID")
                )
                """.formatted(schema, TABLE));
        if (createView) {
            client.executeSqlSimple(null, schema,
                    "CREATE VIEW \"" + schema + "\".\"" + VIEW + "\" AS SELECT * FROM \""
                            + schema + "\".\"" + TABLE + "\"");
        }
    }

    /**
     * 执行drop对象处理
     *
     * @param client 客户端
     * @param schema 参数
     * @param name 名称
     * @param type 类型
     */
    private static void dropObject(ShellDb2Client client, String schema,
                                   String name, String type) {
        try {
            client.executeSqlSimple(null, schema,
                    "DROP " + type + " \"" + schema + "\".\"" + name + "\"");
        } catch (Exception ignored) {
        }
    }

    /**
     * 执行drop类型处理
     *
     * @param client 客户端
     * @param schema 参数
     * @param name 名称
     */
    private static void dropType(ShellDb2Client client, String schema, String name) {
        try {
            var object = client.type(null, schema, name);
            object.setObjectType("T");
            client.dropType(object);
        } catch (Exception ignored) {
        }
    }

    /**
     * 获取类型InSchema
     *
     * @param schema 参数
     * @param type 类型
     * @return 处理结果
     */
    private static Db2TypeDefinition typeInSchema(String schema, Db2TypeDefinition type) {
        type.setSchema(schema);
        return type;
    }

    /**
     * 获取db2类型
     *
     * @param name 名称
     * @param sourceType 来源类型
     * @return 处理结果
     */
    private static Db2TypeDefinition db2Type(String name, String sourceType) {
        Db2TypeDefinition type = new Db2TypeDefinition();
        type.setName(name);
        type.setObjectType("T");
        type.setCreateDefinition("CREATE TYPE \"" + name + "\" AS " + sourceType);
        return type;
    }

    /**
     * 插入Seed
     *
     * @param client 客户端
     * @param schema 参数
     * @return 处理结果
     */
    private static Db2Record insertSeed(ShellDb2Client client, String schema) {
        DBColumns<Db2Column> columns = new DBColumns<>(client.selectColumns(
                new DBColumnSelectParam(schema, schema, TABLE)));
        Db2Record draft = new Db2Record(columns);
        seedValues().forEach(draft::putValue);

        Db2RecordPrimaryKey primaryKey = new Db2RecordPrimaryKey();
        primaryKey.init(columns.column("ID"), draft);
        DBRecordData data = new DBRecordData();
        for (Map.Entry<String, Object> entry : seedValues().entrySet()) {
            data.put(columns.column(entry.getKey()), entry.getValue());
        }
        DBRecordInsertParam<Db2RecordPrimaryKey> param = new DBRecordInsertParam<>(null, schema);
        param.setSchema(schema);
        param.setTableName(TABLE);
        param.setRecord(data);
        param.setPrimaryKey(primaryKey);
        assertEquals(1, client.insertRecord(param));

        Object returnedId = primaryKey.getReturnData() == null
                ? primaryKey.data() : primaryKey.getReturnData();
        assertNotNull("DB2 insert did not return IDENTITY value", returnedId);
        return loadSingle(client, schema, number(returnedId).longValue());
    }

    /**
     * 加载Single
     *
     * @param client 客户端
     * @param schema 参数
     * @param id 标识
     * @return 处理结果
     */
    private static Db2Record loadSingle(ShellDb2Client client, String schema, long id) {
        return selectRows(client, schema).stream()
                .filter(record -> number(record.getValue("ID")).longValue() == id)
                .findFirst().orElseThrow();
    }

    /**
     * 查询Rows
     *
     * @param client 客户端
     * @param schema 参数
     * @return 结果集合
     */
    private static List<Db2Record> selectRows(ShellDb2Client client, String schema) {
        DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, schema);
        param.setSchema(schema);
        param.setTableName(TABLE);
        param.setColumns(client.selectColumns(new DBColumnSelectParam(schema, schema, TABLE)));
        param.setStart(0L);
        param.setLimit(100L);
        return client.selectRecords(param);
    }

    /**
     * 获取primary键
     *
     * @param record 记录
     * @param id 标识
     * @return 处理结果
     */
    private static Db2RecordPrimaryKey primaryKey(Db2Record record, long id) {
        Db2RecordPrimaryKey primaryKey = new Db2RecordPrimaryKey();
        primaryKey.init(record.getColumns().column("ID"), record);
        assertEquals(id, number(primaryKey.data()).longValue());
        return primaryKey;
    }

    /**
     * 执行export表处理
     *
     * @param client 客户端
     * @param schema 参数
     * @param tableName 表名称
     * @param format 格式
     * @param file 文件
     * @throws Exception 异常
     */
    private static void exportTable(ShellDb2Client client, String schema, String tableName,
                                    String format, Path file) throws Exception {
        List<Db2Column> columns = client.selectColumns(
                new DBColumnSelectParam(schema, schema, tableName));
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(tableName);
        table.setFilePath(file.toString());
        table.columns(columns);

        ShellDb2DataExportHandler handler = new ShellDb2DataExportHandler(client, schema);
        handler.setContinueWithErrors(false);
        handler.setFileType(format);
        handler.setQueryLimit(2);
        handler.dateFormat("yyyy-MM-dd HH:mm:ss");
        handler.fieldSeparator(",");
        handler.recordSeparator("\n");
        handler.txtIdentifier("\"");
        handler.includeTitle(true);
        handler.setTables(List.of(table));
        handler.doAction();
    }

    /**
     * 执行import表处理
     *
     * @param schema 参数
     * @param tableName 表名称
     * @param format 格式
     * @param file 文件
     * @throws Exception 异常
     */
    private static void importTable(String schema, String tableName,
                                    String format, Path file) throws Exception {
        ShellDataImportFile importFile = new ShellDataImportFile();
        importFile.setScope(schema);
        importFile.setClient(targetClient);
        importFile.setFile(file.toFile());
        importFile.setTargetTableName(tableName);

        ShellDb2DataImportHandler handler =
                new ShellDb2DataImportHandler(targetClient, schema);
        handler.setContinueWithErrors(false);
        handler.setFileType("xlsx".equals(format) ? "excel" : format);
        handler.dateFormat("yyyy-MM-dd HH:mm:ss");
        handler.recordSeparator("\n");
        handler.txtIdentifier("\"");
        handler.fieldSeparator(",");
        handler.importMode("2");
        handler.columnIndex(0);
        handler.dataRowStarts(2);
        handler.setInsertLimit(2);
        handler.setBatchLimit(2);
        handler.setFiles(List.of(importFile));
        handler.doAction();
    }

    /**
     * 获取seed值列表
     *
     * @return 结果字符串
     */
    private static Map<String, Object> seedValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("SMALLINT_VALUE", (short) 12);
        values.put("INTEGER_VALUE", 123456);
        values.put("BIGINT_VALUE", 9_876_543_210L);
        values.put("DECIMAL_VALUE", new BigDecimal("12345678901234.5678"));
        values.put("DECFLOAT_VALUE", new BigDecimal("1234567890.123456"));
        values.put("REAL_VALUE", 1.25F);
        values.put("DOUBLE_VALUE", 3.141592653589793D);
        values.put("CHAR_VALUE", "DB2");
        values.put("VARCHAR_VALUE", "alpha O'Reilly 中文 😀");
        values.put("EMPTY_STRING", "");
        values.put("NULL_STRING", null);
        values.put("CLOB_VALUE", "CLOB-" + "C".repeat(1500) + "-END");
        values.put("BINARY_VALUE", new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        values.put("VARBINARY_VALUE", new byte[]{(byte) 0xCA, (byte) 0xFE, 0x10, 0x20, 0x30});
        values.put("BLOB_VALUE", blob(1200));
        values.put("DATE_VALUE", Date.valueOf("2026-11-29"));
        values.put("TIME_VALUE", Time.valueOf("09:30:15"));
        values.put("TIMESTAMP_VALUE", Timestamp.valueOf("2026-11-29 09:30:15"));
        values.put("XML_VALUE",
                "<record><name>Alice</name><score>98.5</score><note>中文</note></record>");
        return values;
    }

    /**
     * 获取updated值列表
     *
     * @return 结果字符串
     */
    private static Map<String, Object> updatedValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("SMALLINT_VALUE", (short) -7);
        values.put("INTEGER_VALUE", -7654321);
        values.put("BIGINT_VALUE", -1_234_567_890_123L);
        values.put("DECIMAL_VALUE", new BigDecimal("-99999999999999.9999"));
        values.put("DECFLOAT_VALUE", new BigDecimal("-0.000000000000001"));
        values.put("REAL_VALUE", -2.5F);
        values.put("DOUBLE_VALUE", -2.718281828459045D);
        values.put("CHAR_VALUE", "NEG");
        values.put("VARCHAR_VALUE", "beta O'Reilly 更新 😀");
        values.put("EMPTY_STRING", "");
        values.put("NULL_STRING", "non-null");
        values.put("CLOB_VALUE", "UPDATED-" + "Ω".repeat(1300) + "-END");
        values.put("BINARY_VALUE", new byte[]{(byte) 0xFF, 0, 1, 2, 3, 4, 5, 6});
        values.put("VARBINARY_VALUE", new byte[]{0, (byte) 0xFF, 0x55, (byte) 0xAA});
        values.put("BLOB_VALUE", blob(1400));
        values.put("DATE_VALUE", Date.valueOf("1999-12-31"));
        values.put("TIME_VALUE", Time.valueOf("23:59:59"));
        values.put("TIMESTAMP_VALUE", Timestamp.valueOf("1999-12-31 23:59:59"));
        values.put("XML_VALUE",
                "<record><name>Bob</name><tags><tag>db2</tag></tags></record>");
        return values;
    }

    /**
     * 获取blob
     *
     * @param length 长度
     * @return 结果集合
     */
    private static byte[] blob(int length) {
        byte[] bytes = new byte[length];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) (i * 31 + 17);
        }
        return bytes;
    }

    /**
     * 断言值列表
     *
     * @param expected 参数
     * @param record 记录
     */
    private static void assertValues(Map<String, Object> expected, Db2Record record) {
        for (Map.Entry<String, Object> entry : expected.entrySet()) {
            Object actual = record.getValue(entry.getKey());
            Object expectedValue = entry.getValue();
            String name = entry.getKey();
            if (expectedValue == null) {
                assertNull(name, actual);
            } else if (expectedValue instanceof byte[] bytes) {
                assertArrayEquals(name, bytes, (byte[]) actual);
            } else if (expectedValue instanceof Number number) {
                BigDecimal expectedNumber = new BigDecimal(number.toString());
                BigDecimal actualNumber = new BigDecimal(actual.toString());
                assertEquals(name, 0, expectedNumber.compareTo(actualNumber));
            } else if ("DATE_VALUE".equals(name)) {
                assertEquals(name, expectedValue.toString(), actual.toString().substring(0, 10));
            } else if ("TIME_VALUE".equals(name)) {
                assertEquals(name, expectedValue.toString(), normalizeTime(actual));
            } else if ("TIMESTAMP_VALUE".equals(name)) {
                assertEquals(name, normalizeTimestamp(expectedValue.toString()),
                        normalizeTimestamp(actual.toString()));
            } else if ("CHAR_VALUE".equals(name)) {
                assertEquals(name, expectedValue.toString(), actual.toString().strip());
            } else {
                assertEquals(name, expectedValue.toString(), actual.toString());
            }
        }
    }

    /**
     * 断言Virtual文本
     *
     * @param record 记录
     * @param varchar 参数
     */
    private static void assertVirtualText(Db2Record record, String varchar) {
        Db2Column virtual = record.getColumns().column("VIRTUAL_TEXT");
        assertNotNull(virtual);
        assertEquals(varchar + "-virtual", record.getValue("VIRTUAL_TEXT"));
    }

    /**
     * 断言Generated列
     *
     * @param record 记录
     */
    private static void assertGeneratedColumn(Db2Record record) {
        Db2Column virtual = record.getColumns().column("VIRTUAL_TEXT");
        assertNotNull(virtual);
        assertTrue(virtual.isGenerated());
        assertFalse(virtual.isDmlWritable());
    }

    /**
     * 规范化时间
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String normalizeTime(Object value) {
        String text = value.toString();
        int whitespace = text.indexOf(' ');
        return whitespace >= 0 ? text.substring(whitespace + 1) : text;
    }

    /**
     * 规范化Timestamp
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String normalizeTimestamp(String value) {
        String text = value.replace('T', ' ');
        while (text.matches(".*\\d{2}:\\d{2}:\\d{2}\\.0+$")) {
            text = text.substring(0, text.length() - 1);
        }
        return text;
    }

    /**
     * 获取数值
     *
     * @param value 值
     * @return 处理结果
     */
    private static Number number(Object value) {
        return Objects.requireNonNull((Number) value);
    }

    /**
     * 获取属性
     *
     * @param property 属性
     * @param environment 参数
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    /**
     * 判断是否为Reachable
     *
     * @param host 主机
     * @param port 端口
     * @return 是否满足条件
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 获取视图Records
     *
     * @param client 客户端
     * @param schema 参数
     * @param viewName 视图名称
     * @param start 参数
     * @param limit 限制
     * @param filters 参数
     * @param columns 参数
     * @return 结果集合
     */
    private static List<Db2Record> viewRecords(ShellDb2Client client, String schema, String viewName,
                                               Long start, Long limit,
                                               List<? extends DBRecordFilter> filters,
                                               List<Db2Column> columns) {
        DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param =
                new DBRecordSelectParam<>(null, schema, viewName);
        param.setStart(start);
        param.setLimit(limit);
        param.setFilters(filters);
        param.setColumns(columns);
        return client.viewRecords(param);
    }

}
