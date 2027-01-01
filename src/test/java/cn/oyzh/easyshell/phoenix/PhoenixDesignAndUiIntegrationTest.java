package cn.oyzh.easyshell.phoenix;

import cn.oyzh.easyshell.controller.connect.phoenix.ShellAddPhoenixConnectController;
import cn.oyzh.easyshell.controller.connect.phoenix.ShellUpdatePhoenixConnectController;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.table.ShellDBTableDesignData;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.phoenix.object.PhoenixColumn;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.tabs.phoenix.ShellPhoenixTab;
import cn.oyzh.easyshell.tabs.phoenix.ShellPhoenixTabController;
import cn.oyzh.easyshell.tabs.phoenix.home.ShellPhoenixHomeTabController;
import cn.oyzh.easyshell.tabs.phoenix.table.ShellPhoenixTableColumnExtraController;
import cn.oyzh.easyshell.tabs.phoenix.table.ShellPhoenixTableOptionsController;
import cn.oyzh.easyshell.trees.phoenix.ShellPhoenixTreeView;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnKindComboBox;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.PhoenixSVGGlyph;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Phoenix 专用协议 GUI 与页面接线测试。
 * <p>覆盖图标/SVG 资源、主标签页、连接引导卡片、连接新增/编辑页默认值、专用及共享 FXML 加载、
 * 表选项面板、字段额外信息（仅开放默认值，生成列与自增列隐藏）显隐与回写、以及驱动清单声明。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixDesignAndUiIntegrationTest {

    private static ShellConnect connect;

    @BeforeClass
    public static void setUpClass() throws Exception {
        startJavaFx();
        ShellJdbcDriverContext.initialize();
        ShellPhoenixColumnUtil.init();
        connect = new ShellConnect();
        connect.setId("phoenix-ui-" + UUID.randomUUID());
        connect.setName("phoenix-ui");
        connect.setType(ShellPrototype.PHOENIX);
        connect.setOsType(ShellPrototype.PHOENIX);
        connect.setHost("127.0.0.1:18765");
        connect.setUser("phoenix");
        connect.setPassword("");
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "phoenix-jdbc", "6.0.0", JdbcDriverVersion.SOURCE_REMOTE);
    }

    @Test
    public void u01IconGlyphSvgAndMainTabContracts() throws Exception {
        runFx(() -> {
            PhoenixSVGGlyph glyph = new PhoenixSVGGlyph();
            assertNotNull(glyph.getUrl());
            assertTrue(glyph.getUrl().endsWith("Phoenix.svg"));
            assertTrue(new PhoenixSVGGlyph("22").getUrl().endsWith("Phoenix.svg"));
            assertTrue(ShellOsTypeComboBox.getGlyph("phoenix") instanceof PhoenixSVGGlyph);
            assertEquals("Phoenix", ShellPrototype.PHOENIX);
            assertEquals(DBDialect.PHOENIX, DBDialect.valueOf("PHOENIX"));
            assertTrue(connect.isPhoenixType());
            return null;
        });
        try (InputStream in = PhoenixSVGGlyph.class.getResourceAsStream("/fx-svg/database/Phoenix.svg")) {
            assertNotNull("Phoenix.svg resource must exist", in);
            String svg = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(svg.contains("<path"));
            assertFalse("SVGLoader only parses path nodes",
                    svg.contains("<rect") || svg.contains("<circle") || svg.contains("<g "));
        }
        ShellPhoenixTab tab = new ShellPhoenixTab();
        assertNotNull(tab.getTabId());
        assertNotNull(tab.getToolsFunc());
    }

    @Test
    public void u02GuidanceCardAndConnectPagesDefaults() throws Exception {
        runFx(() -> {
            Object guidCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/shellAddConnectGuid.fxml").getController();
            @SuppressWarnings("unchecked")
            Map<String, Node> cards = (Map<String, Node>) getField(guidCtrl, "cards");
            Node card = cards.get("phoenix");
            assertNotNull("Guidance page must contain phoenix card", card);
            assertTrue("Phoenix card must render PhoenixSVGGlyph", subtreeHasPhoenixGlyph(card));
            assertTrue(subtreeHasText(card, "Phoenix"));

            Object addCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/phoenix/shellAddPhoenixConnect.fxml").getController();
            assertEquals(ShellAddPhoenixConnectController.class.getName(), addCtrl.getClass().getName());
            assertEquals("8765", String.valueOf(call0(getField(addCtrl, "hostPort"), "getValue")));
            assertEquals("phoenix", String.valueOf(call0(getField(addCtrl, "userName"), "getText")));
            assertEquals("5", String.valueOf(call0(getField(addCtrl, "connectTimeOut"), "getValue")));
            assertNotNull(getField(addCtrl, "driverPane"));
            assertNotNull(getField(addCtrl, "proxyPane"));
            assertNotNull(getField(addCtrl, "jumpPane"));

            Object hostIp = getField(addCtrl, "hostIp");
            Object hostPort = getField(addCtrl, "hostPort");
            call1(hostIp, "setText", String.class, "127.0.0.1");
            call1(hostPort, "setText", String.class, "18765");
            assertEquals("127.0.0.1:18765", invoke(addCtrl, "getHost", new Class<?>[0]));

            Object updateCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/phoenix/shellUpdatePhoenixConnect.fxml").getController();
            assertEquals(ShellUpdatePhoenixConnectController.class.getName(), updateCtrl.getClass().getName());
            setField(updateCtrl, "shellConnect", connect);
            assertEquals(connect, getField(updateCtrl, "shellConnect"));
            assertNotNull(getField(updateCtrl, "hostPort"));
            assertNotNull(getField(updateCtrl, "userName"));
            assertNotNull(getField(updateCtrl, "driverPane"));
            return null;
        });
    }

    @Test
    public void u03DedicatedAndSharedFxmlLoadWithExpectedControllers() throws Exception {
        String[][] pages = {
                {"/fxml/connect/phoenix/shellAddPhoenixConnect.fxml", ShellAddPhoenixConnectController.class.getName()},
                {"/fxml/connect/phoenix/shellUpdatePhoenixConnect.fxml", ShellUpdatePhoenixConnectController.class.getName()},
                {"/tabs/phoenix/shellPhoenixTab.fxml", ShellPhoenixTabController.class.getName()},
                {"/tabs/phoenix/home/shellPhoenixHomeTab.fxml", ShellPhoenixHomeTabController.class.getName()},
                {"/tabs/phoenix/table/shellPhoenixTableColumnExtra.fxml", ShellPhoenixTableColumnExtraController.class.getName()},
                {"/tabs/phoenix/table/shellPhoenixTableOptions.fxml", ShellPhoenixTableOptionsController.class.getName()},
                {"/tabs/db/table/shellDBTableDesignTab.fxml", "cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController"},
                {"/tabs/db/view/shellDBViewDesignTab.fxml", "cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController"},
                {"/tabs/db/record/shellDBRecordTab.fxml", "cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController"},
                {"/tabs/db/query/shellDBQueryMainTab.fxml", "cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController"}
        };
        for (String[] page : pages) {
            Object controller = runFx(() -> FXMLLoaderExt.loadFromUrl(page[0]).getController());
            assertNotNull("Controller missing for " + page[0], controller);
            assertEquals("Controller mismatch for " + page[0], page[1], controller.getClass().getName());
        }
        assertNotNull(new ShellPhoenixTreeView().getClass());
    }

    @Test
    public void u04TableOptionsPanelReadWriteAllOptions() throws Exception {
        runFx(() -> {
            ShellPhoenixTableOptionsController ctrl = loadController("/tabs/phoenix/table/shellPhoenixTableOptions.fxml");
            PhoenixTable table = new PhoenixTable();
            table.setSchema("PHX_UI");
            table.setDbName("default");
            table.setName("t_ui_options");
            ctrl.init(null, table, true);
            assertEquals("", String.valueOf(call0(getField(ctrl, "immutableRows"), "getText")));
            assertEquals("", String.valueOf(call0(getField(ctrl, "saltBuckets"), "getText")));

            call1(getField(ctrl, "immutableRows"), "setText", String.class, "true");
            call1(getField(ctrl, "saltBuckets"), "setText", String.class, "4");
            call1(getField(ctrl, "defaultColumnFamily"), "setText", String.class, "cf");
            call1(getField(ctrl, "disableWal"), "setText", String.class, "true");
            call1(getField(ctrl, "updateCacheFrequency"), "setText", String.class, "1000");
            ctrl.apply(table);
            assertEquals("true", table.getImmutableRows());
            assertEquals("4", table.getSaltBuckets());
            assertEquals("cf", table.getDefaultColumnFamily());
            assertEquals("true", table.getDisableWal());
            assertEquals("1000", table.getUpdateCacheFrequency());
            assertEquals("IMMUTABLE_ROWS=true, SALT_BUCKETS=4, DEFAULT_COLUMN_FAMILY='cf', "
                    + "DISABLE_WAL=true, UPDATE_CACHE_FREQUENCY=1000", table.tableOptionsTail());

            PhoenixTable existing = new PhoenixTable();
            existing.setSchema("PHX_UI");
            existing.setDbName("default");
            existing.setName("t_ui_existing");
            existing.setDefinition("CREATE TABLE \"PHX_UI\".\"t_ui_existing\" (\"id\" INTEGER PRIMARY KEY) "
                    + "IMMUTABLE_ROWS=true, SALT_BUCKETS=2, DEFAULT_COLUMN_FAMILY='0', DISABLE_WAL=false, UPDATE_CACHE_FREQUENCY=NEVER");
            ctrl.init(null, existing, false);
            assertEquals("true", String.valueOf(call0(getField(ctrl, "immutableRows"), "getText")));
            assertEquals("2", String.valueOf(call0(getField(ctrl, "saltBuckets"), "getText")));
            assertEquals("0", String.valueOf(call0(getField(ctrl, "defaultColumnFamily"), "getText")));
            assertEquals("false", String.valueOf(call0(getField(ctrl, "disableWal"), "getText")));
            assertEquals("NEVER", String.valueOf(call0(getField(ctrl, "updateCacheFrequency"), "getText")));
            return null;
        });
    }

    @Test
    public void u05ColumnExtraSupportsDefaultValueOnly() throws Exception {
        runFx(() -> {
            ShellPhoenixTableColumnExtraController ctrl = loadController("/tabs/phoenix/table/shellPhoenixTableColumnExtra.fxml");
            PhoenixColumn col = new PhoenixColumn();
            col.setName("status");
            col.setSchema("PHX_UI");
            col.setTableName("t_ui_column");
            col.setType("VARCHAR");
            col.setCreated(true);
            ctrl.init(col, null);
            invoke(ctrl, "bindListeners", new Class<?>[0]);

            assertFalse(box(ctrl, "columnKindBox").isVisible());
            assertFalse(box(ctrl, "generatedExpressionBox").isVisible());
            assertFalse(box(ctrl, "autoIncrementBox").isVisible());
            assertTrue(box(ctrl, "defaultValueBox").isVisible());

            DBColumnKindComboBox kind = (DBColumnKindComboBox) getField(ctrl, "columnKind");
            kind.setValue(DBColumn.KIND_GENERATED);
            assertFalse(box(ctrl, "generatedExpressionBox").isVisible());

            call1(getField(ctrl, "defaultValue"), "setText", String.class, "'active'");
            invoke(ctrl, "apply", new Class<?>[0]);
            assertFalse(col.isGenerated());
            assertNotNull(col.getDefaultValue());
            return null;
        });
        assertFalse(new PhoenixColumn().isAutoIncrement());
        assertFalse(ShellDBTableDesignData.class.getSimpleName().isEmpty());
    }

    @Test
    public void u06DriverManifestDeclaresPhoenixAndVersions() {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "phoenix-jdbc");
        assertNotNull("phoenix-jdbc missing in drivers.json", driver);
        assertEquals("PHOENIX", driver.getType());
        assertEquals("org.apache.phoenix.queryserver.client.Driver", driver.getDriverClass());
        assertTrue(driver.getUrlPatterns().stream()
                .anyMatch(p -> p.startsWith("jdbc:phoenix:thin:url=http://")));
        JdbcDriverVersion version = driver.findVersion("6.0.0");
        assertNotNull("phoenix-jdbc 6.0.0 missing", version);
        assertEquals("org.apache.phoenix:phoenix-queryserver-client:6.0.0", version.getCoordinate());
        assertEquals("phoenix-queryserver-client-6.0.0.jar", version.getJarFile());
        assertTrue("phoenix-jdbc must declare jdbc protocol",
                driver.getProtocols() != null && driver.getProtocols().contains("jdbc"));
    }

    private static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    private static boolean subtreeHasPhoenixGlyph(Node node) {
        if (node instanceof PhoenixSVGGlyph) {
            return true;
        }
        Object graphic = hasMethod(node.getClass(), "getGraphic") ? call0(node, "getGraphic") : null;
        if (graphic instanceof Node graphicNode && subtreeHasPhoenixGlyph(graphicNode)) {
            return true;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (subtreeHasPhoenixGlyph(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean subtreeHasText(Node node, String text) {
        if (node instanceof Labeled labeled && labeled.getText() != null && labeled.getText().contains(text)) {
            return true;
        }
        Object graphic = hasMethod(node.getClass(), "getGraphic") ? call0(node, "getGraphic") : null;
        if (graphic instanceof Node graphicNode && subtreeHasText(graphicNode, text)) {
            return true;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (subtreeHasText(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static <T> T loadController(String fxml) {
        return (T) FXMLLoaderExt.loadFromUrl(fxml).getController();
    }

    private static Node box(Object ctrl, String name) {
        return (Node) getField(ctrl, name);
    }

    private static Object getField(Object target, String name) {
        try {
            Field field = findField(target.getClass(), name);
            field.setAccessible(true);
            return field.get(target);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = findField(target.getClass(), name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static Field findField(Class<?> cls, String name) throws NoSuchFieldException {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static boolean hasMethod(Class<?> cls, String name) {
        try {
            findMethod(cls, name, new Class<?>[0]);
            return true;
        } catch (NoSuchMethodException ex) {
            return false;
        }
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>[] params) throws NoSuchMethodException {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredMethod(name, params);
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Object call0(Object target, String name) {
        return invoke(target, name, new Class<?>[0]);
    }

    private static Object call1(Object target, String name, Class<?> type, Object value) {
        return invoke(target, name, new Class<?>[]{type}, value);
    }

    private static Object invoke(Object target, String name, Class<?>[] params, Object... args) {
        try {
            Method method = findMethod(target.getClass(), name, params);
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static <T> T runFx(FxTask<T> task) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return task.call();
        }
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FX task timed out", latch.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            Throwable ex = error.get();
            if (ex instanceof Exception exception) {
                throw exception;
            }
            throw new RuntimeException(ex);
        }
        return result.get();
    }

    private interface FxTask<T> {
        T call() throws Exception;
    }
}
