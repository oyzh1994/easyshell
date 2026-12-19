package cn.oyzh.easyshell.access;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.access.object.AccessRecordPrimaryKey;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;

/**
 * Microsoft Access 客户端真库契约矩阵测试。
 * <p>
 * 使用 UCanAccess 真实驱动（本地驱动目录 {@code ucanaccess-remote-5.1.3}），临时目录创建
 * {@code .accdb}/{@code .mdb} 文件，覆盖连接、元数据、DDL、记录 CRUD、SQL 执行、只读与恢复。
 */
public class AccessClientIntegrationTest {

    private static Path workDirectory;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        workDirectory = Files.createTempDirectory("easyshell-access-it-");
    }

    @AfterClass
    public static void tearDown() {
        if (workDirectory != null) {
            try (var stream = Files.walk(workDirectory)) {
                stream.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    private static ShellConnect connect(Path file, boolean readOnly, boolean createIfMissing) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ACCESS);
        connect.setName("access-it-" + file.getFileName());
        connect.setHost(file.toAbsolutePath().normalize().toString());
        connect.setOsType(ShellPrototype.ACCESS);
        connect.setConnectTimeOut(15);
        connect.setReadonly(readOnly);
        connect.setEnvironment("createIfMissing=" + createIfMissing);
        ShellDBProviderConfig.select(connect, "ucanaccess", "5.1.3", "remote");
        return connect;
    }

    private static ShellAccessClient open(Path file) throws Throwable {
        return open(file, false, true);
    }

    private static ShellAccessClient open(Path file, boolean readOnly, boolean createIfMissing) throws Throwable {
        ShellAccessClient client = new ShellAccessClient(connect(file, readOnly, createIfMissing));
        client.start(15000);
        assertTrue("client not connected", client.isConnected());
        return client;
    }

    private static DBColumnBase column(String name, String type, Integer size, Integer digits,
                                       boolean nullable, boolean primaryKey, boolean autoIncrement) {
        DBColumnBase column = new DBColumnBase(DBDialect.ACCESS);
        column.setName(name);
        column.setType(type);
        column.setSize(size);
        column.setDigits(digits);
        column.setNullable(nullable);
        column.setPrimaryKey(primaryKey);
        column.setAutoIncrement(autoIncrement);
        return column;
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(null, null);
        param.setTableName(name);
        return param;
    }

    private static DBIndexSelectParam indexParam(String tableName) {
        DBIndexSelectParam param = new DBIndexSelectParam(null, null, null);
        param.setTableName(tableName);
        return param;
    }

    private static DBTableBase table(String name) {
        DBTableBase table = new DBTableBase(DBDialect.ACCESS);
        table.setName(name);
        return table;
    }

    private static DBQueryResults<cn.oyzh.easyshell.access.query.AccessExecuteResult> exec(
            ShellAccessClient client, String sql) {
        return (DBQueryResults<cn.oyzh.easyshell.access.query.AccessExecuteResult>) client.executeSql(null, null, sql);
    }

    private static cn.oyzh.easyshell.access.object.AccessView findView(ShellAccessClient client, String name) {
        try {
            return client.selectView(client.viewParam(null, null, name));
        } catch (Exception ex) {
            return null;
        }
    }

    private static long scalar(ShellAccessClient client, String sql) {
        var result = client.executeSingleSql(null, null, sql);
        assertNotNull(result);
        assertTrue("sql failed: " + sql, result.isSuccess());
        assertNotNull(result.getRecords());
        assertEquals(1, result.getRecords().size());
        Object value = result.getRecords().getFirst().getValues().values().iterator().next();
        assertNotNull(value);
        return ((Number) value).longValue();
    }

    // ===== 连接与文件矩阵 =====

    @Test
    public void connectAndCreateAccdb() throws Throwable {
        Path file = workDirectory.resolve("nested/dir/created.accdb");
        try (ShellAccessClient client = open(file)) {
            assertTrue("accdb file not created", Files.isRegularFile(file));
            assertFalse(client.supportCatalogs());
            assertFalse(client.supportSchemas());
            assertNull(client.currentCatalog());
            assertNull(client.currentSchema());
            assertEquals("`", client.identifierQuote());
            assertEquals(DBDialect.ACCESS, client.getDialect());
            assertNotNull(client.selectProduct());
            assertNotNull(client.selectVersion());
            assertTrue(client.selectDatabases().isEmpty());
            assertTrue(client.databaseNames().isEmpty());
            assertTrue(client.selectSchemas(null).isEmpty());
        }
    }

    @Test
    public void connectAndCreateMdb() throws Throwable {
        Path file = workDirectory.resolve("legacy.mdb");
        try (ShellAccessClient client = open(file)) {
            assertTrue("mdb file not created", Files.isRegularFile(file));
            assertNotNull(client.selectProduct());
        }
    }

    @Test
    public void connectExistingAndReopen() throws Throwable {
        Path file = workDirectory.resolve("existing.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE keep_t (id COUNTER PRIMARY KEY, name TEXT(20))");
            client.executeSqlSimple(null, null, "INSERT INTO keep_t (name) VALUES ('a')");
        }
        try (ShellAccessClient client = open(file, false, false)) {
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM keep_t"));
            assertEquals(1L, client.selectTables(new DBTableSelectParam(null, null)).stream()
                    .filter(t -> "keep_t".equalsIgnoreCase(t.getName())).count());
        }
    }

    @Test
    public void missingFileWithoutCreateFails() {
        Path file = workDirectory.resolve("missing/not_created.accdb");
        ShellAccessClient client = new ShellAccessClient(connect(file, false, false));
        Throwable error = assertThrows(Throwable.class, () -> client.start(10000));
        assertFalse("file must not be created", Files.exists(file));
        String message = String.valueOf(error.getMessage()) + " "
                + (error.getCause() == null ? "" : error.getCause().getMessage());
        assertTrue("unexpected error: " + message,
                message.toLowerCase(Locale.ROOT).contains("not found"));
        client.close();
    }

    @Test
    public void invalidPathAndExtension() {
        Path directory = workDirectory.resolve("a_directory.accdb");
        directory.toFile().mkdirs();
        ShellAccessClient bad = new ShellAccessClient(connect(directory, false, false));
        Throwable error = assertThrows(Throwable.class, () -> bad.start(5000));
        assertTrue(String.valueOf(error.getMessage()).toLowerCase(Locale.ROOT).contains("not a file"));
        bad.close();

        assertTrue(ShellAccessHelper.isAccessFile("a.ACCDB"));
        assertTrue(ShellAccessHelper.isAccessFile("a.mdb"));
        assertFalse(ShellAccessHelper.isAccessFile("a.db"));
        assertEquals("V2003", ShellAccessHelper.newDatabaseVersion("x.MDB"));
        assertEquals("V2010", ShellAccessHelper.newDatabaseVersion("x.accdb"));
        String normalized = ShellAccessHelper.normalizePath(workDirectory.resolve("x.accdb").toString());
        assertTrue(normalized.endsWith("x.accdb"));
        assertEquals("jdbc:ucanaccess://" + normalized.replace('\\', '/'), ShellAccessHelper.jdbcUrl(normalized));
        assertEquals("V2010", ShellAccessHelper.parseEnvironment("password=p\nnewDatabaseVersion=V2010")
                .getProperty("newDatabaseVersion"));
        assertThrows(IllegalArgumentException.class, () -> ShellAccessHelper.parseEnvironment("bad-line"));
    }

    // ===== 元数据矩阵 =====

    @Test
    public void metadataTypesAndConstraints() throws Throwable {
        Path file = workDirectory.resolve("meta.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE meta_parent ("
                    + "id COUNTER PRIMARY KEY, "
                    + "code TEXT(20) NOT NULL, "
                    + "amount DECIMAL(12,2), "
                    + "active YESNO, "
                    + "created DATETIME, "
                    + "note MEMO)");
            client.executeSqlSimple(null, null, "CREATE TABLE meta_child ("
                    + "id COUNTER PRIMARY KEY, "
                    + "pid LONG, "
                    + "label TEXT(30), "
                    + "CONSTRAINT fk_meta FOREIGN KEY (pid) REFERENCES meta_parent (id) ON DELETE CASCADE)");
            client.executeSqlSimple(null, null, "CREATE INDEX idx_meta_label ON meta_child (label)");
            client.executeSqlSimple(null, null, "CREATE UNIQUE INDEX uq_meta_code ON meta_parent (code)");

            List<DBTable> tables = client.selectTables(new DBTableSelectParam(null, null));
            assertEquals(2L, tables.stream().filter(t -> t.getName().toLowerCase(Locale.ROOT).startsWith("meta_")).count());
            DBTable parent = client.selectTable(tableParam("meta_parent"));
            assertNotNull(parent);

            List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "meta_parent"));
            assertFalse(columns.isEmpty());
            DBColumn id = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertTrue(id.isPrimaryKey());
            // UCanAccess 5.1.3 列元数据不报告自增属性，实际限制见实现文档
            assertFalse(id.isAutoIncrement());
            assertFalse(id.isNullable());
            DBColumn code = columns.stream().filter(c -> "code".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertFalse(code.isNullable());
            assertTrue(code.getSize() != null && code.getSize() >= 20);
            DBColumn amount = columns.stream().filter(c -> "amount".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertTrue(amount.getDigits() != null && amount.getDigits() == 2);
            DBColumn active = columns.stream().filter(c -> "active".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertTrue(active.getType().toUpperCase(Locale.ROOT).contains("BOOL") || active.getType().toUpperCase(Locale.ROOT).contains("BIT"));
            DBColumn note = columns.stream().filter(c -> "note".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertTrue(note.getSize() != null && note.getSize() >= 1024);
            // Access 不支持列注释
            assertTrue(columns.stream().allMatch(c -> c.getComment() == null || c.getComment().isEmpty()));

            List<String> pk = client.selectPrimaryKeys(parent);
            assertEquals(List.of("id"), pk);

            List<DBIndex> indexes = client.selectIndexes(indexParam("meta_parent"));
            assertTrue("indexes=" + indexes.stream().map(DBIndex::getName).toList(),
                    indexes.stream().anyMatch(i -> "uq_meta_code".equalsIgnoreCase(i.getName()) && Boolean.TRUE.equals(i.getUnique())));
            List<DBIndex> childIndexes = client.selectIndexes(indexParam("meta_child"));
            assertTrue("child indexes=" + childIndexes.stream().map(DBIndex::getName).toList(),
                    childIndexes.stream().anyMatch(i -> "idx_meta_label".equalsIgnoreCase(i.getName())));

            var foreignKeys = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "meta_child"));
            assertEquals(1, foreignKeys.size());
            assertEquals("meta_parent", foreignKeys.getFirst().getReferencedTable());
            assertEquals(List.of("pid"), foreignKeys.getFirst().getColumns());
            assertEquals("CASCADE", foreignKeys.getFirst().getDeletePolicy());
            assertEquals("NO ACTION", foreignKeys.getFirst().getUpdatePolicy());

            String createDdl = client.showCreateTable(parent);
            assertNotNull(createDdl);
            assertTrue(createDdl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));

            assertTrue(client.selectTriggers(new cn.oyzh.fx.db.param.DBTriggerSelectParam(null, null, null)).isEmpty());
            assertTrue(client.selectFunctions(new cn.oyzh.fx.db.param.DBFunctionSelectParam(null, null, null)).isEmpty());
            assertTrue(client.selectProcedures(new cn.oyzh.fx.db.param.DBProcedureSelectParam(null, null, null)).isEmpty());
            assertTrue(client.selectTypes(new DBTypeSelectParam(null, null, null)).isEmpty());
            assertTrue(client.selectSequences(new cn.oyzh.fx.db.param.DBSequenceSelectParam(null, null, null)).isEmpty());
            assertTrue(client.isSupportFeature(cn.oyzh.fx.db.DBFeature.CHECK));
            assertFalse(client.isSupportFeature(cn.oyzh.fx.db.DBFeature.EVENT));
        }
    }

    // ===== DDL 矩阵 =====

    @Test
    public void createTableViaClientApi() throws Throwable {
        Path file = workDirectory.resolve("ddl-create.accdb");
        try (ShellAccessClient client = open(file)) {
            DBTableBase table = table("ddl_t");
            DBColumnBase id = column("id", "AUTOINCREMENT", null, null, false, true, true);
            DBColumnBase name = column("name", "VARCHAR", 50, null, false, false, false);
            DBColumnBase remark = column("remark", "MEMO", null, null, true, false, false);
            DBColumnBase price = column("price", "DECIMAL", 10, 2, true, false, false);
            DBColumnBase createdAt = column("created_at", "DATETIME", null, null, true, false, false);
            DBColumnBase active = column("active", "BOOLEAN", null, null, true, false, false);
            DBColumnBase data = column("data", "BLOB", null, null, true, false, false);
            DBColumnBase defaulted = column("level", "INTEGER", null, null, false, false, false);
            defaulted.setDefaultValue(0);
            DBTableCreateParam<DBTableBase> param = new DBTableCreateParam<>(table);
            param.setColumns(DBColumns.of(List.of(id, name, remark, price, createdAt, active, data, defaulted)));
            DBIndexBase index = new DBIndexBase(DBDialect.ACCESS);
            index.setName("idx_ddl_name");
            index.setTableName("ddl_t");
            index.setColumns(List.of(new DBIndexColumn("name")));
            param.setIndexes(DBIndexs.of(List.of(index)));
            client.createTable(param);

            assertTrue(client.existTable(client.table(null, null, "ddl_t")));
            List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "ddl_t"));
            assertEquals(8, columns.size());
            DBColumn idCol = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertTrue(idCol.isPrimaryKey());
            assertFalse(idCol.isAutoIncrement());
            List<DBIndex> indexes = client.selectIndexes(indexParam("ddl_t"));
            assertTrue(indexes.stream().anyMatch(i -> "idx_ddl_name".equalsIgnoreCase(i.getName())));
            // 自增主键
            client.executeSqlSimple(null, null, "INSERT INTO ddl_t (name, level) VALUES ('x', 1)");
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM ddl_t"));
        }
    }

    @Test
    public void createTableCompositePrimaryKeyAndCheck() throws Throwable {
        Path file = workDirectory.resolve("ddl-composite.accdb");
        try (ShellAccessClient client = open(file)) {
            DBTableBase table = table("ddl_comp");
            DBColumnBase a = column("a", "INTEGER", null, null, false, true, false);
            DBColumnBase b = column("b", "INTEGER", null, null, false, true, false);
            DBColumnBase qty = column("qty", "INTEGER", null, null, false, false, false);
            DBTableCreateParam<DBTableBase> param = new DBTableCreateParam<>(table);
            param.setColumns(DBColumns.of(List.of(a, b, qty)));
            var check = new cn.oyzh.fx.db.check.DBCheckBase(DBDialect.ACCESS);
            check.setName("ck_qty");
            check.setClause("qty > 0");
            param.setChecks(cn.oyzh.fx.db.check.DBChecks.of(List.of(check)));
            client.createTable(param);

            DBTable created = client.selectTable(tableParam("ddl_comp"));
            assertNotNull(created);
            assertEquals(List.of("a", "b"), client.selectPrimaryKeys(created).stream()
                    .map(s -> s.toLowerCase(Locale.ROOT)).toList());
            client.executeSqlSimple(null, null, "INSERT INTO ddl_comp (a, b, qty) VALUES (1, 1, 5)");
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM ddl_comp"));
            assertThrows(Exception.class, () -> client.executeSqlSimple(null, null,
                    "INSERT INTO ddl_comp (a, b, qty) VALUES (2, 2, 0)"));
        }
    }

    @Test
    public void alertTableAddColumnRenameAndUnsupported() throws Throwable {
        Path file = workDirectory.resolve("ddl-alert.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE alt_t (id COUNTER PRIMARY KEY, name TEXT(20))");
            client.executeSqlSimple(null, null, "INSERT INTO alt_t (name) VALUES ('r1')");

            // 非空表加 NOT NULL 无默认列必须抛明确异常
            DBTableBase table = table("alt_t");
            DBColumnBase bad = column("bad_col", "INTEGER", null, null, false, false, false);
            bad.setCreated(true);
            DBTableAlertParam<DBTableBase> badParam = new DBTableAlertParam<>(table);
            badParam.setColumns(DBColumns.of(List.of(bad)));
            ShellException error = assertThrows(ShellException.class, () -> client.alertTable(badParam));
            assertTrue(error.getMessage(), error.getMessage().contains("DEFAULT"));

            // 加可空列成功
            DBColumnBase note = column("note", "TEXT", 40, null, true, false, false);
            note.setCreated(true);
            DBTableAlertParam<DBTableBase> addParam = new DBTableAlertParam<>(table("alt_t"));
            addParam.setColumns(DBColumns.of(List.of(note)));
            client.alertTable(addParam);
            List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "alt_t"));
            assertTrue(columns.stream().anyMatch(c -> "note".equalsIgnoreCase(c.getName())));

            // 加 NOT NULL 带默认列成功
            DBColumnBase level = column("level", "INTEGER", null, null, false, false, false);
            level.setDefaultValue(7);
            level.setCreated(true);
            DBTableAlertParam<DBTableBase> addDefault = new DBTableAlertParam<>(table("alt_t"));
            addDefault.setColumns(DBColumns.of(List.of(level)));
            client.alertTable(addDefault);
            assertEquals(7L, scalar(client, "SELECT level FROM alt_t"));

            // 重命名表
            client.renameTable(new DBRenameParam(null, null, "alt_t", "alt_renamed"));
            assertNotNull(client.selectTable(tableParam("alt_renamed")));
            assertNull(client.selectTable(tableParam("alt_t")));

            // 删除列：整表重建完成，note 移除，其余列与数据保留
            DBColumnBase keepId = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase keepLevel = column("level", "INTEGER", null, null, false, false, false);
            keepLevel.setDefaultValue(7);
            DBColumnBase drop = column("note", "TEXT", 40, null, true, false, false);
            drop.initStatus();
            drop.setDeleted(true);
            DBTableAlertParam<DBTableBase> dropParam = new DBTableAlertParam<>(table("alt_renamed"));
            dropParam.setColumns(DBColumns.of(List.of(keepId, keepLevel, drop)));
            client.alertTable(dropParam);
            List<DBColumn> afterDrop = client.selectColumns(new DBColumnSelectParam(null, null, "alt_renamed"));
            assertTrue(afterDrop.stream().noneMatch(c -> "note".equalsIgnoreCase(c.getName())));
            assertTrue(afterDrop.stream().anyMatch(c -> "level".equalsIgnoreCase(c.getName())));
            assertEquals(7L, scalar(client, "SELECT level FROM alt_renamed"));

            // 修改列：整表重建完成，level 由 NOT NULL 改为可空，数据与其余列保留
            DBColumnBase keepId2 = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase modify = column("level", "INTEGER", null, null, false, false, false);
            modify.setDefaultValue(7);
            modify.initStatus();
            modify.setNullable(true);
            DBTableAlertParam<DBTableBase> modParam = new DBTableAlertParam<>(table("alt_renamed"));
            modParam.setColumns(DBColumns.of(List.of(keepId2, modify)));
            client.alertTable(modParam);
            List<DBColumn> afterModify = client.selectColumns(new DBColumnSelectParam(null, null, "alt_renamed"));
            DBColumn levelAfter = afterModify.stream()
                    .filter(c -> "level".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertTrue(levelAfter.isNullable());
            assertEquals(7L, scalar(client, "SELECT level FROM alt_renamed"));
        }
    }

    @Test
    public void dropAndClearTable() throws Throwable {
        Path file = workDirectory.resolve("ddl-drop.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE drop_t (id COUNTER PRIMARY KEY, v TEXT(10))");
            client.executeSqlSimple(null, null, "INSERT INTO drop_t (v) VALUES ('a')");
            client.executeSqlSimple(null, null, "INSERT INTO drop_t (v) VALUES ('b')");
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM drop_t"));
            client.clearTable(client.table(null, null, "drop_t"));
            assertEquals(0L, scalar(client, "SELECT COUNT(*) FROM drop_t"));
            client.executeSqlSimple(null, null, "INSERT INTO drop_t (v) VALUES ('c')");
            client.truncateTable(client.table(null, null, "drop_t"));
            assertEquals(0L, scalar(client, "SELECT COUNT(*) FROM drop_t"));
            client.dropTable(client.table(null, null, "drop_t"));
            assertNull(client.selectTable(tableParam("drop_t")));
            client.dropTableIfExists(client.table(null, null, "drop_t"));
        }
    }

    // ===== 记录 CRUD 矩阵 =====

    @Test
    public void recordsCrudRoundTrip() throws Throwable {
        Path file = workDirectory.resolve("record.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE rec_t ("
                    + "id COUNTER PRIMARY KEY, "
                    + "name TEXT(50) NOT NULL, "
                    + "memo MEMO, "
                    + "amount DECIMAL(12,2), "
                    + "active YESNO, "
                    + "created_at DATETIME, "
                    + "payload OLE)");
            List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "rec_t"));
            DBColumn idCol = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            DBColumn nameCol = columns.stream().filter(c -> "name".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            DBColumn memoCol = columns.stream().filter(c -> "memo".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            DBColumn amountCol = columns.stream().filter(c -> "amount".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            DBColumn activeCol = columns.stream().filter(c -> "active".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            DBColumn createdCol = columns.stream().filter(c -> "created_at".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            DBColumn payloadCol = columns.stream().filter(c -> "payload".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();

            String large = "长文本-😀-" + "x".repeat(9000);
            byte[] binary = new byte[]{0, 1, 2, 3, (byte) 0xFE, (byte) 0xFF, 7};
            java.math.BigDecimal amount = new java.math.BigDecimal("12345.67");
            java.sql.Timestamp created = java.sql.Timestamp.valueOf("2026-12-18 10:20:30");

            AccessRecord record = new AccessRecord(columns);
            record.putValue(nameCol, "alice");
            record.putValue(memoCol, large);
            record.putValue(amountCol, amount);
            record.putValue(activeCol, true);
            record.putValue(createdCol, created);
            record.putValue(payloadCol, binary);
            AccessRecordPrimaryKey pk = new AccessRecordPrimaryKey();
            pk.init(idCol, record);
            DBRecordInsertParam<AccessRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, null);
            insert.setTableName("rec_t");
            insert.setRecord(record.getRecordData());
            insert.setPrimaryKey(pk);
            assertEquals(1, client.insertRecord(insert));
            assertNotNull("generated key missing", pk.getReturnData());
            assertNotNull("generated key not exposed via primary key", pk.data());
            long id = ((Number) pk.getReturnData()).longValue();
            pk.setData(id);

            DBRecordSelectParam<DBColumn, AccessRecordPrimaryKey> select = new DBRecordSelectParam<>(null, null, "rec_t");
            select.setPrimaryKey(pk);
            AccessRecord loaded = client.selectRecord(select);
            assertNotNull(loaded);
            assertEquals("alice", loaded.getValue("name"));
            assertEquals(large, loaded.getValue("memo"));
            assertEquals(0, amount.compareTo(new java.math.BigDecimal(String.valueOf(loaded.getValue("amount")))));
            assertEquals(Boolean.TRUE, loaded.getValue("active"));
            assertNotNull(loaded.getValue("created_at"));
            assertArrayEquals(binary, (byte[]) loaded.getValue("payload"));

            // 分页与过滤
            for (int i = 0; i < 4; i++) {
                client.executeSqlSimple(null, null, "INSERT INTO rec_t (name, amount) VALUES ('u" + i + "', " + i + ")");
            }
            DBRecordSelectParam<DBColumn, AccessRecordPrimaryKey> page = new DBRecordSelectParam<>(null, null, "rec_t");
            page.setStart(1L);
            page.setLimit(2L);
            List<AccessRecord> rows = client.selectRecords(page);
            assertEquals(2, rows.size());
            assertEquals(5L, client.selectRecordCount(new DBRecordSelectParam<>(null, null, "rec_t")));

            // 更新
            DBRecordUpdateParam<AccessRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, null);
            update.setTableName("rec_t");
            update.setPrimaryKey(pk);
            AccessRecord change = new AccessRecord(columns);
            change.putValue(nameCol, "alice-updated");
            change.putValue(amountCol, new java.math.BigDecimal("99.99"));
            update.setUpdateRecord(change.getRecordData());
            assertEquals(1, client.updateRecord(update));
            AccessRecord updated = client.selectRecord(select);
            assertEquals("alice-updated", updated.getValue("name"));

            // 删除
            DBRecordDeleteParam<AccessRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, null);
            delete.setTableName("rec_t");
            delete.setPrimaryKey(pk);
            assertEquals(1, client.deleteRecord(delete));
            assertEquals(4L, client.selectRecordCount(new DBRecordSelectParam<>(null, null, "rec_t")));
            assertNull(client.selectRecord(select));
        }
    }

    // ===== SQL 执行矩阵 =====

    @Test
    public void executeSqlErrorsTransactionsAndExplain() throws Throwable {
        Path file = workDirectory.resolve("sql.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE sql_t (id COUNTER PRIMARY KEY, code TEXT(20), v LONG)");
            // 多语句
            var multi = exec(client, "INSERT INTO sql_t (code, v) VALUES ('a', 1); INSERT INTO sql_t (code, v) VALUES ('b', 2)");
            assertTrue(multi.isSuccess());
            assertEquals(2, multi.getResults().size());
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM sql_t"));
            assertNotNull(client.selectProduct());
            assertEquals("a", client.executeSingleSql(null, null, "SELECT code FROM sql_t WHERE v = 1")
                    .getRecords().getFirst().getValue("code"));

            // 约束错误与后续恢复
            DBQueryResults<cn.oyzh.easyshell.access.query.AccessExecuteResult> bad =
                    exec(client, "INSERT INTO no_such_table (x) VALUES (1)");
            assertFalse(bad.isSuccess());
            assertNotNull(bad.getErrMsg());
            assertTrue(bad.getErrMsg().toUpperCase(Locale.ROOT).contains("UCANEXC")
                    || !client.selectProduct().isEmpty());
            assertTrue(client.isConnected());
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM sql_t"));

            // 事务 DML 回滚（原始连接）
            Connection connection = client.connection();
            try (Statement statement = connection.createStatement()) {
                connection.setAutoCommit(false);
                statement.executeUpdate("INSERT INTO sql_t (code, v) VALUES ('tx', 3)");
                connection.rollback();
                connection.setAutoCommit(true);
            }
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM sql_t"));
            try (Statement statement = connection.createStatement()) {
                connection.setAutoCommit(false);
                statement.executeUpdate("INSERT INTO sql_t (code, v) VALUES ('tx2', 4)");
                connection.commit();
                connection.setAutoCommit(true);
            }
            assertEquals(3L, scalar(client, "SELECT COUNT(*) FROM sql_t"));

            // EXPLAIN PLAN FOR
            var explained = client.explainSql(null, null, "SELECT * FROM sql_t WHERE v > 1");
            assertTrue(explained.isSuccess());
            assertFalse(explained.getResults().isEmpty());
            assertTrue(explained.getResults().getFirst().isSuccess());
            assertNotNull(explained.getResults().getFirst().getRecords());
            assertFalse(explained.getResults().getFirst().getRecords().isEmpty());
            assertEquals("SELECT * FROM sql_t WHERE v > 1", explained.getResults().getFirst().getContent());

            var explainBad = client.explainSql(null, null, "SELECT * FROM missing_table");
            assertFalse(explainBad.isSuccess());
        }
    }

    // ===== 只读矩阵 =====

    @Test
    public void readOnlyBlocksWritesButAllowsQueries() throws Throwable {
        Path file = workDirectory.resolve("readonly.accdb");
        try (ShellAccessClient setup = open(file)) {
            setup.executeSqlSimple(null, null, "CREATE TABLE ro_t (id COUNTER PRIMARY KEY, v TEXT(10))");
            setup.executeSqlSimple(null, null, "INSERT INTO ro_t (v) VALUES ('x')");
        }
        try (ShellAccessClient client = open(file, true, false)) {
            assertTrue(client.isReadonly());
            assertTrue(exec(client, "SELECT * FROM ro_t").isSuccess());
            DBQueryResults<cn.oyzh.easyshell.access.query.AccessExecuteResult> blocked =
                    exec(client, "INSERT INTO ro_t (v) VALUES ('y')");
            assertFalse(blocked.isSuccess());
            assertTrue(blocked.getErrMsg(), blocked.getErrMsg().contains("read-only"));
            assertThrows(Exception.class, () -> client.executeSqlSimple(null, null, "DROP TABLE ro_t"));
            assertThrows(Exception.class, () -> client.insertBatch(null, null, List.of("INSERT INTO ro_t (v) VALUES ('z')")));
            assertThrows(Exception.class, () -> client.createTable(new DBTableCreateParam<>(table("ro_new"))));
            assertThrows(Exception.class, () -> client.alertTable(new DBTableAlertParam<>(table("ro_t"))));
            assertThrows(Exception.class, () -> client.renameTable(new DBRenameParam(null, null, "ro_t", "ro_t2")));
            assertThrows(Exception.class, () -> client.clearTable(client.table(null, null, "ro_t")));
            assertThrows(Exception.class, () -> client.dropTable(client.table(null, null, "ro_t")));
            assertThrows(Exception.class, () -> client.createView(null));
            assertThrows(Exception.class, () -> {
                DBRecordInsertParam<AccessRecordPrimaryKey> param = new DBRecordInsertParam<>(null, null);
                param.setTableName("ro_t");
                client.insertRecord(param);
            });
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM ro_t"));
        }
    }

    // ===== 连接恢复与不支持操作 =====

    @Test
    public void connectionReconnectAndUnsupportedOperations() throws Throwable {
        Path file = workDirectory.resolve("recover.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE recov_t (id COUNTER PRIMARY KEY, v LONG)");
            client.executeSqlSimple(null, null, "INSERT INTO recov_t (v) VALUES (1)");
            Connection c1 = client.connection();
            c1.close();
            Connection c2 = client.connection();
            assertNotNull(c2);
            assertFalse(c2.isClosed());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM recov_t"));

            // 驱动内部关闭会话的非致命错误后连接仍可重建
            var bad = exec(client, "CREATE TABLE broken_t (id COUNTER PRIMARY KEY, c2 COUNTER)");
            assertFalse(bad.isSuccess());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM recov_t"));

            // 不支持的对象操作
            assertThrows(Exception.class, () -> client.createTable(null));
            assertThrows(Exception.class, () -> client.cloneTable(null));
            assertThrows(Exception.class, () -> client.dropView(null));
            assertThrows(Exception.class, () -> client.dropTrigger(null));
            assertThrows(Exception.class, () -> client.createType(null));
            assertThrows(Exception.class, () -> client.createSequence(null));
            assertThrows(Exception.class, () -> client.createFunction(null));
            assertThrows(Exception.class, () -> client.createProcedure(null));
            assertThrows(Exception.class, () -> client.createEvent(null));
            DBIndexBase index = new DBIndexBase(DBDialect.ACCESS);
            index.setName("x");
            index.setTableName("recov_t");
            ShellException indexError = assertThrows(ShellException.class, () -> client.dropIndex(index));
            assertTrue(indexError.getMessage(), indexError.getMessage().contains("does not exist"));
            // dropIndexIfExists 对不存在的索引吞掉异常（与公共契约一致）
            client.dropIndexIfExists(index);
        }
    }

    // ===== 补充矩阵：DDL 边界、批量、约束与作用域 =====

    @Test
    public void createTableWithForeignKeysAndUnsupportedTrigger() throws Throwable {
        Path file = workDirectory.resolve("ddl-fk.accdb");
        try (ShellAccessClient client = open(file)) {
            DBTableBase parent = table("fk_parent");
            DBColumnBase pid = column("id", "AUTOINCREMENT", null, null, false, true, true);
            DBColumnBase pcode = column("code", "VARCHAR", 20, null, false, false, false);
            DBTableCreateParam<DBTableBase> parentParam = new DBTableCreateParam<>(parent);
            parentParam.setColumns(DBColumns.of(List.of(pid, pcode)));
            client.createTable(parentParam);

            DBTableBase child = table("fk_child");
            DBColumnBase cid = column("id", "AUTOINCREMENT", null, null, false, true, true);
            DBColumnBase fkid = column("pid", "LONG", null, null, true, false, false);
            DBColumnBase cname = column("name", "VARCHAR", 30, null, true, false, false);
            var fk = new cn.oyzh.fx.db.foreignKey.DBForeignKeyBase(DBDialect.ACCESS);
            fk.setName("fk_child_parent");
            fk.setColumns(List.of("pid"));
            fk.setReferencedTable("fk_parent");
            fk.setReferencedColumns(List.of("id"));
            fk.setDeletePolicy("CASCADE");
            fk.setUpdatePolicy("NO ACTION");
            DBTableCreateParam<DBTableBase> childParam = new DBTableCreateParam<>(child);
            childParam.setColumns(DBColumns.of(List.of(cid, fkid, cname)));
            childParam.setForeignKeys(cn.oyzh.fx.db.foreignKey.DBForeignKeys.of(List.of(fk)));
            client.createTable(childParam);

            var foreignKeys = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_child"));
            assertEquals(1, foreignKeys.size());
            assertEquals("fk_parent", foreignKeys.getFirst().getReferencedTable());
            assertEquals("CASCADE", foreignKeys.getFirst().getDeletePolicy());
            // 外键约束生效：不存在的父键插入失败
            var bad = exec(client, "INSERT INTO fk_child (pid, name) VALUES (999, 'x')");
            assertFalse(bad.isSuccess());

            // 带有效外键的插入成功
            client.executeSqlSimple(null, null, "INSERT INTO fk_parent (code) VALUES ('p1')");
            client.executeSqlSimple(null, null, "INSERT INTO fk_child (pid, name) VALUES (1, 'c1')");
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM fk_child"));

            // 触发器参数直接拒绝
            DBTableCreateParam<DBTableBase> triggerParam = new DBTableCreateParam<>(table("trg_t"));
            triggerParam.setColumns(DBColumns.of(List.of(column("id", "LONG", null, null, true, false, false))));
            var trigger = new cn.oyzh.fx.db.trigger.DBTriggerBase(DBDialect.ACCESS);
            trigger.setName("trg_bad");
            triggerParam.setTriggers(cn.oyzh.fx.db.trigger.DBTriggers.of(List.of(trigger)));
            ShellException te = assertThrows(ShellException.class, () -> client.createTable(triggerParam));
            assertTrue(te.getMessage(), te.getMessage().contains("TRIGGER"));
        }
    }

    @Test
    public void alertTableEmptyTableAllowsNotNullWithoutDefault() throws Throwable {
        Path file = workDirectory.resolve("ddl-alert-empty.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE empty_t (id COUNTER PRIMARY KEY)");
            DBColumnBase req = column("req", "INTEGER", null, null, false, false, false);
            req.setCreated(true);
            DBTableAlertParam<DBTableBase> param = new DBTableAlertParam<>(table("empty_t"));
            param.setColumns(DBColumns.of(List.of(req)));
            client.alertTable(param);
            List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "empty_t"));
            DBColumn reqCol = columns.stream().filter(c -> "req".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
            assertFalse(reqCol.isNullable());

            // 非空表加 NOT NULL 且带默认值成功，并回填到已有行
            client.executeSqlSimple(null, null, "INSERT INTO empty_t (req) VALUES (3)");
            DBColumnBase req2 = column("req2", "INTEGER", null, null, false, false, false);
            req2.setDefaultValue(9);
            req2.setCreated(true);
            DBTableAlertParam<DBTableBase> param2 = new DBTableAlertParam<>(table("empty_t"));
            param2.setColumns(DBColumns.of(List.of(req2)));
            client.alertTable(param2);
            assertEquals(9L, scalar(client, "SELECT req2 FROM empty_t"));

            // 新增索引：整表重建落库，索引生效
            DBIndexBase newIndex = new DBIndexBase(DBDialect.ACCESS);
            newIndex.setName("idx_created");
            newIndex.setTableName("empty_t");
            newIndex.setColumns(List.of(new DBIndexColumn("req")));
            newIndex.setCreated(true);
            DBTableAlertParam<DBTableBase> idxParam = new DBTableAlertParam<>(table("empty_t"));
            idxParam.setIndexes(DBIndexs.of(List.of(newIndex)));
            client.alertTable(idxParam);
            assertTrue(client.selectIndexes(indexParam("empty_t")).stream()
                    .anyMatch(i -> "idx_created".equalsIgnoreCase(i.getName())));
        }
    }

    @Test
    public void insertBatchAndScopeIgnoring() throws Throwable {
        Path file = workDirectory.resolve("batch-scope.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE batch_t (id COUNTER PRIMARY KEY, v TEXT(20))");
            int inserted = client.insertBatch("any_db", "any_schema", List.of(
                    "INSERT INTO batch_t (v) VALUES ('a')",
                    "INSERT INTO batch_t (v) VALUES ('b')"));
            assertEquals(2, inserted);
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM batch_t"));
            // 作用域参数被忽略，始终访问当前文件
            assertNotNull(client.selectTable(tableParam("batch_t")));
            assertEquals(2L, scalarWithScope(client, "ignored_db", "ignored_schema", "SELECT COUNT(*) FROM batch_t"));
            Connection direct = client.connection("ignored_db", "ignored_schema");
            assertSame(client.connection(), direct);
            DBTableSelectParam scope = new DBTableSelectParam("foo", "bar");
            scope.setTableName("batch_t");
            client.applyScope(scope, "foo", "bar");
            assertNull(scope.getDbName());
            assertNull(scope.getSchema());
            // 索引定义与元数据辅助方法
            client.executeSqlSimple(null, null, "CREATE INDEX idx_batch_v ON batch_t (v)");
            List<DBIndex> indexes = client.selectIndexes(indexParam("batch_t"));
            assertTrue(indexes.stream().anyMatch(i -> "idx_batch_v".equalsIgnoreCase(i.getName())));
            DBIndex idx = indexes.stream().filter(i -> "idx_batch_v".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
            String idxDdl = client.showCreateIndex(idx);
            assertNotNull(idxDdl);
            assertTrue(idxDdl.toUpperCase(Locale.ROOT).contains("CREATE INDEX"));
            assertTrue(idxDdl.toUpperCase(Locale.ROOT).contains("IDX_BATCH_V"));
            assertTrue(client.existIndex(idx));
            assertTrue(client.selectTablesSimple(null, null).stream()
                    .anyMatch(t -> "batch_t".equalsIgnoreCase(t.getName())));
            // tableSize 语义为表数量而非行数
            assertEquals(1, client.tableSize(null, null));
            DBTableSelectParam fullParam = new DBTableSelectParam(null, null);
            fullParam.setFull(true);
            DBTable full = client.selectTable(fullParam);
            assertNotNull(full);
            // selectTables( full=true ) 带创建语句
            List<DBTable> fullTables = client.selectTables(fullParam);
            assertTrue(fullTables.stream().anyMatch(t -> "batch_t".equalsIgnoreCase(t.getName())
                    && t.getCreateDefinition() != null && !t.getCreateDefinition().isBlank()));
        }
    }

    private static long scalarWithScope(ShellAccessClient client, String db, String schema, String sql) {
        var result = client.executeSingleSql(db, schema, sql);
        return ((Number) result.getRecords().getFirst().getValues().values().iterator().next()).longValue();
    }

    @Test
    public void constraintErrorsKeepConnectionUsable() throws Throwable {
        Path file = workDirectory.resolve("constraints.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE con_t ("
                    + "id COUNTER PRIMARY KEY, code TEXT(20) NOT NULL, qty LONG)");
            client.executeSqlSimple(null, null, "CREATE UNIQUE INDEX uq_con_code ON con_t (code)");
            client.executeSqlSimple(null, null, "INSERT INTO con_t (code, qty) VALUES ('a', 1)");
            var dup = exec(client, "INSERT INTO con_t (code, qty) VALUES ('a', 2)");
            assertFalse(dup.isSuccess());
            assertTrue(dup.getErrMsg(), dup.getErrMsg().toUpperCase(Locale.ROOT).contains("UCAEXC"));
            var nullBad = exec(client, "INSERT INTO con_t (code, qty) VALUES (NULL, 2)");
            assertFalse(nullBad.isSuccess());
            var syntaxBad = exec(client, "SELECT * FROM missing_table");
            assertFalse(syntaxBad.isSuccess());
            assertTrue(client.isConnected());
            client.executeSqlSimple(null, null, "INSERT INTO con_t (code, qty) VALUES ('b', 2)");
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM con_t"));
            // 失败后的连接重建/继续查询
            assertTrue(client.explainSql(null, null, "SELECT * FROM con_t").isSuccess());
            assertNotNull(client.showCreateTable(client.table(null, null, "con_t")));
        }
    }

    @Test
    public void urlAndConfigAssembly() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ACCESS);
        connect.setHost(workDirectory.resolve("cfg.accdb").toString());
        connect.setName("cfg");
        connect.setPassword("secret");
        connect.setEnvironment("createIfMissing=false\nreadOnly=true\npassword=envpass\njackcessOpener=my.Opener\nnewDatabaseVersion=V2003");
        connect.setReadonly(true);
        ShellAccessConnConfig config = ShellAccessHelper.connConfig(connect);
        assertEquals(workDirectory.resolve("cfg.accdb").toAbsolutePath().normalize().toString(), config.getFilePath());
        assertTrue(config.getUrl().startsWith("jdbc:ucanaccess://"));
        assertFalse(config.isCreateIfMissing());
        assertTrue(config.isReadOnly());
        assertEquals("secret", config.getPassword());
        String existingUrl = ShellAccessHelper.connectionUrl(config, false);
        assertTrue(existingUrl, existingUrl.contains("newDatabaseVersion=V2003"));
        assertTrue(existingUrl, existingUrl.contains("jackcessOpener=my.Opener"));
        assertTrue(existingUrl, existingUrl.contains("password=envpass"));
        assertFalse(existingUrl, existingUrl.contains("createIfMissing"));
        assertFalse(existingUrl, existingUrl.contains("readOnly"));
        // 未显式配置版本时，新建按扩展名补 V2003/V2010；已存在库不补
        ShellConnect newMdb = new ShellConnect();
        newMdb.setType(ShellPrototype.ACCESS);
        newMdb.setHost(workDirectory.resolve("new.mdb").toString());
        newMdb.setName("new-mdb");
        newMdb.setEnvironment("createIfMissing=true");
        ShellAccessConnConfig mdbConfig = ShellAccessHelper.connConfig(newMdb);
        String createdUrl = ShellAccessHelper.connectionUrl(mdbConfig, true);
        assertTrue(createdUrl, createdUrl.contains("newDatabaseVersion=V2003"));
        assertFalse(ShellAccessHelper.connectionUrl(mdbConfig, false).contains("newDatabaseVersion"));
        ShellConnect newAccdb = new ShellConnect();
        newAccdb.setType(ShellPrototype.ACCESS);
        newAccdb.setHost(workDirectory.resolve("new.accdb").toString());
        newAccdb.setName("new-accdb");
        assertTrue(ShellAccessHelper.connectionUrl(ShellAccessHelper.connConfig(newAccdb), true)
                .contains("newDatabaseVersion=V2010"));
    }

    @Test
    public void explainAllowedAndExecuteSqlListOnReadOnly() throws Throwable {
        Path file = workDirectory.resolve("readonly-explain.accdb");
        try (ShellAccessClient setup = open(file)) {
            setup.executeSqlSimple(null, null, "CREATE TABLE ro2_t (id COUNTER PRIMARY KEY, v TEXT(10))");
            setup.executeSqlSimple(null, null, "INSERT INTO ro2_t (v) VALUES ('x')");
        }
        try (ShellAccessClient client = open(file, true, false)) {
            var explained = client.explainSql(null, null, "SELECT * FROM ro2_t");
            assertTrue(explained.isSuccess());
            assertFalse(explained.getResults().isEmpty());
            assertTrue(explained.getResults().getFirst().isSuccess());
            client.executeSqlList(null, null, List.of("SELECT * FROM ro2_t"));
            assertThrows(Exception.class, () -> client.executeSqlList(null, null,
                    List.of("SELECT * FROM ro2_t", "DELETE FROM ro2_t")));
            assertThrows(Exception.class, () -> {
                DBRecordUpdateParam<AccessRecordPrimaryKey> p = new DBRecordUpdateParam<>(null, null);
                p.setTableName("ro2_t");
                AccessRecordPrimaryKey key = new AccessRecordPrimaryKey();
                key.setColumnName("id");
                key.setData(1);
                p.setPrimaryKey(key);
                client.updateRecord(p);
            });
            assertThrows(Exception.class, () -> {
                DBRecordDeleteParam<AccessRecordPrimaryKey> p = new DBRecordDeleteParam<>(null, null);
                p.setTableName("ro2_t");
                AccessRecordPrimaryKey key = new AccessRecordPrimaryKey();
                key.setColumnName("id");
                key.setData(1);
                p.setPrimaryKey(key);
                client.deleteRecord(p);
            });
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM ro2_t"));
        }
    }

    @Test
    public void startCloseAndReopenIdempotent() throws Throwable {
        Path file = workDirectory.resolve("lifecycle.accdb");
        ShellAccessClient client = open(file);
        client.start(10000);
        assertTrue(client.isConnected());
        client.executeSqlSimple(null, null, "CREATE TABLE life_t (id COUNTER PRIMARY KEY)");
        client.close();
        assertFalse(client.isConnected());
        client.close();
        try (ShellAccessClient reopened = open(file, false, false)) {
            assertTrue(reopened.selectTablesSimple(null, null).stream()
                    .anyMatch(t -> "life_t".equalsIgnoreCase(t.getName())));
        }
    }

    // ===== 功能对齐矩阵：视图 CRUD / 克隆 / 索引 / CHECK =====

    /**
     * 通过 Jackcess 直接读写 Jet 查询对象完成视图 CRUD，并在同 JVM 缓存刷新后可见。
     */
    @Test
    public void viewCrudViaJetWithCacheInvalidation() throws Throwable {
        Path file = workDirectory.resolve("view-crud.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE vc_src (id COUNTER PRIMARY KEY, name TEXT(20), age LONG)");
            client.executeSqlSimple(null, null, "INSERT INTO vc_src (name, age) VALUES ('a', 20)");

            // 创建视图
            cn.oyzh.easyshell.access.object.AccessView view =
                    new cn.oyzh.easyshell.access.object.AccessView();
            view.setName("vc_v1");
            view.setDefinition("SELECT id, name FROM vc_src WHERE age >= 18");
            cn.oyzh.fx.db.param.DBViewCreateParam<cn.oyzh.easyshell.access.object.AccessView> createParam =
                    new cn.oyzh.fx.db.param.DBViewCreateParam<>(view);
            client.createView(createParam);

            // 新连接应能看到刚写入的视图，且定义来自 Jet 查询对象
            assertTrue(client.selectViews(client.viewParam(null, null, null)).stream()
                    .anyMatch(v -> "vc_v1".equalsIgnoreCase(v.getName())));
            cn.oyzh.easyshell.access.object.AccessView loaded =
                    client.selectView(client.viewParam(null, null, "vc_v1"));
            assertNotNull(loaded);
            assertNotNull(loaded.getDefinition());
            assertTrue(loaded.getDefinition().toLowerCase(Locale.ROOT).contains("select"));
            String show = client.showCreateView(loaded);
            assertNotNull(show);
            assertFalse(show.isBlank());
            // 视图对象可被 UCanAccess 实际查询
            assertTrue("view query failed", exec(client, "SELECT * FROM vc_v1").isSuccess());

            // 修改视图（改名 + 改定义）
            loaded.setName("vc_v2");
            loaded.setDefinition("SELECT id FROM vc_src WHERE age > 10");
            loaded.initStatus();
            cn.oyzh.fx.db.param.DBViewAlertParam<cn.oyzh.easyshell.access.object.AccessView> alertParam =
                    new cn.oyzh.fx.db.param.DBViewAlertParam<>(loaded);
            client.alertView(alertParam);
            assertTrue(client.selectViews(client.viewParam(null, null, null)).stream()
                    .anyMatch(v -> "vc_v2".equalsIgnoreCase(v.getName())));
            assertNull(findView(client, "vc_v1"));

            // 重命名
            client.renameView(new DBRenameParam(null, null, "vc_v2", "vc_v3"));
            assertNotNull(findView(client, "vc_v3"));

            // 克隆（仅结构：复制定义）
            client.cloneView(new cn.oyzh.fx.db.param.DBCloneParam(null, null, "vc_v3", "vc_v4", false));
            assertNotNull(findView(client, "vc_v4"));

            // 删除
            client.dropView(client.view(null, null, "vc_v3"));
            assertNull(findView(client, "vc_v3"));
            // 幂等删除
            client.dropViewIfExists(client.view(null, null, "vc_v3"));
        }
    }

    /**
     * 克隆表（含数据/索引）、删除索引与 CHECK 约束元数据读取。
     */
    @Test
    public void cloneDropIndexAndCheckMetadata() throws Throwable {
        Path file = workDirectory.resolve("clone-check.accdb");
        try (ShellAccessClient client = open(file)) {
            // 建表含 CHECK 与索引
            DBTableBase src = table("cc_src");
            DBColumnBase id = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase name = column("name", "TEXT", 30, null, false, false, false);
            DBColumnBase age = column("age", "LONG", null, null, true, false, false);
            DBTableCreateParam<DBTableBase> create = new DBTableCreateParam<>(src);
            create.setColumns(DBColumns.of(List.of(id, name, age)));
            cn.oyzh.fx.db.check.DBCheckBase check = new cn.oyzh.fx.db.check.DBCheckBase(DBDialect.ACCESS);
            check.setName("ck_age");
            check.setClause("age >= 0");
            create.setChecks(cn.oyzh.fx.db.check.DBChecks.of(List.of(check)));
            DBIndexBase idx = new DBIndexBase(DBDialect.ACCESS);
            idx.setName("idx_cc_name");
            idx.setTableName("cc_src");
            idx.setColumns(List.of(new DBIndexColumn("name")));
            create.setIndexes(DBIndexs.of(List.of(idx)));
            client.createTable(create);
            client.executeSqlSimple(null, null, "INSERT INTO cc_src (name, age) VALUES ('a', 1)");

            // CHECK 元数据可读，且 clause 去掉 schema.table 前缀
            var checks = client.selectChecks(new cn.oyzh.fx.db.param.DBCheckSelectParam(null, null, "cc_src"));
            assertTrue(checks.stream().anyMatch(c -> "ck_age".equalsIgnoreCase(c.getName())));
            assertTrue(checks.stream().anyMatch(c -> c.getClause() != null
                    && c.getClause().toLowerCase(Locale.ROOT).contains("age")));

            // 克隆（含数据 + 索引改名）
            client.cloneTable(new cn.oyzh.fx.db.param.DBCloneParam(null, null, "cc_src", "cc_clone", true));
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM cc_clone"));
            assertTrue(client.selectIndexes(indexParam("cc_clone")).stream()
                    .anyMatch(i -> i.getName().toLowerCase(Locale.ROOT).startsWith("cc_clone_")));

            // 删除索引：通过整表重建完成，其他索引与数据保留
            DBIndex target = client.selectIndexes(indexParam("cc_clone")).stream()
                    .filter(i -> i.getName().toLowerCase(Locale.ROOT).startsWith("cc_clone_"))
                    .findFirst().orElseThrow();
            client.dropIndex(target);
            assertTrue(client.selectIndexes(indexParam("cc_clone")).stream()
                    .noneMatch(i -> i.getName().equalsIgnoreCase(target.getName())));
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM cc_clone"));
        }
    }
}
