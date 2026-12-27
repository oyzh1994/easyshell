package cn.oyzh.easyshell.test.oracle;
import cn.oyzh.fx.db.trigger.DBTriggers;

import cn.oyzh.easyshell.data.db.file.ShellDBXmlTypeFileWriter;
import cn.oyzh.easyshell.data.oracle.file.ShellOracleDataFormatter;
import cn.oyzh.easyshell.data.oracle.file.ShellOracleDataImportHelper;
import cn.oyzh.easyshell.data.oracle.handler.ShellOracleDataRunSqlFileHandler;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.oracle.ShellOracleConnManager;
import cn.oyzh.easyshell.oracle.ShellOracleHelper;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.oracle.object.OracleTypeMeta;
import cn.oyzh.easyshell.oracle.generator.sequence.OracleSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.view.OracleViewCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.oracle.object.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleDataUtil;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.record.DBRecordData;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import oracle.sql.INTERVALDS;
import oracle.sql.INTERVALYM;
import oracle.sql.ROWID;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * Oracle协议连接与DDL兼容性测试。
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class OracleProtocolTest {

    /**
     * 初始化列Fields
     */
    @BeforeClass
    public static void initColumnFields() {
        ShellOracleColumnUtil.init();
    }

    /**
     * 执行buildsService名称SidDescriptorSslUrls处理
     */
    @Test
    public void buildsServiceNameSidDescriptorAndSslUrls() {
        DBConnConfig config = new DBConnConfig();
        config.setHost("db.example.com");
        config.setPort(1521);
        config.setDatabase("FREEPDB1");

        assertEquals("jdbc:oracle:thin:@tcp://db.example.com:1521/FREEPDB1",
                ShellOracleConnManager.buildConnectionString(config));

        config.setDatabase("SID:ORCL");
        assertEquals("jdbc:oracle:thin:@db.example.com:1521:ORCL",
                ShellOracleConnManager.buildConnectionString(config));

        config.setDatabase("(DESCRIPTION=(ADDRESS=(PROTOCOL=TCP)(HOST=db)(PORT=1521))(CONNECT_DATA=(SERVICE_NAME=ORCL)))");
        assertEquals("jdbc:oracle:thin:@(DESCRIPTION=(ADDRESS=(PROTOCOL=TCP)(HOST=db)(PORT=1521))(CONNECT_DATA=(SERVICE_NAME=ORCL)))",
                ShellOracleConnManager.buildConnectionString(config));

        config.setDatabase("FREEPDB1");
        config.setUseSSL(true);
        assertEquals("jdbc:oracle:thin:@tcps://db.example.com:1521/FREEPDB1",
                ShellOracleConnManager.buildConnectionString(config));
    }

    /**
     * 执行matchesOracleTypesPrecisionScale处理
     */
    @Test
    public void matchesOracleTypesWithPrecisionAndScale() {
        assertTrue(DBColumnFieldManager.supportTimestamp(DBDialect.ORACLE, "TIMESTAMP(6)"));
        assertTrue(DBColumnFieldManager.supportTimestamp(DBDialect.ORACLE, "TIMESTAMP(6) WITH TIME ZONE"));
        assertTrue(DBColumnFieldManager.supportString(DBDialect.ORACLE, "VARCHAR2(100)"));
        assertTrue(DBColumnFieldManager.supportDigits(DBDialect.ORACLE, "NUMBER(10,2)"));
        assertTrue(DBColumnFieldManager.supportDigits(DBDialect.ORACLE, "FLOAT"));
        assertTrue(DBColumnFieldManager.supportDigits(DBDialect.ORACLE, "DOUBLE PRECISION"));
        assertTrue(DBColumnFieldManager.supportDigits(DBDialect.ORACLE, "BINARY_FLOAT"));
        assertTrue(DBColumnFieldManager.supportDigits(DBDialect.ORACLE, "BINARY_DOUBLE"));
        assertFalse(DBColumnFieldManager.supportString(DBDialect.ORACLE, "BINARY_FLOAT"));
        assertFalse(DBColumnFieldManager.supportString(DBDialect.ORACLE, "BINARY_DOUBLE"));
        assertTrue(DBColumnFieldManager.supportJson(DBDialect.ORACLE, "JSON"));
        assertTrue(DBColumnFieldManager.supportBoolean(DBDialect.ORACLE, "BOOLEAN"));
        assertNull(DBColumnFieldManager.exampleValue(DBDialect.ORACLE, "TIMESTAMP(6)"));
    }

    /**
     * 执行formatsUnconventionalOracleSQLLiterals处理
     */
    @Test
    public void formatsUnconventionalOracleSqlLiterals() {
        assertEquals("5-3", ShellOracleDataUtil.valueStandardization(new INTERVALYM("5-3")));
        assertEquals("12 3:4:5.678901",
                ShellOracleDataUtil.valueStandardization(new INTERVALDS("12 3:4:5.678901")));
        try {
            assertEquals("AAAR3qAAEAAACvaAAA",
                    ShellOracleDataUtil.valueStandardization(new ROWID("AAAR3qAAEAAACvaAAA")));
        } catch (SQLException ex) {
            fail(ex.getMessage());
        }
        OracleColumn intervalYm = column("V", "INTERVAL YEAR(2) TO MONTH", "DEMO", "T");
        assertEquals("INTERVAL '5-3' YEAR TO MONTH",
                ShellOracleDataUtil.parameterizedForSql(intervalYm, "5-3"));
        OracleColumn intervalDs = column("V", "INTERVAL DAY(2) TO SECOND(6)", "DEMO", "T");
        assertEquals("INTERVAL '12 3:4:5.678901' DAY TO SECOND(6)",
                ShellOracleDataUtil.parameterizedForSql(intervalDs, "12 3:4:5.678901"));
        OracleColumn rowid = column("V", "ROWID", "DEMO", "T");
        assertEquals("'AAAR3qAAEAAACvaAAA'",
                ShellOracleDataUtil.parameterizedForSql(rowid, "AAAR3qAAEAAACvaAAA"));
        OracleColumn xml = column("V", "XMLTYPE", "DEMO", "T");
        assertEquals("XMLTYPE('<root/>')",
                ShellOracleDataUtil.parameterizedForSql(xml, "<root/>"));
        OracleColumn json = column("V", "JSON", "DEMO", "T");
        assertEquals("JSON('{\"a\":1}')",
                ShellOracleDataUtil.parameterizedForSql(json, "{\"a\":1}"));
        OracleColumn vector = column("V", "VECTOR", "DEMO", "T");
        assertEquals("TO_VECTOR('[1,2,3]')",
                ShellOracleDataUtil.parameterizedForSql(vector, "[1,2,3]"));
        OracleColumn bool = column("V", "BOOLEAN", "DEMO", "T");
        assertEquals("TRUE", ShellOracleDataUtil.parameterizedForSql(bool, true));
        OracleColumn date = column("V", "DATE", "DEMO", "T");
        assertEquals("TO_DATE('2026-02-11 10:20:30','YYYY-MM-DD HH24:MI:SS')",
                ShellOracleDataUtil.parameterizedForSql(date, LocalDateTime.of(2026, 2, 11, 10, 20, 30)));
        OracleColumn timestampTz = column("V", "TIMESTAMP(6) WITH TIME ZONE", "DEMO", "T");
        assertEquals("TO_TIMESTAMP_TZ('2026-02-11 10:20:30.123456+08:00','YYYY-MM-DD HH24:MI:SS.FF6TZH:TZM')",
                ShellOracleDataUtil.parameterizedForSql(timestampTz,
                        OffsetDateTime.of(2026, 2, 11, 10, 20, 30, 123456000, ZoneOffset.ofHours(8))));
    }

    /**
     * 执行parsesIsoTimestamp值列表OnImport处理
     *
     * @throws Exception 异常
     */
    @Test
    public void parsesIsoTimestampValuesOnImport() throws Exception {
        DBDataImportConfig config = new DBDataImportConfig();
        config.setDateFormat("yyyy-MM-dd HH:mm:ss");
        OracleColumn timestampTz = column("V", "TIMESTAMP(6) WITH TIME ZONE", "DEMO", "T");
        assertEquals("TO_TIMESTAMP_TZ('2026-02-11 10:20:30.123456+08:00','YYYY-MM-DD HH24:MI:SS.FF6TZH:TZM')",
                ShellOracleDataImportHelper.parameterized(timestampTz,
                        "2026-02-11T10:20:30.123456+08:00", config));
        OracleColumn timestamp = column("V", "TIMESTAMP(6)", "DEMO", "T");
        assertEquals("TO_TIMESTAMP('2026-02-11 10:20:30.123456','YYYY-MM-DD HH24:MI:SS.FF6')",
                ShellOracleDataImportHelper.parameterized(timestamp,
                        "2026-02-11T10:20:30.123456", config));
    }

    /**
     * 执行unescapesEscapedJSON值列表OnImport处理
     *
     * @throws Exception 异常
     */
    @Test
    public void unescapesEscapedJsonValuesOnImport() throws Exception {
        DBDataImportConfig config = new DBDataImportConfig();
        OracleColumn json = column("C_JSON", "JSON", "DEMO", "T");
        assertEquals("JSON('{\"id\":10,\"ok\":true}')",
                ShellOracleDataImportHelper.parameterized(json,
                        "{\\\"id\\\":10,\\\"ok\\\":true}", config));
    }

    /**
     * 执行quotesRaw字符串值列表OnImport处理
     *
     * @throws Exception 异常
     */
    @Test
    public void quotesRawStringValuesOnImport() throws Exception {
        DBDataImportConfig config = new DBDataImportConfig();
        OracleColumn varchar = column("C_VARCHAR2", "VARCHAR2", "DEMO", "T");
        assertEquals("'a''b'",
                ShellOracleDataImportHelper.parameterized(varchar, "a'b", config));
        assertEquals("''''",
                ShellOracleDataImportHelper.parameterized(varchar, "'", config));
        assertEquals("'''abc'''",
                ShellOracleDataImportHelper.parameterized(varchar, "'abc'", config));
    }

    /**
     * 执行excludesNonWritableColumnsFromImportSQL处理
     *
     * @throws Exception 异常
     */
    @Test
    public void excludesNonWritableColumnsFromImportSql() throws Exception {
        OracleColumn id = column("ID", "NUMBER", "DEMO", "T");
        OracleColumn virtual = column("C_VIRTUAL", "NUMBER", "DEMO", "T");
        virtual.setVirtual(true);
        OracleColumn bfile = column("C_BFILE", "BFILE", "DEMO", "T");
        DBColumns<OracleColumn> columns = new DBColumns<>(List.of(id, virtual, bfile));
        OracleRecord record = new OracleRecord(columns);
        record.putValue(id, 1);
        record.putValue(virtual, 2);
        record.putValue(bfile, "a.bfile");
        DBDataImportConfig config = new DBDataImportConfig();
        String sql = ShellOracleDataImportHelper.toInsertSql(
                columns, List.of(record), config).get(0);
        assertTrue(sql.contains("\"ID\""));
        assertFalse(sql.contains("C_VIRTUAL"));
        assertFalse(sql.contains("C_BFILE"));
    }

    /**
     * 执行escapesXML类型值列表InXMLExport处理
     *
     * @throws Exception 异常
     */
    @Test
    public void escapesXmlTypeValuesInXmlExport() throws Exception {
        OracleColumn xml = column("C_XML", "XMLTYPE", "DEMO", "T");
        OracleColumn name = column("NAME", "VARCHAR2", "DEMO", "T");
        DBColumns<OracleColumn> columns = new DBColumns<>(List.of(xml, name));
        Path file = Files.createTempFile("oracle-xml-export-", ".xml");
        try {
            DBDataExportConfig config = new DBDataExportConfig();
            try (ShellDBXmlTypeFileWriter writer =
                         new ShellDBXmlTypeFileWriter(file.toString(), config, columns, new ShellOracleDataFormatter())) {
                writer.writeHeader();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("C_XML", "<root>\n  <item id=\"1\">值</item>\n</root>\n");
                row.put("NAME", "a & b");
                writer.writeRecord(row);
                writer.writeTrial();
            }
            String content = Files.readString(file);
            assertTrue(content.contains("&lt;root&gt;"));
            assertTrue(content.contains("&lt;item id=&quot;1&quot;&gt;值&lt;/item&gt;"));
            assertTrue(content.contains("a &amp; b"));
            assertFalse(content.contains("\\n"));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * 执行ignoresOracleTimestamp默认值Expressions处理
     */
    @Test
    public void ignoresOracleTimestampDefaultExpressions() {
        OracleColumn createdAt = column("CREATED_AT", "TIMESTAMP(6)", "DEMO", "USERS");
        OracleRecord record = new OracleRecord(new DBColumns<>(List.of(createdAt)));
        record.putValue(createdAt, "SYSTIMESTAMP ");

        DBRecordData data = record.getRecordData();
        assertFalse(data.columns().contains("CREATED_AT"));
    }

    /**
     * 执行treatsSequence默认值AsMissingPrimary键值处理
     */
    @Test
    public void treatsSequenceDefaultAsMissingPrimaryKeyValue() {
        OracleColumn id = column("ID", "NUMBER", "DEMO", "USERS");
        id.setAutoIncrement(true);
        id.setDefaultValue("\"DEMO\".\"ISEQ$$_75188\".nextval");
        OracleRecord record = new OracleRecord(new DBColumns<>(List.of(id)));
        record.putValue(id, id.getDefaultValue());

        OracleRecordPrimaryKey primaryKey = new OracleRecordPrimaryKey();
        primaryKey.init(id, record);
        assertNull(primaryKey.getData());
        assertTrue(primaryKey.shouldReturnData());
    }

    /**
     * 执行excludesOracleVirtualColumnsFromDml处理
     */
    @Test
    public void excludesOracleVirtualColumnsFromDml() {
        OracleColumn username = column("USERNAME", "VARCHAR2", "DEMO", "ALL_TYPE_TEST");
        OracleColumn virtual = column("C_VIRTUAL", "VARCHAR2", "DEMO", "ALL_TYPE_TEST");
        virtual.setVirtual(true);
        OracleColumn bfile = column("C_BFILE", "BFILE", "DEMO", "ALL_TYPE_TEST");
        OracleColumn xml = column("C_XML", "XMLTYPE", "DEMO", "ALL_TYPE_TEST");
        // Oracle 11g在ALL_TAB_COLS中把XMLTYPE标记为虚拟列，但它仍然允许写入
        xml.setVirtual(true);
        xml.setTypeOwner("SYS");
        OracleColumn object = column("C_OBJECT", "T_ADDR", "DEMO", "ALL_TYPE_TEST_OBJ");
        object.setTypeOwner("DEMO");
        object.setTypeCode("OBJECT");
        OracleTypeMeta varcharMeta = new OracleTypeMeta(null, "VARCHAR2", null, List.of(), null);
        object.setTypeMeta(new OracleTypeMeta("DEMO", "T_ADDR", "OBJECT",
                List.of(new OracleTypeMeta.Attribute("STREET", varcharMeta)), null));
        OracleColumn collection = column("C_COLLECTION", "T_TAG_LIST", "DEMO", "ALL_TYPE_TEST_OBJ");
        collection.setVirtual(true);
        collection.setTypeOwner("DEMO");
        collection.setTypeCode("COLLECTION");
        collection.setTypeMeta(new OracleTypeMeta("DEMO", "T_TAG_LIST", "COLLECTION",
                List.of(), varcharMeta));
        OracleColumn anyData = column("C_ANYDATA", "ANYDATA", "DEMO", "ALL_TYPE_TEST_OBJ");
        anyData.setTypeOwner("SYS");
        anyData.setTypeCode("ANYDATA");

        DBColumns<OracleColumn> columns = new DBColumns<>(List.of(username, virtual, bfile, xml, object, collection, anyData));
        assertTrue(virtual.isVirtual());
        assertTrue(virtual.isGenerated());
        assertFalse(virtual.supportDefaultValue());
        assertTrue(xml.isVirtual());
        assertFalse(xml.isGenerated());
        assertTrue(xml.isDmlWritable());
        assertTrue(collection.isVirtual());
        assertFalse(collection.isGenerated());
        assertTrue(collection.isDmlWritable());
        OracleRecord record = new OracleRecord(columns);
        record.putValue(username, "alice");
        record.putValue(virtual, "computed");
        record.putValue(bfile, "external.dat");
        record.putValue(xml, "<root/>");
        record.putValue(object, "{\"STREET\":\"Main St\"}");
        record.putValue(collection, "[\"one\",\"two\"]");
        record.putValue(anyData, "data");

        DBRecordData data = record.getRecordData();
        assertFalse(data.columns().contains("C_VIRTUAL"));
        assertFalse(data.columns().contains("C_BFILE"));
        assertFalse(data.columns().contains("C_ANYDATA"));
        assertTrue(data.columns().contains("C_XML"));
        assertTrue(data.columns().contains("C_OBJECT"));
        assertTrue(data.columns().contains("C_COLLECTION"));
        assertTrue(object.supportJson());
        assertFalse(anyData.isDmlWritable());

        String sql = ShellOracleDataUtil.toInsertSql(columns, record, true);
        assertFalse(sql.contains("\"C_VIRTUAL\""));
        assertFalse(sql.contains("\"C_BFILE\""));
        assertFalse(sql.contains("\"C_ANYDATA\""));
        assertTrue(sql.contains("\"USERNAME\""));
        assertTrue(sql.contains("\"C_XML\""));
        assertTrue(sql.contains("\"C_OBJECT\""));
        assertTrue(sql.contains("\"C_COLLECTION\""));
    }

    /**
     * 执行renamesOracleRoutineDefinitionsWithoutChanging内容处理
     */
    @Test
    public void renamesOracleRoutineDefinitionsWithoutChangingBody() {
        String procedureDefinition = """
                CREATE OR REPLACE PROCEDURE      ADD_USER(
                    p_username IN VARCHAR2
                ) AS
                BEGIN
                    ADD_USER(p_username);
                END;
                /
                """;
        String expectedDefinition = """
                CREATE OR REPLACE PROCEDURE      "ADD_USER_RENAMED"(
                    p_username IN VARCHAR2
                ) AS
                BEGIN
                    ADD_USER(p_username);
                END;
                """;
        assertEquals(expectedDefinition.stripTrailing(), ShellOracleHelper.renameRoutineDefinition(
                procedureDefinition, "PROCEDURE", "ADD_USER", "ADD_USER_RENAMED"));

        String qualifiedDefinition = "CREATE OR REPLACE PROCEDURE \"DEMO\".\"ADD_USER\" AS BEGIN NULL; END;";
        assertEquals("CREATE OR REPLACE PROCEDURE \"DEMO\".\"ADD_USER_RENAMED\" AS BEGIN NULL; END;",
                ShellOracleHelper.renameRoutineDefinition(
                        qualifiedDefinition, "PROCEDURE", "ADD_USER", "ADD_USER_RENAMED"));

        String functionDefinition = "CREATE OR REPLACE NONEDITIONABLE FUNCTION DEMO . USER_COUNT RETURN NUMBER AS BEGIN RETURN 0; END; /";
        assertEquals("CREATE OR REPLACE NONEDITIONABLE FUNCTION DEMO . \"USER_COUNT_RENAMED\" RETURN NUMBER AS BEGIN RETURN 0; END;",
                ShellOracleHelper.renameRoutineDefinition(
                        functionDefinition, "FUNCTION", "USER_COUNT", "USER_COUNT_RENAMED"));

        try {
            ShellOracleHelper.renameRoutineDefinition(
                    "CREATE OR REPLACE PROCEDURE ADD_USER AS BEGIN NULL; END;",
                    "PROCEDURE", "MISSING_PROCEDURE", "NEW_PROCEDURE");
            fail("Expected missing routine name to be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("MISSING_PROCEDURE"));
        }
    }

    /**
     * 执行generatesSequenceTriggerCompatibleAutoIncrement处理
     */
    @Test
    public void generatesSequenceTriggerCompatibleAutoIncrement() {
        OracleTable table = new OracleTable();
        table.setSchema("APP");
        table.setName("USERS");

        OracleColumn id = column("ID", "NUMBER", "APP", "USERS");
        id.setSize(19);
        id.setPrimaryKey(true);
        id.setNullable(false);
        id.setAutoIncrement(true);

        OracleColumn name = column("NAME", "VARCHAR2", "APP", "USERS");
        name.setSize(255);
        name.setNullable(false);

        DBTableCreateParam<OracleTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id, name)));
        param.setTriggers(new DBTriggers<>());

        List<String> sql = DBTableCreateSqlGenerator.generateSql(param, OracleTableCreateSqlGenerator.class);
        String ddl = String.join("\n", sql);
        assertTrue(ddl.contains("CREATE TABLE \"APP\".\"USERS\""));
        assertTrue(ddl.contains("PRIMARY KEY (\"ID\")"));
        assertTrue(sql.contains("CREATE SEQUENCE \"APP\".\"USERS_ID_SEQ\" START WITH 1 INCREMENT BY 1 NOCACHE;"));
        assertTrue(ddl.contains("CREATE OR REPLACE TRIGGER \"APP\".\"USERS_ID_TRG\" BEFORE INSERT ON \"APP\".\"USERS\""));
        assertTrue(ddl.contains(":NEW.\"ID\""));
    }

    /**
     * 执行generatesOracleIdentityWhenExplicitlySelected处理
     */
    @Test
    public void generatesOracleIdentityWhenExplicitlySelected() {
        OracleTable table = new OracleTable();
        table.setSchema("APP");
        table.setName("USERS");

        OracleColumn id = column("ID", "NUMBER", "APP", "USERS");
        id.setSize(19);
        id.setPrimaryKey(true);
        id.setNullable(false);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("IDENTITY");

        DBTableCreateParam<OracleTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id)));
        param.setTriggers(new DBTriggers<>());

        String ddl = String.join("\n", DBTableCreateSqlGenerator.generateSql(param, OracleTableCreateSqlGenerator.class));
        assertTrue("Unexpected Oracle identity DDL: " + ddl,
                ddl.contains("\"ID\" NUMBER(19) GENERATED BY DEFAULT ON NULL AS IDENTITY"));
        assertFalse(ddl.contains("CREATE SEQUENCE"));
        assertFalse(ddl.contains("CREATE OR REPLACE TRIGGER"));
    }

    /**
     * 执行generatesUpdatesOracleVirtualColumns处理
     */
    @Test
    public void generatesAndUpdatesOracleVirtualColumns() {
        OracleTable table = new OracleTable();
        table.setSchema("APP");
        table.setName("METRICS");

        OracleColumn amount = column("AMOUNT", "NUMBER", "APP", "METRICS");
        amount.setSize(20);
        amount.setDigits(2);
        amount.setNullable(true);
        assertTrue(amount.supportGenerated());
        assertFalse(column("PAYLOAD", "CLOB", "APP", "METRICS").supportGenerated());

        OracleColumn doubled = column("DOUBLED", "NUMBER", "APP", "METRICS");
        doubled.setSize(20);
        doubled.setDigits(2);
        doubled.setNullable(true);
        doubled.setGenerated(true);
        doubled.setGeneratedExpression("\"AMOUNT\" * 2");

        DBTableCreateParam<OracleTable> createParam = new DBTableCreateParam<>(table);
        createParam.setTable(table);
        createParam.setColumns(DBColumns.of(List.of(amount, doubled)));
        String createSql = String.join("\n",
                DBTableCreateSqlGenerator.generateSql(createParam, OracleTableCreateSqlGenerator.class));
        assertTrue(createSql, createSql.contains(
                "\"DOUBLED\" NUMBER(20,2) GENERATED ALWAYS AS (\"AMOUNT\" * 2) VIRTUAL"));
        assertFalse(createSql.contains("\"DOUBLED\" NUMBER(20,2) DEFAULT"));

        doubled.setGeneratedExpression("\"AMOUNT\" * 3");
        DBTableAlertParam<OracleTable> alertParam = new DBTableAlertParam<>(table);
        alertParam.setTable(table);
        alertParam.setColumns(DBColumns.of(List.of(amount, doubled)));
        String alertSql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam, OracleTableAlertSqlGenerator.class);
        assertTrue(alertSql, alertSql.contains(
                "MODIFY (\"DOUBLED\" NUMBER(20,2) GENERATED ALWAYS AS (\"AMOUNT\" * 3) VIRTUAL)"));

        doubled.setGenerated(false);
        alertParam.setColumns(DBColumns.of(List.of(amount, doubled)));
        alertParam.setIdentitySupported(false);
        alertSql = String.join("\n",
                DBTableAlertSqlGenerator.generateSql(alertParam, OracleTableAlertSqlGenerator.class));
        assertTrue(alertSql, alertSql.contains("ADD (\"TMP_"));
        assertTrue(alertSql, alertSql.contains("SET \"TMP_"));
        assertTrue(alertSql, alertSql.contains("DROP COLUMN \"DOUBLED\""));
        assertTrue(alertSql, alertSql.contains("RENAME COLUMN \"TMP_"));

        OracleColumn regular = column("REGULAR", "NUMBER", "APP", "METRICS");
        regular.setSize(20);
        regular.setNullable(true);
        regular.setGenerated(false);
        regular.setGenerated(true);
        regular.setGeneratedExpression("\"AMOUNT\" * 4");
        alertParam.setColumns(DBColumns.of(List.of(amount, regular)));
        alertParam.setIdentitySupported(false);
        alertSql = String.join("\n",
                DBTableAlertSqlGenerator.generateSql(alertParam, OracleTableAlertSqlGenerator.class));
        assertTrue(alertSql, alertSql.contains("ADD (\"TMP_"));
        assertTrue(alertSql, alertSql.contains("\"AMOUNT\" * 4"));
        assertTrue(alertSql, alertSql.contains("DROP COLUMN \"REGULAR\""));
        assertTrue(alertSql, alertSql.contains("RENAME COLUMN \"TMP_"));
        assertFalse(alertSql, alertSql.contains("SET \"TMP_"));
    }

    /**
     * 执行exposesEditableOracleGenerated列Controls处理
     *
     * @throws Exception 异常
     */
    @Test
    public void exposesEditableOracleGeneratedColumnControls() throws Exception {
        String fxml = Files.readString(Path.of(
                "src/main/resources/tabs/oracle/table/shellOracleTableColumnExtra.fxml"));
        String controller = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/oracle/table/ShellOracleTableColumnExtraController.java"));

        assertTrue(fxml.contains("DBColumnKindComboBox"));
        assertTrue(fxml.contains("fx:id=\"columnKindBox\""));
        assertTrue(fxml.contains("fx:id=\"columnKind\""));
        assertTrue(fxml.contains("fx:id=\"generatedExpression\""));
        assertFalse(fxml.contains("fx:id=\"generated\""));
        assertTrue(controller.contains("this.column.supportGenerated()"));
        assertTrue(controller.contains("OracleColumn.KIND_GENERATED"));
        assertTrue(controller.contains("this.column.setGeneratedExpression("));
        assertTrue(controller.contains("this.column.normalizeGeneratedAttributes()"));
    }

    /**
     * 将defaultsMissingSizesFallsBack转换为SequenceOnOracle11g
     */
    @Test
    public void defaultsMissingSizesAndFallsBackToSequenceOnOracle11g() {
        OracleTable table = new OracleTable();
        table.setSchema("DEMO");
        table.setName("t1");

        OracleColumn text = column("a", "VARCHAR", "DEMO", "t1");
        text.setNullable(true);

        OracleColumn id = column("id", "INT", "DEMO", "t1");
        id.setPrimaryKey(true);
        id.setNullable(false);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("IDENTITY");

        DBTableCreateParam<OracleTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(text, id)));
        param.setTriggers(new DBTriggers<>());

        param.setIdentitySupported(true);
        String modernDdl = String.join("\n", DBTableCreateSqlGenerator.generateSql(param, OracleTableCreateSqlGenerator.class));
        assertTrue("Missing VARCHAR length should default to 255: " + modernDdl,
                modernDdl.contains("\"a\" VARCHAR(255) NULL"));
        assertTrue(modernDdl.contains("\"id\" INT GENERATED BY DEFAULT ON NULL AS IDENTITY"));

        param.setIdentitySupported(false);
        String legacyDdl = String.join("\n", DBTableCreateSqlGenerator.generateSql(param, OracleTableCreateSqlGenerator.class));
        assertTrue("Oracle 11g should receive a default VARCHAR length: " + legacyDdl,
                legacyDdl.contains("\"a\" VARCHAR(255) NULL"));
        assertFalse(legacyDdl.contains("GENERATED BY DEFAULT ON NULL AS IDENTITY"));
        assertTrue(legacyDdl.contains("CREATE SEQUENCE \"DEMO\".\"T1_ID_SEQ\""));
        assertTrue(legacyDdl.contains("CREATE OR REPLACE TRIGGER \"DEMO\".\"T1_ID_TRG\""));
    }

    /**
     * 将convertsExisting列转换为IdentitySequenceTriggerFallback
     */
    @Test
    public void convertsExistingColumnToIdentityWithSequenceTriggerFallback() {
        OracleTable table = new OracleTable();
        table.setSchema("APP");
        table.setName("USERS");

        OracleColumn id = column("ID", "NUMBER", "APP", "USERS");
        id.setSize(19);
        id.setPrimaryKey(true);
        id.setNullable(false);
        id.setAutoIncrement(false);
        id.setAutoIncrementType("SEQUENCE_TRIGGER");
        id.setType("INT");
        id.setAutoIncrement(true);
        id.setAutoIncrementType("IDENTITY");

        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id)));

        param.setIdentitySupported(true);
        String ddl = String.join("\n",
                DBTableAlertSqlGenerator.generateSql(param, OracleTableAlertSqlGenerator.class));
        assertFalse(ddl, ddl.contains("MODIFY (\"ID\" GENERATED BY DEFAULT ON NULL AS IDENTITY)"));
        assertTrue(ddl, ddl.contains("SELECT NVL(MAX(\"ID\"), 0) + 1 INTO V_START"));
        assertTrue(ddl, ddl.contains("CREATE SEQUENCE \"APP\".\"USERS_ID_SEQ\" START WITH"));
        assertTrue(ddl, ddl.contains("CREATE OR REPLACE TRIGGER \"APP\".\"USERS_ID_TRG\""));
    }

    /**
     * 执行rebuildsVirtualColumnsThatReferenceModifiedColumns处理
     */
    @Test
    public void rebuildsVirtualColumnsThatReferenceModifiedColumns() {
        OracleTable table = new OracleTable();
        table.setSchema("APP");
        table.setName("METRICS");

        OracleColumn amount = column("AMOUNT", "NUMBER", "APP", "METRICS");
        amount.setSize(20);
        amount.setDigits(2);
        amount.setNullable(true);
        amount.setType("INT");

        OracleColumn doubled = column("DOUBLED", "NUMBER", "APP", "METRICS");
        doubled.setSize(20);
        doubled.setNullable(true);
        doubled.setGenerated(true);
        doubled.setGeneratedExpression("\"AMOUNT\" * 2");

        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(amount, doubled)));

        param.setIdentitySupported(true);
        String ddl = String.join("\n",
                DBTableAlertSqlGenerator.generateSql(param, OracleTableAlertSqlGenerator.class));
        int dropIndex = ddl.indexOf("DROP COLUMN \"DOUBLED\"");
        int addTemporaryIndex = ddl.indexOf("ADD (\"TMP_");
        int updateIndex = ddl.indexOf("SET \"TMP_");
        int dropAmountIndex = ddl.indexOf("DROP COLUMN \"AMOUNT\"");
        int renameIndex = ddl.indexOf("RENAME COLUMN \"TMP_");
        int addIndex = ddl.indexOf("ADD (\"DOUBLED\" NUMBER(20)");
        assertTrue(ddl, dropIndex >= 0);
        assertTrue(ddl, addTemporaryIndex > dropIndex);
        assertTrue(ddl, updateIndex > addTemporaryIndex);
        assertTrue(ddl, dropAmountIndex > updateIndex);
        assertTrue(ddl, renameIndex > dropAmountIndex);
        assertTrue(ddl, addIndex > renameIndex);
        assertFalse(ddl, ddl.contains("MODIFY (\"AMOUNT\" INT)"));
        assertTrue(ddl, ddl.contains(
                "\"DOUBLED\" NUMBER(20) GENERATED ALWAYS AS (\"AMOUNT\" * 2) VIRTUAL"));
    }

    /**
     * 执行renamesLegacyAutoIncrementObjects处理
     */
    @Test
    public void renamesLegacyAutoIncrementObjects() {
        OracleTable table = new OracleTable();
        table.setSchema("APP");
        table.setName("USERS");

        OracleColumn id = column("ID", "NUMBER", "APP", "USERS");
        id.setSize(19);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setName("USER_ID");

        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id)));
        param.setTriggers(new DBTriggers<>());

        String ddl = DBTableAlertSqlGenerator.generateSqlSingle(param, OracleTableAlertSqlGenerator.class);
        assertTrue(ddl.contains("RENAME COLUMN \"ID\" TO \"USER_ID\""));
        assertTrue(ddl.contains("DROP TRIGGER \"APP\".\"USERS_ID_TRG\""));
        assertTrue(ddl.contains("DROP SEQUENCE \"APP\".\"USERS_ID_SEQ\""));
        assertTrue(ddl.contains("CREATE SEQUENCE \"APP\".\"USERS_USER_ID_SEQ\""));
        assertTrue(ddl.contains("CREATE OR REPLACE TRIGGER \"APP\".\"USERS_USER_ID_TRG\""));
    }

    /**
     * 执行skips列ModifyWhenOnlyCommentChanges处理
     */
    @Test
    public void skipsColumnModifyWhenOnlyCommentChanges() {
        OracleTable table = new OracleTable();
        table.setSchema("DEMO");
        table.setName("USERS");

        OracleColumn username = column("USERNAME", "VARCHAR2", "DEMO", "USERS");
        username.setSize(100);
        username.setNullable(false);
        username.setComment("old comment");
        username.setComment("new comment");

        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(username)));

        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, OracleTableAlertSqlGenerator.class);
        assertFalse(sql.contains(" MODIFY ("));
        assertTrue(sql.contains("COMMENT ON COLUMN"));
    }

    /**
     * 执行omitsUnchangedNotNullIn列Modify处理
     */
    @Test
    public void omitsUnchangedNotNullInColumnModify() {
        OracleTable table = new OracleTable();
        table.setSchema("DEMO");
        table.setName("USERS");

        OracleColumn username = column("USERNAME", "VARCHAR2", "DEMO", "USERS");
        username.setSize(100);
        username.setNullable(false);
        username.setSize(128);

        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(username)));

        String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, OracleTableAlertSqlGenerator.class);
        assertTrue(sql.contains(" MODIFY ("));
        assertFalse(sql.contains("NOT NULL"));
    }

    /**
     * 执行preservesCustomSequenceTriggerNames处理
     */
    @Test
    public void preservesCustomSequenceAndTriggerNames() {
        OracleTable table = new OracleTable();
        table.setSchema("APP");
        table.setName("USERS");

        OracleColumn id = column("ID", "NUMBER", "APP", "USERS");
        id.setSize(19);
        id.setPrimaryKey(true);
        id.setNullable(false);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("SEQUENCE_TRIGGER");
        id.setAutoIncrementSequenceName("CUSTOM_ID_SEQ");
        id.setAutoIncrementTriggerName("CUSTOM_ID_TRG");
        id.setName("USER_ID");

        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id)));
        param.setTriggers(new DBTriggers<>());

        String ddl = DBTableAlertSqlGenerator.generateSqlSingle(param, OracleTableAlertSqlGenerator.class);
        assertTrue(ddl.contains("RENAME COLUMN \"ID\" TO \"USER_ID\""));
        assertFalse(ddl.contains("DROP TRIGGER"));
        assertFalse(ddl.contains("DROP SEQUENCE"));
        assertFalse(ddl.contains("CREATE SEQUENCE"));
        assertTrue(ddl.contains("CREATE OR REPLACE TRIGGER \"APP\".\"CUSTOM_ID_TRG\""));
        assertTrue(ddl.contains("SELECT \"APP\".\"CUSTOM_ID_SEQ\".NEXTVAL INTO :NEW.\"USER_ID\""));
    }

    /**
     * 执行generatesCompatibleSequence视图Ddl处理
     */
    @Test
    public void generatesCompatibleSequenceAndViewDdl() {
        OracleSequence sequence = new OracleSequence("USER_ID_SEQ");
        sequence.setSchema("APP");
        sequence.setIncrementBy(BigInteger.ONE);
        sequence.setMinVal(BigInteger.ONE);
        sequence.setCurrentVal(BigInteger.ONE);

        DBSequenceCreateParam<OracleSequence> sequenceParam = new DBSequenceCreateParam<>(null, null);
        sequenceParam.setSequence(sequence);
        String sequenceDdl = DBSequenceCreateSqlGenerator.generateSqlSingle(sequenceParam, OracleSequenceCreateSqlGenerator.class);
        assertTrue(sequenceDdl.startsWith("CREATE SEQUENCE \"APP\".\"USER_ID_SEQ\""));
        assertTrue(sequenceDdl.contains(" START WITH 1 "));
        assertTrue(sequenceDdl.endsWith("NOCYCLE"));

        OracleView view = new OracleView();
        view.setSchema("APP");
        view.setName("ACTIVE_USERS");
        view.setDefinition("SELECT * FROM \"APP\".\"USERS\" WHERE \"ACTIVE\" = 1\nWITH READ ONLY");
        view.setSecurityType("CURRENT_USER");
        view.setUpdatable(false);

        DBViewCreateParam<OracleView> viewParam = new DBViewCreateParam<>(view);
        viewParam.setView(view);
        String viewDdl = DBViewCreateSqlGenerator.generateSqlSingle(viewParam, OracleViewCreateSqlGenerator.class);
        assertTrue(viewDdl.contains("CREATE VIEW \"APP\".\"ACTIVE_USERS\"\nBEQUEATH CURRENT_USER AS"));
        assertTrue(viewDdl.endsWith("WITH READ ONLY;"));
        assertEquals(viewDdl.indexOf("WITH READ ONLY"), viewDdl.lastIndexOf("WITH READ ONLY"));
        viewParam.setIncludeSecurityType(false);
        assertFalse(DBViewCreateSqlGenerator.generateSql(viewParam, OracleViewCreateSqlGenerator.class).get(0)
                .contains("BEQUEATH CURRENT_USER"));
    }

    /**
     * 执行normalizesFullBareTriggerBodies处理
     */
    @Test
    public void normalizesFullAndBareTriggerBodies() {
        String fullDdl = "CREATE OR REPLACE TRIGGER \"APP\".\"T\" BEFORE INSERT ON \"APP\".\"USERS\" FOR EACH ROW BEGIN :NEW.\"ID\" := 1; END;";
        assertEquals("BEGIN :NEW.\"ID\" := 1; END;", ShellOracleHelper.normalizeTriggerBody(fullDdl));
        assertEquals("BEGIN NULL; END;", ShellOracleHelper.normalizeTriggerBody("NULL"));
        assertEquals("BEGIN SELECT 1 INTO :NEW.\"ID\" FROM DUAL; END;",
                ShellOracleHelper.normalizeTriggerBody("BEGIN SELECT 1 INTO :NEW.\"ID\" FROM DUAL; END;"));
    }

    /**
     * 执行normalizesTriggerWhenClauseParentheses处理
     */
    @Test
    public void normalizesTriggerWhenClauseWithParentheses() {
        String trigger = """
                CREATE OR REPLACE TRIGGER "APP"."USERS_ID_TRG"
                BEFORE INSERT ON "APP"."USERS"
                FOR EACH ROW WHEN NEW."ID" IS NULL
                BEGIN
                    SELECT USERS_ID_SEQ.NEXTVAL INTO :NEW."ID" FROM DUAL;
                END;
                """;
        String normalized = ShellOracleHelper.normalizeTriggerDefinition(trigger);
        assertTrue(normalized.contains("WHEN (NEW.\"ID\" IS NULL)"));

        String parenthesized = trigger.replace("WHEN NEW.\"ID\" IS NULL", "WHEN (NEW.\"ID\" IS NULL)");
        assertEquals(parenthesized, ShellOracleHelper.normalizeTriggerDefinition(parenthesized));

        String metadataDefinition = trigger + "ALTER TRIGGER \"APP\".\"USERS_ID_TRG\" ENABLE";
        String normalizedMetadata = ShellOracleHelper.normalizeTriggerDefinition(metadataDefinition);
        assertTrue(normalizedMetadata.contains("WHEN (NEW.\"ID\" IS NULL)"));
        assertFalse(normalizedMetadata.contains("ALTER TRIGGER"));
    }

    /**
     * 执行buildsRepeatableOracleDropBlocks处理
     */
    @Test
    public void buildsRepeatableOracleDropBlocks() {
        String ddl = ShellOracleHelper.buildDropIfExistsSql("TABLE", "USERS");
        assertTrue(ddl.contains("EXECUTE IMMEDIATE 'DROP TABLE \"USERS\"'"));
        assertTrue(ddl.contains("SQLCODE NOT IN (-942, -1418, -2289, -4043, -4080, -32794)"));
        assertTrue(ddl.strip().endsWith("/"));

        String cascadeDdl = ShellOracleHelper.buildDropIfExistsSql("TABLE", "USERS", "CASCADE CONSTRAINTS");
        assertTrue(cascadeDdl.contains("EXECUTE IMMEDIATE 'DROP TABLE \"USERS\" CASCADE CONSTRAINTS'"));
    }

    /**
     * 执行detectsOracle对象NotFound错误处理
     */
    @Test
    public void detectsOracleObjectNotFoundErrors() {
        assertTrue(ShellOracleHelper.isObjectNotExists(
                new ShellException(new SQLException("table or view does not exist", "42000", 942))));
        assertTrue(ShellOracleHelper.isObjectNotExists(
                new SQLException("sequence does not exist", "42000", 2289)));
        assertTrue(ShellOracleHelper.isObjectNotExists(
                new RuntimeException("ORA-04080: trigger 'MISSING' does not exist")));
        assertFalse(ShellOracleHelper.isObjectNotExists(
                new SQLException("unique constraint violated", "23000", 1)));
        assertFalse(ShellOracleHelper.isObjectNotExists(
                new RuntimeException("ORA-00001: unique constraint violated")));
        assertTrue(ShellOracleHelper.isTablespaceUnavailable(
                new ShellException(new SQLException("tablespace unavailable", "42000", 1129))));
        assertFalse(ShellOracleHelper.isTablespaceUnavailable(
                new SQLException("table or view does not exist", "42000", 942)));
        assertTrue(ShellOracleHelper.isIgnorableDropError(
                "DROP TABLE \"USERS\"", new SQLException("missing", "42000", 942)));
        assertTrue(ShellOracleHelper.isIgnorableDropError(
                "/* script */\n-- table\nDROP TABLE \"USERS\"", new SQLException("missing", "42000", 942)));
        assertFalse(ShellOracleHelper.isIgnorableDropError(
                "CREATE TABLE \"USERS\" (\"ID\" NUMBER)", new SQLException("missing", "42000", 942)));
        assertEquals("DROP TABLE \"USERS\"",
                ShellOracleHelper.stripLeadingComments("/* script */\n-- table\nDROP TABLE \"USERS\""));
    }

    /**
     * 执行splitsOracleSQLPlusPlSQLScripts处理
     */
    @Test
    public void splitsOracleSqlPlusAndPlSqlScripts() {
        String script = """
                CREATE OR REPLACE TYPE APP.T_VALUE AS OBJECT (
                    ID NUMBER,
                    LABEL VARCHAR2(100)
                );
                /
                CREATE OR REPLACE PROCEDURE APP.P_TEST AS
                BEGIN
                    INSERT INTO APP.LOGS (MESSAGE) VALUES (q'[a;b]');
                END;
                /
                SELECT q'{c;d}' FROM DUAL;
                """;

        List<String> statements = ShellOracleDataRunSqlFileHandler.splitOracleSql(script);
        assertEquals(3, statements.size());
        assertTrue(statements.get(0).startsWith("CREATE OR REPLACE TYPE"));
        assertFalse(statements.get(0).contains("\n/"));
        assertTrue(statements.get(1).contains("q'[a;b]'"));
        assertTrue(statements.get(1).endsWith("END;"));
        assertFalse(statements.get(1).contains("\n/"));
        assertEquals("SELECT q'{c;d}' FROM DUAL", statements.get(2));
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @param schema 参数
     * @param tableName 表名称
     * @return 处理结果
     */
    private static OracleColumn column(String name, String type, String schema, String tableName) {
        OracleColumn column = new OracleColumn();
        column.setName(name);
        column.setType(type);
        column.setSchema(schema);
        column.setTableName(tableName);
        return column;
    }
}
