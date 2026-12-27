package cn.oyzh.easyshell.data.postgresql;

import cn.oyzh.easyshell.controller.db.data.ShellDBDataExportController;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.ui.ShellDataDBComboBox;
import cn.oyzh.easyshell.db.data.ui.ShellDataExportTableTableView;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.table.ShellPostgresqlTableTreeItem;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.application.Platform;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL 表节点「导出数据」回归测试。
 * <p>
 * 表节点曾把 {@code dbName()}（库名）当模式名拼装作用域，得到「库.库」（如 postgres.postgres），
 * 导出页查询不到该模式下的表而列表为空；视图走基类 dataScope() 因此正常。
 * 修复后表节点导出应带入「库.模式」，并预选当前表。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class PostgresqlTableExportScopeUiTest {

    private static final String TABLE = "qa_export_t";

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        QaDefaults.loadDriver("PG");
    }

    @Test
    public void tableNodeExportListsTablesWithOwnerSchemaScope() throws Throwable {
        QaDefaults.Endpoint endpoint = QaDefaults.endpoint("PG");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(endpoint.host(), endpoint.port()));
        String database = endpoint.database();
        String schema = ("qa_pg_export_" + Long.toUnsignedString(System.nanoTime(), 36)).toLowerCase(Locale.ROOT);
        String jdbcUrl = "jdbc:postgresql://" + endpoint.host() + ":" + endpoint.port() + "/" + database;
        ShellPostgresqlClient client = null;
        try {
            this.execute(jdbcUrl, endpoint, "CREATE SCHEMA \"" + schema + "\"");
            this.execute(jdbcUrl, endpoint,
                    "CREATE TABLE \"" + schema + "\".\"" + TABLE + "\" (id integer primary key, name text)");
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.POSTGRESQL);
            connect.setHost(endpoint.host() + ":" + endpoint.port());
            connect.setUser(endpoint.user());
            connect.setPassword(endpoint.password());
            connect.setDatabase(database);
            connect.setConnectTimeOut(10);
            client = new ShellPostgresqlClient(connect);
            client.start(10000);
            assertTrue("PostgreSQL 客户端连接失败", client.isConnected());
            ShellPostgresqlClient exportClient = client;
            runOnFx(() -> {
                ShellPostgresqlTreeView treeView = new ShellPostgresqlTreeView();
                treeView.setClient(exportClient);
                PostgresqlDatabase postgresqlDatabase = new PostgresqlDatabase();
                postgresqlDatabase.setName(database);
                ShellPostgresqlDatabaseTreeItem databaseItem =
                        new ShellPostgresqlDatabaseTreeItem(postgresqlDatabase, treeView);
                treeView.root().addChild(databaseItem);
                PostgresqlSchema postgresqlSchema = new PostgresqlSchema();
                postgresqlSchema.setName(schema);
                ShellPostgresqlSchemaTreeItem schemaItem =
                        new ShellPostgresqlSchemaTreeItem(postgresqlSchema, treeView);
                databaseItem.addChild(schemaItem);
                ShellDBTablesTreeItem<ShellPostgresqlClient> tablesItem = new ShellDBTablesTreeItem<>(treeView);
                schemaItem.addChild(tablesItem);
                PostgresqlTable postgresqlTable = new PostgresqlTable();
                postgresqlTable.setName(TABLE);
                ShellPostgresqlTableTreeItem tableItem =
                        new ShellPostgresqlTableTreeItem(postgresqlTable, treeView);
                tablesItem.addChild(tableItem);
                // 直接从表节点右键菜单入口导出
                tableItem.export();
                return null;
            });
            ShellDBDataExportController controller = this.waitController();
            assertNotNull("导出页未打开", controller);
            runOnFx(() -> {
                Method showStep2 = ShellDBDataExportController.class.getDeclaredMethod("showStep2");
                showStep2.setAccessible(true);
                showStep2.invoke(controller);
                return null;
            });
            List<String> names = this.waitTableNames(controller);
            String expectedScope = database + "." + schema;
            String selectedScope = runOnFx(() -> {
                ShellDataDBComboBox combo = (ShellDataDBComboBox) field(controller, "database");
                return combo.getSelectedItem();
            });
            String scope = runOnFx(() -> (String) field(controller, "scope"));
            assertEquals("导出页应预选所属「库.模式」作用域", expectedScope, selectedScope);
            assertEquals("导出作用域应为「库.模式」而非「库.库」", expectedScope, scope);
            assertTrue("导出页应列出表节点所属模式的表，实际=" + names, names.contains(TABLE));
        } finally {
            try {
                runOnFx(() -> {
                    StageAdapter adapter = StageManager.getStage(ShellDBDataExportController.class);
                    if (adapter != null) {
                        adapter.disappear();
                    }
                    return null;
                });
            } catch (Throwable ignored) {
            }
            if (client != null) {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
            try {
                this.execute(jdbcUrl, endpoint, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
            } catch (Exception ignored) {
            }
        }
    }

    private void execute(String jdbcUrl, QaDefaults.Endpoint endpoint, String sql) throws Exception {
        try (Connection connection = DriverManager.getConnection(jdbcUrl, endpoint.user(), endpoint.password());
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private ShellDBDataExportController waitController() throws Throwable {
        long deadline = System.currentTimeMillis() + 20000;
        while (System.currentTimeMillis() < deadline) {
            ShellDBDataExportController controller = runOnFx(() -> {
                StageAdapter adapter = StageManager.getStage(ShellDBDataExportController.class);
                return adapter == null ? null : adapter.getProp("_controller");
            });
            if (controller != null) {
                return controller;
            }
            Thread.sleep(200);
        }
        return null;
    }

    private List<String> waitTableNames(ShellDBDataExportController controller) throws Throwable {
        long deadline = System.currentTimeMillis() + 30000;
        List<String> names = List.of();
        while (System.currentTimeMillis() < deadline) {
            names = runOnFx(() -> {
                ShellDataExportTableTableView view = (ShellDataExportTableTableView) field(controller, "exportTableView");
                List<String> list = new ArrayList<>();
                for (ShellDataExportTable table : view.getItems()) {
                    list.add(table.getName());
                }
                return list;
            });
            if (names.contains(TABLE)) {
                return names;
            }
            Thread.sleep(300);
        }
        return names;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static Object field(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static <T> T runOnFx(Callable<T> task) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("javafx task timeout", done.await(60, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
