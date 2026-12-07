package cn.oyzh.easyshell.test.mariadb;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.easyshell.mariadb.database.MariadbDatabase;
import cn.oyzh.easyshell.mariadb.event.MariadbEvent;
import cn.oyzh.easyshell.mariadb.function.MariadbFunction;
import cn.oyzh.easyshell.mariadb.index.MariadbIndex;
import cn.oyzh.easyshell.mariadb.procedure.MariadbProcedure;
import cn.oyzh.easyshell.mariadb.record.MariadbRecord;
import cn.oyzh.easyshell.mariadb.record.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.mariadb.routine.MariadbRoutineParam;
import cn.oyzh.easyshell.mariadb.table.MariadbTable;
import cn.oyzh.easyshell.mariadb.view.MariadbView;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbExecuteResult;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

/**
 * MariaDB JDBC、元数据、SQL、记录与数据库对象集成测试
 *
 * @since 2026-10-09
 */
public class MariadbClientIntegrationTest {

    private static final String DB_NAME = "easyshell_mariadb_it";
    private static ShellMariadbClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        String host = System.getProperty("mariadb.host", System.getenv().getOrDefault("MARIADB_HOST", "127.0.0.1"));
        int port = Integer.parseInt(System.getProperty("mariadb.port", System.getenv().getOrDefault("MARIADB_PORT", "33306")));
        String user = System.getProperty("mariadb.user", System.getenv().getOrDefault("MARIADB_USER", "root"));
        String password = System.getProperty("mariadb.password", System.getenv().getOrDefault("MARIADB_PASSWORD", "123456"));
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(host, port));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MARIADB);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        client = new ShellMariadbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
    }

    /**
     * 清理测试环境
     *
     * @throws Throwable 异常
     */
    @AfterClass
    public static void tearDown() throws Throwable {
        if (client == null) {
            return;
        }
        try {
            client.executeSqlSimple(DB_NAME, null, "DROP TRIGGER IF EXISTS `mariadb_it_trigger`");
            client.executeSqlSimple(DB_NAME, null, "DROP EVENT IF EXISTS `mariadb_it_event`");
            client.executeSqlSimple(DB_NAME, null, "DROP PROCEDURE IF EXISTS `mariadb_it_procedure`");
            client.executeSqlSimple(DB_NAME, null, "DROP FUNCTION IF EXISTS `mariadb_it_function`");
            client.executeSqlSimple(DB_NAME, null, "DROP VIEW IF EXISTS `mariadb_it_view`");
        } catch (Exception ignored) {
            // Best effort cleanup keeps the integration test repeatable.
        }
        try {
            client.dropDatabase(DB_NAME);
        } catch (Exception ignored) {
            // Best effort cleanup keeps the integration test repeatable.
        } finally {
            client.close();
        }
    }

    /**
     * 将end转换为EndMaria数据库Lifecycle
     */
    @Test
    public void endToEndMariaDbLifecycle() {
        assertTrue(client.selectVersion().toLowerCase(Locale.ROOT).contains("mariadb"));
        assertTrue(client.selectProduct().toLowerCase(Locale.ROOT).contains("mariadb"));

        MariadbDatabase database = new MariadbDatabase();
        database.setName(DB_NAME);
        database.setCharset("utf8mb4");
        if (client.existDatabase(DB_NAME)) {
            client.dropDatabase(DB_NAME);
        }
        client.createDatabase(database);
        assertTrue(client.existDatabase(DB_NAME));
        assertTrue(client.databaseNames().contains(DB_NAME));

        client.executeSqlSimple(DB_NAME, null, """
                CREATE TABLE `items` (
                    `id` INT NOT NULL AUTO_INCREMENT,
                    `name` VARCHAR(100) NOT NULL,
                    PRIMARY KEY (`id`),
                    UNIQUE KEY `uk_items_name` (`name`),
                    CHECK (CHAR_LENGTH(`name`) > 0)
                ) ENGINE=InnoDB
                """);
                MariadbTable table = client.selectTable(client.tableParam(DB_NAME, null, "items"));
        assertNotNull(table);
        assertEquals("items", table.getName());
        List<MariadbColumn> columns = client.selectColumns(new DBColumnSelectParam(DB_NAME, DB_NAME, "items"));
        assertEquals(2, columns.size());
        List<MariadbIndex> indexes = client.selectIndexes(client.indexesParam(DB_NAME, null, "items"));
        assertTrue(indexes.stream().anyMatch(index -> "uk_items_name".equals(index.getName())));
        assertFalse(client.selectChecks(new DBCheckSelectParam(DB_NAME, null, "items")).isEmpty());

        MariadbColumn idColumn = columns.stream().filter(column -> "id".equals(column.getName())).findFirst().orElseThrow();
        MariadbRecord inserted = new MariadbRecord(columns);
        inserted.putValue("name", "integration");
        MariadbRecordPrimaryKey primaryKey = new MariadbRecordPrimaryKey();
        primaryKey.init(idColumn, inserted);
        DBRecordInsertParam<MariadbRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(DB_NAME, null);
        insertParam.setDbName(DB_NAME);
        insertParam.setTableName("items");
        insertParam.setRecord(inserted.getRecordData());
        insertParam.setPrimaryKey(primaryKey);
        assertEquals(1, client.insertRecord(insertParam));
        assertNotNull(primaryKey.getReturnData());

        DBRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(DB_NAME, null);
        selectParam.setDbName(DB_NAME);
        selectParam.setTableName("items");
        selectParam.setStart(0L);
        selectParam.setLimit(10L);
        List<MariadbRecord> records = client.selectRecords(selectParam);
        assertEquals(1, records.size());
        assertEquals("integration", records.get(0).getValue("name"));
        assertEquals(1L, client.selectRecordCount(selectParam));

        MariadbRecord updateRecord = records.get(0);
        updateRecord.putValue("name", "updated");
        updateRecord.getProperty("name").setChanged(true);
        primaryKey.setData(primaryKey.getReturnData());
        primaryKey.setOriginalData(primaryKey.getReturnData());
        DBRecordUpdateParam<MariadbRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(DB_NAME, null);
        updateParam.setDbName(DB_NAME);
        updateParam.setTableName("items");
        updateParam.setRecord(updateRecord.getOriginalRecordData());
        updateParam.setUpdateRecord(updateRecord.getChangedRecordData());
        updateParam.setPrimaryKey(primaryKey);
        assertEquals(1, client.updateRecord(updateParam));
        records = client.selectRecords(selectParam);
        assertEquals("updated", records.get(0).getValue("name"));

        MariadbView view = view("mariadb_it_view");
        view.setDefinition("SELECT `id`, `name` FROM `items`");
        DBViewCreateParam<MariadbView> viewParam = new DBViewCreateParam<>(view);
        viewParam.setDbName(DB_NAME);
        viewParam.setView(view);
        client.createView(viewParam);
        assertTrue(client.existView(client.view(DB_NAME, null, "mariadb_it_view")));
        DBRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> viewParam2 =
                new DBRecordSelectParam<>(DB_NAME, null);
        viewParam2.setTableName("mariadb_it_view");
        viewParam2.setStart(0L);
        viewParam2.setLimit(10L);
        assertEquals(1, client.viewRecords(viewParam2).size());

        MariadbFunction function = function("mariadb_it_function");
        function.setDefinition("RETURN 42");
        function.setCharacteristic("DETERMINISTIC");
        MariadbRoutineParam returnParam = new MariadbRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<MariadbFunction> functionParam = new DBFunctionCreateParam<>(DB_NAME, null);
        functionParam.setDbName(DB_NAME);
        functionParam.setFunction(function);
        client.createFunction(functionParam);
        assertNotNull(client.selectFunction(client.functionParam(DB_NAME, null, "mariadb_it_function")));

        MariadbProcedure procedure = procedure("mariadb_it_procedure");
        procedure.setDefinition("BEGIN SELECT 42 AS answer; END");
        procedure.setCharacteristic("DETERMINISTIC");
        DBProcedureCreateParam<MariadbProcedure> procedureParam = new DBProcedureCreateParam<>(DB_NAME, null);
        procedureParam.setDbName(DB_NAME);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);
        assertNotNull(client.selectProcedure(client.procedureParam(DB_NAME, null, "mariadb_it_procedure")));

        client.executeSqlSimple(DB_NAME, null, "CREATE TRIGGER `mariadb_it_trigger` BEFORE INSERT ON `items` FOR EACH ROW SET @mariadb_trigger_seen = NEW.id");
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DB_NAME, null, null)).isEmpty());

        MariadbEvent event = event("mariadb_it_event");
        event.setType("ONE TIME");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("NOT PRESERVE");
        event.setDefinition("UPDATE `items` SET `name` = 'scheduled'");
        DBEventCreateParam<MariadbEvent> eventParam = new DBEventCreateParam<>(DB_NAME, null);
        eventParam.setEvent(event);
        client.createEvent(eventParam);
        assertNotNull(client.selectEvent(client.eventParam(DB_NAME, null, "mariadb_it_event")));

        DBQueryResults<ShellMariadbExecuteResult> queryResults = client.executeSql(DB_NAME,null,
                "SELECT `id`, `name` FROM `items`; SELECT COUNT(*) AS `count` FROM `items`");
        assertTrue(queryResults.isSuccess());
        assertEquals(2, queryResults.getResults().size());
        assertTrue(queryResults.getResults().stream().allMatch(ShellMariadbExecuteResult::isSuccess));
        assertNotNull(client.explainSql(DB_NAME, null, "SELECT * FROM `items`"));

        primaryKey.setData(primaryKey.getReturnData());
        DBRecordDeleteParam<MariadbRecordPrimaryKey> deleteParam = new DBRecordDeleteParam<>(DB_NAME, null);
        deleteParam.setDbName(DB_NAME);
        deleteParam.setTableName("items");
        deleteParam.setPrimaryKey(primaryKey);
        assertEquals(1, client.deleteRecord(deleteParam));
        assertEquals(0L, client.selectRecordCount(selectParam));
    }

    /**
     * 获取视图
     *
     * @param name 名称
     * @return 处理结果
     */
    private static MariadbView view(String name) {
        MariadbView view = new MariadbView();
        view.setDbName(DB_NAME);
        view.setName(name);
        return view;
    }

    /**
     * 获取function
     *
     * @param name 名称
     * @return 处理结果
     */
    private static MariadbFunction function(String name) {
        MariadbFunction function = new MariadbFunction();
        function.setDbName(DB_NAME);
        function.setName(name);
        return function;
    }

    /**
     * 获取procedure
     *
     * @param name 名称
     * @return 处理结果
     */
    private static MariadbProcedure procedure(String name) {
        MariadbProcedure procedure = new MariadbProcedure();
        procedure.setDbName(DB_NAME);
        procedure.setName(name);
        return procedure;
    }

    /**
     * 获取事件
     *
     * @param name 名称
     * @return 处理结果
     */
    private static MariadbEvent event(String name) {
        MariadbEvent event = new MariadbEvent();
        event.setDbName(DB_NAME);
        event.setName(name);
        return event;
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
}
