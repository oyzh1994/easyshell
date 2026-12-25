package cn.oyzh.easyshell.db.event;

import cn.oyzh.easyshell.fx.db.event.ShellDBEventIntervalTypeCombobox;
import cn.oyzh.easyshell.fx.db.event.ShellDBEventOnCompletionCombobox;
import cn.oyzh.easyshell.fx.db.event.ShellDBEventStatusCombobox;
import cn.oyzh.easyshell.mariadb.object.MariadbEvent;
import cn.oyzh.easyshell.mariadb.generator.event.MariadbEventCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.object.MysqlEvent;
import cn.oyzh.easyshell.mysql.generator.event.MysqlEventCreateSqlGenerator;
import cn.oyzh.easyshell.tabs.db.event.ShellDBEventDesignTabController;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBEventCreateSqlGenerator;

/**
 * 统一事件设计页的 FXML、公共控件与方言 SQL 分派测试。
 *
 * @author oyzh
 * @since 2026-12-15
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ShellDBEventDesignUiTest {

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
     * 公共事件设计页 FXML 可加载，且 controller 类型正确
     */
    @Test
    public void unifiedEventFxmlLoads() throws Throwable {
        FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/db/event/shellDBEventDesignTab.fxml"));
        assertNotNull(result.getNode());
        assertTrue(result.getController() instanceof ShellDBEventDesignTabController);
    }

    /**
     * 公共事件控件被 FXMLLoader 正确注入（三个调度下拉 + 预览编辑器）
     */
    @Test
    public void publicEventControlsInjected() throws Throwable {
        FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/db/event/shellDBEventDesignTab.fxml"));
        Object controller = result.getController();
        assertTrue(field(controller, "onetimeIntervalType") instanceof ShellDBEventIntervalTypeCombobox);
        assertTrue(field(controller, "loopIntervalType") instanceof ShellDBEventIntervalTypeCombobox);
        assertTrue(field(controller, "status") instanceof ShellDBEventStatusCombobox);
        assertTrue(field(controller, "onCompletion") instanceof ShellDBEventOnCompletionCombobox);
        assertNotNull("预览编辑器未注入", field(controller, "preview"));
        assertNotNull("定义页签未注入", field(controller, "definitionTab"));
    }

    /**
     * MySQL/MariaDB 事件对象方言正确，SQL 预览生成器按方言产出目标事件
     */
    @Test
    public void dialectEventObjectAndSql() {
        assertEquals(DBDialect.MYSQL, new MysqlEvent().getDialect());
        assertEquals(DBDialect.MARIADB, new MariadbEvent().getDialect());

        DBEvent mysqlEvent = new MysqlEvent();
        mysqlEvent.setDbName("demo");
        mysqlEvent.setName("evt_mysql");
        mysqlEvent.setDefinition("DO 1");
        DBEventCreateParam<DBEvent> mysqlParam = new DBEventCreateParam<>("demo", null);
        mysqlParam.setEvent(mysqlEvent);
        String mysqlSql = DBEventCreateSqlGenerator.generateSqlSingle(mysqlParam, MysqlEventCreateSqlGenerator.class);
        assertTrue("MySQL 预览未含目标事件: " + mysqlSql, mysqlSql.contains("evt_mysql"));

        DBEvent mariadbEvent = new MariadbEvent();
        mariadbEvent.setDbName("demo");
        mariadbEvent.setName("evt_mariadb");
        mariadbEvent.setDefinition("DO 1");
        DBEventCreateParam<DBEvent> mariadbParam = new DBEventCreateParam<>("demo", null);
        mariadbParam.setEvent(mariadbEvent);
        String mariadbSql = DBEventCreateSqlGenerator.generateSqlSingle(mariadbParam, MariadbEventCreateSqlGenerator.class);
        assertTrue("MariaDB 预览未含目标事件: " + mariadbSql, mariadbSql.contains("evt_mariadb"));
    }

    /**
     * 旧 MySQL/MariaDB 事件设计页与控件已归档到 legacy 并按原结构全文注释（防回退）
     */
    @Test
    public void oldEventDesignFilesFullyCommented() throws Exception {
        String[] javaPaths = {
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/mysql/event/ShellMysqlEventDesignTab.java",
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/mysql/event/ShellMysqlEventDesignTabController.java",
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/mariadb/event/ShellMariadbEventDesignTab.java",
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/mariadb/event/ShellMariadbEventDesignTabController.java",
                "legacy/src/main/java/cn/oyzh/easyshell/fx/mysql/event/ShellMysqlEventIntervalTypeCombobox.java",
                "legacy/src/main/java/cn/oyzh/easyshell/fx/mariadb/event/ShellMariadbEventStatusCombobox.java",
        };
        for (String path : javaPaths) {
            String firstLine = Files.readAllLines(Paths.get(path)).get(0);
            assertTrue(path + " 未全文注释", firstLine.startsWith("// 已停用：事件设计页"));
        }
        String[] fxmlPaths = {
                "legacy/src/main/resources/tabs/mysql/event/shellMysqlEventDesignTab.fxml",
                "legacy/src/main/resources/tabs/mariadb/event/shellMariadbEventDesignTab.fxml",
        };
        for (String path : fxmlPaths) {
            String firstLine = Files.readAllLines(Paths.get(path)).get(0);
            assertTrue(path + " 未全文注释", firstLine.startsWith("<!-- 已停用：事件设计页"));
        }
    }

    private static Object field(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }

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
}
