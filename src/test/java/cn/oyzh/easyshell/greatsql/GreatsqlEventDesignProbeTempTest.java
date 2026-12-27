package cn.oyzh.easyshell.greatsql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.db.event.ShellEventTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.greatsql.object.GreatsqlEvent;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertTrue;

/**
 * GreatsqlEventDesignProbeTempTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class GreatsqlEventDesignProbeTempTest {

    @Test
    public void probe() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellGreatsqlColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost("127.0.0.1:13307");
        connect.setUser("root");
        connect.setPassword("greatsql@2026");
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellGreatsqlClient client = new ShellGreatsqlClient(connect);
        client.start(5000);

        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));

        AtomicReference<Throwable> err = new AtomicReference<>();
        AtomicReference<String> out = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/event/shellDBEventDesignTab.fxml");
                Object controller = result.getController();
                GreatsqlEvent ev = new GreatsqlEvent();
                ev.setDbName("demo");
                ev.setName("ev_demo_cleanup");
                set(controller, "target", new Target(client));
                set(controller, "event", ev);
                invoke(controller, "doInit");
                Object definition = get(controller, "definition");
                out.set("definitionClass=" + (definition == null ? null : definition.getClass().getName())
                        + " text=[" + ((ShellQueryEditor) definition).getText() + "]");
                Object event = get(controller, "event");
                out.set(out.get() + " eventDef=[" + ((GreatsqlEvent) event).getDefinition() + "]");
            } catch (Throwable ex) {
                err.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS));
        System.out.println("PROBE-UI " + out.get());
        if (err.get() != null) {
            JulLog.error("Exception caught", err.get());
        }
        client.close();
        if (err.get() != null) {
            throw err.get();
        }
    }

    private static Object get(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static void invoke(Object target, String name) throws Exception {
        Method method = target.getClass().getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(target);
    }

    private static class Target implements ShellEventTarget<ShellGreatsqlClient> {
        private final ShellGreatsqlClient client;

        private Target(ShellGreatsqlClient client) {
            this.client = client;
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.GREATSQL;
        }

        @Override
        public ShellGreatsqlClient client() {
            return client;
        }

        @Override
        public String dbName() {
            return "demo";
        }

        @Override
        public String schema() {
            return null;
        }

        @Override
        public String connectName() {
            return "docker-greatsql";
        }

        @Override
        public String userName() {
            return "root";
        }

        @Override
        public ShellDBEventsTreeItem<ShellGreatsqlClient> getEventTypeChild() {
            return null;
        }
    }
}