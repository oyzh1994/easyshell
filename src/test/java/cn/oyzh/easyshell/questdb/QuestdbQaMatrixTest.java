package cn.oyzh.easyshell.questdb;

import cn.oyzh.easyshell.data.questdb.ShellQuestdbDataSqlUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbDataUtil;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * QuestDB QA 能力矩阵测试。
 * <p>
 * 用真实的 QuestDB 服务把「表设计 DDL / 时序表选项 / 列变更 / 视图生命周期 / 不支持能力」逐格跑成
 * {@link CoverageMatrix}：通过的记 PASS，数据库明确不支持的能力记显式 SKIP 并写明原因，
 * 其余异常或断言失败记 FAIL，杜绝静默跳过。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbQaMatrixTest {

    private static final String DRIVER_ID = "questdb";

    private static final String PREFIX = "qd_qa_";

    private static final String HOST = property("questdb.host", "QUESTDB_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("questdb.port", "QUESTDB_PORT", "18812"));

    private static final String USER = property("questdb.user", "QUESTDB_USER", "easyshell");

    private static final String PASSWORD = property("questdb.password", "QUESTDB_PASSWORD", "QuestDB@2026");

    private static final String DATABASE = property("questdb.database", "QUESTDB_DATABASE", "qdb");

    private static ShellQuestdbClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("QuestDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellQuestdbColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.QUESTDB);
        connect.setName("questdb-qa-matrix");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellQuestdbClient(connect);
        client.start(5000);
        assertTrue("QuestDB client not connected", client.isConnected());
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

    @Test
    public void runQuestdbCapabilityMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        scenario(matrix, "table-create-basic", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-create-basic", "create+readback", () -> {
                List<QuestdbColumn> columns = List.of(
                        column("id", "LONG"),
                        column("name", "STRING"),
                        column("amount", "DOUBLE"),
                        column("active", "BOOLEAN"),
                        column("created_at", "TIMESTAMP"));
                createTable(new QuestdbTable(PREFIX + "basic"), columns);
                QuestdbTable loaded = client.selectTable(tableParam(PREFIX + "basic"));
                ScenarioAssert.isTrue(loaded != null, "建表后应能在目录中读到表");
                List<QuestdbColumn> read = columns(PREFIX + "basic");
                ScenarioAssert.equals(5, read.size(), "列数量");
                ScenarioAssert.isTrue(read.stream().anyMatch(c -> "BOOLEAN".equals(c.getType())), "应保留 BOOLEAN 类型");
                ScenarioAssert.isTrue(read.stream().anyMatch(c -> "TIMESTAMP".equals(c.getType())), "应保留 TIMESTAMP 类型");
            });
        });

        scenario(matrix, "column-types-coverage", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "column-types-coverage", "create+readback", () -> {
                List<QuestdbColumn> columns = List.of(
                        column("c_bool", "BOOLEAN"),
                        column("c_byte", "BYTE"),
                        column("c_short", "SHORT"),
                        column("c_int", "INT"),
                        column("c_long", "LONG"),
                        column("c_float", "FLOAT"),
                        column("c_double", "DOUBLE"),
                        column("c_str", "STRING"),
                        column("c_sym", "SYMBOL"),
                        column("c_char", "CHAR"),
                        column("c_ts", "TIMESTAMP"),
                        column("c_date", "DATE"),
                        column("c_uuid", "UUID"),
                        column("c_long256", "LONG256"),
                        column("c_bin", "BINARY"),
                        column("c_ipv4", "IPV4"),
                        decimal("c_dec", 12, 2));
                createTable(new QuestdbTable(PREFIX + "types"), columns);
                List<QuestdbColumn> read = columns(PREFIX + "types");
                ScenarioAssert.equals(17, read.size(), "全类型列数量");
                QuestdbColumn dec = read.stream().filter(c -> "c_dec".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
                ScenarioAssert.equals("DECIMAL", dec.getType(), "DECIMAL 类型");
                ScenarioAssert.equals(12, dec.getSize(), "DECIMAL 精度");
                ScenarioAssert.equals(2, dec.getDigits(), "DECIMAL 标度");
            });
        });

        scenario(matrix, "table-options-partition-ttl", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-options-partition-ttl", "designated+partition+ttl", () -> {
                QuestdbTable options = new QuestdbTable(PREFIX + "part");
                options.setDesignatedTimestamp("ts");
                options.setPartitionBy("DAY");
                options.setTtlValue(7L);
                options.setTtlUnit("DAY");
                createTable(options, List.of(column("ts", "TIMESTAMP"), column("id", "LONG"), column("val", "DOUBLE")));
                QuestdbTable loaded = client.selectTable(tableParam(PREFIX + "part"));
                ScenarioAssert.isTrue(loaded != null, "分区表应可读取");
                ScenarioAssert.equals("ts", loaded.getDesignatedTimestamp(), "指定时间戳列");
                ScenarioAssert.equals("DAY", loaded.getPartitionBy(), "分区方式");
                // QuestDB 会把 TTL 归一化到更大的单位（如 7 DAYS 回读为 1 WEEK），按小时比较总量
                ScenarioAssert.equals(168L, ttlHours(loaded.getTtlValue(), loaded.getTtlUnit()), "TTL 时长（7 天）");
                ScenarioAssert.isTrue(loaded.getTtlUnit() != null && !loaded.getTtlUnit().isBlank(), "TTL 单位应回读");
                List<QuestdbColumn> read = columns(PREFIX + "part");
                ScenarioAssert.isTrue(read.stream().filter(c -> "ts".equalsIgnoreCase(c.getName()))
                        .findFirst().orElseThrow().isDesignated(), "时间戳列应标记为 designated");
            });
        });

        scenario(matrix, "table-options-wal-dedup", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-options-wal-dedup", "wal+dedup+index", () -> {
                QuestdbTable options = new QuestdbTable(PREFIX + "wal");
                options.setDesignatedTimestamp("ts");
                options.setPartitionBy("DAY");
                options.setWalEnabled(true);
                options.setDedup(true);
                QuestdbColumn id = column("id", "LONG");
                id.setUpsertKey(true);
                QuestdbColumn sym = column("sym", "SYMBOL");
                sym.setIndexed(true);
                createTable(options, List.of(column("ts", "TIMESTAMP"), id, sym, column("val", "DOUBLE")));
                awaitCondition(() -> {
                    QuestdbTable loaded = client.selectTable(tableParam(PREFIX + "wal"));
                    return loaded != null && loaded.isWalEnabled() && loaded.isDedup();
                }, "WAL + DEDUP 表属性应可见");
                awaitColumns(PREFIX + "wal", 4);
                List<QuestdbColumn> read = columns(PREFIX + "wal");
                ScenarioAssert.isTrue(read.stream().filter(c -> "id".equalsIgnoreCase(c.getName()))
                        .findFirst().orElseThrow().isUpsertKey(), "id 应为 UPSERT KEY");
                ScenarioAssert.isTrue(read.stream().filter(c -> "sym".equalsIgnoreCase(c.getName()))
                        .findFirst().orElseThrow().isIndexed(), "SYMBOL 列应带 BITMAP 索引");
            });
        });

        scenario(matrix, "dedup-upsert-semantics", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "dedup-upsert-semantics", "same-key-keeps-one-row", () -> {
                QuestdbTable options = new QuestdbTable(PREFIX + "dedup");
                options.setDesignatedTimestamp("ts");
                options.setPartitionBy("DAY");
                options.setWalEnabled(true);
                options.setDedup(true);
                QuestdbColumn id = column("id", "LONG");
                id.setUpsertKey(true);
                createTable(options, List.of(column("ts", "TIMESTAMP"), id, column("val", "STRING")));
                execute("INSERT INTO \"" + PREFIX + "dedup\" VALUES ('2026-01-01T00:00:00.000000Z', 1, 'first')");
                execute("INSERT INTO \"" + PREFIX + "dedup\" VALUES ('2026-01-01T00:00:00.000000Z', 1, 'second')");
                awaitScalar("SELECT count() FROM \"" + PREFIX + "dedup\"", 1L);
                awaitCondition(() -> "second".equals(text("SELECT val FROM \"" + PREFIX + "dedup\" WHERE id = 1")),
                        "DEDUP 应保留同键最后一行");
            });
        });

        scenario(matrix, "table-options-validation", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-options-validation", "designated-must-be-timestamp", () -> {
                QuestdbTable options = new QuestdbTable(PREFIX + "bad_designated");
                options.setDesignatedTimestamp("id");
                Exception ex = assertThrows(Exception.class,
                        () -> createTable(options, List.of(column("id", "LONG"), column("val", "DOUBLE"))));
                assertTrue(ex.getMessage(), ex.getMessage().contains("must be TIMESTAMP"));
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-options-validation", "partition-change-rejected", () -> {
                QuestdbTable current = snapshot(PREFIX + "part");
                current.setPartitionBy("HOUR");
                DBTableAlertParam<QuestdbTable> alert = new DBTableAlertParam<>(current);
                alert.setColumns(DBColumns.of(columns(PREFIX + "part")));
                Exception ex = assertThrows(Exception.class, () -> client.alertTable(alert));
                assertTrue(ex.getMessage(), ex.getMessage().toUpperCase(Locale.ROOT).contains("DOES NOT SUPPORT"));
            });
        });

        scenario(matrix, "decimal-column-values", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "decimal-column-values", "create", () -> {
                createTable(new QuestdbTable(PREFIX + "dec"), List.of(
                        column("ts", "TIMESTAMP"), column("id", "LONG"), decimal("price", 12, 2)));
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "decimal-column-values", "sql-literal-insert", () -> {
                List<QuestdbColumn> cols = columns(PREFIX + "dec");
                java.util.Map<String, Object> record = new java.util.LinkedHashMap<>();
                record.put("ts", java.sql.Timestamp.valueOf("2026-01-01 00:00:00"));
                record.put("id", 1L);
                record.put("price", new java.math.BigDecimal("12.50"));
                List<String> inserts = ShellQuestdbDataSqlUtil.toInsertSql(PREFIX + "dec", cols, List.of(record));
                assertEquals(1, inserts.size());
                assertTrue(inserts.getFirst(), inserts.getFirst().contains("CAST('12.50' AS DECIMAL(12,2))"));
                execute(inserts.getFirst());
                ScenarioAssert.equals("12.50", text("SELECT price FROM \"" + PREFIX + "dec\" WHERE id = 1"),
                        "DECIMAL 值回读");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "decimal-column-values", "record-page-update", () -> {
                List<QuestdbColumn> cols = columns(PREFIX + "dec");
                cn.oyzh.fx.db.param.DBRecordUpdateParam<cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey> update =
                        new cn.oyzh.fx.db.param.DBRecordUpdateParam<>(null, null);
                update.setTableName(PREFIX + "dec");
                cn.oyzh.fx.db.record.DBRecordData oldData = new cn.oyzh.fx.db.record.DBRecordData();
                cn.oyzh.fx.db.record.DBRecordData newData = new cn.oyzh.fx.db.record.DBRecordData();
                for (QuestdbColumn column : cols) {
                    switch (column.getName().toLowerCase(Locale.ROOT)) {
                        case "ts" -> oldData.put(column, java.sql.Timestamp.valueOf("2026-01-01 00:00:00"));
                        case "id" -> oldData.put(column, 1L);
                        case "price" -> {
                            oldData.put(column, new java.math.BigDecimal("12.50"));
                            newData.put(column, new java.math.BigDecimal("77.75"));
                        }
                        default -> {
                        }
                    }
                }
                update.setRecord(oldData);
                update.setUpdateRecord(newData);
                long rows = client.updateRecord(update);
                assertTrue("update rows: " + rows, rows >= 1);
                awaitCondition(() -> "77.75".equals(text("SELECT price FROM \"" + PREFIX + "dec\" WHERE id = 1")),
                        "DECIMAL 列应更新为 77.75");
                // 条件比较也必须使用 CAST 字面量（DECIMAL 与字符串无匹配运算符）
                ScenarioAssert.equals(1L, scalar("SELECT count() FROM \"" + PREFIX + "dec\" WHERE price = "
                        + ShellQuestdbDataUtil.literal(new java.math.BigDecimal("77.75"),
                        find(cols, "price"))), "DECIMAL 条件比较");
            });
        });

        scenario(matrix, "table-alter-columns", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "create", () -> {
                QuestdbColumn sym = column("sym", "SYMBOL");
                sym.setIndexed(true);
                createTable(new QuestdbTable(PREFIX + "alter"), List.of(
                        column("ts", "TIMESTAMP"), column("id", "INT"), column("val", "DOUBLE"), sym));
                ScenarioAssert.equals(4, columns(PREFIX + "alter").size(), "初始列数量");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "add-column", () -> {
                List<QuestdbColumn> edited = editableColumns(PREFIX + "alter");
                QuestdbColumn extra = column("extra", "LONG");
                extra.setCreated(true);
                edited.add(extra);
                alertTable(PREFIX + "alter", edited, null);
                ScenarioAssert.equals(5, columns(PREFIX + "alter").size(), "新增列后数量");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "rename-column", () -> {
                List<QuestdbColumn> edited = editableColumns(PREFIX + "alter");
                QuestdbColumn val = find(edited, "val");
                val.setName("amount");
                val.setChanged(true);
                alertTable(PREFIX + "alter", edited, null);
                awaitCondition(() -> find(columns(PREFIX + "alter"), "amount") != null, "改名后的列应可见");
                ScenarioAssert.isTrue(find(columns(PREFIX + "alter"), "val") == null, "旧列名应消失");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "change-column-type", () -> {
                List<QuestdbColumn> edited = editableColumns(PREFIX + "alter");
                QuestdbColumn id = find(edited, "id");
                id.setType("LONG");
                id.setChanged(true);
                alertTable(PREFIX + "alter", edited, null);
                awaitCondition(() -> "LONG".equals(find(columns(PREFIX + "alter"), "id").getType()),
                        "列类型应变为 LONG");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "toggle-symbol-index", () -> {
                List<QuestdbColumn> edited = editableColumns(PREFIX + "alter");
                QuestdbColumn sym = find(edited, "sym");
                sym.setIndexed(false);
                sym.setChanged(true);
                alertTable(PREFIX + "alter", edited, null);
                awaitCondition(() -> !find(columns(PREFIX + "alter"), "sym").isIndexed(),
                        "SYMBOL 列索引应被移除");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "drop-column", () -> {
                List<QuestdbColumn> edited = editableColumns(PREFIX + "alter");
                QuestdbColumn extra = find(edited, "extra");
                extra.setDeleted(true);
                extra.setChanged(true);
                alertTable(PREFIX + "alter", edited, null);
                awaitCondition(() -> find(columns(PREFIX + "alter"), "extra") == null, "删除的列应消失");
            });
        });

        scenario(matrix, "table-wal-toggle-and-rename", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-wal-toggle-and-rename", "create", () -> {
                QuestdbTable options = new QuestdbTable(PREFIX + "toggle");
                options.setDesignatedTimestamp("ts");
                options.setPartitionBy("DAY");
                createTable(options, List.of(column("ts", "TIMESTAMP"), column("id", "LONG")));
                QuestdbTable loaded = client.selectTable(tableParam(PREFIX + "toggle"));
                ScenarioAssert.isTrue(loaded != null && !loaded.isWalEnabled(), "初始应为非 WAL 表");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-wal-toggle-and-rename", "set-type-wal", () -> {
                QuestdbTable current = snapshot(PREFIX + "toggle");
                current.setWalEnabled(true);
                DBTableAlertParam<QuestdbTable> alert = new DBTableAlertParam<>(current);
                alert.setColumns(DBColumns.of(columns(PREFIX + "toggle")));
                client.alertTable(alert);
                ScenarioAssert.skip(DRIVER_ID, matrix, "table-wal-toggle-and-rename", "set-type-wal-immediate-readback",
                        "QuestDB 的 SET TYPE WAL 是延迟转换（写 _convert 标记，表重开/服务重启后生效），不立即变更目录 walEnabled");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-wal-toggle-and-rename", "rename-table", () -> {
                client.renameTable(new DBRenameParam(null, null, PREFIX + "toggle", PREFIX + "toggled"));
                awaitCondition(() -> client.selectTable(tableParam(PREFIX + "toggled")) != null, "改名后的表应存在");
                ScenarioAssert.isTrue(client.selectTable(tableParam(PREFIX + "toggle")) == null, "旧表名应消失");
            });
        });

        scenario(matrix, "table-truncate-clone-showcreate-drop", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "insert", () -> {
                QuestdbTable options = new QuestdbTable(PREFIX + "data");
                options.setDesignatedTimestamp("ts");
                options.setPartitionBy("DAY");
                createTable(options, List.of(column("ts", "TIMESTAMP"), column("id", "LONG"), column("name", "STRING")));
                execute("INSERT INTO \"" + PREFIX + "data\" VALUES "
                        + "('2026-01-01T00:00:00.000000Z', 1, 'one'),"
                        + "('2026-01-01T00:00:01.000000Z', 2, 'two'),"
                        + "('2026-01-01T00:00:02.000000Z', 3, 'three')");
                awaitScalar("SELECT count() FROM \"" + PREFIX + "data\"", 3L);
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "truncate", () -> {
                client.truncateTable(client.table(null, null, PREFIX + "data"));
                awaitScalar("SELECT count() FROM \"" + PREFIX + "data\"", 0L);
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "clone-with-records", () -> {
                execute("INSERT INTO \"" + PREFIX + "data\" VALUES ('2026-01-01T00:00:03.000000Z', 4, 'four'),"
                        + "('2026-01-01T00:00:04.000000Z', 5, 'five')");
                awaitScalar("SELECT count() FROM \"" + PREFIX + "data\"", 2L);
                client.cloneTable(new DBCloneParam(null, null, PREFIX + "data", PREFIX + "clone", true));
                QuestdbTable clone = client.selectTable(tableParam(PREFIX + "clone"));
                ScenarioAssert.isTrue(clone != null, "克隆表应存在");
                awaitScalar("SELECT count() FROM \"" + PREFIX + "clone\"", 2L);
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "show-create-table", () -> {
                String ddl = client.showCreateTable(client.selectTable(tableParam(PREFIX + "clone")));
                ScenarioAssert.isTrue(ddl != null && ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"),
                        "SHOW CREATE TABLE 应返回建表语句");
                ScenarioAssert.isTrue(ddl.contains("id") && ddl.contains("ts"), "建表语句应包含列定义");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "drop-table", () -> {
                client.dropTable(client.table(null, null, PREFIX + "clone"));
                ScenarioAssert.isTrue(client.selectTable(tableParam(PREFIX + "clone")) == null, "删除后的表应消失");
            });
        });

        scenario(matrix, "view-lifecycle", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "view-lifecycle", "create", () -> {
                QuestdbView view = new QuestdbView(PREFIX + "view");
                view.setDefinition("SELECT id, name FROM \"" + PREFIX + "data\" WHERE id > 0");
                client.createView(new DBViewCreateParam<>(view));
                QuestdbView loaded = client.selectView(new DBViewSelectParam(null, null, PREFIX + "view"));
                ScenarioAssert.isTrue(loaded != null, "视图应存在");
                ScenarioAssert.isTrue(loaded.isUpdatable(), "简单单表查询视图应可映射回基础表更新");
                ScenarioAssert.isTrue(loaded.getDefinition() != null && loaded.getDefinition().contains(PREFIX + "data"),
                        "视图定义应回读");
                ScenarioAssert.equals(2, client.viewColumns(new DBColumnSelectParam(null, null, PREFIX + "view")).size(),
                        "视图列数量");
                ScenarioAssert.isTrue(client.showCreateView(loaded).toUpperCase(Locale.ROOT).contains("CREATE VIEW"),
                        "SHOW CREATE VIEW 应返回建视图语句");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "view-lifecycle", "alert", () -> {
                QuestdbView loaded = client.selectView(new DBViewSelectParam(null, null, PREFIX + "view"));
                loaded.setDefinition("SELECT id, name, ts FROM \"" + PREFIX + "data\" WHERE id > 1");
                client.alertView(new DBViewAlertParam<>(loaded));
                QuestdbView alerted = client.selectView(new DBViewSelectParam(null, null, PREFIX + "view"));
                ScenarioAssert.isTrue(alerted.getDefinition().contains("id > 1"), "视图定义应更新");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "view-lifecycle", "rename+clone+drop", () -> {
                client.renameView(new DBRenameParam(null, null, PREFIX + "view", PREFIX + "view_renamed"));
                ScenarioAssert.isTrue(client.selectView(new DBViewSelectParam(null, null, PREFIX + "view_renamed")) != null,
                        "改名后的视图应存在");
                ScenarioAssert.isTrue(client.selectView(new DBViewSelectParam(null, null, PREFIX + "view")) == null,
                        "旧视图名应消失");
                client.cloneView(new DBCloneParam(null, null, PREFIX + "view_renamed", PREFIX + "view_clone", false));
                ScenarioAssert.isTrue(client.selectView(new DBViewSelectParam(null, null, PREFIX + "view_clone")) != null,
                        "克隆视图应存在");
                client.dropView(client.selectView(new DBViewSelectParam(null, null, PREFIX + "view_clone")));
                client.dropView(client.selectView(new DBViewSelectParam(null, null, PREFIX + "view_renamed")));
                ScenarioAssert.isTrue(client.selectView(new DBViewSelectParam(null, null, PREFIX + "view_clone")) == null,
                        "删除后的视图应消失");
            });
        });

        scenario(matrix, "explain-and-query", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "explain-and-query", "explain", () -> {
                DBQueryResults<?> results = client.explainSql(null, null, "SELECT * FROM \"" + PREFIX + "basic\"");
                assertTrue(results.getErrMsg(), results.isSuccess());
            });
        });

        scenario(matrix, "capability-unsupported", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "capability-unsupported", "primary-key", () -> {
                List<String> keys = client.selectPrimaryKeys(client.table(null, null, PREFIX + "basic"));
                ScenarioAssert.isTrue(keys == null || keys.isEmpty(), "QuestDB 不应返回主键");
                ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "primary-key",
                        "QuestDB 不支持主键约束，目录无主键元数据");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "capability-unsupported", "index-objects", () -> {
                List<?> indexes = client.selectIndexes(null);
                ScenarioAssert.isTrue(indexes == null || indexes.isEmpty(), "QuestDB 不应返回独立索引对象");
                ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "index-objects",
                        "QuestDB 无独立索引对象，仅 SYMBOL 列内联 BITMAP 索引（已在 table-options-wal-dedup 验证）");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "capability-unsupported", "checks-and-foreign-keys", () -> {
                ScenarioAssert.isTrue(client.selectChecks(null) == null || client.selectChecks(null).isEmpty(),
                        "QuestDB 不应返回检查约束");
                ScenarioAssert.isTrue(client.selectForeignKeys(null) == null || client.selectForeignKeys(null).isEmpty(),
                        "QuestDB 不应返回外键");
                ScenarioAssert.isTrue(!client.isSupportFeature(DBFeature.CHECK), "CHECK 特性应标记为不支持");
                ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "checks-and-foreign-keys",
                        "QuestDB 不支持 CHECK/UNIQUE/FOREIGN KEY 约束");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "capability-unsupported", "triggers-routines-sequences", () -> {
                ScenarioAssert.isTrue(client.selectTriggers(null) == null || client.selectTriggers(null).isEmpty(),
                        "QuestDB 不应返回触发器");
                ScenarioAssert.isTrue(client.selectFunctions(null) == null || client.selectFunctions(null).isEmpty(),
                        "QuestDB 不应返回函数");
                ScenarioAssert.isTrue(client.selectProcedures(null) == null || client.selectProcedures(null).isEmpty(),
                        "QuestDB 不应返回过程");
                ScenarioAssert.isTrue(client.selectSequences(null) == null || client.selectSequences(null).isEmpty(),
                        "QuestDB 不应返回序列");
                ScenarioAssert.isTrue(!client.isSupportFeature(DBFeature.EVENT), "EVENT 特性应标记为不支持");
                ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "triggers-routines-sequences",
                        "QuestDB 不支持触发器、函数、过程、序列与事件");
            });
            ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "comments",
                    "QuestDB 不支持表/列注释");
            ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "generated-auto-increment-default",
                    "QuestDB 不支持生成列、自增列与列默认值");
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "capability-unsupported", "row-level-delete", () -> {
                Exception ex = assertThrows(Exception.class, () -> client.deleteRecord(null));
                assertTrue(ex.getMessage().toUpperCase(Locale.ROOT).contains("DOES NOT SUPPORT"));
            });
        });

        String report = matrix.render();
        System.out.println(report);
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
        // 矩阵必须真实产出单元格，避免无断言空跑
        assertTrue("矩阵单元格数量不足: " + matrix.cellCount(), matrix.cellCount() >= 20);
    }

    /**
     * 运行一个矩阵场景，失败不影响后续场景
     */
    private static void scenario(CoverageMatrix matrix, String name, Runnable action) {
        int before = matrix.failureCount();
        try {
            action.run();
        } catch (AssertionError ex) {
            if (matrix.failureCount() == before) {
                matrix.record(name, DRIVER_ID, CoverageMatrix.Status.FAIL, String.valueOf(ex.getMessage()));
            }
        }
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static QuestdbColumn column(String name, String type) {
        QuestdbColumn column = new QuestdbColumn(name);
        column.setType(type);
        return column;
    }

    private static QuestdbColumn decimal(String name, int size, int digits) {
        QuestdbColumn column = new QuestdbColumn(name);
        column.setType("DECIMAL");
        column.setSize(size);
        column.setDigits(digits);
        return column;
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(null, null);
        param.setTableName(name);
        return param;
    }

    private static void createTable(QuestdbTable table, List<QuestdbColumn> columns) {
        DBTableCreateParam<QuestdbTable> create = new DBTableCreateParam<>(table);
        create.setColumns(DBColumns.of(columns));
        client.createTable(create);
    }

    private static long ttlHours(Long value, String unit) {
        if (value == null || unit == null) {
            return -1L;
        }
        long factor = switch (unit.toUpperCase(Locale.ROOT)) {
            case "HOUR", "HOURS" -> 1L;
            case "DAY", "DAYS" -> 24L;
            case "WEEK", "WEEKS" -> 168L;
            case "MONTH", "MONTHS" -> 720L;
            case "YEAR", "YEARS" -> 8760L;
            default -> -1L;
        };
        return value * factor;
    }

    private static List<QuestdbColumn> columns(String table) {
        return new ArrayList<>(client.<QuestdbColumn>selectColumns(new DBColumnSelectParam(null, null, table)));
    }

    private static List<QuestdbColumn> editableColumns(String table) {
        List<QuestdbColumn> edited = new ArrayList<>();
        for (QuestdbColumn source : columns(table)) {
            QuestdbColumn copy = new QuestdbColumn(source.getName());
            copy.copy(source);
            copy.initStatus();
            copy.setPosition(source.getPosition());
            edited.add(copy);
        }
        return edited;
    }

    private static QuestdbColumn find(List<QuestdbColumn> columns, String name) {
        return columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElse(null);
    }

    private static QuestdbTable snapshot(String table) {
        QuestdbTable loaded = client.selectTable(tableParam(table));
        assertNotNull("table not found: " + table, loaded);
        QuestdbTable current = new QuestdbTable(table);
        current.originalData().putAll(loaded.originalData());
        current.currentData().putAll(loaded.currentData());
        current.setName(table);
        current.setOriginalName(table);
        return current;
    }

    private static void alertTable(String table, List<QuestdbColumn> columns,
                                   java.util.function.Consumer<QuestdbTable> customizer) {
        QuestdbTable current = snapshot(table);
        if (customizer != null) {
            customizer.accept(current);
        }
        DBTableAlertParam<QuestdbTable> alert = new DBTableAlertParam<>(current);
        alert.setColumns(DBColumns.of(columns));
        client.alertTable(alert);
    }

    private static void execute(String sql) {
        client.executeSqlSimple(null, null, sql);
    }

    private static long scalar(String sql) {
        DBQueryResults<?> results = client.executeSql(null, null, sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        var result = results.getResults().getLast();
        assertFalse("expected rows for: " + sql, result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        assertNotNull("null scalar for: " + sql, value);
        return ((Number) value).longValue();
    }

    private static String text(String sql) {
        DBQueryResults<?> results = client.executeSql(null, null, sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        var result = results.getResults().getLast();
        assertFalse("expected rows for: " + sql, result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    private static void awaitScalar(String sql, long expected) {
        long actual = Long.MIN_VALUE;
        for (int i = 0; i < 50; i++) {
            try {
                actual = scalar(sql);
                if (actual == expected) {
                    return;
                }
            } catch (AssertionError ignored) {
            }
            sleep();
        }
        assertEquals("等待标量超时: " + sql, expected, actual);
    }

    private static void awaitColumns(String table, int expected) {
        for (int i = 0; i < 50; i++) {
            if (columns(table).size() == expected) {
                return;
            }
            sleep();
        }
        int actual = columns(table).size();
        assertTrue("等待列数量超时: " + table + " 期望=" + expected + " 实际=" + actual, actual == expected);
    }

    private static void awaitCondition(BooleanSupplier condition, String message) {
        for (int i = 0; i < 50; i++) {
            if (condition.getAsBoolean()) {
                return;
            }
            sleep();
        }
        assertTrue(message, condition.getAsBoolean());
    }

    private static void sleep() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private static void cleanup() {
        if (client == null || !client.isConnected()) {
            return;
        }
        try {
            for (QuestdbView view : client.<QuestdbView>selectViewsSimple(null, null)) {
                if (view.getName() != null && view.getName().toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
                    try {
                        client.dropViewIfExists(client.view(null, null, view.getName()));
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        try {
            List<QuestdbTable> tables = new ArrayList<>(client.<QuestdbTable>selectTables(
                    client.tableParam(null, null, null, false)));
            tables.sort(Comparator.comparing(QuestdbTable::getName, Comparator.nullsLast(String::compareTo)));
            for (QuestdbTable table : tables) {
                if (table.getName() != null && table.getName().toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
                    try {
                        client.dropTable(client.table(null, null, table.getName()));
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }
}
