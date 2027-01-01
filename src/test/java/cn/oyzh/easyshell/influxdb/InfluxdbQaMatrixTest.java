package cn.oyzh.easyshell.influxdb;

import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecordPrimaryKey;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbExecuteResult;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryResult;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * InfluxDB QA 能力矩阵测试。
 * <p>
 * 使用真实 InfluxDB 1.8 服务逐格验证：数据库管理、行协议写入与转义、元数据、InfluxQL 查询/聚合/
 * SELECT INTO、多语句与错误、记录增删改、同点幂等写入、重命名/克隆/清空/删除、不支持 DDL 与不支持客户端能力。
 * 数据库明确不支持的能力记显式 SKIP 并写明原因，失败记 FAIL。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbQaMatrixTest {

    private static final String DRIVER_ID = "influxdb";
    private static final String PREFIX = "infl_qa_";
    private static final String HOST = property("influxdb.host", "INFLUXDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("influxdb.port", "INFLUXDB_PORT", "18086"));
    private static final String USER = property("influxdb.user", "INFLUXDB_USER", "admin");
    private static final String PASSWORD = property("influxdb.password", "INFLUXDB_PASSWORD", "");
    private static final String DATABASE = property("influxdb.qa.database", "INFLUXDB_QA_DATABASE", "infl_qa_db");
    private static final String DATABASE2 = "infl_qa_db2";
    private static final String TABLE = PREFIX + "cpu";

    private static ShellInfluxdbClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("InfluxDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellInfluxdbColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.INFLUXDB);
        connect.setName("influxdb-qa-matrix");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellInfluxdbClient(connect);
        client.start(5000);
        assertTrue("InfluxDB client not connected", client.isConnected());
        resetDatabase();
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            try {
                cleanup();
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    @Before
    public void resetFixture() throws Exception {
        resetDatabase();
    }

    private static void resetDatabase() throws Exception {
        for (String db : List.of(DATABASE2, DATABASE)) {
            if (client.existDatabase(db)) {
                client.dropDatabase(db);
            }
        }
        client.createDatabase(new InfluxdbDatabase(DATABASE));
        client.insertBatch(DATABASE, null, List.of(
                TABLE + ",host=srv1,region=cn usage=10.5,idle=89.5,cores=4i,alive=true,note=\"alpha\" 1700000001000000000",
                TABLE + ",host=srv2,region=cn usage=20.5,idle=79.5,cores=8i,alive=false,note=\"beta\" 1700000002000000000",
                TABLE + ",host=srv1,region=us usage=30.5,idle=69.5,cores=16i,alive=true,note=\"gamma\" 1700000003000000000"), false);
    }

    private static void cleanup() throws Exception {
        for (String db : List.of(DATABASE2, DATABASE)) {
            if (client.existDatabase(db)) {
                client.dropDatabase(db);
            }
        }
    }

    @Test
    public void runInfluxdbCapabilityMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();

        scenario(matrix, "database-lifecycle", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "database-lifecycle", "create-list-exist-drop", () -> {
                List<String> names = new ArrayList<>();
                for (InfluxdbDatabase database : client.<InfluxdbDatabase>selectDatabases()) {
                    names.add(database.getName());
                }
                ScenarioAssert.isTrue(names.contains(DATABASE), "数据库列表应包含测试库");
                ScenarioAssert.isTrue(!names.contains("_internal"), "数据库列表应过滤系统库 _internal");
                ScenarioAssert.isTrue(client.existDatabase(DATABASE), "测试库应存在");
                client.createDatabase(new InfluxdbDatabase(DATABASE2));
                ScenarioAssert.isTrue(client.existDatabase(DATABASE2), "新数据库应创建成功");
                ScenarioAssert.isTrue(!client.alterDatabase(new InfluxdbDatabase(DATABASE2)), "InfluxDB 不支持修改数据库选项");
                ScenarioAssert.equals(Boolean.TRUE, client.dropDatabase(DATABASE2), "删除存在数据库应返回 true");
                ScenarioAssert.equals(Boolean.FALSE, client.dropDatabase("no_such_qa_db"), "删除不存在数据库应返回 false");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "database-lifecycle", "duplicate-create-rejected", () -> {
                assertThrows(Exception.class, () -> client.createDatabase(new InfluxdbDatabase(DATABASE)));
            });
        });

        scenario(matrix, "line-protocol-write", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "line-protocol-write", "insert-batch-and-types", () -> {
                String table = PREFIX + "types";
                String lines = table + ",host=srv1,region=cn f_float=1.5,f_int=7i,f_bool=true,f_str=\"ok\" 1700000100000000000\n"
                        + table + ",host=srv2,region=us f_float=2.5,f_int=9i,f_bool=false,f_str=\"no\" 1700000101000000000";
                int count = client.insertBatch(DATABASE, null, List.of(lines), false);
                ScenarioAssert.equals(2, count, "多行行协议写入计数");
                List<InfluxdbColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, table));
                for (String expected : List.of("time", "host", "region", "f_float", "f_int", "f_bool", "f_str")) {
                    ScenarioAssert.isTrue(columns.stream().anyMatch(c -> expected.equals(c.getName())),
                            "应读取到列 " + expected + "，实际=" + columns.stream().map(DBColumn::getName).toList());
                }
                ScenarioAssert.equals("FLOAT", ScenarioAssert.findColumn(columns, "f_float").getType(), "浮点字段类型");
                ScenarioAssert.equals("INTEGER", ScenarioAssert.findColumn(columns, "f_int").getType(), "整数字段类型");
                ScenarioAssert.equals("BOOLEAN", ScenarioAssert.findColumn(columns, "f_bool").getType(), "布尔字段类型");
                ScenarioAssert.equals("STRING", ScenarioAssert.findColumn(columns, "f_str").getType(), "字符串字段类型");
                ScenarioAssert.equals("TAG", ScenarioAssert.findColumn(columns, "host").getType(), "标签列类型");
                ScenarioAssert.equals("TIMESTAMP", ScenarioAssert.findColumn(columns, "time").getType(), "时间主键类型");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "line-protocol-write", "invalid-line-rejected", () -> {
                assertThrows(Exception.class, () -> client.insertBatch(DATABASE, null,
                        List.of(PREFIX + "bad,host=a usage=unterminated"), false));
            });
        });

        scenario(matrix, "line-protocol-escaping", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "line-protocol-escaping", "escape-special-characters", () -> {
                String table = PREFIX + "sp ace,comma";
                List<InfluxdbColumn> columns = new ArrayList<>();
                InfluxdbColumn host = new InfluxdbColumn("host", "TAG", true, false);
                InfluxdbColumn region = new InfluxdbColumn("region", "TAG", true, false);
                InfluxdbColumn msg = new InfluxdbColumn("msg", "STRING", false, false);
                InfluxdbColumn usage = new InfluxdbColumn("usage", "FLOAT", false, false);
                columns.add(host);
                columns.add(region);
                columns.add(msg);
                columns.add(usage);
                Map<String, Object> values = new LinkedHashMap<>();
                values.put("host", "web 01,x");
                values.put("region", "us=west");
                values.put("msg", "hello \"world\"");
                values.put("usage", 1.5);
                String line = ShellInfluxdbHelper.lineProtocol(table, columns, values, 1700000200000000000L);
                client.insertBatch(DATABASE, null, List.of(line), false);
                DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                        "SELECT * FROM \"" + table + "\"");
                assertTrue(results.getErrMsg(), results.isSuccess());
                ShellInfluxdbQueryResult result = (ShellInfluxdbQueryResult) results.getResults().getFirst();
                ScenarioAssert.equals(1, result.getRecordList().size(), "含特殊字符 measurement 应可查询");
                InfluxdbRecord record = result.getRecordList().getFirst();
                ScenarioAssert.equals("web 01,x", String.valueOf(record.getValue("host")), "带空格逗号的标签值应往返一致");
                ScenarioAssert.equals("us=west", String.valueOf(record.getValue("region")), "带等号的标签值应往返一致");
                ScenarioAssert.equals("hello \"world\"", String.valueOf(record.getValue("msg")), "带双引号的字符串字段应往返一致");
                ScenarioAssert.equals(1.5, ((Number) record.getValue("usage")).doubleValue(), "数值字段应往返一致");
                List<InfluxdbColumn> readColumns = client.selectColumns(
                        new DBColumnSelectParam(DATABASE, null, table));
                ScenarioAssert.equals(5, readColumns.size(), "特殊字符 measurement 元数据列数（time + 2 tag + 2 field）");
            });
        });

        scenario(matrix, "query-select", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-select", "filter-order-limit-offset", () -> {
                DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                        "SELECT * FROM \"" + TABLE + "\" WHERE \"region\" = 'cn' ORDER BY time DESC LIMIT 1 OFFSET 1");
                assertTrue(results.getErrMsg(), results.isSuccess());
                ShellInfluxdbQueryResult result = (ShellInfluxdbQueryResult) results.getResults().getFirst();
                ScenarioAssert.equals(1, result.getRecordList().size(), "LIMIT/OFFSET 结果行数");
                ScenarioAssert.equals("srv1", String.valueOf(result.getRecordList().getFirst().getValue("host")), "倒序分页第一条应为 srv1");
                ScenarioAssert.isTrue(result.isUpdatable(), "完整字段单表查询应标记可更新");
                ScenarioAssert.equals(TABLE, result.getUpdatableTable(), "可更新表名");
                ScenarioAssert.isTrue(result.isFullColumn(), "SELECT * 应标记完整字段");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-select", "tag-field-value-filter", () -> {
                ShellInfluxdbExecuteResult result = client.executeSingleSql(DATABASE, null,
                        "SELECT \"usage\" FROM \"" + TABLE + "\" WHERE \"host\" = 'srv1' AND \"usage\" > 20 AND \"alive\" = true");
                assertTrue(result.isSuccess());
                ScenarioAssert.equals(1, result.getRecordList().size(), "标签+字段+布尔条件过滤行数");
                ScenarioAssert.equals(30.5, ((Number) result.getRecordList().getFirst().getValue("usage")).doubleValue(), "过滤结果值");
                ScenarioAssert.isTrue(!result.isUpdatable(), "只选字段不完整结果不可更新");
            });
        });

        scenario(matrix, "query-aggregate", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-aggregate", "count-group-by", () -> {
                ShellInfluxdbExecuteResult count = client.executeSingleSql(DATABASE, null,
                        "SELECT COUNT(\"usage\") FROM \"" + TABLE + "\" WHERE time >= '2023-11-14T22:13:20Z' AND time <= '2023-11-15T22:13:25Z'");
                assertTrue(count.isSuccess());
                DBColumn countColumn = count.getColumnList().stream()
                        .filter(c -> !"time".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
                ScenarioAssert.equals(3L, ((Number) count.getRecordList().getFirst().getValue(countColumn.getName())).longValue(), "聚合计数");
                ShellInfluxdbExecuteResult group = client.executeSingleSql(DATABASE, null,
                        "SELECT COUNT(\"usage\") FROM \"" + TABLE + "\" GROUP BY \"host\"");
                assertTrue(group.isSuccess());
                ScenarioAssert.equals(2, group.getRecordList().size(), "按 host 分组应返回两组");
                ScenarioAssert.isTrue(!group.isUpdatable(), "聚合结果不可更新");
            });
        });

        scenario(matrix, "query-select-into", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "query-select-into", "copy-via-select-into", () -> {
                String target = PREFIX + "copy";
                client.executeSqlSimple(DATABASE, null,
                        "SELECT * INTO \"" + target + "\" FROM \"" + TABLE + "\" WHERE \"host\" = 'srv1' GROUP BY *");
                ScenarioAssert.isTrue(client.measurementExists(DATABASE, target), "SELECT INTO 应创建目标 measurement");
                List<InfluxdbColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, target));
                ScenarioAssert.equals(8, columns.size(), "SELECT INTO 目标列数量");
                assertEquals(2, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, target)));
            });
        });

        scenario(matrix, "explain-multi-and-errors", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "explain-multi-and-errors", "explain", () -> {
                DBQueryResults<ShellInfluxdbExecuteResult> explain = client.explainSql(DATABASE, null,
                        "SELECT * FROM \"" + TABLE + "\"");
                assertTrue(explain.getErrMsg(), explain.isSuccess());
                ScenarioAssert.equals(1, explain.getResults().size(), "EXPLAIN 结果数");
                ScenarioAssert.isTrue(explain.getResults().getFirst().getRecordList().size() >= 1, "EXPLAIN 应有查询计划行");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "explain-multi-and-errors", "multi-statements", () -> {
                DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null,
                        "SELECT * FROM \"" + TABLE + "\" ORDER BY time ASC LIMIT 1; SHOW MEASUREMENTS; "
                                + "SELECT COUNT(*) FROM \"" + TABLE + "\"");
                assertTrue(results.getErrMsg(), results.isSuccess());
                ScenarioAssert.equals(3, results.getResults().size(), "多语句应返回 3 个结果");
                ScenarioAssert.equals(1, results.getResults().get(0).getRecords().size(), "第一条语句行数");
                ScenarioAssert.isTrue(results.getResults().get(1).getRecords().size() >= 1, "SHOW MEASUREMENTS 应有行");
                DBQueryResult countResult = results.getResults().get(2);
                DBColumn countColumn = countResult.getColumns().stream()
                        .filter(c -> !"time".equalsIgnoreCase(c.getName())).findFirst().orElseThrow();
                ScenarioAssert.equals(3L, ((Number) countResult.getRecords().getFirst()
                        .getValue(countColumn.getName())).longValue(), "第三条计数");
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "explain-multi-and-errors", "invalid-influxql", () -> {
                DBQueryResults<?> bad = client.executeSql(DATABASE, null, "SELECT FROM");
                ScenarioAssert.isTrue(!bad.isSuccess(), "非法 InfluxQL 应标记失败");
                ScenarioAssert.isTrue(bad.getErrMsg() != null && !bad.getErrMsg().isBlank(), "非法 InfluxQL 应返回错误信息");
                assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null, "SELECT FROM"));
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "explain-multi-and-errors", "empty-measurement-select", () -> {
                DBQueryResults<?> empty = client.executeSql(DATABASE, null, "SELECT * FROM \"" + PREFIX + "missing\"");
                ScenarioAssert.isTrue(empty.isSuccess(), "查询不存在 measurement 应返回空结果而非错误");
                ScenarioAssert.isTrue(empty.getResults().getFirst().getRecords().isEmpty(), "不存在 measurement 应无行");
            });
        });

        scenario(matrix, "record-crud", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "record-crud", "insert-select-update-delete", () -> {
                DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                        new DBRecordSelectParam<>(DATABASE, null, TABLE);
                param.setColumns(client.selectColumns(new DBColumnSelectParam(DATABASE, null, TABLE)));
                ScenarioAssert.equals(3L, client.selectRecordCount(param), "初始记录数");
                ScenarioAssert.equals(3, client.selectRecords(param).size(), "分页读取记录数");

                // 新增记录
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("host", "srv3");
                row.put("region", "eu");
                row.put("usage", 40.5);
                row.put("idle", 59.5);
                row.put("cores", 32L);
                row.put("alive", true);
                row.put("note", "delta");
                DBRecordInsertParam<InfluxdbRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, null);
                insert.setTableName(TABLE);
                insert.setRecord(recordData(param.getColumns(), row, 1700000004000000000L));
                ScenarioAssert.equals(1, client.insertRecord(insert), "新增记录影响行数");
                ScenarioAssert.equals(4L, client.selectRecordCount(param), "新增后记录数");

                // 按时间主键读取单条
                DBRecordSelectParam<DBColumn, InfluxdbRecordPrimaryKey> single = new DBRecordSelectParam<>(DATABASE, null, TABLE);
                InfluxdbRecordPrimaryKey key = new InfluxdbRecordPrimaryKey();
                InfluxdbColumn timeColumn = param.getColumns().stream()
                        .filter(c -> "time".equals(c.getName())).findFirst().orElseThrow();
                Timestamp keyTime = Timestamp.from(Instant.ofEpochSecond(1700000004L));
                key.setColumn(timeColumn);
                key.setColumnName("time");
                key.setData(keyTime);
                key.setOriginalData(keyTime);
                single.setPrimaryKey(key);
                single.setColumns(new ArrayList<>(param.getColumns()));
                ScenarioAssert.isTrue(client.selectRecord(single) != null, "按 time 主键应读取到单条记录");

                // 更新字段与标签
                InfluxdbRecord target = client.selectRecords(param).stream()
                        .filter(r -> "srv3".equals(String.valueOf(r.getValue("host")))).findFirst().orElseThrow();
                DBRecordUpdateParam<InfluxdbRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, null);
                update.setTableName(TABLE);
                update.setRecord(target.getOriginalRecordData());
                DBRecordData changed = new DBRecordData();
                changed.put(param.getColumns().stream().filter(c -> "usage".equals(c.getName())).findFirst().orElseThrow(), 44.5);
                changed.put(param.getColumns().stream().filter(c -> "region".equals(c.getName())).findFirst().orElseThrow(), "jp");
                update.setUpdateRecord(changed);
                ScenarioAssert.equals(1, client.updateRecord(update), "更新记录影响行数");
                ScenarioAssert.equals(4L, client.selectRecordCount(param), "更新标签后记录数不变");
                InfluxdbRecord updated = client.selectRecords(param).stream()
                        .filter(r -> "srv3".equals(String.valueOf(r.getValue("host")))).findFirst().orElseThrow();
                ScenarioAssert.equals(44.5, ((Number) updated.getValue("usage")).doubleValue(), "更新后的字段值");
                ScenarioAssert.equals("jp", String.valueOf(updated.getValue("region")), "更新后的标签值");
                ScenarioAssert.equals(32L, ((Number) updated.getValue("cores")).longValue(), "未更新字段应保留");

                // 删除记录
                DBRecordDeleteParam<InfluxdbRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, null);
                delete.setTableName(TABLE);
                delete.setRecord(updated.getOriginalRecordData());
                ScenarioAssert.equals(1, client.deleteRecord(delete), "删除记录影响行数");
                ScenarioAssert.equals(3L, client.selectRecordCount(param), "删除后记录数");
            });
        });

        scenario(matrix, "point-idempotency", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "point-idempotency", "same-series-time-upsert", () -> {
                String table = PREFIX + "upsert";
                client.insertBatch(DATABASE, null, List.of(
                        table + ",host=a x=1.0,y=2.0 1700000300000000000"), false);
                client.insertBatch(DATABASE, null, List.of(
                        table + ",host=a x=9.0,z=3.0 1700000300000000000"), false);
                DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                        new DBRecordSelectParam<>(DATABASE, null, table);
                ScenarioAssert.equals(1L, client.selectRecordCount(param), "相同 series+time 应只保留一个点");
                DBQueryResult result = client.executeSingleSql(DATABASE, null, "SELECT * FROM \"" + table + "\"");
                InfluxdbRecord record = (InfluxdbRecord) result.getRecords().getFirst();
                ScenarioAssert.equals(9.0, ((Number) record.getValue("x")).doubleValue(), "同点写入应覆盖同名字段");
                ScenarioAssert.equals(2.0, ((Number) record.getValue("y")).doubleValue(), "同点写入应保留未覆盖字段");
                ScenarioAssert.equals(3.0, ((Number) record.getValue("z")).doubleValue(), "同点写入应合并新字段");
            });
        });

        scenario(matrix, "measurement-rename-clone-clear-drop", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "measurement-rename-clone-clear-drop", "rename-clone-clear-truncate-drop", () -> {
                String source = PREFIX + "life";
                String renamed = PREFIX + "life_renamed";
                String clone = PREFIX + "life_clone";
                client.insertBatch(DATABASE, null, List.of(
                        source + ",host=a usage=1.0 1700000400000000000",
                        source + ",host=b usage=2.0 1700000401000000000"), false);
                client.renameTable(new DBRenameParam(DATABASE, null, source, renamed));
                ScenarioAssert.isTrue(client.measurementExists(DATABASE, renamed), "重命名后新名称应存在");
                ScenarioAssert.isTrue(!client.measurementExists(DATABASE, source), "重命名后旧名称应消失");
                ScenarioAssert.equals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, renamed)), "重命名后数据保留");
                client.renameTable(new DBRenameParam(DATABASE, null, renamed, source));
                client.cloneTable(new DBCloneParam(DATABASE, null, source, clone, true));
                ScenarioAssert.isTrue(client.measurementExists(DATABASE, clone), "带数据克隆应创建新 measurement");
                ScenarioAssert.equals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, clone)), "带数据克隆数据行数");
                assertThrows(Exception.class, () -> client.cloneTable(new DBCloneParam(DATABASE, null, source,
                        PREFIX + "life_structure", false)));
                ScenarioAssert.isTrue(!client.measurementExists(DATABASE, PREFIX + "life_structure"),
                        "不支持无数据克隆，不应创建目标 measurement");
                client.clearTable(client.table(DATABASE, null, clone));
                ScenarioAssert.equals(0L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, clone)), "清空后数据行数");
                client.truncateTable(client.table(DATABASE, null, clone));
                ScenarioAssert.equals(0L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, clone)), "截断后数据行数");
                ScenarioAssert.equals(2L, client.selectRecordCount(new DBRecordSelectParam<>(DATABASE, null, source)), "清空/截断不应影响源 measurement");
                client.dropTable(client.table(DATABASE, null, clone));
                ScenarioAssert.isTrue(!client.measurementExists(DATABASE, clone), "删除后 measurement 应消失");
                ScenarioAssert.isTrue(client.showCreateTable(client.table(DATABASE, null, source)) == null, "InfluxDB 不提供建表 DDL");
            });
        });

        scenario(matrix, "unsupported-ddl", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "unsupported-ddl", "standard-sql-insert-update-rejected", () -> {
                assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null,
                        "INSERT INTO \"" + TABLE + "\" VALUES (1)"));
                assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null,
                        "UPDATE \"" + TABLE + "\" SET usage = 1"));
                assertTrue("InfluxQL 不应支持标准 SQL INSERT/UPDATE", true);
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "unsupported-ddl", "table-design-ddl-rejected", () -> {
                assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null,
                        "CREATE TABLE \"" + PREFIX + "std\" (id INT)"));
                assertThrows(Exception.class, () -> client.executeSqlSimple(DATABASE, null,
                        "ALTER TABLE \"" + TABLE + "\" ADD COLUMN x FLOAT"));
                assertThrows(Exception.class, () -> client.createTable(new DBTableCreateParam<>(new InfluxdbTable("x"))));
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "unsupported-ddl", "view-index-trigger-sequence-rejected", () -> {
                for (String sql : List.of(
                        "CREATE VIEW \"" + PREFIX + "v\" AS SELECT * FROM \"" + TABLE + "\"",
                        "CREATE INDEX ix ON \"" + TABLE + "\" (\"host\")",
                        "CREATE TRIGGER tr AFTER INSERT ON \"" + TABLE + "\"",
                        "CREATE SEQUENCE seq",
                        "CREATE FUNCTION fn() RETURNS INT",
                        "CREATE PROCEDURE pr()")) {
                    assertThrows("应拒绝: " + sql, Exception.class, () -> client.executeSqlSimple(DATABASE, null, sql));
                }
            });
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "unsupported-ddl", "row-level-delete-and-drop-measurement", () -> {
                DBRecordSelectParam<InfluxdbColumn, InfluxdbRecordPrimaryKey> param =
                        new DBRecordSelectParam<>(DATABASE, null, TABLE);
                client.executeSqlSimple(DATABASE, null,
                        "DELETE FROM \"" + TABLE + "\" WHERE \"host\" = 'srv2' AND time = 1700000002000000000");
                ScenarioAssert.equals(2L, client.selectRecordCount(param), "DELETE FROM 按时间+标签删除应生效");
            });
        });

        scenario(matrix, "capability-unsupported", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "capability-unsupported", "client-unsupported-api", () -> {
                ScenarioAssert.isTrue(client.selectViews(null) == null || client.selectViews(null).isEmpty(), "InfluxDB 无视图");
                ScenarioAssert.isTrue(client.selectIndexes(null) == null || client.selectIndexes(null).isEmpty(), "InfluxDB 无二级索引");
                ScenarioAssert.isTrue(client.selectTriggers(null) == null || client.selectTriggers(null).isEmpty(), "InfluxDB 无触发器");
                ScenarioAssert.isTrue(client.selectFunctions(null) == null || client.selectFunctions(null).isEmpty(), "InfluxDB 无函数");
                ScenarioAssert.isTrue(client.selectProcedures(null) == null || client.selectProcedures(null).isEmpty(), "InfluxDB 无存储过程");
                ScenarioAssert.isTrue(client.selectSequences(null) == null || client.selectSequences(null).isEmpty(), "InfluxDB 无序列");
                ScenarioAssert.isTrue(client.selectEvents(null) == null || client.selectEvents(null).isEmpty(), "InfluxDB 无事件");
                for (DBFeature feature : DBFeature.values()) {
                    if (client.isSupportFeature(feature)) {
                        throw new AssertionError("InfluxDB 不应声明支持特性: " + feature);
                    }
                }
                ScenarioAssert.isTrue(client.selectPrimaryKeys(client.table(DATABASE, null, TABLE)).equals(List.of("time")),
                        "measurement 唯一主键为 time");
            });
            ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "views",
                    "InfluxDB 没有视图对象，不支持 CREATE VIEW；SELECT INTO 为复制 measurement，不等同可编辑视图");
            ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "indexes-foreign-keys-checks",
                    "InfluxDB 仅 tag 隐式倒排索引，无用户定义索引/外键/CHECK/UNIQUE 约束");
            ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "triggers-routines-sequences-events",
                    "InfluxDB 不支持触发器、存储过程、函数、序列与事件");
            ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "comments-generated-defaults",
                    "InfluxDB 不支持表/列注释、生成列、自增列与默认值");
            ScenarioAssert.skip(DRIVER_ID, matrix, "capability-unsupported", "standard-table-design",
                    "measurement 无固定表结构，列由行协议写入隐式定义，不支持 CREATE/ALTER TABLE 表设计");
        });

        scenario(matrix, "data-adapter-and-llm", () -> {
            ScenarioAssert.checkThrows(DRIVER_ID, matrix, "data-adapter-and-llm", "adapter-and-llm-tools", () -> {
                ShellDataAdapter adapter = ShellDataAdapters.of(client);
                assertNotNull(adapter);
                ScenarioAssert.equals(DBDialect.INFLUXDB, adapter.getDialect(), "数据适配器方言");
                ScenarioAssert.isTrue(adapter.scopes(client).contains(DATABASE), "数据适配器作用域包含测试库");
                ScenarioAssert.isTrue(!adapter.scopes(client).contains("_internal"), "数据适配器过滤 _internal");
                ScenarioAssert.isTrue(adapter.capabilities().supportTransportObject(
                        ShellDataObjectType.TABLE), "支持表级传输");
                ScenarioAssert.isTrue(!adapter.capabilities().supportTransportObject(
                        ShellDataObjectType.VIEW), "不支持视图传输");
                ShellInfluxdbLLMTools tools = new ShellInfluxdbLLMTools();
                tools.setClient(client);
                ScenarioAssert.isTrue(tools.listDatabases(null, 50).contains(DATABASE), "LLM 工具列库");
                ScenarioAssert.isTrue(tools.describeMeasurement(DATABASE, TABLE).contains("host: TAG"), "LLM 工具描述 measurement");
                ScenarioAssert.isTrue(!tools.explainSql("SELECT * FROM \"" + TABLE + "\"").isBlank(), "LLM 工具 EXPLAIN");
            });
        });

        String report = matrix.render();
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary() + "\n" + report, matrix.hasFailure());
        assertTrue("矩阵单元格数量不足: " + matrix.cellCount() + "\n" + report, matrix.cellCount() >= 25);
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

    private static DBRecordData recordData(List<? extends DBColumn> columns, Map<String, Object> values, long epochNanos) {
        DBRecordData data = new DBRecordData();
        long millis = epochNanos / 1_000_000L;
        for (DBColumn column : columns) {
            if ("time".equalsIgnoreCase(column.getName())) {
                data.put(column, new Timestamp(millis));
            } else if (values.containsKey(column.getName())) {
                data.put(column, values.get(column.getName()));
            }
        }
        return data;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
