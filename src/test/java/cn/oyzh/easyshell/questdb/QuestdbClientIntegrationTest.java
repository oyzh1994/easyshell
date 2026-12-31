package cn.oyzh.easyshell.questdb;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryResult;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;

/**
 * QuestDB 专用协议客户端真库集成测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbClientIntegrationTest {

    private static final String HOST = property("questdb.host", "QUESTDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("questdb.port", "QUESTDB_PORT", "18812"));
    private static final String USER = property("questdb.user", "QUESTDB_USER", "easyshell");
    private static final String PASSWORD = property("questdb.password", "QUESTDB_PASSWORD", "QuestDB@2026");
    private static final String DATABASE = property("questdb.database", "QUESTDB_DATABASE", "qdb");

    private static final String TABLE = "QDBN_IT_TABLE";
    private static final String TABLE2 = "QDBN_IT_TABLE2";
    private static final String RICH = "QDBN_IT_RICH";
    private static final String CLONE = "QDBN_IT_CLONE";
    private static final String RENAMED = "QDBN_IT_RENAMED";
    private static final String VIEW = "QDBN_IT_VIEW";
    private static final String CLONE_VIEW = "QDBN_IT_VIEW_CLONE";
    private static final String RENAMED_VIEW = "QDBN_IT_VIEW_RENAMED";
    private static final String COMPLEX_VIEW = "QDBN_IT_VIEW_COMPLEX";

    private static ShellQuestdbClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("QuestDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellQuestdbColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.QUESTDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellQuestdbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        cleanup();
    }

    @AfterClass
    public static void tearDown() {
        try {
            cleanup();
        } catch (Exception ignored) {
        }
        if (client != null) {
            client.close();
        }
    }

    private static void cleanup() {
        for (String name : List.of(RENAMED_VIEW, CLONE_VIEW, COMPLEX_VIEW, VIEW)) {
            try {
                if (client != null) {
                    client.dropViewIfExists(client.view(null, null, name));
                }
            } catch (Exception ignored) {
            }
        }
        for (String name : List.of(RICH, CLONE, RENAMED, TABLE2, TABLE)) {
            try {
                if (client != null && client.selectTable(tableParam(name)) != null) {
                    client.dropTable(client.table(null, null, name));
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(null, null);
        param.setTableName(name);
        return param;
    }

    private static long scalar(String sql) {
        DBQueryResults<?> results = client.executeSql(null, null, sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        var result = results.getResults().getLast();
        assertFalse("expected rows for: " + sql, result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return ((Number) value).longValue();
    }

    private static String text(String sql) {
        DBQueryResults<?> results = client.executeSql(null, null, sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        var result = results.getResults().getLast();
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    @Test
    public void connectionAndMetadata() {
        assertNotNull(client.selectProduct());
        assertFalse(client.selectProduct().isBlank());
        assertFalse(client.selectVersion().isBlank());
        assertEquals(DATABASE, client.scopeName());
        assertFalse(client.supportCatalogs());
        assertFalse(client.supportSchemas());
        assertNotNull(client.selectTables(tableParam(null)));
    }

    @Test
    public void tableDesignLifecycle() {
        cleanup();
        QuestdbTable table = new QuestdbTable(TABLE);
        table.setDesignatedTimestamp("ts");
        table.setPartitionBy("DAY");
        table.setWalEnabled(true);
        table.setDedup(true);
        table.setTtlValue(3L);
        table.setTtlUnit("DAY");

        QuestdbColumn ts = new QuestdbColumn("ts");
        ts.setType("TIMESTAMP");
        QuestdbColumn id = new QuestdbColumn("id");
        id.setType("LONG");
        id.setUpsertKey(true);
        QuestdbColumn sym = new QuestdbColumn("sym");
        sym.setType("SYMBOL");
        sym.setIndexed(true);
        QuestdbColumn amount = new QuestdbColumn("amount");
        amount.setType("DECIMAL");
        amount.setSize(18);
        amount.setDigits(4);
        QuestdbColumn flag = new QuestdbColumn("flag");
        flag.setType("BOOLEAN");
        QuestdbColumn name = new QuestdbColumn("name");
        name.setType("STRING");

        DBTableCreateParam<QuestdbTable> create = new DBTableCreateParam<>(table);
        create.setColumns(DBColumns.of(List.of(ts, id, sym, amount, flag, name)));
        client.createTable(create);

        DBTableSelectParam full = tableParam(TABLE);
        full.setFull(true);
        QuestdbTable loaded = client.selectTable(full);
        assertNotNull(loaded);
        assertEquals("ts", loaded.getDesignatedTimestamp());
        assertEquals("DAY", loaded.getPartitionBy());
        assertTrue(loaded.isWalEnabled());
        assertTrue(loaded.isDedup());
        assertEquals(Long.valueOf(3L), loaded.getTtlValue());
        assertEquals("DAY", loaded.getTtlUnit());
        List<QuestdbColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, TABLE));
        assertEquals(6, columns.size());
        QuestdbColumn loadedSym = columns.stream().filter(c -> "sym".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertTrue(loadedSym.isSymbol());
        assertTrue(loadedSym.isIndexed());
        QuestdbColumn loadedTs = columns.stream().filter(c -> "ts".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertTrue(loadedTs.isDesignated());
        QuestdbColumn loadedId = columns.stream().filter(c -> "id".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertTrue(loadedId.isUpsertKey());
        QuestdbColumn loadedAmount = columns.stream()
                .filter(c -> "amount".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertEquals("DECIMAL", loadedAmount.getType());
        assertEquals(Integer.valueOf(18), loadedAmount.getSize());
        assertEquals(Integer.valueOf(4), loadedAmount.getDigits());

        String showCreate = client.showCreateTable(loaded);
        assertNotNull(showCreate);
        assertTrue(showCreate.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));
        assertTrue(showCreate.toUpperCase(Locale.ROOT).contains("TIMESTAMP"));

        // 新增列、重命名列、改类型、切换索引
        QuestdbColumn tsEdit = copyColumn(columns, "ts");
        QuestdbColumn idEdit = copyColumn(columns, "id");
        QuestdbColumn symEdit = copyColumn(columns, "sym");
        QuestdbColumn amountEdit = copyColumn(columns, "amount");
        QuestdbColumn flagEdit = copyColumn(columns, "flag");
        QuestdbColumn nameEdit = copyColumn(columns, "name");
        QuestdbColumn extra = new QuestdbColumn("extra");
        extra.setType("INT");
        extra.setCreated(true);
        nameEdit.setName("title");
        nameEdit.setChanged(true);
        flagEdit.setType("INT");
        flagEdit.setChanged(true);
        symEdit.setIndexed(false);
        symEdit.setChanged(true);
        QuestdbTable alertTable = new QuestdbTable();
        alertTable.originalData().putAll(loaded.originalData());
        alertTable.currentData().putAll(loaded.currentData());
        alertTable.setName(TABLE);
        alertTable.setOriginalName(TABLE);
        DBTableAlertParam<QuestdbTable> alert = new DBTableAlertParam<>(alertTable);
        alert.setColumns(DBColumns.of(List.of(tsEdit, idEdit, symEdit, amountEdit, flagEdit, nameEdit, extra)));
        client.alertTable(alert);
        List<QuestdbColumn> afterAlert = awaitColumns(TABLE, 7);
        assertTrue(afterAlert.stream().anyMatch(c -> "extra".equalsIgnoreCase(c.getName())));
        assertTrue(afterAlert.stream().anyMatch(c -> "title".equalsIgnoreCase(c.getName())));
        assertTrue(afterAlert.stream().noneMatch(c -> "name".equalsIgnoreCase(c.getName())));
        QuestdbColumn afterSym = afterAlert.stream().filter(c -> "sym".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        assertFalse(afterSym.isIndexed());

        // 修改指定时间戳 / 分区 / DEDUP 必须明确拒绝
        for (String field : List.of("designated", "partition", "dedup")) {
            QuestdbTable unsupported = new QuestdbTable();
            unsupported.originalData().putAll(loaded.originalData());
            unsupported.currentData().putAll(loaded.currentData());
            unsupported.setName(TABLE);
            unsupported.setOriginalName(TABLE);
            if ("designated".equals(field)) {
                QuestdbColumn newTs = new QuestdbColumn("ts2");
                newTs.setType("TIMESTAMP");
                unsupported.setDesignatedTimestamp("ts2");
            } else if ("partition".equals(field)) {
                unsupported.setPartitionBy("HOUR");
            } else {
                unsupported.setDedup(false);
            }
            DBTableAlertParam<QuestdbTable> bad = new DBTableAlertParam<>(unsupported);
            bad.setColumns(DBColumns.of(client.selectColumns(new DBColumnSelectParam(null, null, TABLE))));
            Exception ex = assertThrows(Exception.class, () -> client.alertTable(bad));
            assertTrue(ex.getMessage(), ex.getMessage().toUpperCase(Locale.ROOT).contains("DOES NOT SUPPORT"));
        }

        // 克隆表与改名
        client.cloneTable(new DBCloneParam(null, null, TABLE, CLONE, true));
        assertNotNull(client.selectTable(tableParam(CLONE)));
        client.renameTable(new DBRenameParam(null, null, CLONE, RENAMED));
        assertNotNull(client.selectTable(tableParam(RENAMED)));
        assertNull(client.selectTable(tableParam(CLONE)));

        // 清空与删除
        client.clearTable(client.table(null, null, RENAMED));
        assertEquals(0L, scalar("SELECT count() FROM " + RENAMED + ""));
        client.dropTable(client.table(null, null, RENAMED));
        assertNull(client.selectTable(tableParam(RENAMED)));
    }

    /**
     * WAL 表的 DDL 由 WAL 应用线程异步生效，轮询到目标列数或超时后返回最新元数据。
     */
    private static List<QuestdbColumn> awaitColumns(String table, int expectedSize) {
        List<QuestdbColumn> columns = List.of();
        for (int i = 0; i < 50; i++) {
            columns = client.selectColumns(new DBColumnSelectParam(null, null, table));
            if (columns.size() == expectedSize) {
                break;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return columns;
    }

    private static QuestdbColumn copyColumn(List<QuestdbColumn> columns, String name) {
        QuestdbColumn source = columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
        QuestdbColumn copy = new QuestdbColumn(source.getName());
        copy.copy(source);
        copy.initStatus();
        copy.setPosition(source.getPosition());
        return copy;
    }

    @Test
    public void recordsAndQueryExecution() {
        execute("DROP TABLE IF EXISTS " + TABLE2);
        execute("CREATE TABLE " + TABLE2 + " (ts TIMESTAMP, id LONG, sym SYMBOL, val DOUBLE, name STRING) TIMESTAMP(ts) PARTITION BY DAY");
        execute("INSERT INTO " + TABLE2 + " VALUES "
                + "('2026-01-01T00:00:00.000000Z', 1, 'a', 1.5, 'one'),"
                + "('2026-01-01T00:00:01.000000Z', 2, 'b', 2.5, 'two'),"
                + "('2026-01-01T00:00:02.000000Z', 3, 'a', 3.5, 'three')");
        assertEquals(3L, awaitScalar("SELECT count() FROM " + TABLE2, 3L));

        // 查询结果与执行结果
        DBQueryResults<?> results = client.executeSql(null, null, "SELECT id, name FROM " + TABLE2 + " ORDER BY id");
        assertTrue(results.getErrMsg(), results.isSuccess());
        assertEquals(1, results.getResults().size());
        var query = results.getResults().getFirst();
        assertTrue(query.isSuccess());
        assertEquals(3, query.getRecords().size());
        assertEquals("one", query.getRecords().getFirst().getValue("name"));
        assertTrue(client.explainSql(null, null, "SELECT * FROM " + TABLE2).isSuccess());

        // 查询结果字段类型应为 QuestDB 真实类型，而不是 pgjdbc 返回的 PostgreSQL 类型名
        var resultColumns = client.executeSql(null, null, "SELECT * FROM " + TABLE2 + " LIMIT 1")
                .getResults().getFirst().getColumns();
        assertEquals("TIMESTAMP", resultColumns.column("ts").getType());
        assertEquals("LONG", resultColumns.column("id").getType());
        assertEquals("SYMBOL", resultColumns.column("sym").getType());
        assertEquals("DOUBLE", resultColumns.column("val").getType());
        assertEquals("STRING", resultColumns.column("name").getType());
        // 完整字段的单表查询可更新（QuestDB 无主键，按全部原值条件更新/新增）
        DBQueryResult fullQuery = client.executeSql(null, null, "SELECT * FROM " + TABLE2 + " LIMIT 1").getResults().getFirst();
        assertTrue(fullQuery.isUpdatable());
        assertEquals(TABLE2, ((ShellQuestdbQueryResult) fullQuery).getUpdatableTable());
        // 字段子集、表达式查询不可更新
        assertFalse(client.executeSql(null, null, "SELECT id, name FROM " + TABLE2).getResults().getFirst().isUpdatable());
        // 无法映射到来源表字段的表达式列使用 PostgreSQL 类型名兜底映射
        DBQueryResult countQuery = client.executeSql(null, null, "SELECT count() AS total FROM " + TABLE2).getResults().getFirst();
        assertFalse(countQuery.isUpdatable());
        var countColumn = countQuery.getColumns().getFirst();
        assertEquals("LONG", countColumn.getType());

        // 多语句与只读拒绝
        DBQueryResults<?> multi = client.executeSql(null, null,
                "CREATE TABLE QDBN_IT_MULTI (a INT); INSERT INTO QDBN_IT_MULTI VALUES (1), (2); SELECT count() FROM QDBN_IT_MULTI;");
        assertTrue(multi.getErrMsg(), multi.isSuccess());
        assertEquals(3, multi.getResults().size());
        execute("DROP TABLE QDBN_IT_MULTI");

        // 分页（LIMIT a, b 半开区间）
        DBRecordSelectParam<QuestdbColumn, cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey> page =
                new DBRecordSelectParam<>(null, null, TABLE2);
        page.setStart(1L);
        page.setLimit(1L);
        page.setColumns(client.selectColumns(new DBColumnSelectParam(null, null, TABLE2)));
        List<QuestdbRecord> rows = client.selectRecords(page);
        assertEquals(1, rows.size());
        assertEquals(2L, ((Number) rows.getFirst().getValue("id")).longValue());
        assertEquals(3L, client.selectRecordCount(new DBRecordSelectParam<>(null, null, TABLE2)));

        // 插入记录
        DBRecordInsertParam<cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey> insert =
                new DBRecordInsertParam<>(null, null);
        insert.setTableName(TABLE2);
        DBRecordData insertData = new DBRecordData();
        for (QuestdbColumn column : client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, TABLE2))) {
            Object value = switch (column.getName().toLowerCase(Locale.ROOT)) {
                case "ts" -> java.sql.Timestamp.valueOf("2026-01-01 00:00:03");
                case "id" -> 4L;
                case "sym" -> "c";
                case "val" -> 4.5d;
                case "name" -> "four";
                default -> null;
            };
            if (value != null) {
                insertData.put(column, value);
            }
        }
        insert.setRecord(insertData);
        assertEquals(1L, client.insertRecord(insert));
        assertEquals(4L, awaitScalar("SELECT count() FROM " + TABLE2, 4L));

        // 按全部原值条件更新（QuestDB 无主键，记录页走 fallback）
        DBRecordUpdateParam<cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey> update =
                new DBRecordUpdateParam<>(null, null);
        update.setTableName(TABLE2);
        DBRecordData oldData = new DBRecordData();
        DBRecordData newData = new DBRecordData();
        for (QuestdbColumn column : client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, TABLE2))) {
            Object value = switch (column.getName().toLowerCase(Locale.ROOT)) {
                case "ts" -> java.sql.Timestamp.valueOf("2026-01-01 00:00:03");
                case "id" -> 4L;
                case "sym" -> "c";
                case "val" -> 4.5d;
                case "name" -> "four";
                default -> null;
            };
            if (value != null) {
                oldData.put(column, value);
            }
            if ("name".equalsIgnoreCase(column.getName())) {
                newData.put(column, "FOUR");
            }
        }
        update.setRecord(oldData);
        update.setUpdateRecord(newData);
        long updated = client.updateRecord(update);
        assertTrue("QuestDB update count: " + updated, updated >= 1);
        awaitCondition(() -> "FOUR".equals(text("SELECT name FROM " + TABLE2 + " WHERE id = 4")), "update visible");
        assertEquals(1L, scalar("SELECT count() FROM " + TABLE2 + " WHERE name = 'FOUR'"));
        assertEquals(3L, scalar("SELECT count() FROM " + TABLE2 + " WHERE name <> 'FOUR'"));

        // 记录页时间控件返回 java.util.Date：插入、更新条件都应正常绑定
        DBRecordData dateData = new DBRecordData();
        for (QuestdbColumn column : client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, TABLE2))) {
            Object value = switch (column.getName().toLowerCase(Locale.ROOT)) {
                case "ts" -> new Date(1767225605000L);
                case "id" -> 5L;
                case "sym" -> "d";
                case "val" -> 5.5d;
                case "name" -> "five";
                default -> null;
            };
            if (value != null) {
                dateData.put(column, value);
            }
        }
        DBRecordInsertParam<QuestdbRecordPrimaryKey> dateInsert = new DBRecordInsertParam<>(null, null);
        dateInsert.setTableName(TABLE2);
        dateInsert.setRecord(dateData);
        assertEquals(1L, client.insertRecord(dateInsert));
        assertEquals(1L, awaitScalar("SELECT count() FROM " + TABLE2 + " WHERE id = 5", 1L));

        // 指定时间戳列为空时自动补齐当前时间
        DBRecordData nullTsData = new DBRecordData();
        for (QuestdbColumn column : client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, TABLE2))) {
            Object value = switch (column.getName().toLowerCase(Locale.ROOT)) {
                case "ts" -> null;
                case "id" -> 6L;
                case "sym" -> "e";
                case "val" -> 6.5d;
                case "name" -> "six";
                default -> null;
            };
            nullTsData.put(column, value);
        }
        DBRecordInsertParam<QuestdbRecordPrimaryKey> nullTsInsert = new DBRecordInsertParam<>(null, null);
        nullTsInsert.setTableName(TABLE2);
        nullTsInsert.setRecord(nullTsData);
        assertEquals(1L, client.insertRecord(nullTsInsert));
        assertEquals(1L, awaitScalar("SELECT count() FROM " + TABLE2 + " WHERE id = 6", 1L));
        assertEquals(1L, scalar("SELECT count() FROM " + TABLE2 + " WHERE id = 6 AND ts IS NOT NULL"));

        // 记录页数字控件返回 BigInteger/BigDecimal，按字段类型绑定
        DBRecordData numericData = new DBRecordData();
        for (QuestdbColumn column : client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, TABLE2))) {
            Object value = switch (column.getName().toLowerCase(Locale.ROOT)) {
                case "ts" -> new Date(1767225606000L);
                case "id" -> new BigInteger("7");
                case "sym" -> "f";
                case "val" -> new BigDecimal("7.5");
                case "name" -> "seven";
                default -> null;
            };
            if (value != null) {
                numericData.put(column, value);
            }
        }
        DBRecordInsertParam<QuestdbRecordPrimaryKey> numericInsert = new DBRecordInsertParam<>(null, null);
        numericInsert.setTableName(TABLE2);
        numericInsert.setRecord(numericData);
        assertEquals(1L, client.insertRecord(numericInsert));
        assertEquals(1L, awaitScalar("SELECT count() FROM " + TABLE2 + " WHERE id = 7 AND val = 7.5", 1L));

        // java.util.Date 作为更新条件（记录页原始值）时正常绑定
        DBRecordUpdateParam<QuestdbRecordPrimaryKey> dateUpdate = new DBRecordUpdateParam<>(null, null);
        dateUpdate.setTableName(TABLE2);
        DBRecordData dateOld = new DBRecordData();
        DBRecordData dateNew = new DBRecordData();
        for (QuestdbColumn column : client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, TABLE2))) {
            Object value = switch (column.getName().toLowerCase(Locale.ROOT)) {
                case "ts" -> new Date(1767225605000L);
                case "id" -> 5L;
                case "sym" -> "d";
                case "val" -> 5.5d;
                case "name" -> "five";
                default -> null;
            };
            if (value != null) {
                dateOld.put(column, value);
            }
            if ("name".equalsIgnoreCase(column.getName())) {
                dateNew.put(column, "FIVE");
            }
        }
        dateUpdate.setRecord(dateOld);
        dateUpdate.setUpdateRecord(dateNew);
        long dateUpdated = client.updateRecord(dateUpdate);
        assertTrue("QuestDB update count: " + dateUpdated, dateUpdated >= 1);
        awaitCondition(() -> "FIVE".equals(text("SELECT name FROM " + TABLE2 + " WHERE id = 5")), "date update visible");

        // 记录页回读后按原值更新：原值包含查询返回的 TIMESTAMP，条件应能匹配（时区偏移回归）
        DBRecordSelectParam<QuestdbColumn, QuestdbRecordPrimaryKey> roundTripPage =
                new DBRecordSelectParam<>(null, null, TABLE2);
        roundTripPage.setColumns(client.selectColumns(new DBColumnSelectParam(null, null, TABLE2)));
        QuestdbRecord readBack = client.selectRecords(roundTripPage).stream()
                .filter(record -> record.getValue("id") instanceof Number n && n.longValue() == 1L)
                .findFirst().orElseThrow();
        DBRecordUpdateParam<QuestdbRecordPrimaryKey> roundTripUpdate = new DBRecordUpdateParam<>(null, null);
        roundTripUpdate.setTableName(TABLE2);
        roundTripUpdate.setRecord(readBack.getRecordData());
        DBRecordData roundTripNew = new DBRecordData();
        for (QuestdbColumn column : client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, TABLE2))) {
            if ("name".equalsIgnoreCase(column.getName())) {
                roundTripNew.put(column, "ROUNDTRIP");
            }
        }
        roundTripUpdate.setUpdateRecord(roundTripNew);
        long roundTripUpdated = client.updateRecord(roundTripUpdate);
        assertTrue("QuestDB read-back update count: " + roundTripUpdated, roundTripUpdated >= 1);
        awaitCondition(() -> "ROUNDTRIP".equals(text("SELECT name FROM " + TABLE2 + " WHERE id = 1")), "read-back update visible");

        // DELETE 明确不支持
        Exception deleteError = assertThrows(Exception.class, () -> client.deleteRecord(null));
        assertTrue(deleteError.getMessage(), deleteError.getMessage().toUpperCase(Locale.ROOT).contains("DOES NOT SUPPORT"));
        execute("DROP TABLE " + TABLE2);
    }

    @Test
    public void richColumnUpdateAndQueryResultRoundTrip() {
        String table = RICH;
        execute("DROP TABLE IF EXISTS " + table);
        execute("CREATE TABLE " + table + " (ts TIMESTAMP, id LONG, tiny BYTE, ip IPV4, big LONG256, name STRING) TIMESTAMP(ts)");
        execute("INSERT INTO " + table + " VALUES ('2026-01-02T03:04:05.000000Z', 1, 1, '1.2.3.4', '0x1234567890abcdef', 'one')");
        assertEquals(1L, awaitScalar("SELECT count() FROM " + table, 1L));

        List<QuestdbColumn> columns = client.selectColumns(new DBColumnSelectParam(null, null, table));
        DBRecordSelectParam<QuestdbColumn, QuestdbRecordPrimaryKey> select =
                new DBRecordSelectParam<>(null, null, table);
        select.setColumns(columns);
        QuestdbRecord record = client.selectRecords(select).getFirst();
        assertEquals("0x1234567890abcdef", record.getValue("big"));
        assertTrue("已有记录的 LONG256 字段应只读", record.getProperty("big").isReadonly());
        QuestdbRecord created = new QuestdbRecord(DBColumns.of(columns), false);
        created.setCreated(true);
        created.putValue(columns.stream().filter(c -> "big".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), "0x1");
        assertFalse("新增记录允许填写 LONG256", created.getProperty("big").isReadonly());

        // 更新同时覆盖：BYTE 新值（需 CAST）、LONG256 空串（不可更新应忽略）、IPV4 空串（按 NULL）
        DBRecordData oldData = record.getRecordData();
        DBRecordData newData = new DBRecordData();
        newData.put(columns.stream().filter(c -> "tiny".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), 7);
        newData.put(columns.stream().filter(c -> "ip".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), "");
        newData.put(columns.stream().filter(c -> "big".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), "");
        newData.put(columns.stream().filter(c -> "name".equalsIgnoreCase(c.getName())).findFirst().orElseThrow(), "TWO");
        DBRecordUpdateParam<QuestdbRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, null);
        update.setTableName(table);
        update.setRecord(oldData);
        update.setUpdateRecord(newData);
        long updated = client.updateRecord(update);
        assertTrue("rich update count: " + updated, updated >= 1);
        awaitCondition(() -> "TWO".equals(text("SELECT name FROM " + table + " WHERE id = 1")), "rich update visible");
        assertEquals(7L, scalar("SELECT tiny FROM " + table + " WHERE id = 1"));
        assertEquals(1L, scalar("SELECT count() FROM " + table + " WHERE id = 1 AND ip IS NULL"));
        assertEquals("0x1234567890abcdef", text("SELECT big FROM " + table + " WHERE id = 1"));

        // 查询结果全字段更新：TIMESTAMP 原值按 UTC 还原后条件能匹配，LONG256 原值可参与条件
        DBQueryResult queryResult = client.executeSql(null, null, "SELECT * FROM " + table).getResults().getFirst();
        assertTrue(queryResult.isUpdatable());
        QuestdbRecord queryRecord = (QuestdbRecord) queryResult.getRecords().getFirst();
        assertEquals("2026-01-02T03:04:05Z",
                ((java.sql.Timestamp) queryRecord.getValue("ts")).toInstant().toString());
        assertTrue("查询结果已有记录的 LONG256 字段应只读", queryRecord.getProperty("big").isReadonly());
        DBRecordUpdateParam<QuestdbRecordPrimaryKey> queryUpdate = new DBRecordUpdateParam<>(null, null);
        queryUpdate.setTableName(table);
        queryUpdate.setRecord(queryRecord.getOriginalRecordData());
        DBRecordData queryNew = new DBRecordData();
        queryNew.put(queryResult.getColumns().column("name"), "QUERY");
        queryUpdate.setUpdateRecord(queryNew);
        long queryUpdated = client.updateRecord(queryUpdate);
        assertTrue("query update count: " + queryUpdated, queryUpdated >= 1);
        awaitCondition(() -> "QUERY".equals(text("SELECT name FROM " + table + " WHERE id = 1")), "query update visible");
        execute("DROP TABLE " + table);
    }

    @Test
    public void viewLifecycle() {
        cleanup();
        execute("DROP TABLE IF EXISTS QDBN_IT_SRC");
        execute("CREATE TABLE QDBN_IT_SRC (ts TIMESTAMP, id LONG, name STRING) TIMESTAMP(ts)");
        execute("INSERT INTO QDBN_IT_SRC VALUES ('2026-01-01T00:00:00.000000Z', 1, 'a'), ('2026-01-01T00:00:01.000000Z', 2, 'b')");

        QuestdbView view = new QuestdbView(VIEW);
        view.setDefinition("SELECT id, name FROM QDBN_IT_SRC WHERE id > 0");
        client.createView(new DBViewCreateParam<>(view));
        QuestdbView loaded = client.selectView(new DBViewSelectParam(null, null, VIEW));
        assertNotNull(loaded);
        assertNotNull(loaded.getDefinition());
        // 简单单表查询视图可映射回基础表写入
        assertTrue(loaded.isUpdatable());
        assertTrue(client.showCreateView(loaded).toUpperCase(Locale.ROOT).contains("CREATE VIEW"));
        assertEquals(2, client.viewColumns(new DBColumnSelectParam(null, null, VIEW)).size());
        // 视图查询结果的字段类型同样按真实 QuestDB 类型展示，简单视图查询可映射回基础表更新
        DBQueryResult viewQuery = client.executeSql(null, null, "SELECT * FROM " + VIEW).getResults().getFirst();
        var viewResultColumns = viewQuery.getColumns();
        assertEquals("LONG", viewResultColumns.column("id").getType());
        assertEquals("STRING", viewResultColumns.column("name").getType());
        assertTrue(viewQuery.isUpdatable());
        assertEquals("QDBN_IT_SRC", ((ShellQuestdbQueryResult) viewQuery).getUpdatableTable());

        // 聚合等复杂查询视图不可更新
        execute("DROP VIEW IF EXISTS " + COMPLEX_VIEW);
        QuestdbView complexView = new QuestdbView(COMPLEX_VIEW);
        complexView.setDefinition("SELECT id, count() AS total FROM QDBN_IT_SRC GROUP BY id");
        client.createView(new DBViewCreateParam<>(complexView));
        QuestdbView complexLoaded = client.selectView(new DBViewSelectParam(null, null, COMPLEX_VIEW));
        assertNotNull(complexLoaded);
        assertFalse(complexLoaded.isUpdatable());
        DBQueryResult complexQuery = client.executeSql(null, null, "SELECT * FROM " + COMPLEX_VIEW).getResults().getFirst();
        assertFalse(complexQuery.isUpdatable());
        assertNull(((ShellQuestdbQueryResult) complexQuery).getUpdatableTable());
        client.dropView(complexLoaded);

        // 更新视图
        loaded.setDefinition("SELECT id, name FROM QDBN_IT_SRC");
        client.alertView(new DBViewAlertParam<>(loaded));
        QuestdbView alerted = client.selectView(new DBViewSelectParam(null, null, VIEW));
        assertNotNull(alerted);
        assertTrue(alerted.getDefinition().contains("QDBN_IT_SRC"));

        // 克隆与改名（重建后删除旧视图）
        client.cloneView(new DBCloneParam(null, null, VIEW, CLONE_VIEW, false));
        assertNotNull(client.selectView(new DBViewSelectParam(null, null, CLONE_VIEW)));
        client.renameView(new DBRenameParam(null, null, CLONE_VIEW, RENAMED_VIEW));
        assertNotNull(client.selectView(new DBViewSelectParam(null, null, RENAMED_VIEW)));
        assertNull(client.selectView(new DBViewSelectParam(null, null, CLONE_VIEW)));

        // 删除
        client.dropView(client.selectView(new DBViewSelectParam(null, null, RENAMED_VIEW)));
        assertNull(client.selectView(new DBViewSelectParam(null, null, RENAMED_VIEW)));
        client.dropView(client.selectView(new DBViewSelectParam(null, null, VIEW)));
        execute("DROP TABLE QDBN_IT_SRC");
    }

    private static void execute(String sql) {
        client.executeSqlSimple(null, null, sql);
    }

    private static long awaitScalar(String sql, long expected) {
        long value = Long.MIN_VALUE;
        for (int i = 0; i < 50; i++) {
            value = scalar(sql);
            if (value == expected) {
                return value;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return value;
    }

    private static void awaitCondition(java.util.function.BooleanSupplier condition, String message) {
        for (int i = 0; i < 50; i++) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        assertTrue(message, condition.getAsBoolean());
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
