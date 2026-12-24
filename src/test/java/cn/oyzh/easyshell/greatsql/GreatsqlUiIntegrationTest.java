package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.db.event.ShellEventTarget;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlEvent;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTrigger;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryEditor;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBParamModeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.GreatsqlSVGGlyph;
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
 * GreatSQL 专用协议 UI 入口冒烟测试。
 *
 * <p>验证连接入口、数据库弹窗、主内容页与公共设计片段都能用 GreatSQL 专用 FXML 正常加载，
 * 并且连接入口和树节点使用的图标类型是 {@link GreatsqlSVGGlyph}。</p>
 */
public class GreatsqlUiIntegrationTest {

    /**
     * 启动 JavaFX 工具包
     *
     * @throws Exception 异常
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
     * 图标与连接类型映射。
     */
    @Test
    public void greatsqlGlyphAndOsTypeMapping() throws Throwable {
        onFx(() -> {
            GreatsqlSVGGlyph glyph = new GreatsqlSVGGlyph();
            assertNotNull("GreatSQL SVG glyph resource should exist", glyph.getUrl());
            assertTrue("GreatSQL glyph should load GreatSQL.svg: " + glyph.getUrl(),
                    glyph.getUrl().endsWith("GreatSQL.svg"));
            assertTrue("greatsql os type must map to GreatsqlSVGGlyph",
                    ShellOsTypeComboBox.getGlyph("greatsql") instanceof GreatsqlSVGGlyph);
            assertTrue("GREATSQL prototype must use greatsql os type",
                    ShellPrototype.GREATSQL.equalsIgnoreCase("greatsql"));
        });
    }

    /**
     * GreatSQL 页面 FXML 加载与控制器匹配。
     */
    @Test
    public void activeGreatsqlPagesLoad() throws Throwable {
        Map<String, String> pages = new LinkedHashMap<>();
        pages.put("/fxml/connect/greatsql/shellAddGreatsqlConnect.fxml",
                "cn.oyzh.easyshell.controller.connect.greatsql.ShellAddGreatsqlConnectController");
        pages.put("/fxml/connect/greatsql/shellUpdateGreatsqlConnect.fxml",
                "cn.oyzh.easyshell.controller.connect.greatsql.ShellUpdateGreatsqlConnectController");
        pages.put("/fxml/greatsql/database/shellGreatsqlDatabaseAdd.fxml",
                "cn.oyzh.easyshell.controller.greatsql.database.ShellGreatsqlDatabaseAddController");
        pages.put("/fxml/greatsql/database/shellGreatsqlDatabaseUpdate.fxml",
                "cn.oyzh.easyshell.controller.greatsql.database.ShellGreatsqlDatabaseUpdateController");
        pages.put("/tabs/greatsql/shellGreatsqlTab.fxml",
                "cn.oyzh.easyshell.tabs.greatsql.ShellGreatsqlTabController");
        pages.put("/tabs/greatsql/home/shellGreatsqlHomeTab.fxml",
                "cn.oyzh.easyshell.tabs.greatsql.home.ShellGreatsqlHomeTabController");
        pages.put("/tabs/greatsql/table/shellGreatsqlTableColumnExtra.fxml",
                "cn.oyzh.easyshell.tabs.greatsql.table.ShellGreatsqlTableColumnExtraController");
        pages.put("/tabs/greatsql/table/shellGreatsqlTableOptions.fxml",
                "cn.oyzh.easyshell.tabs.greatsql.table.ShellGreatsqlTableOptionsController");
        pages.put("/tabs/greatsql/view/shellGreatsqlViewAdvanced.fxml",
                "cn.oyzh.easyshell.tabs.greatsql.view.ShellGreatsqlViewAdvancedController");
        pages.put("/tabs/greatsql/function/shellGreatsqlFunctionAdvanced.fxml",
                "cn.oyzh.easyshell.tabs.greatsql.function.ShellGreatsqlFunctionAdvancedController");
        pages.put("/tabs/greatsql/procedure/shellGreatsqlProcedureAdvanced.fxml",
                "cn.oyzh.easyshell.tabs.greatsql.procedure.ShellGreatsqlProcedureAdvancedController");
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
     * 共享设计目标对 GreatSQL 的编辑器、SQL 预览、触发器主体与参数模式分派必须完整。
     */
    @Test
    public void sharedDesignTargetsDispatchGreatsql() throws Throwable {
        GreatsqlEvent event = new GreatsqlEvent();
        event.setDbName("db");
        event.setName("ev_shared");
        event.setType("ONE TIME");
        event.setExecuteAt(Date.from(Instant.now().plus(1, ChronoUnit.DAYS)));
        event.setOnCompletion("NOT PRESERVE");
        event.setDefinition("UPDATE `t` SET `name` = 'x'");

        GreatsqlTrigger trigger = new GreatsqlTrigger("trg_shared");
        trigger.setDbName("db");
        trigger.setTableName("t");
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition("SET @seen = NEW.id");

        EventTarget target = new EventTarget();
        onFx(() -> {
            assertTrue("GreatSQL 事件编辑器缺失",
                    target.newEventEditor() instanceof ShellGreatsqlQueryEditor);

            DBEventCreateParam<GreatsqlEvent> createParam = new DBEventCreateParam<>("db", null);
            createParam.setEvent(event);
            String createSql = target.createEventSql(createParam);
            assertTrue(createSql, createSql.contains("CREATE")
                    && createSql.contains("EVENT `db`.`ev_shared`")
                    && createSql.contains("UPDATE `t` SET `name` = 'x'"));

            DBEventAlertParam<GreatsqlEvent> alertParam = new DBEventAlertParam<>("db", null);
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
                    ShellDBParamModeUtil.items(DBDialect.GREATSQL, false, false));
            assertEquals(List.of("IN"),
                    ShellDBParamModeUtil.items(DBDialect.GREATSQL, true, true));
        });
    }

    /**
     * GreatSQL 事件设计目标最小实现
     */
    private static class EventTarget implements ShellEventTarget<ShellGreatsqlClient> {

        @Override
        public DBDialect getDialect() {
            return DBDialect.GREATSQL;
        }

        @Override
        public ShellGreatsqlClient client() {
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
        public ShellDBEventsTreeItem<ShellGreatsqlClient> getEventTypeChild() {
            return null;
        }
    }

    /**
     * 在 FX 线程执行
     *
     * @param runnable 任务
     * @throws Throwable 异常
     */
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
        assertTrue("FX task timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    /**
     * 可抛异常的任务
     */
    @FunctionalInterface
    private interface ThrowingRunnable {
        /**
         * 执行
         *
         * @throws Throwable 异常
         */
        void run() throws Throwable;
    }
}