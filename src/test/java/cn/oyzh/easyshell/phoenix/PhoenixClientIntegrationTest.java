package cn.oyzh.easyshell.phoenix;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixIndex;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecordPrimaryKey;
import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.easyshell.phoenix.object.PhoenixSequence;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.phoenix.object.PhoenixView;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Phoenix 专用协议真实库集成测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixClientIntegrationTest {

    private static final String HOST = "127.0.0.1";
    private static final int PORT = 18765;
    private static final String SCHEMA = "PHX_IT";
    private static final String TABLE = "T_MAIN";
    private static final String VIEW = "V_MAIN";
    private static final String SEQ = "SEQ_MAIN";

    private static ShellPhoenixClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Phoenix endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellPhoenixColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.PHOENIX);
        connect.setName("phoenix-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser("phoenix");
        connect.setPassword("");
        connect.setConnectTimeOut(10);
        ShellDBProviderConfig.select(connect, "phoenix-jdbc", "6.0.0", "remote");
        client = new ShellPhoenixClient(connect);
        client.start(15000);
        assertTrue("Phoenix client should connect", client.isConnected());
        cleanup();
        PhoenixSchema schema = new PhoenixSchema();
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    @AfterClass
    public static void tearDown() {
        try {
            cleanup();
        } catch (Exception ignored) {
        }
        if (client != null) {
            try {
                client.dropSchema(null, SCHEMA);
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    private static void cleanup() {
        if (client == null) {
            return;
        }
        try {
            client.executeSqlSimple(null, null, "DROP VIEW IF EXISTS \"" + SCHEMA + "\".\"" + VIEW + "\" CASCADE");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP SEQUENCE IF EXISTS \"" + SCHEMA + "\".\"" + SEQ + "\"");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"" + TABLE + "\" CASCADE");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"T_CLONE\" CASCADE");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"T_ALTER\" CASCADE");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP INDEX IF EXISTS \"IDX_TAG\" ON \"" + SCHEMA + "\".\"" + TABLE + "\"");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP VIEW IF EXISTS \"" + SCHEMA + "\".\"V_RENAME\" CASCADE");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"T_RENAME_SRC\" CASCADE");
        } catch (Exception ignored) {
        }
        try {
            client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + SCHEMA + "\".\"T_RENAME_DST\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(null, SCHEMA);
        param.setTableName(name);
        return param;
    }

    private static String queryString(String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, SCHEMA, sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertNotNull(result.getRecords());
        assertFalse(result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    @Test
    public void connectionAndSchemaMetadata() {
        assertFalse(client.selectProduct().isBlank());
        assertFalse(client.selectVersion().isBlank());
        List<PhoenixSchema> schemas = client.selectSchemas();
        assertTrue(schemas.stream().anyMatch(s -> "DEFAULT".equalsIgnoreCase(s.getName())));
        assertTrue(schemas.stream().anyMatch(s -> SCHEMA.equalsIgnoreCase(s.getName())));
        assertFalse(schemas.stream().anyMatch(s -> "SYSTEM".equalsIgnoreCase(s.getName())));
    }

    @Test
    public void tableCrudAndDesign() {
        cleanup();
        PhoenixTable table = new PhoenixTable(TABLE);
        table.setSchema(SCHEMA);
        table.setImmutableRows("true");
        table.setSaltBuckets("2");
        table.setDefaultColumnFamily("0");
        table.setDisableWal("true");
        PhoenixColumn id = new PhoenixColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        PhoenixColumn name = new PhoenixColumn("name");
        name.setType("VARCHAR");
        name.setSize(64);
        PhoenixColumn flag = new PhoenixColumn("flag");
        flag.setType("BOOLEAN");
        PhoenixColumn amount = new PhoenixColumn("amount");
        amount.setType("DECIMAL");
        amount.setSize(12);
        amount.setDigits(2);
        PhoenixColumn born = new PhoenixColumn("born");
        born.setType("DATE");
        PhoenixColumn created = new PhoenixColumn("created");
        created.setType("TIMESTAMP");
        PhoenixColumn payload = new PhoenixColumn("payload");
        payload.setType("VARBINARY");
        PhoenixColumn tags = new PhoenixColumn("tags");
        tags.setType("INTEGER ARRAY");
        DBColumns<PhoenixColumn> columns = new DBColumns<>(new ArrayList<>(List.of(id, name, flag, amount, born, created, payload, tags)));
        DBTableCreateParam<PhoenixTable> create = new DBTableCreateParam<>(table);
        create.setColumns(columns);
        client.createTable(create);

        List<PhoenixTable> tables = client.selectTables(new DBTableSelectParam(null, SCHEMA));
        assertTrue(tables.stream().anyMatch(t -> TABLE.equalsIgnoreCase(t.getName())));
        DBTableSelectParam full = tableParam(TABLE);
        full.setFull(true);
        PhoenixTable loaded = client.selectTable(full);
        assertNotNull(loaded);
        assertEquals("true", loaded.getImmutableRows());
        assertEquals("2", loaded.getSaltBuckets());
        assertEquals("true", loaded.getDisableWal());
        List<PhoenixColumn> readColumns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, TABLE));
        assertEquals(8, readColumns.size());
        assertTrue(client.selectPrimaryKeys(loaded).contains("id"));
        String ddl = client.showCreateTable(loaded);
        assertNotNull(ddl);
        assertTrue(ddl, ddl.contains("CONSTRAINT \"PK\" PRIMARY KEY"));
        assertTrue(ddl, ddl.toUpperCase().contains("IMMUTABLE_ROWS=TRUE"));
        assertTrue(ddl, ddl.toUpperCase().contains("SALT_BUCKETS=2"));

        PhoenixRecord record = new PhoenixRecord(new ArrayList<>(readColumns));
        record.putValue("id", 1);
        record.putValue("name", "alpha");
        record.putValue("flag", true);
        record.putValue("amount", new BigDecimal("12.34"));
        record.putValue("born", LocalDate.of(2024, 2, 3));
        record.putValue("created", Timestamp.valueOf(LocalDateTime.of(2024, 2, 3, 4, 5, 6)));
        record.putValue("payload", new byte[]{1, 2, (byte) 255});
        record.putValue("tags", "ARRAY[1,2,3]");
        PhoenixColumn idColumn = readColumns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        PhoenixRecordPrimaryKey key = new PhoenixRecordPrimaryKey();
        key.init(idColumn, record);
        DBRecordInsertParam<PhoenixRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCHEMA);
        insert.setTableName(TABLE);
        insert.setRecord(record.getRecordData());
        insert.setPrimaryKey(key);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals(1L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, TABLE)));
        PhoenixRecord loadedRecord = client.selectRecord(new DBRecordSelectParam<>(null, SCHEMA, TABLE));
        assertNotNull(loadedRecord);
        assertEquals("alpha", String.valueOf(loadedRecord.getValue("name")));

        PhoenixRecord change = new PhoenixRecord(new ArrayList<>(readColumns));
        change.putValue("name", "beta");
        change.putValue("tags", new Object[]{4, 5});
        DBRecordUpdateParam<PhoenixRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(TABLE);
        update.setPrimaryKey(key);
        update.setUpdateRecord(change.getRecordData());
        assertEquals(1L, client.updateRecord(update));
        assertEquals("beta", queryString("SELECT \"name\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE \"id\" = 1"));

        DBCloneParam clone = new DBCloneParam(null, SCHEMA, TABLE, "T_CLONE", true);
        client.cloneTable(clone);
        assertEquals(1L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, "T_CLONE")));
        assertEquals("beta", queryString("SELECT \"name\" FROM \"" + SCHEMA + "\".\"T_CLONE\" WHERE \"id\" = 1"));

        DBRecordDeleteParam<PhoenixRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, SCHEMA);
        delete.setTableName(TABLE);
        delete.setPrimaryKey(key);
        assertEquals(1L, client.deleteRecord(delete));
        assertEquals(0L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, TABLE)));

        PhoenixTable alter = new PhoenixTable("T_ALTER");
        alter.setSchema(SCHEMA);
        PhoenixColumn aid = new PhoenixColumn("id");
        aid.setType("INTEGER");
        aid.setPrimaryKey(true);
        PhoenixColumn aname = new PhoenixColumn("name");
        aname.setType("VARCHAR");
        DBColumns<PhoenixColumn> alterCols = new DBColumns<>(new ArrayList<>(List.of(aid, aname)));
        DBTableCreateParam<PhoenixTable> alterCreate = new DBTableCreateParam<>(alter);
        alterCreate.setColumns(alterCols);
        client.createTable(alterCreate);
        List<PhoenixColumn> changed = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, "T_ALTER"));
        PhoenixColumn added = new PhoenixColumn("extra");
        added.setType("BIGINT");
        added.setCreated(true);
        changed.add(added);
        PhoenixTable alterLoaded = client.selectTable(tableParam("T_ALTER"));
        DBTableAlertParam<PhoenixTable> alert = new DBTableAlertParam<>(alterLoaded);
        alert.setColumns(new DBColumns<>(new ArrayList<>(changed)));
        client.alertTable(alert);
        List<PhoenixColumn> after = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, "T_ALTER"));
        assertEquals(3, after.size());
        assertTrue(after.stream().anyMatch(c -> "extra".equalsIgnoreCase(c.getName())));

        client.dropTable(loaded);
        assertFalse(client.selectTables(new DBTableSelectParam(null, SCHEMA)).stream()
                .anyMatch(t -> TABLE.equalsIgnoreCase(t.getName())));
    }

    @Test
    public void indexViewSequenceAndQuery() {
        cleanup();
        PhoenixTable table = new PhoenixTable(TABLE);
        table.setSchema(SCHEMA);
        PhoenixColumn id = new PhoenixColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        PhoenixColumn tag = new PhoenixColumn("tag");
        tag.setType("VARCHAR");
        DBColumns<PhoenixColumn> columns = new DBColumns<>(new ArrayList<>(List.of(id, tag)));
        DBTableCreateParam<PhoenixTable> create = new DBTableCreateParam<>(table);
        create.setColumns(columns);
        client.createTable(create);
        client.executeSqlSimple(null, SCHEMA, "UPSERT INTO \"" + SCHEMA + "\".\"" + TABLE + "\" (\"id\",\"tag\") VALUES (1, 'x')");

        client.executeSqlSimple(null, SCHEMA, "CREATE INDEX \"IDX_TAG\" ON \"" + SCHEMA + "\".\"" + TABLE + "\" (\"tag\") ASYNC");
        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, null);
        indexParam.setTableName(TABLE);
        List<PhoenixIndex> indexes = client.selectIndexes(indexParam);
        assertTrue("index should exist: " + indexes, indexes.stream().anyMatch(i -> "IDX_TAG".equalsIgnoreCase(i.getName())));
        PhoenixIndex index = indexes.stream().filter(i -> "IDX_TAG".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
        assertFalse(index.getColumns().isEmpty());
        String indexDdl = client.showCreateIndex(index);
        assertNotNull(indexDdl);
        assertTrue(indexDdl.toUpperCase().contains("CREATE INDEX"));
        client.dropIndex(index);

        PhoenixView view = new PhoenixView(VIEW);
        view.setSchema(SCHEMA);
        view.setDefinition("SELECT * FROM \"" + SCHEMA + "\".\"" + TABLE + "\"");
        DBViewCreateParam<PhoenixView> viewCreate = new DBViewCreateParam<>(view);
        client.createView(viewCreate);
        DBViewSelectParam viewSelect = new DBViewSelectParam(null, SCHEMA, VIEW);
        viewSelect.setViewName(VIEW);
        viewSelect.setFull(true);
        PhoenixView loadedView = client.selectView(viewSelect);
        assertNotNull(loadedView);
        String viewDdl = client.showCreateView(loadedView);
        assertNotNull(viewDdl);
        assertTrue(viewDdl.toUpperCase().contains("CREATE VIEW"));
        assertEquals("x", queryString("SELECT \"tag\" FROM \"" + SCHEMA + "\".\"" + VIEW + "\" WHERE \"id\" = 1"));
        client.dropView(loadedView);

        PhoenixSequence sequence = new PhoenixSequence(SEQ);
        sequence.setSchema(SCHEMA);
        sequence.setCurrentVal(BigInteger.valueOf(5));
        sequence.setIncrementBy(BigInteger.valueOf(2));
        sequence.setCacheSize(BigInteger.TEN);
        DBSequenceCreateParam<PhoenixSequence> seqCreate = new DBSequenceCreateParam<>(null, SCHEMA);
        seqCreate.setSequence(sequence);
        client.createSequence(seqCreate);
        List<PhoenixSequence> sequences = client.selectSequences(new DBSequenceSelectParam(null, SCHEMA, null));
        assertTrue(sequences.stream().anyMatch(s -> SEQ.equalsIgnoreCase(s.getName())));
        String seqDdl = client.showCreateSequence(sequence);
        assertNotNull(seqDdl);
        assertTrue(seqDdl.toUpperCase().contains("CREATE SEQUENCE"));
        assertEquals("5", queryString("SELECT NEXT VALUE FOR \"" + SCHEMA + "\".\"" + SEQ + "\""));
        client.dropSequence(sequence);

        DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, SCHEMA,
                "SELECT \"id\", \"tag\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\"");
        assertTrue(results.isSuccess());
        assertFalse(results.getResults().isEmpty());
        assertTrue(client.explainSql(null, SCHEMA, "SELECT * FROM \"" + SCHEMA + "\".\"" + TABLE + "\"").isSuccess());
        client.dropTable(client.selectTable(tableParam(TABLE)));
    }

    @Test
    public void tableRenameRebuildsTable() {
        cleanup();
        PhoenixTable table = new PhoenixTable("T_RENAME_SRC");
        table.setSchema(SCHEMA);
        PhoenixColumn id = new PhoenixColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        PhoenixColumn tag = new PhoenixColumn("tag");
        tag.setType("VARCHAR");
        tag.setSize(64);
        DBColumns<PhoenixColumn> columns = new DBColumns<>(new ArrayList<>(List.of(id, tag)));
        DBTableCreateParam<PhoenixTable> create = new DBTableCreateParam<>(table);
        create.setColumns(columns);
        client.createTable(create);
        client.executeSqlSimple(null, SCHEMA, "UPSERT INTO \"" + SCHEMA + "\".\"T_RENAME_SRC\" (\"id\",\"tag\") VALUES (1, 'a')");
        client.executeSqlSimple(null, SCHEMA, "UPSERT INTO \"" + SCHEMA + "\".\"T_RENAME_SRC\" (\"id\",\"tag\") VALUES (2, 'b')");
        client.executeSqlSimple(null, SCHEMA, "CREATE INDEX \"IDX_RENAME\" ON \"" + SCHEMA + "\".\"T_RENAME_SRC\" (\"tag\")");
        client.executeSqlSimple(null, SCHEMA, "CREATE VIEW \"" + SCHEMA + "\".\"V_RENAME\" AS SELECT * FROM \""
                + SCHEMA + "\".\"T_RENAME_SRC\"");

        client.renameTable(new DBRenameParam(null, SCHEMA, "T_RENAME_SRC", "T_RENAME_DST"));

        assertTrue(client.selectTables(tableParam("T_RENAME_SRC")).stream()
                .noneMatch(t -> "T_RENAME_SRC".equalsIgnoreCase(t.getName())));
        PhoenixTable renamed = client.selectTable(tableParam("T_RENAME_DST"));
        assertNotNull(renamed);
        assertEquals(2L, client.selectRecordCount(new DBRecordSelectParam<>(null, SCHEMA, "T_RENAME_DST")));
        assertEquals("b", queryString("SELECT \"tag\" FROM \"" + SCHEMA + "\".\"T_RENAME_DST\" WHERE \"id\" = 2"));

        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, null);
        indexParam.setTableName("T_RENAME_DST");
        List<PhoenixIndex> indexes = client.selectIndexes(indexParam);
        assertTrue("index should be moved: " + indexes, indexes.stream()
                .anyMatch(i -> "IDX_RENAME".equalsIgnoreCase(i.getName())));
        PhoenixIndex index = indexes.stream().filter(i -> "IDX_RENAME".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
        assertTrue(index.getTableName(), "T_RENAME_DST".equalsIgnoreCase(index.getTableName()));
        String indexDdl = client.showCreateIndex(index);
        assertNotNull(indexDdl);
        assertTrue(indexDdl, indexDdl.contains("T_RENAME_DST"));

        DBViewSelectParam viewParam = new DBViewSelectParam(null, SCHEMA, "V_RENAME");
        PhoenixView view = client.selectView(viewParam);
        assertNotNull(view);
        assertTrue(view.getDefinition(), view.getDefinition().contains("T_RENAME_DST"));
        assertFalse(view.getDefinition(), view.getDefinition().contains("T_RENAME_SRC"));
        assertEquals("a", queryString("SELECT \"tag\" FROM \"" + SCHEMA + "\".\"V_RENAME\" WHERE \"id\" = 1"));
        cleanup();
    }
}
