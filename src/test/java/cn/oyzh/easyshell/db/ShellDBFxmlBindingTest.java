package cn.oyzh.easyshell.db;

import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.fxml.FXML;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 集中化设计页的 FXML 与 Controller 对象绑定守卫。
 *
 * <p>覆盖统一视图页、统一函数/过程设计页、统一表设计页、14 个函数/过程方言高级面板、
 * 9 个表选项面板，以及视图集中化保留的 4 个方言高级面板。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class ShellDBFxmlBindingTest {

    private static final Pattern FX_ID = Pattern.compile("fx:id=\"([^\"]+)\"");
    private static final Pattern HANDLER = Pattern.compile("\\son\\w+=\"#(\\w+)\"");
    private static final Pattern XML_COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);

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
     * 所有集中化活动页均可加载，且 fx:id / @FXML 字段 / 事件方法一一对应
     */
    @Test
    public void allActiveFxmlBindingsAreValid() throws Throwable {
        for (String path : activeFxmlPaths()) {
            FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl(path));
            assertNotNull(path + " 加载失败", result.getNode());
            assertNotNull(path + " 缺少 Controller", result.getController());

            Object controller = result.getController();
            String source = stripXmlComments(readResource(path));

            Set<String> ids = new LinkedHashSet<>();
            Matcher idMatcher = FX_ID.matcher(source);
            while (idMatcher.find()) {
                String id = idMatcher.group(1);
                assertTrue(path + " 存在重复 fx:id: " + id, ids.add(id));
                assertNotNull(path + " 的 fx:id 无对应 Controller 字段: " + id,
                        findField(controller.getClass(), id));
            }

            Matcher handlerMatcher = HANDLER.matcher(source);
            while (handlerMatcher.find()) {
                String method = handlerMatcher.group(1);
                assertTrue(path + " 的事件方法不存在: " + method + "()",
                        hasMethod(controller.getClass(), method));
            }

            for (Field field : fieldsWithFxml(controller.getClass())) {
                field.setAccessible(true);
                assertNotNull(path + " 的 @FXML 字段未被注入: "
                                + field.getDeclaringClass().getSimpleName() + "." + field.getName(),
                        field.get(controller));
            }
        }
    }

    /**
     * 已归档停用的方言设计页必须保持全文注释，避免误加载
     */
    @Test
    public void retiredDesignFxmlRemainsCommented() throws Exception {
        for (String path : retiredFxmlPaths()) {
            String source = Files.readString(
                    Path.of("legacy/src/main/resources" + path), StandardCharsets.UTF_8);
            assertEquals(path + " 不应存在未注释的 fx:controller", -1,
                    stripXmlComments(source).indexOf("fx:controller"));
            assertTrue(path + " 应保留历史注释", source.contains("已停用"));
        }
    }

    private static List<String> activeFxmlPaths() {
        return List.of(
                "/tabs/db/view/shellDBViewDesignTab.fxml",
                "/tabs/db/routine/shellDBFunctionDesignTab.fxml",
                "/tabs/db/routine/shellDBProcedureDesignTab.fxml",
                "/tabs/db/table/shellDBTableDesignTab.fxml",
                "/tabs/mysql/table/shellMysqlTableOptions.fxml",
                "/tabs/mariadb/table/shellMariadbTableOptions.fxml",
                "/tabs/postgresql/table/shellPostgresqlTableOptions.fxml",
                "/tabs/oracle/table/shellOracleTableOptions.fxml",
                "/tabs/sqlserver/table/shellSqlServerTableOptions.fxml",
                "/tabs/db2/table/shellDb2TableOptions.fxml",
                "/tabs/dameng/table/shellDamengTableOptions.fxml",
                "/tabs/h2/table/shellH2TableOptions.fxml",
                "/tabs/sqlite/table/shellSqliteTableOptions.fxml",
                "/tabs/mysql/table/shellMysqlTableColumnExtra.fxml",
                "/tabs/mariadb/table/shellMariadbTableColumnExtra.fxml",
                "/tabs/postgresql/table/shellPostgresqlTableColumnExtra.fxml",
                "/tabs/oracle/table/shellOracleTableColumnExtra.fxml",
                "/tabs/sqlserver/table/shellSqlServerTableColumnExtra.fxml",
                "/tabs/db2/table/shellDb2TableColumnExtra.fxml",
                "/tabs/dameng/table/shellDamengTableColumnExtra.fxml",
                "/tabs/h2/table/shellH2TableColumnExtra.fxml",
                "/tabs/sqlite/table/shellSqliteTableColumnExtra.fxml",
                "/tabs/mysql/function/shellMysqlFunctionAdvanced.fxml",
                "/tabs/mysql/procedure/shellMysqlProcedureAdvanced.fxml",
                "/tabs/mariadb/function/shellMariadbFunctionAdvanced.fxml",
                "/tabs/mariadb/procedure/shellMariadbProcedureAdvanced.fxml",
                "/tabs/postgresql/function/shellPostgresqlFunctionAdvanced.fxml",
                "/tabs/postgresql/procedure/shellPostgresqlProcedureAdvanced.fxml",
                "/tabs/oracle/function/shellOracleFunctionAdvanced.fxml",
                "/tabs/oracle/procedure/shellOracleProcedureAdvanced.fxml",
                "/tabs/sqlserver/function/shellSqlServerFunctionAdvanced.fxml",
                "/tabs/sqlserver/procedure/shellSqlServerProcedureAdvanced.fxml",
                "/tabs/db2/function/shellDb2FunctionAdvanced.fxml",
                "/tabs/db2/procedure/shellDb2ProcedureAdvanced.fxml",
                "/tabs/dameng/function/shellDamengFunctionAdvanced.fxml",
                "/tabs/dameng/procedure/shellDamengProcedureAdvanced.fxml",
                "/tabs/mysql/view/shellMysqlViewAdvanced.fxml",
                "/tabs/mariadb/view/shellMariadbViewAdvanced.fxml",
                "/tabs/postgresql/view/shellPostgresqlViewAdvanced.fxml",
                "/tabs/oracle/view/shellOracleViewAdvanced.fxml",
                "/tabs/dameng/view/shellDamengViewAdvanced.fxml"
        );
    }

    private static List<String> retiredFxmlPaths() {
        List<String> paths = new ArrayList<>();
        for (String db : List.of("mysql", "mariadb", "postgresql", "oracle", "sqlserver", "db2", "dameng")) {
            paths.add("/tabs/" + db + "/view/shell" + cap(db) + "ViewDesignTab.fxml");
            paths.add("/tabs/" + db + "/function/shell" + cap(db) + "FunctionDesignTab.fxml");
            paths.add("/tabs/" + db + "/procedure/shell" + cap(db) + "ProcedureDesignTab.fxml");
        }
        paths.add("/tabs/h2/view/shellH2ViewDesignTab.fxml");
        paths.add("/tabs/sqlite/view/shellSqliteViewDesignTab.fxml");
        for (String db : List.of("mysql", "mariadb", "postgresql", "oracle", "sqlserver", "db2", "dameng", "h2", "sqlite")) {
            paths.add("/tabs/" + db + "/table/shell" + cap(db) + "TableDesignTab.fxml");
        }
        return paths;
    }

    private static String cap(String db) {
        return switch (db) {
            case "mysql" -> "Mysql";
            case "mariadb" -> "Mariadb";
            case "postgresql" -> "Postgresql";
            case "oracle" -> "Oracle";
            case "sqlserver" -> "SqlServer";
            case "db2" -> "Db2";
            case "dameng" -> "Dameng";
            case "h2" -> "H2";
            case "sqlite" -> "Sqlite";
            default -> throw new IllegalArgumentException(db);
        };
    }

    private static String readResource(String path) throws Exception {
        try (InputStream in = ShellDBFxmlBindingTest.class.getResourceAsStream(path)) {
            assertNotNull(path + " 资源不存在", in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String stripXmlComments(String source) {
        return XML_COMMENT.matcher(source).replaceAll("");
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // continue
            }
        }
        return null;
    }

    private static boolean hasMethod(Class<?> type, String name) {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<Field> fieldsWithFxml(Class<?> type) {
        List<Field> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (field.isAnnotationPresent(FXML.class) && seen.add(field.getName())) {
                    result.add(field);
                }
            }
        }
        return result;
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
        assertTrue("JavaFX task timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
