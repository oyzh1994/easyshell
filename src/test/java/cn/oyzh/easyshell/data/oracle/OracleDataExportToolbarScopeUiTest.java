package cn.oyzh.easyshell.data.oracle;

import cn.oyzh.easyshell.controller.db.data.ShellDBDataExportController;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.ui.ShellDataDBComboBox;
import cn.oyzh.easyshell.db.data.ui.ShellDataExportTableTableView;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Oracle「导出数据」未指定作用域入口（连接标签页工具栏）回归测试。
 * <p>
 * 此前 Oracle 适配器 defaultScope 返回 null，导出页在步骤 2 回退选中 ALL_USERS 排序首个系统用户
 * （如 ANONYMOUS），用户表列表为空。修复后默认选中登录用户同名模式并列出该模式下所有表，
 * 当前表节点预选仍保持正常。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class OracleDataExportToolbarScopeUiTest {

    private static final String SCHEMA_PASSWORD = "Easyshell2026";

    private static final String TABLE = "QA_EXPORT_T";

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        QaDefaults.loadDriver("ORACLE");
    }

    @Test
    public void toolbarExportDefaultsToLoginSchemaAndListsTables() throws Throwable {
        QaDefaults.Endpoint endpoint = QaDefaults.endpoint("ORACLE23");
        String schema = ("E23EXP" + Long.toUnsignedString(System.nanoTime(), 36).toUpperCase(Locale.ROOT));
        if (schema.length() > 30) {
            schema = schema.substring(0, 30);
        }
        String jdbcUrl = "jdbc:oracle:thin:@//" + endpoint.host() + ":" + endpoint.port() + "/" + endpoint.database();
        this.createSchema(jdbcUrl, endpoint, schema);
        ShellOracleClient client = null;
        try {
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.ORACLE);
            connect.setHost(endpoint.host() + ":" + endpoint.port());
            connect.setDatabase(endpoint.database());
            connect.setUser(schema);
            connect.setPassword(SCHEMA_PASSWORD);
            connect.setConnectTimeOut(10);
            client = new ShellOracleClient(connect);
            client.start(15000);
            assertTrue("Oracle 客户端连接失败", client.isConnected());
            try (Connection conn = client.connection(null, schema);
                 Statement statement = conn.createStatement()) {
                statement.execute("CREATE TABLE \"" + schema + "\".\"" + TABLE
                        + "\" (\"ID\" NUMBER(10) PRIMARY KEY, \"NAME\" VARCHAR2(32))");
            }
            ShellOracleClient exportClient = client;
            runOnFx(() -> {
                // 连接标签页工具栏入口：作用域与表名均为空
                ShellDataViewFactory.exportData(exportClient, null, null);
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
            String selectedScope = runOnFx(() -> {
                ShellDataDBComboBox database = (ShellDataDBComboBox) field(controller, "database");
                return database.getSelectedItem();
            });
            String scope = runOnFx(() -> (String) field(controller, "scope"));
            assertEquals("未指定作用域时应默认选中登录用户同名模式", schema, selectedScope);
            assertEquals("导出作用域应为登录用户同名模式", schema, scope);
            assertTrue("导出页应列出登录用户模式下的表，实际=" + names, names.contains(TABLE));
            assertTrue("导出页应只列出用户表而非系统表，实际=" + names,
                    names.stream().noneMatch(name -> name.startsWith("ALL_") || name.startsWith("DBA_")));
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
            this.dropSchema(jdbcUrl, endpoint, schema);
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

    private void createSchema(String jdbcUrl, QaDefaults.Endpoint endpoint, String schema) throws Exception {
        try (Connection connection = DriverManager.getConnection(jdbcUrl, endpoint.user(), endpoint.password());
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE USER \"" + schema + "\" IDENTIFIED BY \"" + SCHEMA_PASSWORD
                    + "\" DEFAULT TABLESPACE USERS TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            statement.execute("GRANT CREATE SESSION, CREATE TABLE TO \"" + schema + "\"");
        }
    }

    private void dropSchema(String jdbcUrl, QaDefaults.Endpoint endpoint, String schema) {
        try (Connection connection = DriverManager.getConnection(jdbcUrl, endpoint.user(), endpoint.password());
             Statement statement = connection.createStatement()) {
            statement.execute("DROP USER \"" + schema + "\" CASCADE");
        } catch (Exception ignored) {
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
