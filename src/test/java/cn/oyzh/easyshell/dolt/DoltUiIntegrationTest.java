package cn.oyzh.easyshell.dolt;

import cn.oyzh.easyshell.db.event.ShellEventTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.dolt.object.DoltEvent;
import cn.oyzh.easyshell.dolt.object.DoltTrigger;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryEditor;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBParamModeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DoltSVGGlyph;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Dolt 专用协议 UI 入口冒烟测试。
 *
 * <p>验证连接入口、数据库弹窗、主内容页与公共设计片段都能由 Dolt 专用 FXML 正常加载，
 * 并且连接入口和树节点使用的图标类型是 {@link DoltSVGGlyph}。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DoltUiIntegrationTest {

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

    @Test
    public void doltGlyphAndOsTypeMapping() throws Throwable {
        onFx(() -> {
            DoltSVGGlyph glyph = new DoltSVGGlyph();
            assertNotNull("Dolt SVG glyph resource should exist", glyph.getUrl());
            assertTrue("Dolt glyph should load Dolt.svg", glyph.getUrl().endsWith("Dolt.svg"));
            assertTrue("dolt os type must map to DoltSVGGlyph",
                    ShellOsTypeComboBox.getGlyph("dolt") instanceof DoltSVGGlyph);
            assertTrue("DOLT prototype must use dolt os type",
                    ShellPrototype.DOLT.equalsIgnoreCase("dolt"));
        });
    }

    @Test
    public void activeDoltPagesLoad() throws Throwable {
        Map<String, String> pages = new LinkedHashMap<>();
        pages.put("/fxml/connect/dolt/shellAddDoltConnect.fxml",
                "cn.oyzh.easyshell.controller.connect.dolt.ShellAddDoltConnectController");
        pages.put("/fxml/connect/dolt/shellUpdateDoltConnect.fxml",
                "cn.oyzh.easyshell.controller.connect.dolt.ShellUpdateDoltConnectController");
        pages.put("/fxml/db/database/shellDBDatabaseAdd.fxml",
                "cn.oyzh.easyshell.controller.db.database.ShellDBDatabaseAddController");
        pages.put("/fxml/db/database/shellDBDatabaseUpdate.fxml",
                "cn.oyzh.easyshell.controller.db.database.ShellDBDatabaseUpdateController");
        pages.put("/tabs/dolt/shellDoltTab.fxml",
                "cn.oyzh.easyshell.tabs.dolt.ShellDoltTabController");
        pages.put("/tabs/dolt/home/shellDoltHomeTab.fxml",
                "cn.oyzh.easyshell.tabs.dolt.home.ShellDoltHomeTabController");
        pages.put("/tabs/dolt/function/shellDoltFunctionAdvanced.fxml",
                "cn.oyzh.easyshell.tabs.dolt.function.ShellDoltFunctionAdvancedController");
        pages.put("/tabs/dolt/procedure/shellDoltProcedureAdvanced.fxml",
                "cn.oyzh.easyshell.tabs.dolt.procedure.ShellDoltProcedureAdvancedController");
        pages.put("/tabs/dolt/table/shellDoltTableColumnExtra.fxml",
                "cn.oyzh.easyshell.tabs.dolt.table.ShellDoltTableColumnExtraController");
        pages.put("/tabs/dolt/table/shellDoltTableOptions.fxml",
                "cn.oyzh.easyshell.tabs.dolt.table.ShellDoltTableOptionsController");
        pages.put("/tabs/dolt/view/shellDoltViewAdvanced.fxml",
                "cn.oyzh.easyshell.tabs.dolt.view.ShellDoltViewAdvancedController");
        onFx(() -> {
            for (Map.Entry<String, String> entry : pages.entrySet()) {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(entry.getKey());
                assertNotNull(entry.getKey() + " root node is null", result.getNode());
                assertNotNull(entry.getKey() + " controller is null", result.getController());
                assertTrue(entry.getKey() + " controller mismatch: " + result.getController().getClass().getName(),
                        entry.getValue().equals(result.getController().getClass().getName()));
            }
        });
    }

    /**
     * 共享设计目标对 Dolt 的编辑器、SQL 预览、触发器主体与参数模式分派必须完整。
     */
    @Test
    public void sharedDesignTargetsDispatchDolt() throws Throwable {
        DoltEvent event = new DoltEvent();
        event.setDbName("db");
        event.setName("ev_shared");
        event.setType("ONE TIME");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("NOT PRESERVE");
        event.setDefinition("UPDATE `t` SET `name` = 'x'");

        DoltTrigger trigger = new DoltTrigger("trg_shared");
        trigger.setDbName("db");
        trigger.setTableName("t");
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition("SET @seen = NEW.id");

        EventTarget target = new EventTarget();
        onFx(() -> {
            assertTrue("Dolt 事件编辑器缺失",
                    target.newEventEditor() instanceof ShellDoltQueryEditor);

            DBEventCreateParam<DoltEvent> createParam = new DBEventCreateParam<>("db", null);
            createParam.setEvent(event);
            String createSql = target.createEventSql(createParam);
            assertTrue(createSql, createSql.contains("CREATE")
                    && createSql.contains("EVENT `db`.`ev_shared`")
                    && createSql.contains("UPDATE `t` SET `name` = 'x'"));

            DBEventAlertParam<DoltEvent> alertParam = new DBEventAlertParam<>("db", null);
            alertParam.setEvent(event);
            String alertSql = target.alertEventSql(alertParam);
            assertTrue(alertSql, alertSql.contains("ALTER")
                    && alertSql.contains("EVENT `db`.`ev_shared`")
                    && alertSql.contains("UPDATE `t` SET `name` = 'x'"));

            String triggerDdl = ShellTriggerHelper.fullDefinition(trigger);
            assertTrue(triggerDdl, triggerDdl.contains("CREATE TRIGGER `trg_shared`")
                    && triggerDdl.contains("SET @seen = NEW.id"));
            assertEquals("SET @seen = NEW.id",
                    ShellTriggerHelper.extractDefinition(trigger, triggerDdl));

            assertEquals(List.of("IN", "OUT", "INOUT"),
                    ShellDBParamModeUtil.items(DBDialect.DOLT, false, false));
            assertEquals(List.of("IN"),
                    ShellDBParamModeUtil.items(DBDialect.DOLT, true, true));
        });
    }

    /**
     * Dolt 事件设计目标最小实现
     */
    private static class EventTarget implements ShellEventTarget<ShellDoltClient> {

        @Override
        public DBDialect getDialect() {
            return DBDialect.DOLT;
        }

        @Override
        public ShellDoltClient client() {
            return null;
        }

        @Override
        public String dbName() {
            return "db";
        }

        @Override
        public String schema() {
            return null;
        }

        @Override
        public String connectName() {
            return "connect";
        }

        @Override
        public String userName() {
            return "root";
        }

        @Override
        public ShellDBEventsTreeItem<ShellDoltClient> getEventTypeChild() {
            return null;
        }
    }

    private static void onFx(ThrowingRunnable runnable) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX action timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }
}