package cn.oyzh.easyshell.mysql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.mysql.event.MysqlEvent;
import cn.oyzh.easyshell.mysql.function.MysqlFunction;
import cn.oyzh.easyshell.mysql.procedure.MysqlProcedure;
import cn.oyzh.easyshell.mysql.routine.MysqlRoutineParam;
import cn.oyzh.easyshell.mysql.table.MysqlTable;
import cn.oyzh.easyshell.mysql.view.MysqlView;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.fx.db.DBEvent;
import cn.oyzh.fx.db.DBIndexBase;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBTriggerBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * MySQL 客户端契约集成测试。
 *
 * <p>覆盖本轮 DBClient 契约收敛涉及的真实入口：表/视图生命周期、索引、触发器、
 * 例程参数（库+模式+名称）、外键父表、批量插入四参、事件参数入口、各类数量统计。</p>
 */
public class MysqlClientContractIntegrationTest {

    private static final String HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "13306"));
    private static final String USER = property("mysql.user", "MYSQL_USER", "root");
    private static final String PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "123456");
    private static final String DATABASE = "easyshell_mysql_contract_it";

    private static ShellMysqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellMysqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        MysqlDatabase database = new MysqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 表创建/查询/重命名/克隆/删除，及数量统计。
     */
    @Test
    public void tableLifecycle() {
        String tableName = "contract_table";
        client.createTable(table(tableName, "id", "name"));

        MysqlTable table = client.selectTable(DATABASE, null, tableName);
        assertNotNull(table);
        assertTrue(client.selectTables(DATABASE, null).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName)).isEmpty());

        String ddl = client.showCreateTable(DATABASE, null, tableName);
        assertTrue(ddl, ddl.toUpperCase().contains("CREATE TABLE"));

        client.renameTable(DATABASE, null, tableName, "contract_table_renamed");
        assertNotNull(client.selectTable(DATABASE, null, "contract_table_renamed"));

        String cloneName = client.cloneTable(DATABASE, null, "contract_table_renamed", "contract_table_clone", false);
        assertNotNull(cloneName);
        assertNotNull(client.selectTable(DATABASE, null, cloneName));

        assertTrue(client.tableSize(DATABASE, null) >= 1);
        client.dropTable(DATABASE, null, cloneName);
        client.dropTable(DATABASE, null, "contract_table_renamed");
    }

    /**
     * 视图创建/查询/列/重命名/克隆/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "contract_view_base";
        client.createTable(table(tableName, "id", "name"));

        MysqlView view = new MysqlView();
        view.setDbName(DATABASE);
        view.setName("contract_view");
        view.setDefinition("SELECT `id`, `name` FROM `" + tableName + "`");
        DBViewCreateParam<MysqlView> param = new DBViewCreateParam<>(view);
        client.createView(param);

        MysqlView selected = client.selectView(DATABASE, null, "contract_view");
        assertNotNull(selected);
        assertTrue(client.existView(DATABASE, null, "contract_view"));
        assertFalse(client.viewColumns(new DBColumnSelectParam(DATABASE, null, "contract_view")).isEmpty());
        assertTrue(client.viewSize(DATABASE, null) >= 1);

        String ddl = client.showCreateView(DATABASE, null, "contract_view");
        assertTrue(ddl, ddl.toUpperCase().contains("VIEW"));

        client.renameView(DATABASE, null, "contract_view", "contract_view_renamed");
        assertNotNull(client.selectView(DATABASE, null, "contract_view_renamed"));

        client.cloneView(DATABASE, null, "contract_view_renamed", "contract_view_clone");
        assertNotNull(client.selectView(DATABASE, null, "contract_view_clone"));

        client.dropView(client.selectView(DATABASE, null, "contract_view_clone"));
        client.dropView(client.selectView(DATABASE, null, "contract_view_renamed"));
        client.dropTable(DATABASE, null, tableName);
    }

    /**
     * 索引与触发器契约。
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "contract_index_base";
        client.createTable(table(tableName, "id", "name"));

        client.executeIndexSql(DATABASE, null, List.of(
                "CREATE INDEX `idx_contract_name` ON `" + tableName + "` (`name`)"));
        assertTrue(client.existIndex(DATABASE, null, "idx_contract_name"));
        DBIndexSelectParam tableIndexParam = new DBIndexSelectParam(DATABASE, null, null);
        tableIndexParam.setTableName(tableName);
        assertFalse(client.selectIndexes(tableIndexParam).isEmpty());
        String indexDdl = client.selectIndexDefinition(DATABASE, null, "idx_contract_name");
        assertNotNull(indexDdl);
        assertTrue(indexDdl.toUpperCase().contains("CREATE"));

        client.executeSqlSimple(DATABASE, null,
                "CREATE TRIGGER `trg_contract` BEFORE INSERT ON `" + tableName
                        + "` FOR EACH ROW SET @contract_seen = NEW.id");
        assertTrue(client.existTrigger(DATABASE, null, "trg_contract"));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(DATABASE, null, null)).isEmpty());
        String triggerDdl = client.showCreateTrigger(DATABASE, null, "trg_contract");
        assertTrue(triggerDdl, triggerDdl.toUpperCase().contains("TRIGGER"));
        { DBTrigger t = new DBTriggerBase(); t.setDbName(DATABASE); t.setSchema(null); t.setName("trg_contract"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(DATABASE, null, "trg_contract"));

        { DBIndex t = new DBIndexBase(); t.setDbName(DATABASE); t.setSchema(null); t.setName("idx_contract_name"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(DATABASE, null, "idx_contract_name"));
        client.dropTable(DATABASE, null, tableName);
    }

    /**
     * 外键父表（DBClient 模板）与检查约束查询。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "contract_parent";
        String child = "contract_child";
        client.createTable(table(parent, "id", "name"));
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + child + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                + "`parent_id` BIGINT NULL,"
                + "PRIMARY KEY (`id`),"
                + "CONSTRAINT `chk_contract_parent` CHECK (`parent_id` > 0),"
                + "CONSTRAINT `fk_contract_parent` FOREIGN KEY (`parent_id`) REFERENCES `"
                + parent + "` (`id`))");

        List<String> parents = client.selectParentTables(DATABASE, null, child);
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(DATABASE, null, child)).isEmpty());
        assertFalse(client.selectChecks(DATABASE, null, child).isEmpty());

        client.dropTable(DATABASE, null, child);
        client.dropTable(DATABASE, null, parent);
    }

    /**
     * 例程创建/查询/参数（库+模式+名称）/删除。
     */
    @Test
    public void routineLifecycle() throws Exception {
        MysqlFunction function = new MysqlFunction();
        function.setDbName(DATABASE);
        function.setName("contract_function");
        function.setCharacteristic("DETERMINISTIC");
        function.setDefinition("BEGIN RETURN 42; END");
        MysqlRoutineParam returnParam = new MysqlRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<MysqlFunction> functionParam = new DBFunctionCreateParam<>(DATABASE, null);
        functionParam.setFunction(function);
        client.createFunction(functionParam);

        assertNotNull(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function")));
        assertFalse(client.selectFunctions(DATABASE, null).isEmpty());
        assertTrue(client.functionSize(DATABASE, null) >= 1);
        String ddl = client.showCreateFunction(DATABASE, null, "contract_function");
        assertTrue(ddl, ddl.toUpperCase().contains("FUNCTION"));
        assertNotNull(client.listFunctionParam(DATABASE, null, "contract_function"));

        MysqlProcedure procedure = new MysqlProcedure();
        procedure.setDbName(DATABASE);
        procedure.setName("contract_procedure");
        procedure.setCharacteristic("DETERMINISTIC");
        procedure.setDefinition("BEGIN SELECT 1; END");
        DBProcedureCreateParam<MysqlProcedure> procedureParam = new DBProcedureCreateParam<>(DATABASE, null);
        procedureParam.setProcedure(procedure);
        client.createProcedure(procedureParam);

        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "contract_procedure")));
        assertFalse(client.selectProcedures(DATABASE, null).isEmpty());
        assertTrue(client.procedureSize(DATABASE, null) >= 1);
        assertNotNull(client.listProcedureParam(DATABASE, null, "contract_procedure"));

        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(DATABASE, null, "contract_procedure")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(DATABASE, null, "contract_function")));
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "contract_batch";
        client.createTable(table(tableName, "id", "name"));
        int result = client.insertBatch(DATABASE, null, List.of(
                "INSERT INTO `" + tableName + "` (`id`, `name`) VALUES (1, 'a')",
                "INSERT INTO `" + tableName + "` (`id`, `name`) VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = client.queryString(DATABASE, null,
                "SELECT COUNT(*) FROM `" + tableName + "`");
        assertTrue(count, "2".equals(count));
        client.dropTable(DATABASE, null, tableName);
    }

    /**
     * 事件创建/修改/删除（参数入口）。
     */
    @Test
    public void eventLifecycle() {
        String tableName = "contract_event_base";
        String eventName = "contract_event";
        client.createTable(table(tableName, "id", "name"));

        MysqlEvent event = new MysqlEvent();
        event.setDbName(DATABASE);
        event.setName(eventName);
        event.setType("ONE TIME");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("NOT PRESERVE");
        event.setDefinition("UPDATE `" + tableName + "` SET `name` = 'scheduled'");
        DBEventCreateParam<MysqlEvent> createParam = new DBEventCreateParam<>(DATABASE, null);
        createParam.setEvent(event);
        client.createEvent(createParam);

        DBEvent selected = client.selectEvent(DATABASE, null, eventName);
        assertNotNull(selected);
        assertTrue(client.eventSize(DATABASE, null) >= 1);
        assertTrue(client.eventCreateSql(createParam).toUpperCase().contains("CREATE"));
        assertTrue(client.showCreateEvent(DATABASE, null, eventName).toUpperCase().contains("EVENT"));

        selected.setDefinition("UPDATE `" + tableName + "` SET `name` = 'changed'");
        DBEventAlertParam<DBEvent> alertParam = new DBEventAlertParam<>(DATABASE, null);
        alertParam.setEvent(selected);
        System.out.println("DEBUG-EV type=" + selected.getType() + " at=" + selected.getExecuteAt()
                + " status=" + selected.getEventStatus() + " oncompl=" + selected.getOnCompletion()
                + " iv=" + selected.getIntervalValue() + " if=" + selected.getIntervalField());
        System.out.println("DEBUG-ALERT=" + client.eventAlertSql(alertParam).replace("\n", " | "));
        client.alertEvent(alertParam);
        assertNotNull(client.selectEvent(new DBEventSelectParam(DATABASE, null, eventName)));

        client.dropEvent(client.selectEvent(DATABASE, null, eventName));
        assertFalse(client.eventSize(DATABASE, null) > 0);
        client.dropTable(DATABASE, null, tableName);
    }

    private static DBTableCreateParam<MysqlTable> table(String tableName, String... columnNames) {
        MysqlTable table = new MysqlTable();
        table.setDbName(DATABASE);
        table.setName(tableName);
        List<MysqlColumn> columns = new java.util.ArrayList<>();
        for (String columnName : columnNames) {
            MysqlColumn column = new MysqlColumn(columnName);
            if ("id".equals(columnName)) {
                column.setType("BIGINT");
                column.setNullable(false);
                column.setPrimaryKey(true);
                column.setAutoIncrement(true);
            } else {
                column.setType("VARCHAR");
                column.setSize(100);
            }
            columns.add(column);
        }
        DBTableCreateParam<MysqlTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    private static ShellMysqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MYSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellMysqlClient shellClient = new ShellMysqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
