package cn.oyzh.easyshell.access;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.access.jet.ShellAccessJetHelper;
import cn.oyzh.easyshell.access.object.AccessRecord;
import cn.oyzh.easyshell.access.object.AccessTable;
import cn.oyzh.easyshell.access.object.AccessRecordPrimaryKey;
import cn.oyzh.easyshell.access.object.AccessRecordProperty;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.access.object.AccessForeignKey;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyBase;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.Assert.*;

/**
 * Microsoft Access 客户端真库契约矩阵测试。
 * <p>
 * 使用 UCanAccess 真实驱动（本地驱动目录 {@code ucanaccess-remote-5.4.0}），临时目录创建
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
        ShellDBProviderConfig.select(connect, "ucanaccess", "5.4.0", "remote");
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
    public void detachTableRelationshipsRemovesChildForeignKeyRelation() throws Throwable {
        Path file = workDirectory.resolve("detach-rel.accdb");
        ShellAccessClient client = open(file);
        ClassLoader loader;
        try {
            client.executeSqlSimple(null, null,
                    "CREATE TABLE rd_parent (id COUNTER PRIMARY KEY)");
            client.executeSqlSimple(null, null,
                    "CREATE TABLE rd_child (id COUNTER PRIMARY KEY, parent_id LONG, "
                            + "CONSTRAINT rd_child_fk FOREIGN KEY (parent_id) REFERENCES rd_parent (id))");
            assertEquals(1, client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "rd_child")).size());
            loader = ShellAccessJetHelper.driverClassLoader(client.connection(null, null));
        } finally {
            client.close();
        }
        // 模拟 UCanAccess 删表后残留的 Jet 关系行清理：外部打开文件删除 rd_child 作为从表的关系
        assertEquals("应移除 rd_child 的外键关系行", 1,
                ShellAccessJetHelper.detachTableRelationships(file, loader, List.of("rd_child")));
        assertEquals("重复清理应为空操作", 0,
                ShellAccessJetHelper.detachTableRelationships(file, loader, List.of("rd_child")));
        ShellAccessJetHelper.invalidateRegistry(loader, file);
        try (ShellAccessClient reopened = open(file)) {
            reopened.executeSqlSimple(null, null, "DROP TABLE `rd_child`");
            reopened.executeSqlSimple(null, null, "DROP TABLE `rd_parent`");
            assertTrue("删表后不应残留测试表",
                    reopened.selectTables(new DBTableSelectParam(null, null)).stream()
                            .noneMatch(table -> table.getName().toLowerCase(Locale.ROOT).startsWith("rd_")));
        }
    }

    @Test
    public void dropTableClearsJetRelationshipsBeforeDroppingParent() throws Throwable {
        Path file = workDirectory.resolve("drop-relationship.accdb");
        ClassLoader loader;
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE dr_parent (id COUNTER PRIMARY KEY)");
            client.executeSqlSimple(null, null,
                    "CREATE TABLE dr_child (id COUNTER PRIMARY KEY, parent_id LONG, "
                            + "CONSTRAINT dr_child_fk FOREIGN KEY (parent_id) REFERENCES dr_parent (id))");
            client.executeSqlSimple(null, null, "CREATE TABLE dr2_parent (id COUNTER PRIMARY KEY)");
            client.executeSqlSimple(null, null,
                    "CREATE TABLE dr2_child (id COUNTER PRIMARY KEY, parent_id LONG, "
                            + "CONSTRAINT dr2_child_fk FOREIGN KEY (parent_id) REFERENCES dr2_parent (id))");
            assertEquals(1, client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "dr_child")).size());
            assertEquals(1, client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "dr2_child")).size());
            // 树右键删表（dropTable）：先删子表再删父表，不应因 Jet 残留关系报 Reference to missing table
            client.dropTable(client.table(null, null, "dr_child"));
            client.dropTable(client.table(null, null, "dr_parent"));
            // 数据传输路径（dropTableIfExists → dropTable）同样清理关系行
            client.dropTableIfExists(client.table(null, null, "dr2_child"));
            client.dropTableIfExists(client.table(null, null, "dr2_parent"));
            assertTrue("删表后不应残留测试表",
                    client.selectTables(new DBTableSelectParam(null, null)).stream()
                            .noneMatch(table -> table.getName().toLowerCase(Locale.ROOT).startsWith("dr")));
            loader = ShellAccessJetHelper.driverClassLoader(client.connection(null, null));
        }
        try (ShellAccessClient reopened = open(file)) {
            assertTrue("重开文件后不应残留测试表",
                    reopened.selectTables(new DBTableSelectParam(null, null)).stream()
                            .noneMatch(table -> table.getName().toLowerCase(Locale.ROOT).startsWith("dr")));
        }
        assertEquals("删表后不应残留 Jet 关系行", 0,
                ShellAccessJetHelper.detachTableRelationships(file, loader,
                        List.of("dr_child", "dr_parent", "dr2_child", "dr2_parent")));
    }

    @Test
    public void concurrentGetConnManagerWaitsForConfiguration() throws Throwable {
        Path file = workDirectory.resolve("concurrent-conn.accdb");
        CountDownLatch configuring = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ShellAccessClient client = new ShellAccessClient(connect(file, false, true)) {
            @Override
            protected ShellAccessConnManager createConnManager() {
                return new ShellAccessConnManager() {
                    @Override
                    public void setConfig(DBConnConfig config) {
                        configuring.countDown();
                        try {
                            assertTrue("release latch timeout", release.await(5, TimeUnit.SECONDS));
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                        super.setConfig(config);
                    }
                };
            }
        };
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<ShellAccessConnManager> first = pool.submit(client::getConnManager);
            assertTrue("first thread did not enter setConfig", configuring.await(5, TimeUnit.SECONDS));
            Future<ShellAccessConnManager> second = pool.submit(client::getConnManager);
            ShellAccessConnManager early = null;
            try {
                early = second.get(300, TimeUnit.MILLISECONDS);
            } catch (TimeoutException ignored) {
                // 正常路径：第二个线程等待首个线程完成配置
            }
            if (early != null) {
                // 反向验证：未同步的旧实现会在首个线程尚未完成 setConfig 时返回 config == null 的管理器
                assertNotNull("getConnManager 返回了尚未完成配置的管理器", early.getConfig());
            }
            release.countDown();
            ShellAccessConnManager configured = second.get(5, TimeUnit.SECONDS);
            assertNotNull(configured);
            assertNotNull("连接管理器缺少配置", configured.getConfig());
            assertSame("并发场景下应复用同一连接管理器", first.get(5, TimeUnit.SECONDS), configured);
        } finally {
            release.countDown();
            pool.shutdownNow();
            client.close();
        }
    }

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
            // UCanAccess 5.4.0 列元数据不报告自增属性，实际限制见实现文档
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
            assertTrue(client.selectChecks(new cn.oyzh.fx.db.param.DBCheckSelectParam(null, null, null)).isEmpty());
            // UCanAccess 的 CHECK 约束只在内存 HSQLDB 镜像中，无法持久化到 Access 文件，设计页应隐藏检查页签
            assertFalse(client.isSupportFeature(cn.oyzh.fx.db.DBFeature.CHECK));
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
            // UCanAccess 的 CHECK 约束只在内存 HSQLDB 镜像中，无法写回 .accdb，必须明确拒绝而不是静默丢失
            ShellException checkError = assertThrows(ShellException.class, () -> client.createTable(param));
            assertTrue(checkError.getMessage(), checkError.getMessage().contains("CHECK"));
            assertNull(client.selectTable(tableParam("ddl_comp")));

            // 不带 CHECK 时复合主键建表正常
            param.setChecks(new cn.oyzh.fx.db.check.DBChecks<>());
            client.createTable(param);
            DBTable created = client.selectTable(tableParam("ddl_comp"));
            assertNotNull(created);
            assertEquals(List.of("a", "b"), client.selectPrimaryKeys(created).stream()
                    .map(s -> s.toLowerCase(Locale.ROOT)).toList());
            client.executeSqlSimple(null, null, "INSERT INTO ddl_comp (a, b, qty) VALUES (1, 1, 5)");
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM ddl_comp"));
        }
    }

    @Test
    public void tableDescriptionPersistsAcrossJetPropertyAndRebuild() throws Throwable {
        Path file = workDirectory.resolve("desc.accdb");
        try (ShellAccessClient client = open(file)) {
            // 建表写入表说明（Jet 表属性 Description）
            AccessTable raw = new AccessTable("desc_t");
            raw.setDescription("表说明 v1");
            DBColumnBase id = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase name = column("name", "TEXT", 30, null, true, false, false);
            DBTableCreateParam<AccessTable> create = new DBTableCreateParam<>(raw);
            create.setColumns(DBColumns.of(List.of(id, name)));
            client.createTable(create);
            AccessTable loaded = client.selectTable(tableParam("desc_t"));
            assertNotNull(loaded);
            assertEquals("表说明 v1", loaded.getDescription());

            // 加列（ALTER ADD COLUMN，非重建）说明保留
            DBColumnBase addId = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase addName = column("name", "TEXT", 30, null, true, false, false);
            DBColumnBase extra = column("remark", "TEXT", 50, null, true, false, false);
            extra.setCreated(true);
            AccessTable addEdit = new AccessTable();
            addEdit.originalData().putAll(loaded.originalData());
            addEdit.currentData().putAll(loaded.currentData());
            addEdit.setName("desc_t");
            addEdit.setOriginalName("desc_t");
            DBTableAlertParam<AccessTable> addParam = new DBTableAlertParam<>(addEdit);
            addParam.setColumns(DBColumns.of(List.of(addId, addName, extra)));
            client.alertTable(addParam);
            assertEquals("表说明 v1", ((AccessTable) client.selectTable(tableParam("desc_t"))).getDescription());

            // 改列触发整表重建，未改说明：重建后说明仍需保留
            AccessTable loaded2 = client.selectTable(tableParam("desc_t"));
            AccessTable rebuildEdit = new AccessTable();
            rebuildEdit.originalData().putAll(loaded2.originalData());
            rebuildEdit.currentData().putAll(loaded2.currentData());
            rebuildEdit.setName("desc_t");
            rebuildEdit.setOriginalName("desc_t");
            DBColumnBase modId = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase modName = column("name", "TEXT", 30, null, true, false, false);
            modName.initStatus();
            modName.setNullable(false);
            DBColumnBase modExtra = column("remark", "TEXT", 50, null, true, false, false);
            DBTableAlertParam<AccessTable> rebuildParam = new DBTableAlertParam<>(rebuildEdit);
            rebuildParam.setColumns(DBColumns.of(List.of(modId, modName, modExtra)));
            client.alertTable(rebuildParam);
            assertEquals("表说明 v1", ((AccessTable) client.selectTable(tableParam("desc_t"))).getDescription());

            // 仅修改说明（无列变更）保存：设计页会同时携带未变更的列参数
            AccessTable loaded3 = client.selectTable(tableParam("desc_t"));
            AccessTable descEdit = new AccessTable();
            descEdit.originalData().putAll(loaded3.originalData());
            descEdit.currentData().putAll(loaded3.currentData());
            descEdit.setName("desc_t");
            descEdit.setOriginalName("desc_t");
            descEdit.setDescription("表说明 v2");
            DBTableAlertParam<AccessTable> descParam = new DBTableAlertParam<>(descEdit);
            descParam.setColumns(DBColumns.of(client.selectColumns(new DBColumnSelectParam(null, null, "desc_t"))));
            client.alertTable(descParam);
            assertEquals("表说明 v2", ((AccessTable) client.selectTable(tableParam("desc_t"))).getDescription());

            // 克隆表复制说明
            client.cloneTable(new cn.oyzh.fx.db.param.DBCloneParam(null, null, "desc_t", "desc_clone", false));
            assertEquals("表说明 v2", ((AccessTable) client.selectTable(tableParam("desc_clone"))).getDescription());

            // 清空说明
            AccessTable loaded4 = client.selectTable(tableParam("desc_t"));
            AccessTable clearEdit = new AccessTable();
            clearEdit.originalData().putAll(loaded4.originalData());
            clearEdit.currentData().putAll(loaded4.currentData());
            clearEdit.setName("desc_t");
            clearEdit.setOriginalName("desc_t");
            clearEdit.setDescription(null);
            client.alertTable(new DBTableAlertParam<>(clearEdit));
            AccessTable cleared = client.selectTable(tableParam("desc_t"));
            assertNotNull(cleared);
            assertNull(cleared.getDescription());
            // 清空说明后仍可正常写入数据
            client.executeSqlSimple(null, null, "INSERT INTO desc_t (name) VALUES ('ok')");
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM desc_t"));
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

            // CHECK 约束变更明确拒绝
            var check = new cn.oyzh.fx.db.check.DBCheckBase(DBDialect.ACCESS);
            check.setName("ck_level");
            check.setClause("level > 0");
            check.setCreated(true);
            DBTableAlertParam<DBTableBase> checkParam = new DBTableAlertParam<>(table("alt_renamed"));
            checkParam.setChecks(cn.oyzh.fx.db.check.DBChecks.of(List.of(check)));
            ShellException checkError = assertThrows(ShellException.class, () -> client.alertTable(checkParam));
            assertTrue(checkError.getMessage(), checkError.getMessage().contains("CHECK"));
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

    /**
     * 重建表时携带原外键约束名（旧表尚未 DROP，约束名仍被占用）再新增索引不能撞名。
     */
    @Test
    public void alertTableRebuildWithForeignKeyAndAddedIndex() throws Throwable {
        Path file = workDirectory.resolve("ddl-alert-fk-index.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE fk_parent (id COUNTER PRIMARY KEY, name TEXT(30))");
            client.executeSqlSimple(null, null, "CREATE TABLE fk_child ("
                    + "id COUNTER PRIMARY KEY, dept_id LONG, code TEXT(20), "
                    + "CONSTRAINT fk_child_dept FOREIGN KEY (dept_id) REFERENCES fk_parent (id) ON DELETE CASCADE)");
            client.executeSqlSimple(null, null, "INSERT INTO fk_parent (name) VALUES ('p1')");
            client.executeSqlSimple(null, null, "INSERT INTO fk_child (dept_id, code) VALUES (1, 'c1')");

            // 模拟表设计页保存：带列 + 原外键（同名约束仍被旧表占用）+ 新增索引
            List<DBColumn> columns = new ArrayList<>(client.selectColumns(new DBColumnSelectParam(null, null, "fk_child")));
            List<DBForeignKey> foreignKeys = new ArrayList<>();
            for (DBForeignKey fk : client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_child"))) {
                AccessForeignKey copy = new AccessForeignKey();
                copy.copyForeignKey(fk);
                foreignKeys.add(copy);
            }
            assertEquals(1, foreignKeys.size());
            assertTrue(foreignKeys.getFirst().getName().equalsIgnoreCase("fk_child_dept"));
            // 外键自带的同名索引不应作为普通索引返回
            assertTrue("外键自动索引不应归入普通索引",
                    client.selectIndexes(indexParam("fk_child")).stream()
                            .noneMatch(i -> i.getName().equalsIgnoreCase(foreignKeys.getFirst().getName())));
            DBIndexBase newIndex = new DBIndexBase(DBDialect.ACCESS);
            newIndex.setName("idx_fk_child_code");
            newIndex.setTableName("fk_child");
            newIndex.setColumns(List.of(new DBIndexColumn("code")));
            newIndex.setCreated(true);
            DBTableAlertParam<DBTableBase> param = new DBTableAlertParam<>(table("fk_child"));
            param.setColumns(DBColumns.of(columns));
            param.setForeignKeys(DBForeignKeys.of(foreignKeys));
            param.setIndexes(DBIndexs.of(List.of(newIndex)));
            client.alertTable(param);

            // 索引生效、外键保留且约束名不膨胀、数据保留；外键自动索引不残留为普通索引
            List<String> createdAt = client.selectIndexes(indexParam("fk_child")).stream()
                    .map(DBIndex::getName).toList();
            assertEquals("索引列表=" + createdAt, List.of("IDX_FK_CHILD_CODE"), createdAt);
            var reloaded = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_child"));
            assertEquals(1, reloaded.size());
            assertTrue("外键约束名=" + reloaded.getFirst().getName(),
                    reloaded.getFirst().getName().toUpperCase(Locale.ROOT)
                            .matches("^Z?__ES_[0-9A-F]+_\\d+_FK_CHILD_DEPT$"));
            assertEquals("fk_parent", reloaded.getFirst().getReferencedTable());
            assertEquals(List.of("dept_id"), reloaded.getFirst().getColumns());
            assertEquals("CASCADE", reloaded.getFirst().getDeletePolicy());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM fk_child"));

            // 删除索引同样走整表重建，外键临时名仍不冲突且不继续叠加前缀
            DBIndex created = client.selectIndexes(indexParam("fk_child")).stream()
                    .filter(i -> "idx_fk_child_code".equalsIgnoreCase(i.getName())).findFirst().orElseThrow();
            client.dropIndex(created);
            assertTrue(client.selectIndexes(indexParam("fk_child")).stream()
                    .noneMatch(i -> "idx_fk_child_code".equalsIgnoreCase(i.getName())));
            var reloadedAgain = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_child"));
            assertEquals(1, reloadedAgain.size());
            assertTrue("外键约束名=" + reloadedAgain.getFirst().getName(),
                    reloadedAgain.getFirst().getName().toUpperCase(Locale.ROOT)
                            .matches("^Z?__ES_[0-9A-F]+_\\d+_FK_CHILD_DEPT$"));
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM fk_child"));
        }
    }

    /**
     * 重建表时外键与唯一约束的基础名剥离残留临时前缀后相同，临时约束名必须跨类别统一分配序号避免重名。
     */
    @Test
    public void alertTableRebuildWithForeignKeyAndUniqueConstraintNameCollision() throws Throwable {
        Path file = workDirectory.resolve("ddl-alert-fk-unique-name.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE t_u1 (id COUNTER PRIMARY KEY, code TEXT(20))");
            client.executeSqlSimple(null, null, "CREATE TABLE t_u2 (id COUNTER PRIMARY KEY, code TEXT(20))");
            client.executeSqlSimple(null, null, "CREATE TABLE fk_chain ("
                    + "id COUNTER PRIMARY KEY, u1_id LONG, u2_id LONG, code TEXT(20), "
                    + "CONSTRAINT z__es_abcdef123456_0_z__easyshell_new_37cca318b4cb44cdaf120c3 "
                    + "FOREIGN KEY (u1_id) REFERENCES t_u1 (id) ON DELETE CASCADE, "
                    + "CONSTRAINT z__es_abcdef123456_1_z__easyshell_new_37cca318b4cb44cdaf120c3 "
                    + "FOREIGN KEY (u2_id) REFERENCES t_u2 (id) ON DELETE CASCADE, "
                    + "CONSTRAINT z__easyshell_new_37cca318b4cb44cdaf120c3 UNIQUE (code))");
            client.executeSqlSimple(null, null, "INSERT INTO t_u1 (code) VALUES ('a')");
            client.executeSqlSimple(null, null, "INSERT INTO t_u2 (code) VALUES ('b')");
            client.executeSqlSimple(null, null, "INSERT INTO fk_chain (u1_id, u2_id, code) VALUES (1, 1, 'c1')");

            // 模拟设计页修改外键更新策略：携带外键集合触发整表重建
            List<DBForeignKey> foreignKeys = new ArrayList<>();
            for (DBForeignKey fk : client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_chain"))) {
                AccessForeignKey copy = new AccessForeignKey();
                copy.copyForeignKey(fk);
                if ("t_u2".equalsIgnoreCase(fk.getReferencedTable())) {
                    // Access 仅持久化 CASCADE，用其触发更新策略变更
                    copy.setUpdatePolicy("CASCADE");
                }
                foreignKeys.add(copy);
            }
            assertEquals(2, foreignKeys.size());
            List<DBColumn> columns = new ArrayList<>(client.selectColumns(new DBColumnSelectParam(null, null, "fk_chain")));
            DBTableAlertParam<DBTableBase> param = new DBTableAlertParam<>(table("fk_chain"));
            param.setColumns(DBColumns.of(columns));
            param.setForeignKeys(DBForeignKeys.of(foreignKeys));
            client.alertTable(param);

            var reloaded = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_chain"));
            assertEquals(2, reloaded.size());
            assertEquals(2, reloaded.stream().map(f -> f.getName().toUpperCase(Locale.ROOT)).distinct().count());
            DBForeignKey u2Fk = reloaded.stream()
                    .filter(f -> "t_u2".equalsIgnoreCase(f.getReferencedTable())).findFirst().orElseThrow();
            assertEquals("CASCADE", u2Fk.getUpdatePolicy());
            assertEquals("CASCADE", u2Fk.getDeletePolicy());
            var indexes = client.selectIndexes(indexParam("fk_chain"));
            assertTrue("唯一约束不应丢失", indexes.stream().anyMatch(i -> i.isUnique()
                    && i.getColumns().stream().anyMatch(c -> "code".equalsIgnoreCase(c.getColumnName()))));
            assertTrue("约束名不应重复", indexes.stream().map(i -> i.getName().toUpperCase(Locale.ROOT))
                    .noneMatch(name -> reloaded.stream()
                            .anyMatch(f -> name.equals(f.getName().toUpperCase(Locale.ROOT)))));
            // 唯一约束仍然生效
            var duplicate = exec(client, "INSERT INTO fk_chain (u1_id, u2_id, code) VALUES (1, 1, 'c1')");
            assertFalse(duplicate.isSuccess());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM fk_chain"));
        }
    }

    /**
     * 历史版本重建把表名前缀反复叠加到索引/约束名上；再次保存时应剥离重复前缀与残留临时标记，
     * 避免 CREATE INDEX 名称超过 64 字符或外键名继续膨胀。
     */
    @Test
    public void alertTableRebuildNormalizesLegacyLongIndexAndConstraintNames() throws Throwable {
        Path file = workDirectory.resolve("ddl-alert-legacy-names.accdb");
        try (ShellAccessClient client = open(file)) {
            String legacyFk = "OBJECT_TEST_DEPT_LOOKUP__EASYSHELL_NEW_37CCA318B4CB44CDAF120C32";
            String legacyIndex = "OBJECT_TEST_OBJECT_TEST_OBJECT_TEST_IDX_OBJECT_PARENT_CODE";
            assertTrue(legacyFk.length() <= 64);
            assertTrue(legacyIndex.length() <= 64);
            client.executeSqlSimple(null, null, "CREATE TABLE dept_lookup (id COUNTER PRIMARY KEY, name TEXT(20))");
            client.executeSqlSimple(null, null, "CREATE TABLE object_test ("
                    + "id COUNTER PRIMARY KEY, parent_code TEXT(20), dept_id LONG, "
                    + "CONSTRAINT `" + legacyFk + "` FOREIGN KEY (dept_id) REFERENCES dept_lookup (id) ON DELETE CASCADE)");
            client.executeSqlSimple(null, null, "CREATE INDEX `" + legacyIndex + "` ON object_test (parent_code)");
            client.executeSqlSimple(null, null, "INSERT INTO dept_lookup (name) VALUES ('d1')");
            client.executeSqlSimple(null, null, "INSERT INTO object_test (parent_code, dept_id) VALUES ('p1', 1)");

            // 模拟编辑外键更新策略：带列和外键保存触发整表重建
            List<DBForeignKey> foreignKeys = new ArrayList<>();
            for (DBForeignKey fk : client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "object_test"))) {
                AccessForeignKey copy = new AccessForeignKey();
                copy.copyForeignKey(fk);
                copy.setUpdatePolicy("CASCADE");
                foreignKeys.add(copy);
            }
            assertEquals(1, foreignKeys.size());
            List<DBColumn> columns = new ArrayList<>(
                    client.selectColumns(new DBColumnSelectParam(null, null, "object_test")));
            DBTableAlertParam<DBTableBase> param = new DBTableAlertParam<>(table("object_test"));
            param.setColumns(DBColumns.of(columns));
            param.setForeignKeys(DBForeignKeys.of(foreignKeys));
            client.alertTable(param);

            List<String> indexNames = client.selectIndexes(indexParam("object_test")).stream()
                    .map(i -> i.getName().toUpperCase(Locale.ROOT)).toList();
            assertEquals("索引名应剥离重复表前缀", List.of("IDX_OBJECT_PARENT_CODE"), indexNames);
            var reloaded = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "object_test"));
            assertEquals(1, reloaded.size());
            String fkName = reloaded.getFirst().getName().toUpperCase(Locale.ROOT);
            assertTrue("外键名=" + fkName, fkName.matches("^Z?__ES_[0-9A-F]+_\\d+_DEPT_LOOKUP$"));
            assertTrue(fkName.length() <= 60);
            assertEquals("CASCADE", reloaded.getFirst().getUpdatePolicy());
            assertEquals("CASCADE", reloaded.getFirst().getDeletePolicy());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM object_test"));

            // 再次保存：索引名与外键名保持稳定不继续膨胀
            List<DBForeignKey> again = new ArrayList<>();
            for (DBForeignKey fk : reloaded) {
                AccessForeignKey copy = new AccessForeignKey();
                copy.copyForeignKey(fk);
                copy.setUpdatePolicy("CASCADE");
                again.add(copy);
            }
            DBTableAlertParam<DBTableBase> param2 = new DBTableAlertParam<>(table("object_test"));
            param2.setColumns(DBColumns.of(new ArrayList<>(
                    client.selectColumns(new DBColumnSelectParam(null, null, "object_test")))));
            param2.setForeignKeys(DBForeignKeys.of(again));
            client.alertTable(param2);
            assertEquals(List.of("IDX_OBJECT_PARENT_CODE"),
                    client.selectIndexes(indexParam("object_test")).stream()
                            .map(i -> i.getName().toUpperCase(Locale.ROOT)).toList());
            var reloadedAgain = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "object_test"));
            assertEquals(1, reloadedAgain.size());
            assertTrue(reloadedAgain.getFirst().getName().toUpperCase(Locale.ROOT)
                    .matches("^Z?__ES_[0-9A-F]+_\\d+_DEPT_LOOKUP$"));
            assertEquals("CASCADE", reloadedAgain.getFirst().getUpdatePolicy());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM object_test"));
        }
    }

    /**
     * 外键引用列必须是被引用表的主键或 UNIQUE 约束；保存前给出可读提示而不是底层 UNIQUE 错误，
     * 且通过设计页创建的唯一索引会被落成 UNIQUE 约束，可正常作为外键引用目标。
     */
    @Test
    public void alertTableForeignKeyReferencedColumnsRequireUnique() throws Throwable {
        Path file = workDirectory.resolve("ddl-alert-fk-unique.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE fk_ref_plain (id LONG, name TEXT(20))");
            client.executeSqlSimple(null, null, "CREATE TABLE fk_ref_child (id COUNTER PRIMARY KEY, ref_id LONG)");
            client.executeSqlSimple(null, null, "INSERT INTO fk_ref_plain (id, name) VALUES (1, 'p')");
            client.executeSqlSimple(null, null, "INSERT INTO fk_ref_child (ref_id) VALUES (1)");

            // 设计页新增外键引用非主键/非 UNIQUE 约束列 → 明确提示，不再抛底层 UNIQUE constraint 错误
            DBForeignKeyBase fk = new DBForeignKeyBase(DBDialect.ACCESS);
            fk.setName("fk_ref_plain_bad");
            fk.setTableName("fk_ref_child");
            fk.setColumns(List.of("ref_id"));
            fk.setReferencedTable("fk_ref_plain");
            fk.setReferencedColumns(List.of("id"));
            fk.setDeletePolicy("CASCADE");
            fk.setCreated(true);
            List<DBColumn> columns = new ArrayList<>(client.selectColumns(new DBColumnSelectParam(null, null, "fk_ref_child")));
            DBTableAlertParam<DBTableBase> param = new DBTableAlertParam<>(table("fk_ref_child"));
            param.setColumns(DBColumns.of(columns));
            param.setForeignKeys(DBForeignKeys.of(List.of(fk)));
            ShellException error = assertThrows(ShellException.class, () -> client.alertTable(param));
            assertTrue(error.getMessage(), error.getMessage().contains("fk_ref_plain"));
            assertTrue(error.getMessage(), error.getMessage().contains("id"));
            assertTrue(error.getMessage(), error.getMessage().contains("primary key or unique constraint"));
            assertFalse(error.getMessage().contains("a UNIQUE constraint does not exist"));
            assertTrue(client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_ref_child")).isEmpty());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM fk_ref_child"));

            // 直接用 CREATE UNIQUE INDEX 的普通唯一索引同样不能作为外键目标（与底层驱动限制一致）
            client.executeSqlSimple(null, null, "CREATE TABLE fk_ref_idx_only (id LONG)");
            client.executeSqlSimple(null, null, "CREATE UNIQUE INDEX uq_fk_ref_idx_only_id ON fk_ref_idx_only (id)");
            client.executeSqlSimple(null, null, "CREATE TABLE fk_ref_idx_child (id COUNTER PRIMARY KEY, ref_id LONG)");
            DBForeignKeyBase idxFk = new DBForeignKeyBase(DBDialect.ACCESS);
            idxFk.setName("fk_ref_idx_bad");
            idxFk.setTableName("fk_ref_idx_child");
            idxFk.setColumns(List.of("ref_id"));
            idxFk.setReferencedTable("fk_ref_idx_only");
            idxFk.setReferencedColumns(List.of("id"));
            idxFk.setDeletePolicy("CASCADE");
            idxFk.setCreated(true);
            DBTableAlertParam<DBTableBase> idxParam = new DBTableAlertParam<>(table("fk_ref_idx_child"));
            idxParam.setColumns(DBColumns.of(new ArrayList<>(
                    client.selectColumns(new DBColumnSelectParam(null, null, "fk_ref_idx_child")))));
            idxParam.setForeignKeys(DBForeignKeys.of(List.of(idxFk)));
            ShellException indexError = assertThrows(ShellException.class, () -> client.alertTable(idxParam));
            assertTrue(indexError.getMessage(), indexError.getMessage().contains("primary key or unique constraint"));

            // 新建表同样提前校验，且失败后不留下半成品表
            DBTableCreateParam<DBTableBase> create = new DBTableCreateParam<>(table("fk_ref_new"));
            DBColumnBase cid = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase cref = column("ref_id", "LONG", null, null, true, false, false);
            create.setColumns(DBColumns.of(List.of(cid, cref)));
            DBForeignKeyBase createFk = new DBForeignKeyBase(DBDialect.ACCESS);
            createFk.setName("fk_ref_create_bad");
            createFk.setColumns(List.of("ref_id"));
            createFk.setReferencedTable("fk_ref_plain");
            createFk.setReferencedColumns(List.of("id"));
            createFk.setDeletePolicy("CASCADE");
            create.setForeignKeys(DBForeignKeys.of(List.of(createFk)));
            ShellException createError = assertThrows(ShellException.class, () -> client.createTable(create));
            assertTrue(createError.getMessage(), createError.getMessage().contains("primary key or unique constraint"));
            assertNull(client.selectTable(tableParam("fk_ref_new")));

            // 通过设计页给被引用列加唯一索引（重建时落成 UNIQUE 约束）后保存成功
            DBColumnBase pid = column("id", "LONG", null, null, true, false, false);
            DBColumnBase pname = column("name", "TEXT", 20, null, true, false, false);
            DBIndexBase uq = new DBIndexBase(DBDialect.ACCESS);
            uq.setName("uq_fk_ref_plain_id");
            uq.setTableName("fk_ref_plain");
            uq.setColumns(List.of(new DBIndexColumn("id")));
            uq.setUnique(true);
            uq.setCreated(true);
            DBTableAlertParam<DBTableBase> uqParam = new DBTableAlertParam<>(table("fk_ref_plain"));
            uqParam.setColumns(DBColumns.of(List.of(pid, pname)));
            uqParam.setIndexes(DBIndexs.of(List.of(uq)));
            client.alertTable(uqParam);
            assertTrue(client.selectIndexes(indexParam("fk_ref_plain")).stream().anyMatch(DBIndex::isUnique));
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM fk_ref_plain"));

            client.alertTable(param);
            var foreignKeys = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_ref_child"));
            assertEquals(1, foreignKeys.size());
            assertEquals("fk_ref_plain", foreignKeys.getFirst().getReferencedTable());
            assertEquals(List.of("ref_id"), foreignKeys.getFirst().getColumns());
            assertEquals("CASCADE", foreignKeys.getFirst().getDeletePolicy());
            assertEquals(1L, scalar(client, "SELECT COUNT(*) FROM fk_ref_child"));

            // 设计页建表时唯一索引同样落成 UNIQUE 约束，可作为后续外键引用目标
            DBTableCreateParam<DBTableBase> targetCreate = new DBTableCreateParam<>(table("fk_ref_target"));
            DBColumnBase tid = column("id", "LONG", null, null, false, true, false);
            DBColumnBase tcode = column("code", "TEXT", 20, null, true, false, false);
            targetCreate.setColumns(DBColumns.of(List.of(tid, tcode)));
            DBIndexBase targetUq = new DBIndexBase(DBDialect.ACCESS);
            targetUq.setName("uq_fk_ref_target_code");
            targetUq.setTableName("fk_ref_target");
            targetUq.setColumns(List.of(new DBIndexColumn("code")));
            targetUq.setUnique(true);
            targetCreate.setIndexes(DBIndexs.of(List.of(targetUq)));
            client.createTable(targetCreate);
            assertTrue(client.selectIndexes(indexParam("fk_ref_target")).stream().anyMatch(DBIndex::isUnique));

            DBTableCreateParam<DBTableBase> childCreate = new DBTableCreateParam<>(table("fk_ref_target_child"));
            DBColumnBase childId = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase childRef = column("target_code", "TEXT", 20, null, true, false, false);
            childCreate.setColumns(DBColumns.of(List.of(childId, childRef)));
            DBForeignKeyBase targetFk = new DBForeignKeyBase(DBDialect.ACCESS);
            targetFk.setName("fk_ref_target_code");
            targetFk.setColumns(List.of("target_code"));
            targetFk.setReferencedTable("fk_ref_target");
            targetFk.setReferencedColumns(List.of("code"));
            targetFk.setDeletePolicy("CASCADE");
            targetFk.setCreated(true);
            childCreate.setForeignKeys(DBForeignKeys.of(List.of(targetFk)));
            client.createTable(childCreate);
            assertEquals(1, client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "fk_ref_target_child")).size());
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
     * 克隆表（含数据/索引）与删除索引；Access 不支持 CHECK 约束（仅内存镜像，不落库）。
     */
    @Test
    public void cloneDropIndexAndCheckMetadata() throws Throwable {
        Path file = workDirectory.resolve("clone-check.accdb");
        try (ShellAccessClient client = open(file)) {
            // 建表含索引（不带 CHECK）
            DBTableBase src = table("cc_src");
            DBColumnBase id = column("id", "COUNTER", null, null, false, true, true);
            DBColumnBase name = column("name", "TEXT", 30, null, false, false, false);
            DBColumnBase age = column("age", "LONG", null, null, true, false, false);
            DBTableCreateParam<DBTableBase> create = new DBTableCreateParam<>(src);
            create.setColumns(DBColumns.of(List.of(id, name, age)));
            DBIndexBase idx = new DBIndexBase(DBDialect.ACCESS);
            idx.setName("idx_cc_name");
            idx.setTableName("cc_src");
            idx.setColumns(List.of(new DBIndexColumn("name")));
            create.setIndexes(DBIndexs.of(List.of(idx)));
            client.createTable(create);
            client.executeSqlSimple(null, null, "INSERT INTO cc_src (name, age) VALUES ('a', 1)");

            // Access 不提供 CHECK 约束，回显恒为空且设计页隐藏检查页签
            var checks = client.selectChecks(new cn.oyzh.fx.db.param.DBCheckSelectParam(null, null, "cc_src"));
            assertTrue(checks.isEmpty());
            assertFalse(client.isSupportFeature(cn.oyzh.fx.db.DBFeature.CHECK));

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

    /**
     * 记录单元格变更后应能通知记录页控制器：字段作用域名必须与记录页监听器键一致。
     */
    @Test
    public void recordChangeListenerMatchesScopeKey() throws Throwable {
        Path file = workDirectory.resolve("record-change.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE chg_t (id COUNTER PRIMARY KEY, name TEXT(20))");
            client.executeSqlSimple(null, null, "INSERT INTO chg_t (name) VALUES ('a')");
            List<DBColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, "chg_t"));
            assertFalse(columns.isEmpty());
            for (DBColumn column : columns) {
                assertEquals("字段作用域名应与记录页作用域一致", client.connectName(), column.getDbName());
                assertEquals("chg_t", column.getTableName());
            }

            DBRecordSelectParam<DBColumn, AccessRecordPrimaryKey> select = new DBRecordSelectParam<>(null, null, "chg_t");
            select.setColumns(columns);
            List<AccessRecord> rows = client.selectRecords(select);
            assertEquals(1, rows.size());
            AccessRecord record = rows.get(0);
            AccessRecordProperty property = (AccessRecordProperty) record.getProperty("name");
            assertNotNull(property);
            assertFalse(property.isReadonly());

            java.util.concurrent.atomic.AtomicInteger notified = new java.util.concurrent.atomic.AtomicInteger();
            // 记录页控制器按「scope:objectName」注册，Access 的 scope 即连接名
            DBStatusListener listener = new DBStatusListener(client.connectName() + ":chg_t") {
                @Override
                public void changed(javafx.beans.value.ObservableValue<?> observable, Object oldValue, Object newValue) {
                    notified.incrementAndGet();
                }
            };
            try {
                property.setChanged(true);
                assertTrue("记录变更未通知记录页监听器", notified.get() > 0);
                assertTrue(record.isChanged());
            } finally {
                DBStatusListenerManager.removeListener(listener);
            }
        }
    }

    /**
     * Access 查询对象（视图）的记录页字段与数据应可正常读取，不能因为 JDBC 元数据不暴露查询列而空白。
     */
    @Test
    public void viewRecordColumnsAndRows() throws Throwable {
        Path file = workDirectory.resolve("view-record.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE rv_src (id COUNTER PRIMARY KEY, name TEXT(20), age LONG)");
            client.executeSqlSimple(null, null, "INSERT INTO rv_src (name, age) VALUES ('a', 18)");
            client.executeSqlSimple(null, null, "INSERT INTO rv_src (name, age) VALUES ('b', 20)");

            cn.oyzh.easyshell.access.object.AccessView view = new cn.oyzh.easyshell.access.object.AccessView();
            view.setName("rv_v1");
            view.setDefinition("SELECT id, name FROM rv_src");
            client.createView(new cn.oyzh.fx.db.param.DBViewCreateParam<>(view));

            cn.oyzh.easyshell.access.object.AccessView loaded = client.selectView(client.viewParam(null, null, "rv_v1"));
            assertNotNull(loaded);
            assertTrue("简单单表查询视图应可更新", loaded.isUpdatable());
            assertEquals("rv_src", cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(loaded.getDefinition()));

            List<? extends DBColumn> columns = client.viewColumns(new DBColumnSelectParam(null, null, "rv_v1"));
            assertEquals("视图字段不能为空", 2, columns.size());
            assertTrue("id".equalsIgnoreCase(columns.get(0).getName()));
            assertTrue("name".equalsIgnoreCase(columns.get(1).getName()));
            assertEquals("INTEGER", columns.get(0).getType());
            assertEquals("VARCHAR", columns.get(1).getType());
            assertEquals(Integer.valueOf(1), columns.get(0).getPosition());
            assertEquals(Integer.valueOf(2), columns.get(1).getPosition());
            assertEquals("视图字段作用域应与记录页一致", client.connectName(), columns.get(0).getDbName());
            assertEquals("rv_v1", columns.get(0).getTableName());
            assertTrue("基础表主键应回填到视图字段", columns.get(0).isPrimaryKey());
            assertFalse(columns.get(1).isPrimaryKey());

            DBRecordSelectParam<DBColumn, AccessRecordPrimaryKey> select = new DBRecordSelectParam<>(null, null, "rv_v1");
            select.setColumns(new ArrayList<>(columns));
            select.setReadonly(false);
            List<AccessRecord> rows = client.selectRecords(select);
            assertEquals(2, rows.size());
            assertEquals(2, rows.get(0).getValues().size());
            assertTrue(rows.get(0).getValues().values().stream().anyMatch(v -> "a".equals(String.valueOf(v))));

            // 未预传字段时记录查询也应能通过查询元数据回填视图列
            DBRecordSelectParam<DBColumn, AccessRecordPrimaryKey> fallback = new DBRecordSelectParam<>(null, null, "rv_v1");
            fallback.setReadonly(false);
            List<AccessRecord> fallbackRows = client.selectRecords(fallback);
            assertEquals(2, fallbackRows.size());
            assertEquals(2, fallbackRows.get(0).getValues().size());

            DBColumn idCol = columns.get(0);
            DBColumn nameCol = columns.get(1);
            AccessRecord first = rows.stream()
                    .filter(r -> "a".equalsIgnoreCase(String.valueOf(r.getValue(nameCol.getName()))))
                    .findFirst().orElseThrow();
            AccessRecordPrimaryKey pk = new AccessRecordPrimaryKey();
            pk.init(idCol, first);

            // 经视图更新
            DBRecordUpdateParam<AccessRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, null);
            update.setTableName("rv_v1");
            update.setPrimaryKey(pk);
            AccessRecord change = new AccessRecord(new ArrayList<>(columns));
            change.putValue(nameCol, "c");
            update.setUpdateRecord(change.getRecordData());
            assertEquals(1, client.updateRecord(update));
            assertEquals("c", client.executeSingleSql(null, null,
                    "SELECT name FROM rv_src WHERE id = " + pk.originalData()).getRecords().getFirst().getValue("name"));

            // 经视图新增
            AccessRecord insertRecord = new AccessRecord(new ArrayList<>(columns));
            insertRecord.putValue(nameCol, "d");
            DBRecordInsertParam<AccessRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, null);
            insert.setTableName("rv_v1");
            insert.setRecord(insertRecord.getRecordData());
            insert.setPrimaryKey(new AccessRecordPrimaryKey());
            assertEquals(1, client.insertRecord(insert));
            assertEquals(3L, scalar(client, "SELECT COUNT(*) FROM rv_src"));

            // 经视图删除
            DBRecordDeleteParam<AccessRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, null);
            delete.setTableName("rv_v1");
            delete.setPrimaryKey(pk);
            assertEquals(1, client.deleteRecord(delete));
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM rv_src"));
        }
    }

    /**
     * 复杂视图（聚合/连接/表达式）仍判定为不可更新，纯简单查询判定为可更新。
     */
    @Test
    public void viewUpdatableDetection() throws Throwable {
        assertEquals("t", cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT id, name FROM t"));
        assertEquals("t", cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT * FROM t WHERE age >= 18 ORDER BY id"));
        assertEquals("t", cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT t.id, t.name FROM [t] AS t"));
        assertNull(cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT name, COUNT(*) AS total FROM t GROUP BY name"));
        assertNull(cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT DISTINCT name FROM t"));
        assertNull(cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT a.id, b.name FROM a INNER JOIN b ON a.id = b.id"));
        assertNull(cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT id, name + 'x' AS label FROM t"));
        assertNull(cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT id AS x FROM t"));
        assertNull(cn.oyzh.easyshell.util.access.ShellAccessViewUtil.updatableTable(
                "SELECT id FROM t WHERE id IN (SELECT id FROM t2)"));

        Path file = workDirectory.resolve("view-updatable.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE vu_src (id COUNTER PRIMARY KEY, name TEXT(20))");
            cn.oyzh.easyshell.access.object.AccessView simple = new cn.oyzh.easyshell.access.object.AccessView();
            simple.setName("vu_simple");
            simple.setDefinition("SELECT id, name FROM vu_src WHERE id > 0 ORDER BY id");
            client.createView(new cn.oyzh.fx.db.param.DBViewCreateParam<>(simple));
            // 视图写入会释放连接并清理 Jet 缓存，后续操作前重新读取视图以重建连接
            assertTrue(client.selectViews(client.viewParam(null, null, null)).stream()
                    .anyMatch(v -> "vu_simple".equalsIgnoreCase(v.getName())));
            cn.oyzh.easyshell.access.object.AccessView complex = new cn.oyzh.easyshell.access.object.AccessView();
            complex.setName("vu_complex");
            complex.setDefinition("SELECT name, COUNT(*) AS total FROM vu_src GROUP BY name");
            client.createView(new cn.oyzh.fx.db.param.DBViewCreateParam<>(complex));

            cn.oyzh.easyshell.access.object.AccessView loadedSimple =
                    client.selectView(client.viewParam(null, null, "vu_simple"));
            cn.oyzh.easyshell.access.object.AccessView loadedComplex =
                    client.selectView(client.viewParam(null, null, "vu_complex"));
            assertNotNull(loadedSimple);
            assertNotNull(loadedComplex);
            assertTrue(loadedSimple.isUpdatable());
            assertFalse(loadedComplex.isUpdatable());
            assertTrue("树节点简单查询加载也应带上可更新标记",
                    client.selectViewsSimple(null, null).stream()
                            .filter(v -> "vu_simple".equalsIgnoreCase(v.getName()))
                            .findFirst().orElseThrow().isUpdatable());
            List<? extends DBColumn> complexColumns =
                    client.viewColumns(new DBColumnSelectParam(null, null, "vu_complex"));
            assertFalse(complexColumns.isEmpty());
            assertTrue(complexColumns.stream().noneMatch(DBColumn::isPrimaryKey));
        }
    }

    /**
     * Access/Jet 关系只持久化级联标记（CASCADE），RESTRICT/SET NULL/SET DEFAULT 写回 .accdb
     * 后重连会退化为 NO ACTION；下拉选项与 DDL 生成应只暴露/输出 CASCADE 与 NO ACTION。
     */
    @Test
    public void accessForeignKeyPolicyOnlyCascadeAndNoAction() throws Throwable {
        // 设计页下拉只给 Access 真正支持的策略
        List<String> deleteItems = new cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox(DBDialect.ACCESS).getItems();
        List<String> updateItems = new cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox(DBDialect.ACCESS).getItems();
        assertEquals(List.of("CASCADE", "NO ACTION"), deleteItems);
        assertEquals(List.of("CASCADE", "NO ACTION"), updateItems);

        // DDL 生成只输出 CASCADE，其余策略按 NO ACTION 省略子句
        DBForeignKeyBase fk = new DBForeignKeyBase(DBDialect.ACCESS);
        fk.setName("fk_policy");
        fk.setTableName("c");
        fk.setColumns(List.of("pid"));
        fk.setReferencedTable("p");
        fk.setReferencedColumns(List.of("id"));
        fk.setDeletePolicy("SET NULL");
        fk.setUpdatePolicy("RESTRICT");
        String sql = cn.oyzh.easyshell.access.generator.AccessDdlUtil.foreignKeyDefinition(fk);
        assertTrue(sql, !sql.contains("SET NULL"));
        assertTrue(sql, !sql.contains("RESTRICT"));
        assertTrue(sql, !sql.contains("ON DELETE") && !sql.contains("ON UPDATE"));
        fk.setDeletePolicy("CASCADE");
        fk.setUpdatePolicy("CASCADE");
        String cascadeSql = cn.oyzh.easyshell.access.generator.AccessDdlUtil.foreignKeyDefinition(fk);
        assertTrue(cascadeSql, cascadeSql.contains("ON DELETE CASCADE"));
        assertTrue(cascadeSql, cascadeSql.contains("ON UPDATE CASCADE"));

        // 保存后回显稳定：SET NULL/RESTRICT 归一到 NO ACTION，CASCADE 保留
        Path file = workDirectory.resolve("fk-policy.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE p (id COUNTER PRIMARY KEY, code TEXT(10))");
            client.executeSqlSimple(null, null, "CREATE TABLE c (id COUNTER PRIMARY KEY, pid LONG,"
                    + " CONSTRAINT fk_policy FOREIGN KEY (pid) REFERENCES p (id) ON DELETE CASCADE)");
            assertEquals("CASCADE", client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "c"))
                    .getFirst().getDeletePolicy());

            List<DBColumn> columns = new ArrayList<>(
                    client.selectColumns(new DBColumnSelectParam(null, null, "c")));
            List<DBForeignKey> fks = new ArrayList<>();
            for (DBForeignKey item : client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "c"))) {
                AccessForeignKey copy = new AccessForeignKey();
                copy.copyForeignKey(item);
                copy.setDeletePolicy("SET NULL");
                copy.setUpdatePolicy("RESTRICT");
                fks.add(copy);
            }
            DBTableAlertParam<DBTableBase> param = new DBTableAlertParam<>(table("c"));
            param.setColumns(DBColumns.of(columns));
            param.setForeignKeys(DBForeignKeys.of(fks));
            client.alertTable(param);
            DBForeignKey reloaded = client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "c")).getFirst();
            assertEquals("NO ACTION", reloaded.getDeletePolicy());
            assertEquals("NO ACTION", reloaded.getUpdatePolicy());

            // 再改为 CASCADE 可正常回显
            List<DBForeignKey> cascadeFks = new ArrayList<>();
            for (DBForeignKey item : client.selectForeignKeys(new DBForeignKeySelectParam(null, null, "c"))) {
                AccessForeignKey copy = new AccessForeignKey();
                copy.copyForeignKey(item);
                copy.setDeletePolicy("CASCADE");
                copy.setUpdatePolicy("CASCADE");
                cascadeFks.add(copy);
            }
            DBTableAlertParam<DBTableBase> cascadeParam = new DBTableAlertParam<>(table("c"));
            cascadeParam.setColumns(DBColumns.of(new ArrayList<>(
                    client.selectColumns(new DBColumnSelectParam(null, null, "c")))));
            cascadeParam.setForeignKeys(DBForeignKeys.of(cascadeFks));
            client.alertTable(cascadeParam);
            DBForeignKey cascadeReloaded = client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, null, "c")).getFirst();
            assertEquals("CASCADE", cascadeReloaded.getDeletePolicy());
            assertEquals("CASCADE", cascadeReloaded.getUpdatePolicy());
        }
    }

    /**
     * 表被保存查询引用时，索引改名/表重建不能因 DROP TABLE 依赖校验失败并留下半成品；
     * 重建期间临时摘除依赖视图并在完成后原样恢复。
     */
    @Test
    public void tableRebuildWithDependentViewsPreservesViews() throws Throwable {
        Path file = workDirectory.resolve("ddl-rebuild-views.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE dv_src (id COUNTER PRIMARY KEY, name TEXT(20), code LONG)");
            client.executeSqlSimple(null, null, "INSERT INTO dv_src (name, code) VALUES ('a', 1)");
            client.executeSqlSimple(null, null, "INSERT INTO dv_src (name, code) VALUES ('b', 2)");
            client.executeSqlSimple(null, null, "CREATE INDEX `idx_dv_name` ON dv_src (name)");

            cn.oyzh.easyshell.access.object.AccessView v1 = new cn.oyzh.easyshell.access.object.AccessView();
            v1.setName("dv_v1");
            v1.setDefinition("SELECT id, name FROM dv_src");
            client.createView(new cn.oyzh.fx.db.param.DBViewCreateParam<>(v1));
            cn.oyzh.easyshell.access.object.AccessView v2 = new cn.oyzh.easyshell.access.object.AccessView();
            v2.setName("dv_v2");
            v2.setDefinition("SELECT id FROM dv_v1");
            client.createView(new cn.oyzh.fx.db.param.DBViewCreateParam<>(v2));

            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM dv_v1"));
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM dv_v2"));
            String v1Definition = findView(client, "dv_v1").getDefinition();
            String v2Definition = findView(client, "dv_v2").getDefinition();

            // 模拟树节点重命名索引：先按新名建，再删除旧索引（删除旧索引走整表重建）
            DBIndex index = client.selectIndexes(indexParam("dv_src")).stream()
                    .filter(i -> i.getName().toUpperCase(Locale.ROOT).endsWith("IDX_DV_NAME"))
                    .findFirst().orElseThrow();
            String oldName = index.getName();
            String definition = client.selectIndexDefinition(index);
            String newName = "IDX_DV_NAME_RENAMED";
            String newDefinition = cn.oyzh.easyshell.db.index.ShellIndexHelper.renameDefinition(definition, newName);
            client.rebuildIndex(index, newName, newDefinition);

            assertTrue("旧索引应已删除: " + oldName, client.selectIndexes(indexParam("dv_src")).stream()
                    .noneMatch(i -> i.getName().equalsIgnoreCase(oldName)));
            assertTrue("新索引应存在", client.selectIndexes(indexParam("dv_src")).stream()
                    .anyMatch(i -> i.getName().toUpperCase(Locale.ROOT).endsWith(newName)));
            assertEquals("视图定义应保持原样", v1Definition, findView(client, "dv_v1").getDefinition());
            assertEquals("视图定义应保持原样", v2Definition, findView(client, "dv_v2").getDefinition());
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM dv_v1"));
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM dv_v2"));

            // 表设计页保存（alertTable 整表重建）同样需保留依赖视图
            List<DBColumn> columns = new ArrayList<>(client.selectColumns(new DBColumnSelectParam(null, null, "dv_src")));
            List<DBIndex> indexes = new ArrayList<>(client.selectIndexes(indexParam("dv_src")));
            DBIndexBase added = new DBIndexBase(DBDialect.ACCESS);
            added.setName("idx_dv_code");
            added.setTableName("dv_src");
            added.setColumns(List.of(new DBIndexColumn("code")));
            added.setCreated(true);
            indexes.add(added);
            DBTableAlertParam<DBTableBase> alertParam = new DBTableAlertParam<>(table("dv_src"));
            alertParam.setColumns(DBColumns.of(columns));
            alertParam.setIndexes(DBIndexs.of(indexes));
            client.alertTable(alertParam);

            assertTrue("新增索引应存在", client.selectIndexes(indexParam("dv_src")).stream()
                    .anyMatch(i -> i.getName().toUpperCase(Locale.ROOT).endsWith("IDX_DV_CODE")));
            assertEquals("视图定义应保持原样", v1Definition, findView(client, "dv_v1").getDefinition());
            assertEquals("视图定义应保持原样", v2Definition, findView(client, "dv_v2").getDefinition());
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM dv_v1"));
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM dv_v2"));

            // 直接删除索引（整表重建）同样保留视图
            DBIndex created = client.selectIndexes(indexParam("dv_src")).stream()
                    .filter(i -> i.getName().toUpperCase(Locale.ROOT).endsWith("IDX_DV_CODE")).findFirst().orElseThrow();
            client.dropIndex(created);
            assertTrue(client.selectIndexes(indexParam("dv_src")).stream()
                    .noneMatch(i -> i.getName().toUpperCase(Locale.ROOT).endsWith("IDX_DV_CODE")));
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM dv_v2"));
            assertEquals("视图定义应保持原样", v1Definition, findView(client, "dv_v1").getDefinition());
        }

        // 重新打开文件：视图定义、数据与索引改名结果均持久化
        try (ShellAccessClient reopened = open(file)) {
            assertEquals(2L, scalar(reopened, "SELECT COUNT(*) FROM dv_v1"));
            assertEquals(2L, scalar(reopened, "SELECT COUNT(*) FROM dv_v2"));
            assertNotNull(findView(reopened, "dv_v1"));
            assertNotNull(findView(reopened, "dv_v2"));
            assertTrue(reopened.selectIndexes(indexParam("dv_src")).stream()
                    .anyMatch(i -> i.getName().toUpperCase(Locale.ROOT).endsWith("IDX_DV_NAME_RENAMED")));
            assertTrue("不应残留临时表", reopened.selectTablesSimple(null, null).stream()
                    .noneMatch(t -> t.getName().toLowerCase(Locale.ROOT).startsWith("__easyshell_new_")));
        }
    }

    /**
     * SQL 执行入口支持 CREATE VIEW / DROP VIEW（绕开 UCanAccess JDBC 不支持视图 DDL 的限制）。
     */
    @Test
    public void executeSqlSupportsCreateAndDropView() throws Throwable {
        Path file = workDirectory.resolve("ddl-sql-view.accdb");
        try (ShellAccessClient client = open(file)) {
            client.executeSqlSimple(null, null, "CREATE TABLE sv_src (id COUNTER PRIMARY KEY, name TEXT(20))");
            client.executeSqlSimple(null, null, "INSERT INTO sv_src (name) VALUES ('a')");
            client.executeSqlSimple(null, null, "INSERT INTO sv_src (name) VALUES ('b')");
            client.executeSqlSimple(null, null, "CREATE VIEW `sv_v1` AS\nSELECT * FROM sv_src");
            assertNotNull("SQL 创建的视图应存在", findView(client, "sv_v1"));
            assertEquals(2L, scalar(client, "SELECT COUNT(*) FROM `sv_v1`"));
            // 追加写入新数据后视图反映最新记录（新连接重新加载了 Jet 查询）
            client.executeSqlSimple(null, null, "INSERT INTO sv_src (name) VALUES ('c')");
            assertEquals(3L, scalar(client, "SELECT COUNT(*) FROM `sv_v1`"));

            client.executeSqlSimple(null, null, "DROP VIEW IF EXISTS `sv_v1`");
            assertNull("SQL 删除的视图不应存在", findView(client, "sv_v1"));
            // IF EXISTS 重复删除不抛异常
            client.executeSqlSimple(null, null, "DROP VIEW IF EXISTS `sv_v1`");
            assertEquals(3L, scalar(client, "SELECT COUNT(*) FROM sv_src"));
        }
    }
}
