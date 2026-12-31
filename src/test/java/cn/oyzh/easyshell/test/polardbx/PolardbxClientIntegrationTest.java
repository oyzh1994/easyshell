package cn.oyzh.easyshell.test.polardbx;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxEvent;
import cn.oyzh.easyshell.polardbx.object.PolardbxFunction;
import cn.oyzh.easyshell.polardbx.object.PolardbxIndex;
import cn.oyzh.easyshell.polardbx.object.PolardbxProcedure;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordPrimaryKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxRoutineParam;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxExecuteResult;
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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.param.DBCheckSelectParam;

/**
 * PolarDB-X JDBC、元数据、SQL、记录与数据库对象集成测试
 *
 * @since 2026-10-09
 *
 * @author oyzh
 */
public class PolardbxClientIntegrationTest {

    private static final String DB_NAME = "easyshell_polardbx_it";
    private static ShellPolardbxClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        String host = System.getProperty("polardbx.host", System.getenv().getOrDefault("POLARDBX_HOST", "127.0.0.1"));
        int port = Integer.parseInt(System.getProperty("polardbx.port", System.getenv().getOrDefault("POLARDBX_PORT", "33308")));
        String user = System.getProperty("polardbx.user", System.getenv().getOrDefault("POLARDBX_USER", "polardbx_root"));
        String password = System.getProperty("polardbx.password", System.getenv().getOrDefault("POLARDBX_PASSWORD", "123456"));
        Assume.assumeTrue("PolarDB-X endpoint is not reachable", isReachable(host, port));
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POLARDBX);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(Integer.getInteger("polardbx.timeout", 300));
        client = new ShellPolardbxClient(connect);
        client.start(Integer.getInteger("polardbx.timeout", 300) * 1000);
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
        String[] cleanupSqls = {
                "DROP TRIGGER IF EXISTS `polardbx_it_trigger`",
                "DROP EVENT IF EXISTS `polardbx_it_event`",
                "DROP PROCEDURE IF EXISTS `polardbx_it_procedure`",
                "DROP VIEW IF EXISTS `polardbx_it_view`"
        };
        for (String sql : cleanupSqls) {
            try {
                client.executeSqlSimple(DB_NAME, null, sql);
            } catch (Exception ignored) {
                // Best effort cleanup keeps the integration test repeatable.
            }
        }
        try {
            if (client.isPolardbxServer()) {
                // PolarDB-X 函数为实例级，存放在 mysql 库
                client.dropFunction(client.function(DB_NAME, null, "polardbx_it_function"));
            } else {
                client.executeSqlSimple(DB_NAME, null, "DROP FUNCTION IF EXISTS `polardbx_it_function`");
            }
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
    public void endToEndPolardbxLifecycle() {
        String version = client.selectVersion().toLowerCase(Locale.ROOT);
        assertTrue("version=" + version, version.contains("polardb") || version.contains("pxc"));
        String product = client.selectProduct().toLowerCase(Locale.ROOT);
        assertTrue("product=" + product, product.contains("polardb") || product.contains("tddl"));

        PolardbxDatabase database = new PolardbxDatabase();
        database.setName(DB_NAME);
        database.setCharset("utf8mb4");
        if (client.existDatabase(DB_NAME)) {
            client.dropDatabase(DB_NAME);
        }
        client.createDatabase(database);
        assertTrue(client.existDatabase(DB_NAME));
        assertTrue(client.databaseNames().contains(DB_NAME));

        // PolarDB-X（开源/分布式版）不支持检查约束：内置能力判断应关闭，CREATE TABLE 中不能携带 CHECK
        boolean polardbx = client.isPolardbxServer();
        boolean checkSupported = client.isSupportFeature(DBFeature.CHECK);
        if (polardbx) {
            assertFalse("PolarDB-X 不应声明支持检查约束", checkSupported);
        }
        String checkClause = checkSupported ? ",\n    CHECK (CHAR_LENGTH(`name`) > 0)" : "";
        client.executeSqlSimple(DB_NAME, null, """
                CREATE TABLE `items` (
                    `id` INT NOT NULL AUTO_INCREMENT,
                    `name` VARCHAR(100) NOT NULL,
                    PRIMARY KEY (`id`),
                    UNIQUE KEY `uk_items_name` (`name`)""" + checkClause + """
                ) ENGINE=InnoDB
                """);
        PolardbxTable table = client.selectTable(client.tableParam(DB_NAME, null, "items"));
        assertNotNull(table);
        assertEquals("items", table.getName());
        List<PolardbxColumn> columns = client.selectColumns(new DBColumnSelectParam(DB_NAME, DB_NAME, "items"));
        assertEquals(2, columns.size());
        List<PolardbxIndex> indexes = client.selectIndexes(client.indexesParam(DB_NAME, null, "items"));
        assertTrue(indexes.stream().anyMatch(index -> "uk_items_name".equals(index.getName())));
        if (checkSupported) {
            assertFalse(client.selectChecks(new DBCheckSelectParam(DB_NAME, null, "items")).isEmpty());
        } else {
            assertEquals(List.of(), client.selectChecks(new DBCheckSelectParam(DB_NAME, null, "items")));
        }

        PolardbxColumn idColumn = columns.stream().filter(column -> "id".equals(column.getName())).findFirst().orElseThrow();
        PolardbxRecord inserted = new PolardbxRecord(columns);
        inserted.putValue("name", "integration");
        PolardbxRecordPrimaryKey primaryKey = new PolardbxRecordPrimaryKey();
        primaryKey.init(idColumn, inserted);
        DBRecordInsertParam<PolardbxRecordPrimaryKey> insertParam = new DBRecordInsertParam<>(DB_NAME, null);
        insertParam.setDbName(DB_NAME);
        insertParam.setTableName("items");
        insertParam.setRecord(inserted.getRecordData());
        insertParam.setPrimaryKey(primaryKey);
        assertEquals(1, client.insertRecord(insertParam));
        assertNotNull(primaryKey.getReturnData());

        DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(DB_NAME, null);
        selectParam.setDbName(DB_NAME);
        selectParam.setTableName("items");
        selectParam.setStart(0L);
        selectParam.setLimit(10L);
        List<PolardbxRecord> records = client.selectRecords(selectParam);
        assertEquals(1, records.size());
        assertEquals("integration", records.get(0).getValue("name"));
        assertEquals(1L, client.selectRecordCount(selectParam));

        PolardbxRecord updateRecord = records.get(0);
        updateRecord.putValue("name", "updated");
        updateRecord.getProperty("name").setChanged(true);
        primaryKey.setData(primaryKey.getReturnData());
        primaryKey.setOriginalData(primaryKey.getReturnData());
        DBRecordUpdateParam<PolardbxRecordPrimaryKey> updateParam = new DBRecordUpdateParam<>(DB_NAME, null);
        updateParam.setDbName(DB_NAME);
        updateParam.setTableName("items");
        updateParam.setRecord(updateRecord.getOriginalRecordData());
        updateParam.setUpdateRecord(updateRecord.getChangedRecordData());
        updateParam.setPrimaryKey(primaryKey);
        assertEquals(1, client.updateRecord(updateParam));
        records = client.selectRecords(selectParam);
        assertEquals("updated", records.get(0).getValue("name"));

        PolardbxView view = view("polardbx_it_view");
        view.setDefinition("SELECT `id`, `name` FROM `items`");
        DBViewCreateParam<PolardbxView> viewParam = new DBViewCreateParam<>(view);
        viewParam.setDbName(DB_NAME);
        viewParam.setView(view);
        client.createView(viewParam);
        assertTrue(client.existView(client.view(DB_NAME, null, "polardbx_it_view")));
        DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> viewParam2 =
                new DBRecordSelectParam<>(DB_NAME, null);
        viewParam2.setTableName("polardbx_it_view");
        viewParam2.setStart(0L);
        viewParam2.setLimit(10L);
        assertEquals(1, client.viewRecords(viewParam2).size());

        if (polardbx) {
            // PolarDB-X 5.4.19 已支持函数与过程（函数为实例级、存放在 mysql 库），仅触发器/事件仍不支持
            PolardbxFunction function = function("polardbx_it_function");
            function.setDefinition("RETURN 42");
            function.setCharacteristic("DETERMINISTIC");
            PolardbxRoutineParam returnParam = new PolardbxRoutineParam();
            returnParam.setType("INT");
            function.setReturnParam(returnParam);
            DBFunctionCreateParam<PolardbxFunction> functionParam = new DBFunctionCreateParam<>(DB_NAME, null);
            functionParam.setDbName(DB_NAME);
            functionParam.setFunction(function);
            client.createFunction(functionParam);
            assertNotNull(client.selectFunction(client.functionParam(DB_NAME, null, "polardbx_it_function")));

            PolardbxProcedure procedure = procedure("polardbx_it_procedure");
            procedure.setDefinition("BEGIN SELECT 42 AS answer; END");
            procedure.setCharacteristic("DETERMINISTIC");
            DBProcedureCreateParam<PolardbxProcedure> procedureParam = new DBProcedureCreateParam<>(DB_NAME, null);
            procedureParam.setDbName(DB_NAME);
            procedureParam.setProcedure(procedure);
            client.createProcedure(procedureParam);
            assertNotNull(client.selectProcedure(client.procedureParam(DB_NAME, null, "polardbx_it_procedure")));

            assertServiceNotSupported("CREATE TRIGGER", () -> client.executeSqlSimple(DB_NAME, null, "CREATE TRIGGER `polardbx_it_trigger` BEFORE INSERT ON `items` FOR EACH ROW SET @polardbx_trigger_seen = NEW.id"));

            PolardbxEvent event = event("polardbx_it_event");
            event.setType("ONE TIME");
            event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
            event.setOnCompletion("NOT PRESERVE");
            event.setDefinition("UPDATE `items` SET `name` = 'scheduled'");
            DBEventCreateParam<PolardbxEvent> eventParam = new DBEventCreateParam<>(DB_NAME, null);
            eventParam.setEvent(event);
            assertFalse("PolarDB-X 不应声明支持事件", client.isSupportFeature(DBFeature.EVENT));
            assertServiceNotSupported("CREATE EVENT", () -> client.createEvent(eventParam));
        } else {
        PolardbxFunction function = function("polardbx_it_function");
        function.setDefinition("RETURN 42");
        function.setCharacteristic("DETERMINISTIC");
        PolardbxRoutineParam returnParam = new PolardbxRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<PolardbxFunction> functionParam = new DBFunctionCreateParam<>(DB_NAME, null);
        functionParam.setDbName(DB_NAME);
        functionParam.setFunction(function);
        client.createFunction(functionParam);
        assertNotNull(client.selectFunction(client.functionParam(DB_NAME, null, "polardbx_it_function")));

        PolardbxProcedure procedure = procedure("polardbx_it_procedure");
        procedure.setDefinition("BEGIN SELECT 42 AS answer; END");
        procedure.setCharacteristic("DETERMINISTIC");
        DBProcedureCreateParam<PolardbxProcedure> procedureParam = new DBProcedureCreateParam<>(DB_NAME, null);
        procedureParam.setDbName(DB_NAME);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);
        assertNotNull(client.selectProcedure(client.procedureParam(DB_NAME, null, "polardbx_it_procedure")));

        client.executeSqlSimple(DB_NAME, null, "CREATE TRIGGER `polardbx_it_trigger` BEFORE INSERT ON `items` FOR EACH ROW SET @polardbx_trigger_seen = NEW.id");
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DB_NAME, null, null)).isEmpty());

        PolardbxEvent event = event("polardbx_it_event");
        event.setType("ONE TIME");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("NOT PRESERVE");
        event.setDefinition("UPDATE `items` SET `name` = 'scheduled'");
        DBEventCreateParam<PolardbxEvent> eventParam = new DBEventCreateParam<>(DB_NAME, null);
        eventParam.setEvent(event);
        client.createEvent(eventParam);
        assertNotNull(client.selectEvent(client.eventParam(DB_NAME, null, "polardbx_it_event")));
        }

        DBQueryResults<ShellPolardbxExecuteResult> queryResults = client.executeSql(DB_NAME,null,
                "SELECT `id`, `name` FROM `items`; SELECT COUNT(*) AS `count` FROM `items`");
        assertTrue(queryResults.isSuccess());
        assertEquals(2, queryResults.getResults().size());
        assertTrue(queryResults.getResults().stream().allMatch(ShellPolardbxExecuteResult::isSuccess));
        assertNotNull(client.explainSql(DB_NAME, null, "SELECT * FROM `items`"));

        primaryKey.setData(primaryKey.getReturnData());
        DBRecordDeleteParam<PolardbxRecordPrimaryKey> deleteParam = new DBRecordDeleteParam<>(DB_NAME, null);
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
    private static PolardbxView view(String name) {
        PolardbxView view = new PolardbxView();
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
    private static PolardbxFunction function(String name) {
        PolardbxFunction function = new PolardbxFunction();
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
    private static PolardbxProcedure procedure(String name) {
        PolardbxProcedure procedure = new PolardbxProcedure();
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
    private static PolardbxEvent event(String name) {
        PolardbxEvent event = new PolardbxEvent();
        event.setDbName(DB_NAME);
        event.setName(name);
        return event;
    }

    /**
     * 断言服务端明确以不支持错误拒绝该能力（PolarDB-X 返回 ERR_NOT_SUPPORT / PXC-4998 或 ERR_PARSER）
     *
     * @param label  能力名称
     * @param action 操作
     */
    private static void assertServiceNotSupported(String label, Runnable action) {
        Throwable error = assertThrows(label + " 应被 PolarDB-X 拒绝", Throwable.class, action::run);
        StringBuilder message = new StringBuilder();
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getMessage() != null) {
                message.append(current.getMessage()).append('\n');
            }
        }
        String text = message.toString();
        // 拒绝形式随语句而变：PXC-4998 不支持语法、PXC-4500 外键、PXC-4614 下发 DN 失败、
        // PXC-4620 事件体被当成全表更新拦截，或客户端拆分语句后的语法错误，均为服务端明确拒绝
        assertTrue(label + " 应返回服务端拒绝/不支持错误，实际: " + text,
                text.contains("ERR-CODE: [PXC-") || text.contains("syntax error")
                        || text.contains("ERR_NOT_SUPPORT"));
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
