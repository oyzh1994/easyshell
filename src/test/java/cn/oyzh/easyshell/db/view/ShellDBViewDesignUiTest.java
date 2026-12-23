package cn.oyzh.easyshell.db.view;

import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewAdvanced;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 统一视图设计页的 FXML 与方言高级特性映射测试。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellDBViewDesignUiTest {

    /**
     * 启动 JavaFX
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 公共视图设计页可正常加载，控制器包含统一注释页
     */
    @Test
    public void unifiedViewDesignFxmlLoads() throws Throwable {
        FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/db/view/shellDBViewDesignTab.fxml"));
        assertNotNull(result.getNode());
        assertTrue(result.getController() instanceof ShellDBViewDesignTabController);
    }

    /**
     * 五个方言的高级特性面板均可动态加载
     */
    @Test
    public void advancedPanelsLoad() throws Throwable {
        List<String> paths = List.of(
                "/tabs/mysql/view/shellMysqlViewAdvanced.fxml",
                "/tabs/mariadb/view/shellMariadbViewAdvanced.fxml",
                "/tabs/postgresql/view/shellPostgresqlViewAdvanced.fxml",
                "/tabs/oracle/view/shellOracleViewAdvanced.fxml",
                "/tabs/dameng/view/shellDamengViewAdvanced.fxml"
        );
        for (String path : paths) {
            FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl(path));
            assertNotNull(path, result.getNode());
            assertTrue(path, result.getController() instanceof ShellDBViewAdvanced);
        }
    }

    /**
     * 高级特性按方言映射，其余方言不展示高级特性 Tab
     */
    @Test
    public void advancedFxmlMapping() {
        org.junit.Assert.assertEquals("/tabs/mysql/view/shellMysqlViewAdvanced.fxml",
                target(DBDialect.MYSQL).viewAdvancedFxml());
        org.junit.Assert.assertEquals("/tabs/mariadb/view/shellMariadbViewAdvanced.fxml",
                target(DBDialect.MARIADB).viewAdvancedFxml());
        org.junit.Assert.assertEquals("/tabs/postgresql/view/shellPostgresqlViewAdvanced.fxml",
                target(DBDialect.POSTGRESQL).viewAdvancedFxml());
        org.junit.Assert.assertEquals("/tabs/oracle/view/shellOracleViewAdvanced.fxml",
                target(DBDialect.ORACLE).viewAdvancedFxml());
        org.junit.Assert.assertEquals("/tabs/dameng/view/shellDamengViewAdvanced.fxml",
                target(DBDialect.DAMENG).viewAdvancedFxml());
        for (DBDialect dialect : List.of(DBDialect.SQLSERVER, DBDialect.DB2,
                DBDialect.H2, DBDialect.SQLITE)) {
            assertNull(dialect.name(), target(dialect).viewAdvancedFxml());
        }
    }

    /**
     * 高级特性控制器归位到各自方言 view 包，公共 db/view 只保留契约与页面
     */
    @Test
    public void advancedControllersLiveInDialectPackages() {
        List<String> controllerPaths = List.of(
                "src/main/java/cn/oyzh/easyshell/tabs/mysql/view/ShellMysqlViewAdvancedController.java",
                "src/main/java/cn/oyzh/easyshell/tabs/mariadb/view/ShellMariadbViewAdvancedController.java",
                "src/main/java/cn/oyzh/easyshell/tabs/postgresql/view/ShellPostgresqlViewAdvancedController.java",
                "src/main/java/cn/oyzh/easyshell/tabs/oracle/view/ShellOracleViewAdvancedController.java",
                "src/main/java/cn/oyzh/easyshell/tabs/dameng/view/ShellDamengViewAdvancedController.java"
        );
        for (String path : controllerPaths) {
            assertTrue("方言高级控制器缺失: " + path,
                    java.nio.file.Files.isRegularFile(java.nio.file.Paths.get(path)));
        }
        String commonDir = "src/main/java/cn/oyzh/easyshell/tabs/db/view";
        String[] commonFiles = new java.io.File(commonDir).list();
        assertNotNull(commonFiles);
        for (String name : commonFiles) {
            assertFalse("公共 db/view 不应含方言高级控制器: " + name,
                    name.contains("ViewAdvancedController"));
        }
    }

    /**
     * 事件总线全局广播：走 onViewDesign 的方言 TabPane 必须按方言隔离，
     * 否则多连接混开时一处触发会让所有 TabPane 同时打开视图设计页。
     */
    @Test
    public void viewDesignEventIsDialectIsolated() throws Exception {
        List<String> tabPanes = List.of(
                "src/main/java/cn/oyzh/easyshell/tabs/mysql/ShellMysqlTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/mariadb/ShellMariadbTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/postgresql/ShellPostgresqlTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/oracle/ShellOracleTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/sqlserver/ShellSqlServerTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/db2/ShellDb2TabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/dameng/ShellDamengTabPane.java"
        );
        for (String path : tabPanes) {
            String source = java.nio.file.Files.readString(java.nio.file.Paths.get(path));
            int start = source.indexOf("void onViewDesign(");
            assertTrue(path + " 缺少 onViewDesign", start >= 0);
            int end = source.indexOf("\n    }", start);
            assertTrue(path + " 的 onViewDesign 结构异常", end > start);
            String method = source.substring(start, end);
            assertTrue(path + " 的 onViewDesign 未按方言隔离",
                    method.contains("target.getDialect() != this.getDialect()"));
        }
    }

    /**
     * H2 / SQLite 与其余 JDBC 方言一样纳入统一页：定义编辑器与 SQL 生成器齐备
     */
    @Test
    public void h2AndSqliteAreFullyIntegrated() {
        List<DBDialect> allJdbc = List.of(DBDialect.MYSQL, DBDialect.MARIADB, DBDialect.POSTGRESQL,
                DBDialect.ORACLE, DBDialect.SQLSERVER, DBDialect.DB2, DBDialect.DAMENG,
                DBDialect.H2, DBDialect.SQLITE);
        for (DBDialect dialect : allJdbc) {
            assertNotNull(dialect.name() + " 缺少定义编辑器", target(dialect).newViewDefinitionEditor());
        }
    }

    /**
     * 视图注释能力按方言映射：MySQL/MariaDB/H2/SQLite 不支持视图注释；
     * 其余支持 COMMENT ON VIEW/TABLE 或扩展属性的方言保留注释。
     */
    @Test
    public void viewCommentSupportFollowsDialect() {
        for (DBDialect dialect : List.of(DBDialect.MYSQL, DBDialect.MARIADB,
                DBDialect.H2, DBDialect.SQLITE)) {
            assertFalse(dialect.name() + " 不应声明支持视图注释",
                    target(dialect).supportViewComment());
        }
        for (DBDialect dialect : List.of(DBDialect.POSTGRESQL, DBDialect.ORACLE,
                DBDialect.SQLSERVER, DBDialect.DB2, DBDialect.DAMENG)) {
            assertTrue(dialect.name() + " 应支持视图注释",
                    target(dialect).supportViewComment());
        }
    }

    /**
     * 不支持视图注释的方言加载设计页后应移除注释页签，支持的方言保留
     */
    @Test
    public void commentTabVisibilityFollowsTarget() throws Throwable {
        AtomicReference<ShellDBViewDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/view/shellDBViewDesignTab.fxml");
            ShellDBViewDesignTabController controller = (ShellDBViewDesignTabController) result.getController();
            controllerRef.set(controller);
            Field targetField = field("target");
            Field commentTabField = field("commentTab");
            Field tabPaneField = field("tabPane");

            targetField.set(controller, target(DBDialect.MYSQL));
            invokeNoArg(controller, "initCommentTab");
            return null;
        });
        // RichTabPane#removeTab 异步执行，切到下一个 FX 回调再断言移除结果
        runOnFx(() -> null);
        runOnFx(() -> {
            ShellDBViewDesignTabController controller = controllerRef.get();
            Field commentTabField = field("commentTab");
            assertFalse("MySQL 不应展示注释页签",
                    containsTab(controller, field("tabPane"), commentTabField));
            return null;
        });

        AtomicReference<ShellDBViewDesignTabController> pgRef = new AtomicReference<>();
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/view/shellDBViewDesignTab.fxml");
            ShellDBViewDesignTabController controller = (ShellDBViewDesignTabController) result.getController();
            pgRef.set(controller);
            Field targetField = field("target");
            targetField.set(controller, target(DBDialect.POSTGRESQL));
            invokeNoArg(controller, "initCommentTab");
            return null;
        });
        runOnFx(() -> {
            assertTrue("PostgreSQL 应保留注释页签",
                    containsTab(pgRef.get(), field("tabPane"), field("commentTab")));
            return null;
        });
    }

    /**
     * 反射调用无参私有方法
     */
    private static void invokeNoArg(Object target, String name) throws Exception {
        Method method = ShellDBViewDesignTabController.class.getDeclaredMethod(name);
        method.setAccessible(true);
        try {
            method.invoke(target);
        } catch (java.lang.reflect.InvocationTargetException ex) {
            if (ex.getCause() instanceof Error error) {
                throw error;
            }
            if (ex.getCause() instanceof Exception exception) {
                throw exception;
            }
            throw ex;
        }
    }

    /**
     * 高级特性页签按目标方言显示或移除
     */
    @Test
    public void advancedTabVisibilityFollowsTarget() throws Throwable {
        AtomicReference<ShellDBViewDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/view/shellDBViewDesignTab.fxml");
            ShellDBViewDesignTabController controller = (ShellDBViewDesignTabController) result.getController();
            controllerRef.set(controller);
            Field targetField = field("target");
            Field advancedField = field("advanced");
            Field advancedTabField = field("advancedTab");
            Field tabPaneField = field("tabPane");
            Method initAdvanced = ShellDBViewDesignTabController.class.getDeclaredMethod("initAdvancedPane");
            initAdvanced.setAccessible(true);

            targetField.set(controller, target(DBDialect.MYSQL));
            initAdvanced.invoke(controller);
            assertTrue("MySQL 应保留高级特性页签", containsAdvancedTab(controller, tabPaneField, advancedTabField));
            assertNotNull("MySQL 高级特性面板未加载", advancedField.get(controller));

            targetField.set(controller, target(DBDialect.DAMENG));
            initAdvanced.invoke(controller);
            assertTrue("达梦应保留高级特性页签", containsAdvancedTab(controller, tabPaneField, advancedTabField));
            assertNotNull("达梦高级特性面板未加载", advancedField.get(controller));
            return null;
        });
    }

    /**
     * 获取控制器私有字段
     */
    private static Field field(String name) throws Exception {
        Field field = ShellDBViewDesignTabController.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    /**
     * 判断高级特性页签是否仍在页签面板中
     */
    private static boolean containsAdvancedTab(ShellDBViewDesignTabController controller,
                                               Field tabPaneField,
                                               Field advancedTabField) throws Exception {
        return containsTab(controller, tabPaneField, advancedTabField);
    }

    /**
     * 判断指定页签是否仍在页签面板中
     */
    private static boolean containsTab(ShellDBViewDesignTabController controller,
                                       Field tabPaneField,
                                       Field tabField) throws Exception {
        RichTabPane tabPane = (RichTabPane) tabPaneField.get(controller);
        FixedTab tab = (FixedTab) tabField.get(controller);
        return tabPane.getTabs().contains(tab);
    }

    /**
     * 在 FX 线程执行加载
     */
    private static <T> T runOnFx(java.util.concurrent.Callable<T> task) throws Throwable {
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
        assertTrue("JavaFX task timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    /**
     * 构造只回答方言的测试目标
     */
    private static <C extends ShellBaseClient & DBClient> ShellViewTarget<C> target(DBDialect dialect) {
        return new ShellViewTarget<C>() {
            @Override
            public C client() {
                return null;
            }

            @Override
            public String dbName() {
                return "db";
            }

            @Override
            public String schema() {
                return "schema";
            }

            @Override
            public String connectName() {
                return "conn";
            }

            @Override
            public ShellDBViewsTreeItem<?> getViewTypeChild() {
                return null;
            }

            @Override
            public DBView newView() {
                return null;
            }

            @Override
            public DBDialect getDialect() {
                return dialect;
            }
        };
    }
}
