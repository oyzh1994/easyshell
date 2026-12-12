package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.event.MariadbEvent;
import cn.oyzh.easyshell.mariadb.object.MariadbDatabase;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.event.MysqlEvent;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.tabs.mariadb.event.ShellMariadbEventDesignTab;
import cn.oyzh.easyshell.tabs.mysql.event.ShellMysqlEventDesignTab;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.MenuItem;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.getField;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.setField;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 事件对象（MySQL / MariaDB 真库 lane）。
 *
 * <p>事件调度器开启后每秒触发一次审计表写入，从而验证新建与编辑的定义真的生效，
 * 而不只是查询 information_schema 中的定义文本。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class EventLifecycleMatrixTest {

    private static final String EVENT = "QA_COMP_EVT";
    private static final String RENAMED = "QA_COMP_EVT_RENAMED";
    private static final String CLONE = "QA_COMP_EVT_CLONE";
    private static final String AUDIT = "QA_COMP_EVT_AUDIT";

    private static final String MYSQL_HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");
    private static final int MYSQL_PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "13306"));
    private static final String MYSQL_USER = property("mysql.user", "MYSQL_USER", "root");
    private static final String MYSQL_PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "");
    private static final String MARIA_HOST = property("mariadb.host", "MARIADB_HOST", "127.0.0.1");
    private static final int MARIA_PORT = Integer.parseInt(property("mariadb.port", "MARIADB_PORT", "33306"));
    private static final String MARIA_USER = property("mariadb.user", "MARIADB_USER", "root");
    private static final String MARIA_PASSWORD = property("mariadb.password", "MARIADB_PASSWORD", "");

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void mysqlEventScenarios() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(MYSQL_HOST, MYSQL_PORT));
        ShellMysqlClient client = null;
        String database = "easyshell_component_event_live";
        try {
            client = openMysql();
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            SimpleLiveDbDriver driver = new SimpleLiveDbDriver("mysql-live", DBDialect.MYSQL,
                    client, database, null, "`");
            CoverageMatrix matrix = new CoverageMatrix();
            run(driver, client, database, true, matrix);
            System.out.println(matrix.render());
            assertFalse("事件矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
                client.close();
            }
        }
    }

    @Test
    public void mariadbEventScenarios() throws Throwable {
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(MARIA_HOST, MARIA_PORT));
        ShellMariadbClient client = null;
        String database = "easyshell_component_event_live";
        try {
            client = openMariadb();
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            SimpleLiveDbDriver driver = new SimpleLiveDbDriver("mariadb-live", DBDialect.MARIADB,
                    client, database, null, "`");
            CoverageMatrix matrix = new CoverageMatrix();
            run(driver, client, database, false, matrix);
            System.out.println(matrix.render());
            assertFalse("事件矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
                client.close();
            }
        }
    }

    private void run(DbDriver d, cn.oyzh.fx.db.DBClient client, String database,
                     boolean mysql, CoverageMatrix matrix) {
        d.execute("DROP TABLE IF EXISTS `" + AUDIT + "`");
        d.execute("CREATE TABLE `" + AUDIT + "` (`V` VARCHAR(20))");
        try {
            d.execute("SET GLOBAL event_scheduler = ON");
        } catch (Exception ex) {
            ScenarioAssert.skip(d, matrix, "event-create-and-fire", "scheduler", "无法开启事件调度器: " + ex);
        }

        ScenarioAssert.check(d, matrix, "event-create-and-fire", "设计页新建事件并真实触发审计表", () -> {
            try {
                DBEvent created = createEventFromDesign(client, database, EVENT, "v1", mysql);
                assertTrue("设计页未产出新建事件对象", created != null);
                assertTrue("新建事件未回读", findEvent(client, database, EVENT) != null);
                waitFor(() -> countAudit(d) > 0, 8000);
                assertTrue("事件未写入审计表", countAudit(d) > 0);
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "event-ui-menu-wiring", "事件树节点暴露设计/重命名/删除/克隆菜单", () -> {
            try {
                DBEvent event = findEvent(client, database, EVENT);
                assertTrue("菜单测试前事件不存在", event != null);
                runOnFx(() -> {
                    RichTreeHolder holder = newDatabaseItem(client, database, mysql);
                    ShellDBEventsTreeItem events = new ShellDBEventsTreeItem<>(holder.treeView);
                    holder.databaseItem.addChild(events);
                    ShellDBEventTreeItem item = new ShellDBEventTreeItem(event, holder.treeView);
                    events.addChild(item);
                    assertTrue("事件树节点名称不正确", EVENT.equalsIgnoreCase(item.eventName()));
                    List<MenuItem> items = item.getMenuItems();
                    assertTrue("事件树节点菜单缺失: " + items.size(), items.size() >= 5);
                    assertTrue("事件菜单没有可触发动作",
                            items.stream().anyMatch(menuItem -> menuItem.getOnAction() != null));
                    return null;
                });
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "event-alter-content", "设计页改事件定义并验证真实触发", () -> {
            try {
                DBEvent updated = alterEventFromDesign(client, database, EVENT, "v2", mysql);
                d.execute("TRUNCATE TABLE `" + AUDIT + "`");
                waitFor(() -> countAudit(d) > 0, 8000);
                Object value = d.executeResult("SELECT `V` AS V FROM `" + AUDIT + "` LIMIT 1")
                        .getResults().get(0).getRecords().get(0).getValue("V");
                ScenarioAssert.equals("v2", value, "改事件后动作内容未生效");
                assertTrue("设计页未产出修改后的事件对象", updated != null);
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "event-clone", "客户端克隆事件", () -> {
            client.cloneEvent(new DBCloneParam(database, null, EVENT, CLONE, false));
            assertTrue("克隆事件未回读", findEvent(client, database, CLONE) != null);
        });

        ScenarioAssert.check(d, matrix, "event-rename", "客户端重命名事件", () -> {
            client.renameEvent(new DBRenameParam(database, null, EVENT, RENAMED));
            assertTrue("重命名后旧事件仍存在", findEvent(client, database, EVENT) != null ? false : true);
            assertTrue("重命名后新事件不存在", findEvent(client, database, RENAMED) != null);
        });

        ScenarioAssert.check(d, matrix, "event-drop", "客户端删除事件", () -> {
            client.dropEvent(findEvent(client, database, RENAMED));
            assertTrue("删除后事件仍存在", findEvent(client, database, RENAMED) == null);
        });

        // 清理本 lane 的事件，避免影响其它测试
        for (String name : List.of(EVENT, RENAMED, CLONE)) {
            try {
                client.dropEvent(findEvent(client, database, name));
            } catch (Exception ignored) {
                // 事件不存在时忽略
            }
        }
        d.execute("DROP TABLE IF EXISTS `" + AUDIT + "`");
    }

    /**
     * 从真实事件设计页驱动新建事件的「控件 → 参数 → 预览 → 落库」链路。
     *
     * <p>跳过 save() 的事件名输入弹窗，手动补齐新建页默认未绑定的周期计划控件，
     * 随后调用与设计页保存相同的 client.createEvent 契约。</p>
     */
    private static DBEvent createEventFromDesign(cn.oyzh.fx.db.DBClient client, String database,
                                                 String name, String value, boolean mysql) throws Throwable {
        DBEvent seed = newEvent(mysql, database, name, value);
        seed.setDefinition("");
        AtomicReference<DBEvent> tempRef = new AtomicReference<>();
        runOnFx(() -> {
            Object tab = mysql ? new ShellMysqlEventDesignTab() : new ShellMariadbEventDesignTab();
            invoke(tab, "loadContent");
            Object controller = invoke(tab, "controller");
            RichTreeHolder holder = newDatabaseItem(client, database, mysql);
            setField(controller, "dbItem", holder.databaseItem);
            setField(controller, "event", seed);
            setField(controller, "newData", true);
            invoke(controller, "doInit");

            ((javafx.scene.control.RadioButton) getField(controller, "loopType")).setSelected(true);
            invoke(getField(controller, "loopIntervalValue"), "setValue", 1);
            invoke(getField(controller, "loopIntervalType"), "select", "SECOND");
            invoke(getField(controller, "definition"), "text",
                    "INSERT INTO `" + AUDIT + "` (`V`) VALUES ('" + value + "')");

            DBEvent temp = (DBEvent) invoke(controller, "tempData");
            assertTrue("设计页新建事件名未流入参数: " + temp.getName(), name.equals(temp.getName()));
            assertTrue("设计页新建定义未流入参数: " + temp.getDefinition(),
                    temp.getDefinition() != null && temp.getDefinition().contains("'" + value + "'"));
            tempRef.set(temp);

            invoke(controller, "initPreview");
            Object preview = getField(controller, "preview");
            String sql = (String) invoke(preview, "getTextTrim");
            String expectedHead = "EVENT `" + database + "`.`" + name + "`";
            assertTrue("设计页新建预览未包含目标事件: " + sql,
                    sql != null && sql.contains(expectedHead));
            assertTrue("设计页新建预览未包含事件动作: " + sql, sql.contains("'" + value + "'"));
            return null;
        });
        DBEventCreateParam<DBEvent> param = new DBEventCreateParam<>(database, null);
        param.setEvent(tempRef.get());
        client.createEvent(param);
        return tempRef.get();
    }

    /**
     * 从真实事件设计页驱动「控件 → 参数 → 预览 → 落库」链路。
     *
     * <p>跳过 save() 的事件名输入弹窗，但 doInit/tempData/initPreview 与设计页保存走的是同一组方法，
     * 最后仍调用设计页保存使用的 client.alertEvent 契约。</p>
     */
    private static DBEvent alterEventFromDesign(cn.oyzh.fx.db.DBClient client, String database,
                                                String name, String value, boolean mysql) throws Throwable {
        DBEvent before = findEvent(client, database, name);
        assertTrue("设计页测试前事件不存在", before != null);
        AtomicReference<DBEvent> tempRef = new AtomicReference<>();
        runOnFx(() -> {
            Object tab = mysql ? new ShellMysqlEventDesignTab() : new ShellMariadbEventDesignTab();
            invoke(tab, "loadContent");
            Object controller = invoke(tab, "controller");
            RichTreeHolder holder = newDatabaseItem(client, database, mysql);
            setField(controller, "dbItem", holder.databaseItem);
            setField(controller, "event", before);
            setField(controller, "newData", false);
            invoke(controller, "doInit");

            Object definitionControl = getField(controller, "definition");
            String definition = "INSERT INTO `" + AUDIT + "` (`V`) VALUES ('" + value + "')";
            invoke(definitionControl, "text", definition);
            DBEvent temp = (DBEvent) invoke(controller, "tempData");
            assertTrue("设计页 UI 定义未流入事件参数: " + temp.getDefinition(),
                    definition.equals(temp.getDefinition()));
            tempRef.set(temp);

            invoke(controller, "initPreview");
            Object preview = getField(controller, "preview");
            String sql = (String) invoke(preview, "getTextTrim");
            assertTrue("设计页预览未包含新事件定义: " + sql, sql.contains("'" + value + "'"));
            return null;
        });
        DBEventAlertParam<DBEvent> param = new DBEventAlertParam<>(database, null);
        param.setEvent(tempRef.get());
        client.alertEvent(param);
        return tempRef.get();
    }

    private static RichTreeHolder newDatabaseItem(cn.oyzh.fx.db.DBClient client,
                                                  String database, boolean mysql) {
        if (mysql) {
            ShellMysqlTreeView treeView = new ShellMysqlTreeView();
            treeView.setClient((ShellMysqlClient) client);
            MysqlDatabase databaseObject = new MysqlDatabase();
            databaseObject.setName(database);
            return new RichTreeHolder(treeView, new ShellMysqlDatabaseTreeItem(databaseObject, treeView));
        }
        ShellMariadbTreeView treeView = new ShellMariadbTreeView();
        treeView.setClient((ShellMariadbClient) client);
        MariadbDatabase databaseObject = new MariadbDatabase();
        databaseObject.setName(database);
        return new RichTreeHolder(treeView, new ShellMariadbDatabaseTreeItem(databaseObject, treeView));
    }

    private static final class RichTreeHolder {
        private final RichTreeView treeView;
        private final ShellDBTreeItem databaseItem;

        private RichTreeHolder(RichTreeView treeView, ShellDBTreeItem databaseItem) {
            this.treeView = treeView;
            this.databaseItem = databaseItem;
        }
    }

    private static DBEvent newEvent(boolean mysql, String database, String name, String value) {
        DBEvent event = mysql ? new MysqlEvent() : new MariadbEvent();
        event.setDbName(database);
        event.setName(name);
        event.setType("EVERY");
        event.setIntervalValue(1);
        event.setIntervalField("SECOND");
        event.setDefinition("INSERT INTO `" + AUDIT + "` (`V`) VALUES ('" + value + "')");
        return event;
    }

    private static DBEvent findEvent(cn.oyzh.fx.db.DBClient client, String database, String name) {
        DBEventSelectParam param = new DBEventSelectParam(database, null, name);
        List<? extends DBEvent> events = client.selectEvents(param);
        return events.stream().filter(e -> name.equalsIgnoreCase(e.getName())).findFirst().orElse(null);
    }

    private static long countAudit(DbDriver d) {
        Object value = d.executeResult("SELECT COUNT(*) AS V FROM `" + AUDIT + "`")
                .getResults().get(0).getRecords().get(0).getValue("V");
        return value == null ? -1L : ((Number) value).longValue();
    }

    private static void waitFor(java.util.function.BooleanSupplier condition, long timeoutMillis) {
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            try {
                if (condition.getAsBoolean()) {
                    return;
                }
                Thread.sleep(200);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw rethrow(ex);
            }
        }
    }

    private static ShellMysqlClient openMysql() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MYSQL);
        connect.setHost(MYSQL_HOST + ":" + MYSQL_PORT);
        connect.setUser(MYSQL_USER);
        connect.setPassword(MYSQL_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(5);
        ShellMysqlClient client = new ShellMysqlClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static ShellMariadbClient openMariadb() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MARIADB);
        connect.setHost(MARIA_HOST + ":" + MARIA_PORT);
        connect.setUser(MARIA_USER);
        connect.setPassword(MARIA_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(5);
        ShellMariadbClient client = new ShellMariadbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }
}
