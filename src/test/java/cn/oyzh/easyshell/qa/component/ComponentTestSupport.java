package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbySchema;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.derby.ShellDerbyTreeView;
import cn.oyzh.easyshell.trees.derby.schema.ShellDerbySchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.trees.hsqldb.schema.ShellHsqldbSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.application.Platform;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵的公共脚手架：真实 JavaFX 树作用域、反射入口、SQL 回读助手。
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class ComponentTestSupport {

    private ComponentTestSupport() {
    }

    /** 真实 JavaFX 树上下文（H2 用模式节点，SQLite 用根节点作为作用域）。 */
    public static final class UiContext {
        public final DbDriver driver;
        public final RichTreeView treeView;
        public final ShellDBTreeItem scopeItem;

        public UiContext(DbDriver driver) {
            this.driver = driver;
            if ("h2".equals(driver.id())) {
                ShellH2TreeView view = new ShellH2TreeView();
                view.setClient((ShellH2Client) driver.client());
                H2Schema schema = ((ShellH2Client) driver.client()).schema(null, "PUBLIC");
                ShellH2SchemaTreeItem schemaItem = new ShellH2SchemaTreeItem(schema, view);
                view.root().addChild(schemaItem);
                this.treeView = view;
                this.scopeItem = schemaItem;
            } else if ("hsqldb".equals(driver.id())) {
                ShellHsqldbTreeView view = new ShellHsqldbTreeView();
                view.setClient((ShellHsqldbClient) driver.client());
                HsqldbSchema schema = ((ShellHsqldbClient) driver.client()).schema(null, "PUBLIC");
                ShellHsqldbSchemaTreeItem schemaItem = new ShellHsqldbSchemaTreeItem(schema, view);
                view.root().addChild(schemaItem);
                this.treeView = view;
                this.scopeItem = schemaItem;
            } else if ("derby".equals(driver.id())) {
                ShellDerbyTreeView view = new ShellDerbyTreeView();
                view.setClient((ShellDerbyClient) driver.client());
                DerbySchema schema = ((ShellDerbyClient) driver.client()).schema(null, driver.schema());
                ShellDerbySchemaTreeItem schemaItem = new ShellDerbySchemaTreeItem(schema, view);
                view.root().addChild(schemaItem);
                this.treeView = view;
                this.scopeItem = schemaItem;
            } else {
                ShellSqliteTreeView view = new ShellSqliteTreeView();
                view.setClient((ShellSqliteClient) driver.client());
                this.treeView = view;
                this.scopeItem = view.root();
            }
        }
    }

    public static <T> T runOnFx(Callable<T> task) {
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
        try {
            assertTrue("JavaFX UI 任务超时", done.await(30, TimeUnit.SECONDS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AssertionError("JavaFX UI 任务被中断", ex);
        }
        if (error.get() != null) {
            Throwable ex = error.get();
            if (ex instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (ex instanceof Error assertionError) {
                throw assertionError;
            }
            throw new AssertionError("JavaFX UI 任务失败: " + ex, ex);
        }
        return result.get();
    }

    public static Object getField(Object target, String name) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                // 继续向父类查找
            }
        }
        throw new NoSuchFieldException(target.getClass().getName() + "." + name);
    }

    public static void setField(Object target, String name, Object value) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
                // 继续向父类查找
            }
        }
        throw new NoSuchFieldException(target.getClass().getName() + "." + name);
    }

    public static Object invoke(Object target, String name, Object... args) throws Exception {
        Method method = findMethod(target.getClass(), name, args);
        method.setAccessible(true);
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        }
    }

    private static Method findMethod(Class<?> type, String name, Object... args) throws NoSuchMethodException {
        Class<?>[] parameterTypes = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            parameterTypes[i] = args[i] == null ? Object.class : args[i].getClass();
        }
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != args.length) {
                    continue;
                }
                Class<?>[] declared = method.getParameterTypes();
                boolean matched = true;
                for (int i = 0; i < declared.length; i++) {
                    if (!declared[i].isAssignableFrom(parameterTypes[i])) {
                        matched = false;
                        break;
                    }
                }
                if (matched) {
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }

    public static RuntimeException rethrow(Throwable ex) {
        if (ex instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        if (ex instanceof Error error) {
            throw error;
        }
        throw new AssertionError(ex);
    }

    public static boolean exists(DbDriver d, String table) {
        DBQueryResults<? extends DBQueryResult> results = d.executeResult(
                "SELECT COUNT(*) AS \"V\" FROM \"" + table + "\"");
        return results.isSuccess() && !results.getResults().isEmpty();
    }

    public static long count(DbDriver d, String table) {
        Object value = scalar(d, "SELECT COUNT(*) AS \"V\" FROM \"" + table + "\"");
        return value == null ? -1L : ((Number) value).longValue();
    }

    public static Object scalar(DbDriver d, String sql) {
        DBQueryResults<? extends DBQueryResult> results = d.executeResult(sql);
        assertTrue("SQL 查询失败: " + sql + " -> " + results.getErrMsg(), results.isSuccess());
        assertTrue("SQL 查询没有结果: " + sql, results.getResults() != null && !results.getResults().isEmpty());
        DBQueryResult result = results.getResults().get(0);
        assertTrue("SQL 查询没有记录: " + sql, result.getRecords() != null && !result.getRecords().isEmpty());
        return result.getRecords().get(0).getValue("V");
    }
}
