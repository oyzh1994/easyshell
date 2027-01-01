package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveDatabase;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.hive.object.HiveRecordPrimaryKey;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Hive QA 能力矩阵测试。
 * <p>
 * 以真实 HiveServer2 逐项验证 Hive 专用协议的表设计、类型、分区与存储格式、默认值、修改表、
 * 视图、数据库、记录追加、SQL 执行和明确不支持的数据库能力；通过的记 PASS，Hive 明确不支持的能力
 * 记显式 SKIP 并写明原因，失败记 FAIL，避免静默跳过。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveQaMatrixTest {

    private static final String DRIVER_ID = "hive";

    private static final String PREFIX = "hn_qa_";

    private static final String HOST = property("hive.host", "HIVE_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("hive.port", "HIVE_PORT", "10000"));

    private static final String USER = property("hive.user", "HIVE_USER", "hive");

    private static final String PASSWORD = property("hive.password", "HIVE_PASSWORD", "");

    private static final String DATABASE = property("hive.database", "HIVE_DATABASE", "default");

    private static ShellHiveClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Hive endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellHiveColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.HIVE);
        connect.setName("hive-qa-matrix");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellHiveClient(connect);
        client.start(5000);
        assertTrue("Hive client not connected", client.isConnected());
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
    public void runHiveCapabilityMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();

        scenario(matrix, "table-create-basic", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-create-basic", "create-basic", () -> {
                dropTable(PREFIX + "basic");
                execute("CREATE TABLE " + PREFIX + "basic (id INT, name STRING, active BOOLEAN, price DECIMAL(10,2)) STORED AS ORC");
                HiveTable table = client.selectTable(tableParam(PREFIX + "basic"));
                assertNotNull("建表后应能读取表元数据", table);
                List<HiveColumn> columns = columns(PREFIX + "basic");
                ScenarioAssert.equals(4, columns.size(), "列数量");
                ScenarioAssert.isTrue(find(columns, "price").getType().toUpperCase(Locale.ROOT).startsWith("DECIMAL"), "DECIMAL 类型");
                ScenarioAssert.equals(10, find(columns, "price").getSize(), "DECIMAL 精度");
                ScenarioAssert.equals(2, find(columns, "price").getDigits(), "DECIMAL 标度");
                ScenarioAssert.equals("ORC", table.getStoredAs(), "存储格式");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-create-basic", "table-comment", () -> {
                execute("ALTER TABLE " + PREFIX + "basic SET TBLPROPERTIES ('comment'='hive qa basic')");
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "basic"));
                ScenarioAssert.equals("hive qa basic", loaded.getComment(), "表注释");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-create-basic", "reserved-word-identifier", () -> {
                execute("CREATE TABLE " + PREFIX + "reserved (`dec` INT, `from` STRING)");
                execute("INSERT INTO " + PREFIX + "reserved (`dec`, `from`) VALUES (1, 'ok')");
                ScenarioAssert.equals("1", text("SELECT `dec` FROM " + PREFIX + "reserved"), "保留字列可读写");
            });
        });

        scenario(matrix, "column-types-coverage", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "column-types-coverage", "create-all-types", () -> {
                execute("CREATE TABLE " + PREFIX + "types ("
                        + "c_tinyint TINYINT, c_smallint SMALLINT, c_int INT, c_bigint BIGINT, "
                        + "c_float FLOAT, c_double DOUBLE, c_decimal DECIMAL(12,2), c_boolean BOOLEAN, "
                        + "c_string STRING, c_varchar VARCHAR(20), c_char CHAR(4), "
                        + "c_date DATE, c_timestamp TIMESTAMP, c_binary BINARY, "
                        + "c_array ARRAY<INT>, c_map MAP<STRING, INT>, c_struct STRUCT<x:INT, y:STRING>) STORED AS ORC");
                List<HiveColumn> columns = columns(PREFIX + "types");
                ScenarioAssert.equals(17, columns.size(), "全类型列数量");
                ScenarioAssert.isTrue(find(columns, "c_array").getType().toUpperCase(Locale.ROOT).startsWith("ARRAY"), "ARRAY 类型");
                ScenarioAssert.isTrue(find(columns, "c_map").getType().toUpperCase(Locale.ROOT).startsWith("MAP"), "MAP 类型");
                ScenarioAssert.isTrue(find(columns, "c_struct").getType().toUpperCase(Locale.ROOT).startsWith("STRUCT"), "STRUCT 类型");
                ScenarioAssert.equals(12, find(columns, "c_decimal").getSize(), "DECIMAL 精度");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "column-types-coverage", "literal-insert-and-readback", () -> {
                execute("INSERT INTO " + PREFIX + "types VALUES ("
                        + "1, 2, 3, 4, CAST(1.5 AS FLOAT), 2.5, CAST('12.50' AS DECIMAL(12,2)), true, "
                        + "'a\\'b\\\\c', 'vc', 'ch', DATE '2026-01-02', TIMESTAMP '2026-01-02 03:04:05', unhex('6162'), "
                        + "array(1, 2), map('k', 1), named_struct('x', 1, 'y', 'a'))");
                ScenarioAssert.equals("a'b\\c", text("SELECT c_string FROM " + PREFIX + "types"), "字符串反斜杠转义");
                ScenarioAssert.equals("2026-01-02", text("SELECT c_date FROM " + PREFIX + "types"), "DATE 字面量");
                ScenarioAssert.isTrue(text("SELECT c_timestamp FROM " + PREFIX + "types").startsWith("2026-01-02 03:04:05"),
                        "TIMESTAMP 字面量");
                ScenarioAssert.equals("12.50", text("SELECT c_decimal FROM " + PREFIX + "types"), "DECIMAL 值");
                ScenarioAssert.equals("true", text("SELECT c_boolean FROM " + PREFIX + "types"), "BOOLEAN 值");
                ScenarioAssert.isTrue(text("SELECT c_array FROM " + PREFIX + "types").contains("[1,2]"), "ARRAY JDBC 返回值");
                ScenarioAssert.isTrue(text("SELECT c_map FROM " + PREFIX + "types").contains("\"k\":1"), "MAP JDBC 返回值");
                ScenarioAssert.isTrue(text("SELECT c_struct FROM " + PREFIX + "types").contains("\"x\":1"), "STRUCT JDBC 返回值");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "column-types-coverage", "uniontype-ddl-metadata", () -> {
                execute("CREATE TABLE " + PREFIX + "union_t (u UNIONTYPE<INT, STRING>)");
                HiveTable table = client.selectTable(tableParam(PREFIX + "union_t"));
                assertNotNull("UNIONTYPE 表可创建并读取元数据", table);
                dropTable(PREFIX + "union_t");
            });
            ScenarioAssert.skip(DRIVER_ID, matrix, "column-types-coverage", "uniontype-resultset",
                    "Hive JDBC ResultSet 不识别 UNIONTYPE 列（非空结果会抛 Unrecognized column type），元数据与 DDL 仍可读取");
        });

        scenario(matrix, "partition-and-storage-formats", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "partition-and-storage-formats", "partition-create-readback", () -> {
                execute("CREATE TABLE " + PREFIX + "part (id INT, name STRING) PARTITIONED BY (dt STRING COMMENT 'partition date', hr INT) STORED AS ORC");
                List<HiveColumn> columns = columns(PREFIX + "part");
                ScenarioAssert.equals(4, columns.size(), "分区表列数（含分区列）");
                ScenarioAssert.isTrue(find(columns, "dt").isPartition(), "dt 为分区列");
                ScenarioAssert.isTrue(find(columns, "hr").isPartition(), "hr 为分区列");
                assertFalse(find(columns, "id").isPartition());
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "part"));
                ScenarioAssert.equals("ORC", loaded.getStoredAs(), "分区表存储格式");
                ScenarioAssert.isTrue(columns.stream().anyMatch(HiveColumn::isPartition), "分区标记");
            });
            for (String format : List.of("TEXTFILE", "ORC", "PARQUET", "AVRO", "JSONFILE")) {
                ScenarioAssert.checkThrows(DRIVER_ID, matrix, "partition-and-storage-formats", "storage-" + format.toLowerCase(Locale.ROOT), () -> {
                    String table = PREFIX + "fmt_" + format.toLowerCase(Locale.ROOT);
                    execute("CREATE TABLE " + table + " (id INT) STORED AS " + format);
                    HiveTable loaded = client.selectTable(fullTableParam(table));
                    ScenarioAssert.equals(format, loaded.getStoredAs(), format + " 存储格式");
                });
            }
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "partition-and-storage-formats", "external-table-and-location", () -> {
                execute("CREATE EXTERNAL TABLE " + PREFIX + "ext (id INT) STORED AS PARQUET LOCATION 'file:/opt/hive/data/warehouse/hn_qa_ext'");
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "ext"));
                ScenarioAssert.isTrue(loaded.isExternal(), "外部表标记");
                ScenarioAssert.isTrue(loaded.getLocation() != null && loaded.getLocation().contains("hn_qa_ext"), "外部表位置");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "partition-and-storage-formats", "show-partitions", () -> {
                execute("INSERT INTO " + PREFIX + "part PARTITION (dt='2026-01-01', hr=1) (id, name) VALUES (1, 'p1')");
                ScenarioAssert.isTrue(text("SHOW PARTITIONS " + PREFIX + "part").contains("dt=2026-01-01"), "SHOW PARTITIONS");
            });
        });

        scenario(matrix, "default-values", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "default-values", "create-defaults", () -> {
                execute("CREATE TABLE " + PREFIX + "def (id INT, n INT DEFAULT 7, s STRING DEFAULT 'yy')");
                List<HiveColumn> columns = columns(PREFIX + "def");
                ScenarioAssert.equals("7", find(columns, "n").getDefaultValueString(), "INT 默认值");
                ScenarioAssert.equals("'yy'", find(columns, "s").getDefaultValueString(), "STRING 默认值");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "default-values", "insert-explicit-values", () -> {
                execute("INSERT INTO " + PREFIX + "def VALUES (1, 9, 'z')");
                ScenarioAssert.equals("9", text("SELECT n FROM " + PREFIX + "def WHERE id = 1"), "显式值写入");
            });
        });

        scenario(matrix, "table-alter-columns", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "create", () -> {
                execute("CREATE TABLE " + PREFIX + "alter (id INT, val STRING) STORED AS TEXTFILE");
                ScenarioAssert.equals(2, columns(PREFIX + "alter").size(), "初始列数量");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "add-column", () -> {
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "alter"));
                List<HiveColumn> before = columns(PREFIX + "alter");
                List<HiveColumn> after = copyColumns(before);
                HiveColumn extra = new HiveColumn("extra");
                extra.setType("INT");
                extra.setCreated(true);
                after.add(extra);
                HiveTable alertTable = alertTable(loaded, PREFIX + "alter", null);
                DBTableAlertParam<HiveTable> param = new DBTableAlertParam<>(alertTable);
                param.setDbName(DATABASE);
                param.setColumns(DBColumns.of(after));
                client.alertTable(param);
                ScenarioAssert.equals(3, columns(PREFIX + "alter").size(), "新增列后列数量");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "rename-and-widen-and-comment", () -> {
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "alter"));
                List<HiveColumn> before = columns(PREFIX + "alter");
                List<HiveColumn> after = new ArrayList<>();
                for (HiveColumn source : before) {
                    HiveColumn copy = copy(source);
                    if ("id".equalsIgnoreCase(copy.getName())) {
                        copy.setType("BIGINT");
                        copy.setComment("widen id");
                        copy.setChanged(true);
                    } else if ("val".equalsIgnoreCase(copy.getName())) {
                        copy.setName("label");
                        copy.setChanged(true);
                    }
                    after.add(copy);
                }
                HiveTable alertTable = alertTable(loaded, PREFIX + "alter", null);
                DBTableAlertParam<HiveTable> param = new DBTableAlertParam<>(alertTable);
                param.setDbName(DATABASE);
                param.setColumns(DBColumns.of(after));
                client.alertTable(param);
                List<HiveColumn> read = columns(PREFIX + "alter");
                ScenarioAssert.equals("BIGINT", find(read, "id").getType().toUpperCase(Locale.ROOT), "列类型加宽");
                ScenarioAssert.isTrue(find(read, "label") != null, "列改名");
                ScenarioAssert.isTrue(find(read, "val") == null, "旧列名消失");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "drop-column-via-replace", () -> {
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "alter"));
                List<HiveColumn> kept = copyColumns(columns(PREFIX + "alter"));
                for (HiveColumn column : kept) {
                    if ("extra".equalsIgnoreCase(column.getName())) {
                        column.setDeleted(true);
                    }
                }
                HiveTable alertTable = alertTable(loaded, PREFIX + "alter", null);
                DBTableAlertParam<HiveTable> param = new DBTableAlertParam<>(alertTable);
                param.setDbName(DATABASE);
                param.setColumns(DBColumns.of(kept));
                client.alertTable(param);
                ScenarioAssert.equals(2, columns(PREFIX + "alter").size(), "删列后列数量");
                ScenarioAssert.isTrue(find(columns(PREFIX + "alter"), "extra") == null, "删除的列消失");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "drop-column-orc-rejected", () -> {
                execute("CREATE TABLE " + PREFIX + "alter_orc (id INT, val STRING) STORED AS ORC");
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "alter_orc"));
                List<HiveColumn> after = copyColumns(columns(PREFIX + "alter_orc"));
                for (HiveColumn column : after) {
                    if ("val".equalsIgnoreCase(column.getName())) {
                        column.setDeleted(true);
                    }
                }
                HiveTable alertTable = alertTable(loaded, PREFIX + "alter_orc", null);
                DBTableAlertParam<HiveTable> param = new DBTableAlertParam<>(alertTable);
                param.setDbName(DATABASE);
                param.setColumns(DBColumns.of(after));
                Exception error = assertThrows(Exception.class, () -> client.alertTable(param));
                String message = error.getMessage().toLowerCase(Locale.ROOT);
                assertTrue("应返回 Hive 不支持 ORC 表删列的明确错误: " + error.getMessage(),
                        message.contains("drop columns") || message.contains("serde"));
            });
            ScenarioAssert.skip(DRIVER_ID, matrix, "table-alter-columns", "drop-column-orc",
                    "Hive 的 REPLACE COLUMNS 仅支持原生 SerDe（TEXTFILE 等）；ORC/PARQUET 等列式 SerDe 不允许删列，客户端会收到 Hive 明确错误");
            ScenarioAssert.skip(DRIVER_ID, matrix, "table-alter-columns", "alter-partition-column",
                    "Hive 不允许修改/删除分区列，分区列只能在建表或 ADD PARTITION 阶段定义");
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-alter-columns", "narrow-type-rejected", () -> {
                execute("CREATE TABLE " + PREFIX + "narrow (id BIGINT)");
                Exception error = assertThrows(Exception.class, () -> execute("ALTER TABLE " + PREFIX + "narrow CHANGE COLUMN id id INT"));
                assertTrue(error.getMessage().toLowerCase(Locale.ROOT).contains("incompatible")
                        || error.getMessage().toLowerCase(Locale.ROOT).contains("int"));
            });
        });

        scenario(matrix, "table-truncate-clone-showcreate-drop", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "insert", () -> {
                execute("DROP TABLE IF EXISTS " + PREFIX + "body");
                execute("CREATE TABLE " + PREFIX + "body (id INT, name STRING) STORED AS ORC");
                execute("INSERT INTO " + PREFIX + "body VALUES (1, 'a')");
                execute("INSERT INTO " + PREFIX + "body VALUES (2, 'b')");
                ScenarioAssert.equals(2L, count(PREFIX + "body"), "插入后行数");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "truncate", () -> {
                HiveTable table = client.selectTable(tableParam(PREFIX + "body"));
                client.truncateTable(table);
                ScenarioAssert.equals(0L, count(PREFIX + "body"), "截断后行数");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "clear-rejected", () -> {
                HiveTable table = client.selectTable(tableParam(PREFIX + "body"));
                Exception error = assertThrows(Exception.class, () -> client.clearTable(table));
                assertTrue(error.getMessage().toLowerCase(Locale.ROOT).contains("truncate"));
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "clone", () -> {
                execute("INSERT INTO " + PREFIX + "body VALUES (3, 'c')");
                client.cloneTable(new DBCloneParam(DATABASE, null, PREFIX + "body", PREFIX + "clone", true));
                HiveTable clone = client.selectTable(tableParam(PREFIX + "clone"));
                assertNotNull("克隆表应存在", clone);
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "rename", () -> {
                client.renameTable(new DBRenameParam(DATABASE, null, PREFIX + "clone", PREFIX + "renamed"));
                assertNotNull(client.selectTable(tableParam(PREFIX + "renamed")));
                assertTrue(client.selectTable(tableParam(PREFIX + "clone")) == null);
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "show-create", () -> {
                HiveTable loaded = client.selectTable(fullTableParam(PREFIX + "body"));
                String ddl = client.showCreateTable(loaded);
                ScenarioAssert.isTrue(ddl != null && ddl.toUpperCase(Locale.ROOT).contains("CREATE"), "SHOW CREATE TABLE 有建表语句");
                ScenarioAssert.isTrue(ddl.toUpperCase(Locale.ROOT).contains("ORC"), "SHOW CREATE TABLE 含存储格式");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "table-truncate-clone-showcreate-drop", "drop", () -> {
                HiveTable table = client.selectTable(tableParam(PREFIX + "renamed"));
                client.dropTable(table);
                assertTrue(client.selectTable(tableParam(PREFIX + "renamed")) == null);
            });
        });

        scenario(matrix, "view-lifecycle", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "view-lifecycle", "create", () -> {
                execute("DROP VIEW IF EXISTS " + PREFIX + "view");
                execute("CREATE VIEW " + PREFIX + "view AS SELECT id, name FROM " + PREFIX + "body WHERE id > 0");
                HiveView view = client.selectView(new DBViewSelectParam(DATABASE, null, PREFIX + "view"));
                assertNotNull("视图应存在", view);
                assertTrue("Hive 简单单表投影视图可追加记录", view.isUpdatable());
                ScenarioAssert.isTrue(view.getDefinition() != null && view.getDefinition().contains(PREFIX + "body"), "视图原始定义");
                ScenarioAssert.equals(2, client.viewColumns(new DBColumnSelectParam(DATABASE, null, PREFIX + "view")).size(), "视图列数");
                ScenarioAssert.isTrue(client.showCreateView(view).toUpperCase(Locale.ROOT).contains("CREATE VIEW"), "SHOW CREATE VIEW");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "view-lifecycle", "alert", () -> {
                HiveView view = client.selectView(new DBViewSelectParam(DATABASE, null, PREFIX + "view"));
                view.setDefinition("SELECT id, name FROM " + PREFIX + "body WHERE id > 1");
                client.alertView(new DBViewAlertParam<>(view));
                HiveView alerted = client.selectView(new DBViewSelectParam(DATABASE, null, PREFIX + "view"));
                ScenarioAssert.isTrue(alerted.getDefinition().contains("id > 1"), "视图定义更新");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "view-lifecycle", "clone-rename-drop", () -> {
                client.cloneView(new DBCloneParam(DATABASE, null, PREFIX + "view", PREFIX + "view_clone", false));
                assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, PREFIX + "view_clone")));
                client.renameView(new DBRenameParam(DATABASE, null, PREFIX + "view_clone", PREFIX + "view_renamed"));
                assertNotNull(client.selectView(new DBViewSelectParam(DATABASE, null, PREFIX + "view_renamed")));
                HiveView renamed = client.selectView(new DBViewSelectParam(DATABASE, null, PREFIX + "view_renamed"));
                client.dropView(renamed);
                assertTrue(client.selectView(new DBViewSelectParam(DATABASE, null, PREFIX + "view_renamed")) == null);
            });
        });

        scenario(matrix, "database-lifecycle", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "database-lifecycle", "create-readback-drop", () -> {
                execute("DROP DATABASE IF EXISTS " + PREFIX + "db CASCADE");
                HiveDatabase database = (HiveDatabase) client.newDatabase();
                database.setName(PREFIX + "db");
                database.setComment("qa database");
                client.createDatabase(database);
                HiveDatabase loaded = client.database(PREFIX + "db");
                assertNotNull(loaded);
                ScenarioAssert.equals("qa database", loaded.getComment(), "数据库注释");
                ScenarioAssert.isTrue(loaded.getLocation() != null && !loaded.getLocation().isBlank(), "数据库位置");
                client.dropDatabase(PREFIX + "db");
                assertFalse(client.existDatabase(PREFIX + "db"));
            });
            ScenarioAssert.skip(DRIVER_ID, matrix, "database-lifecycle", "alter-database",
                    "Hive 不支持修改数据库属性，alterDatabase 显式抛出异常，界面编辑仅展示信息");
        });

        scenario(matrix, "records-append-only", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "records-append-only", "insert-and-select", () -> {
                execute("DROP TABLE IF EXISTS " + PREFIX + "rec");
                execute("CREATE TABLE " + PREFIX + "rec (id INT, name STRING) STORED AS ORC");
                execute("INSERT INTO " + PREFIX + "rec VALUES (1, 'one')");
                execute("INSERT INTO " + PREFIX + "rec VALUES (2, 'two')");
                DBRecordSelectParam<HiveColumn, HiveRecordPrimaryKey> param =
                        new cn.oyzh.fx.db.param.DBRecordSelectParam<>(DATABASE, null, PREFIX + "rec");
                List<HiveRecord> records = client.selectRecords(param);
                ScenarioAssert.equals(2, records.size(), "记录数量");
                ScenarioAssert.equals(2L, client.selectRecordCount(param), "记录计数");
            });
            ScenarioAssert.skip(DRIVER_ID, matrix, "records-append-only", "update-delete",
                    "Hive 默认非 ACID 表不支持行级 UPDATE/DELETE，updateRecord/deleteRecord 抛出异常，记录页已有行只读");
        });

        scenario(matrix, "query-and-metadata", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-and-metadata", "select-query-result", () -> {
                DBQueryResults<?> results = client.executeSql(DATABASE, null,
                        "SELECT id, name FROM " + PREFIX + "rec ORDER BY id");
                assertTrue(results.getErrMsg(), results.isSuccess());
                DBQueryResult result = results.getResults().getFirst();
                ScenarioAssert.equals(2, result.getRecords().size(), "查询结果行数");
                ScenarioAssert.equals("two", result.getRecords().getLast().getValue("name"), "查询结果内容");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-and-metadata", "explain", () -> {
                DBQueryResults<?> results = client.explainSql(DATABASE, null, "SELECT * FROM " + PREFIX + "rec");
                ScenarioAssert.isTrue(results.isSuccess(), "EXPLAIN 执行成功");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-and-metadata", "invalid-sql-reports-failure", () -> {
                DBQueryResults<?> results = client.executeSql(DATABASE, null, "SELECT * FROM " + PREFIX + "not_exists_table");
                assertFalse("无效 SQL 应返回失败", results.isSuccess());
                ScenarioAssert.isTrue(results.getErrMsg() != null && !results.getErrMsg().isBlank(), "失败应带错误信息");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-and-metadata", "version-and-databases", () -> {
                ScenarioAssert.isTrue(client.selectVersion().startsWith("4.0.1"), "Hive 版本");
                ScenarioAssert.isTrue(client.databaseNames().contains("default"), "默认数据库");
            });
        });

        scenario(matrix, "unsupported-capabilities", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "unsupported-capabilities", "empty-object-lists", () -> {
                ScenarioAssert.isTrue(client.selectIndexes(null).isEmpty(), "无索引对象");
                ScenarioAssert.isTrue(client.selectForeignKeys(null).isEmpty(), "无外键");
                ScenarioAssert.isTrue(client.selectTriggers(null).isEmpty(), "无触发器");
                ScenarioAssert.isTrue(client.selectFunctions(null).isEmpty(), "无函数元数据");
                ScenarioAssert.isTrue(client.selectProcedures(null).isEmpty(), "无过程");
                ScenarioAssert.isTrue(client.selectSequences(null).isEmpty(), "无序列");
            });
            ScenarioAssert.skip(DRIVER_ID, matrix, "unsupported-capabilities", "indexes-foreign-keys-triggers-routines-sequences",
                    "Hive 不提供传统索引/外键/触发器/存储过程/序列对象，专用客户端返回空列表且表设计页隐藏对应入口");
            ScenarioAssert.skip(DRIVER_ID, matrix, "unsupported-capabilities", "auto-increment-generated-columns",
                    "Hive 不支持自增列/GENERATED 列，列扩展面板隐藏该选项");
            ScenarioAssert.skip(DRIVER_ID, matrix, "unsupported-capabilities", "primary-key-enforcement",
                    "Hive 可声明 DISABLE NOVALIDATE 约束但默认不强制、不用于行定位，专用客户端不提供主键编辑");
        });

        String report = matrix.render();
        System.out.println(report);
        assertFalse("存在失败的测试单元格: " + matrix.failureSummary(), matrix.hasFailure());
        assertTrue("矩阵单元格数量不足: " + matrix.cellCount(), matrix.cellCount() >= 30);
    }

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

    private static void execute(String sql) {
        client.executeSqlSimple(DATABASE, null, sql);
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(DATABASE, null);
        param.setTableName(name);
        return param;
    }

    private static DBTableSelectParam fullTableParam(String name) {
        DBTableSelectParam param = tableParam(name);
        param.setFull(true);
        return param;
    }

    private static List<HiveColumn> columns(String table) {
        return client.selectColumns(new DBColumnSelectParam(DATABASE, null, table));
    }

    private static HiveColumn find(List<HiveColumn> columns, String name) {
        return columns.stream().filter(c -> name.equalsIgnoreCase(c.getName())).findFirst().orElse(null);
    }

    private static HiveColumn copy(HiveColumn source) {
        HiveColumn copy = new HiveColumn(source.getName());
        copy.copy(source);
        copy.initStatus();
        copy.setPosition(source.getPosition());
        return copy;
    }

    private static List<HiveColumn> copyColumns(List<HiveColumn> columns) {
        List<HiveColumn> result = new ArrayList<>();
        for (HiveColumn column : columns) {
            result.add(copy(column));
        }
        return result;
    }

    private static HiveTable alertTable(HiveTable loaded, String name, String comment) {
        HiveTable table = new HiveTable(name);
        table.setDbName(DATABASE);
        table.originalData().putAll(loaded.originalData());
        table.currentData().putAll(loaded.currentData());
        table.setName(name);
        table.setOriginalName(name);
        if (comment != null) {
            table.setComment(comment);
        }
        return table;
    }

    private static String text(String sql) {
        DBQueryResults<?> results = client.executeSql(DATABASE, null, sql);
        assertTrue("sql failed: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertFalse(result.getRecords() == null || result.getRecords().isEmpty());
        Object value = result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
        return value == null ? null : String.valueOf(value);
    }

    private static long count(String table) {
        return Long.parseLong(text("SELECT COUNT(*) FROM " + table));
    }

    private static void dropTable(String table) {
        execute("DROP TABLE IF EXISTS " + table);
    }

    private static void cleanup() {
        if (client == null || !client.isConnected()) {
            return;
        }
        try {
            for (HiveView view : client.<HiveView>selectViews(new DBViewSelectParam(DATABASE, null, null))) {
                if (view.getName() != null && view.getName().startsWith(PREFIX)) {
                    try {
                        client.dropViewIfExists(view);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        try {
            for (HiveTable table : client.<HiveTable>selectTables(new DBTableSelectParam(DATABASE, null))) {
                if (table.getName() != null && table.getName().startsWith(PREFIX)) {
                    try {
                        client.dropTable(table);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        try {
            client.dropDatabase(PREFIX + "db");
        } catch (Exception ignored) {
        }
    }
}
