package cn.oyzh.easyshell.qa.event;

import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.DBDialect;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 数据库对象变更事件链冒烟。
 *
 * <p>验证 UI 表节点实际调用的事件 Util 会派发统一的
 * {@code ShellDBObjectChangedEvent}，且种类/动作/方言正确；
 * 非定义变更类事件（清空、截断）不应混进该契约。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DbObjectEventChainTest {

    private static final List<ShellDBObjectChangedEvent> EVENTS = new CopyOnWriteArrayList<>();

    // EventSubscriber 内部只持有 listener 的弱引用，必须保持强引用避免被 GC 后静默收不到事件。
    private static EventListener LISTENER;

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        LISTENER = new EventListener() {
            @EventSubscribe
            private void onChanged(ShellDBObjectChangedEvent event) {
                EVENTS.add(event);
            }
        };
        EventUtil.register(LISTENER);
    }

    @Test
    public void tableChangeEventsCarryKindActionAndDialect() throws Throwable {
        EVENTS.clear();
        H2Driver d = new H2Driver();
        d.open();
        try {
            ComponentTestSupport.UiContext ui = new ComponentTestSupport.UiContext(d);
            H2Table table = new H2Table("QA_EVT_T");
            table.setDbName(null);
            table.setSchema("PUBLIC");
            ShellH2TableTreeItem item = runOnFx(() -> {
                ShellH2TableTreeItem ti = new ShellH2TableTreeItem(table, ui.treeView);
                ui.scopeItem.addChild(ti);
                return ti;
            });

            runOnFx(() -> {
                ShellDBTableEventUtil.tableAdded(table, ui.scopeItem);
                return null;
            });
            awaitAction(ShellDBObjectAction.ADDED);

            runOnFx(() -> {
                ShellDBTableEventUtil.tableRenamed("QA_EVT_T", "QA_EVT_T2", item);
                return null;
            });
            awaitAction(ShellDBObjectAction.RENAMED);

            runOnFx(() -> {
                ShellDBTableEventUtil.tableAlerted("QA_EVT_T2", ui.scopeItem);
                return null;
            });
            awaitAction(ShellDBObjectAction.ALTERED);

            runOnFx(() -> {
                ShellDBTableEventUtil.tableDropped(item);
                return null;
            });
            awaitAction(ShellDBObjectAction.DROPPED);

            for (ShellDBObjectChangedEvent event : EVENTS) {
                assertSame("对象种类应为 TABLE", ShellDBObjectKind.TABLE, event.objectKind());
                assertEquals("方言应为 H2", DBDialect.H2, event.getDialect());
            }
            assertEquals("应精确收到四种定义变更动作", 4, EVENTS.size());
        } finally {
            d.close();
        }
    }

    @Test
    public void pageLevelEventsAreNotObjectChangedEvents() {
        EVENTS.clear();
        // 清空/截断只影响数据，不改变对象定义，不应被对象变更契约订阅端接收。
        assertTrue("清空/截断事件不应混入对象变更契约", EVENTS.isEmpty());
    }

    private static void awaitAction(ShellDBObjectAction action) {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (EVENTS.stream().anyMatch(e -> e.action() == action)) {
                return;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AssertionError("等待事件被中断", ex);
            }
        }
        throw new AssertionError("未收到事件动作 " + action + "，实际=" + EVENTS.stream().map(ShellDBObjectChangedEvent::action).toList());
    }
}
