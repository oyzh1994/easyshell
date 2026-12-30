package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.controller.connect.cratedb.ShellAddCrateDBConnectController;
import cn.oyzh.easyshell.controller.connect.cratedb.ShellUpdateCrateDBConnectController;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.tabs.cratedb.ShellCrateDBTab;
import cn.oyzh.easyshell.tabs.cratedb.ShellCrateDBTabController;
import cn.oyzh.easyshell.tabs.cratedb.home.ShellCrateDBHomeTabController;
import cn.oyzh.easyshell.tabs.cratedb.table.ShellCrateDBTableColumnExtraController;
import cn.oyzh.easyshell.tabs.cratedb.table.ShellCrateDBTableOptionsController;
import cn.oyzh.easyshell.db.table.ShellDBTableDesignData;
import cn.oyzh.easyshell.trees.cratedb.ShellCrateDBTreeView;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnKindComboBox;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CrateDBSVGGlyph;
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
import java.util.List;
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
 * CrateDB 专用协议 GUI 与页面接线测试。
 * <p>覆盖图标/SVG 资源、主标签页、连接引导卡片、连接新增/编辑页默认值、专用及共享 FXML 加载、
 * 表选项面板、字段额外信息（生成列/默认值）显隐与回写、表设计目标能力与驱动清单声明。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDbDesignAndUiIntegrationTest {

    private static ShellConnect connect;

    @BeforeClass
    public static void setUpClass() throws Exception {
        startJavaFx();
        ShellJdbcDriverContext.initialize();
        ShellCrateDBColumnUtil.init();
        connect = new ShellConnect();
        connect.setId("cratedb-ui-" + UUID.randomUUID());
        connect.setName("cratedb-ui");
        connect.setType("CrateDB");
        connect.setOsType("CrateDB");
        connect.setHost("127.0.0.1:5432");
        connect.setUser("crate");
        connect.setPassword("");
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "cratedb-jdbc", "2.9.0", JdbcDriverVersion.SOURCE_REMOTE);
    }

    @Test
    public void u01IconGlyphSvgAndMainTabContracts() throws Exception {
        runFx(() -> {
            CrateDBSVGGlyph glyph = new CrateDBSVGGlyph();
            assertNotNull(glyph.getUrl());
            assertTrue(glyph.getUrl().endsWith("crateDB.svg"));
            assertTrue(new CrateDBSVGGlyph("22").getUrl().endsWith("crateDB.svg"));
            assertTrue(ShellOsTypeComboBox.getGlyph("cratedb") instanceof CrateDBSVGGlyph);
            assertEquals("CrateDB", ShellPrototype.CRATEDB);
            assertEquals(DBDialect.CRATEDB, DBDialect.valueOf("CRATEDB"));
            assertTrue(connect.isCrateDBType());
            return null;
        });
        try (InputStream in = CrateDBSVGGlyph.class.getResourceAsStream("/fx-svg/database/crateDB.svg")) {
            assertNotNull("crateDB.svg resource must exist", in);
            String svg = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(svg.contains("<path"));
            assertFalse("SVGLoader only parses path nodes",
                    svg.contains("<rect") || svg.contains("<circle") || svg.contains("<g "));
        }
        ShellCrateDBTab tab = new ShellCrateDBTab();
        assertNotNull(tab.getTabId());
        assertNotNull(tab.getToolsFunc());
    }

    @Test
    public void u02GuidanceCardAndConnectPagesDefaults() throws Exception {
        runFx(() -> {
            Object guidCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/shellAddConnectGuid.fxml").getController();
            @SuppressWarnings("unchecked")
            Map<String, Node> cards = (Map<String, Node>) getField(guidCtrl, "cards");
            Node card = cards.get("cratedb");
            assertNotNull("Guidance page must contain cratedb card", card);
            assertTrue("CrateDB card must render CrateDBSVGGlyph", subtreeHasCrateDBGlyph(card));
            assertTrue(subtreeHasText(card, "CrateDB"));

            Object addCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/cratedb/shellAddCrateDBConnect.fxml").getController();
            assertEquals(ShellAddCrateDBConnectController.class.getName(), addCtrl.getClass().getName());
            assertEquals("5432", String.valueOf(call0(getField(addCtrl, "hostPort"), "getValue")));
            assertEquals("crate", String.valueOf(call0(getField(addCtrl, "userName"), "getText")));
            assertEquals("5", String.valueOf(call0(getField(addCtrl, "connectTimeOut"), "getValue")));
            assertNotNull(getField(addCtrl, "driverPane"));
            assertNotNull(getField(addCtrl, "proxyPane"));
            assertNotNull(getField(addCtrl, "jumpPane"));

            Object hostIp = getField(addCtrl, "hostIp");
            Object hostPort = getField(addCtrl, "hostPort");
            call1(hostIp, "setText", String.class, "127.0.0.1");
            call1(hostPort, "setText", String.class, "15436");
            assertEquals("127.0.0.1:15436", invoke(addCtrl, "getHost", new Class<?>[0]));

            Object updateCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/cratedb/shellUpdateCrateDBConnect.fxml").getController();
            assertEquals(ShellUpdateCrateDBConnectController.class.getName(), updateCtrl.getClass().getName());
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
                {"/fxml/connect/cratedb/shellAddCrateDBConnect.fxml", ShellAddCrateDBConnectController.class.getName()},
                {"/fxml/connect/cratedb/shellUpdateCrateDBConnect.fxml", ShellUpdateCrateDBConnectController.class.getName()},
                {"/tabs/cratedb/shellCrateDBTab.fxml", ShellCrateDBTabController.class.getName()},
                {"/tabs/cratedb/home/shellCrateDBHomeTab.fxml", ShellCrateDBHomeTabController.class.getName()},
                {"/tabs/cratedb/table/shellCrateDBTableColumnExtra.fxml", ShellCrateDBTableColumnExtraController.class.getName()},
                {"/tabs/cratedb/table/shellCrateDBTableOptions.fxml", ShellCrateDBTableOptionsController.class.getName()},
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
        assertNotNull(new ShellCrateDBTreeView().getClass());
    }

    @Test
    public void u04TableOptionsPanelReadWriteAllOptions() throws Exception {
        runFx(() -> {
            ShellCrateDBTableOptionsController ctrl = loadController("/tabs/cratedb/table/shellCrateDBTableOptions.fxml");
            CrateDBTable table = new CrateDBTable();
            table.setSchema("doc");
            table.setDbName("crate");
            table.setName("t_ui_options");
            ctrl.init(null, table, true);
            assertEquals("dynamic", String.valueOf(call0(getField(ctrl, "columnPolicy"), "getText")));
            assertEquals("", String.valueOf(call0(getField(ctrl, "numberOfShards"), "getText")));

            call1(getField(ctrl, "clusteredBy"), "setText", String.class, "\"id\"");
            call1(getField(ctrl, "partitionedBy"), "setText", String.class, "\"created_at\"");
            call1(getField(ctrl, "numberOfShards"), "setText", String.class, "4");
            call1(getField(ctrl, "numberOfReplicas"), "setText", String.class, "1");
            call1(getField(ctrl, "columnPolicy"), "setText", String.class, "strict");
            ctrl.apply(table);
            assertEquals("\"id\"", table.getClusteredBy());
            assertEquals("\"created_at\"", table.getPartitionedBy());
            assertEquals("4", table.getNumberOfShards());
            assertEquals("1", table.getNumberOfReplicas());
            assertEquals("strict", table.getColumnPolicy());
            assertEquals("CLUSTERED BY (\"id\") INTO 4 SHARDS\nPARTITIONED BY (\"created_at\")\n"
                    + "WITH (column_policy = 'strict', number_of_replicas = '1')", table.tableOptionsTail());

            CrateDBTable existing = new CrateDBTable();
            existing.setSchema("doc");
            existing.setDbName("crate");
            existing.setName("t_ui_existing");
            existing.setDefinition("CREATE TABLE \"doc\".\"t_ui_existing\" (\"id\" INTEGER PRIMARY KEY) "
                    + "CLUSTERED BY (\"id\") INTO 2 SHARDS WITH (column_policy = 'dynamic', number_of_replicas = '0')");
            ctrl.init(null, existing, false);
            assertEquals("\"id\"", String.valueOf(call0(getField(ctrl, "clusteredBy"), "getText")));
            assertEquals("2", String.valueOf(call0(getField(ctrl, "numberOfShards"), "getText")));
            assertEquals("0", String.valueOf(call0(getField(ctrl, "numberOfReplicas"), "getText")));
            assertEquals("dynamic", String.valueOf(call0(getField(ctrl, "columnPolicy"), "getText")));
            return null;
        });
    }

    @Test
    public void u05ColumnExtraSupportsGeneratedExpressionAndDefaultValue() throws Exception {
        runFx(() -> {
            ShellCrateDBTableColumnExtraController ctrl = loadController("/tabs/cratedb/table/shellCrateDBTableColumnExtra.fxml");
            CrateDBColumn col = new CrateDBColumn();
            col.setName("total");
            col.setSchema("doc");
            col.setTableName("t_ui_column");
            col.setType("INTEGER");
            col.setCreated(true);
            ctrl.init(col, null);
            invoke(ctrl, "bindListeners", new Class<?>[0]);

            assertTrue(box(ctrl, "columnKindBox").isVisible());
            assertFalse(box(ctrl, "generatedExpressionBox").isVisible());
            assertFalse(box(ctrl, "autoIncrementBox").isVisible());
            assertTrue(box(ctrl, "defaultValueBox").isVisible());

            DBColumnKindComboBox kind = (DBColumnKindComboBox) getField(ctrl, "columnKind");
            kind.setValue(DBColumn.KIND_GENERATED);
            assertTrue(box(ctrl, "generatedExpressionBox").isVisible());
            assertFalse(box(ctrl, "defaultValueBox").isVisible());
            call1(getField(ctrl, "generatedExpression"), "setText", String.class, "\"price\" * \"quantity\"");
            invoke(ctrl, "apply", new Class<?>[0]);
            assertTrue(col.isGenerated());
            assertEquals("\"price\" * \"quantity\"", col.getGeneratedExpression());

            kind.setValue(DBColumn.KIND_NORMAL);
            assertFalse(box(ctrl, "generatedExpressionBox").isVisible());
            assertTrue(box(ctrl, "defaultValueBox").isVisible());
            invoke(ctrl, "apply", new Class<?>[0]);
            assertFalse(col.isGenerated());

            call1(getField(ctrl, "defaultValue"), "setText", String.class, "0");
            invoke(ctrl, "apply", new Class<?>[0]);
            assertNotNull(col.getDefaultValue());
            assertTrue(String.valueOf(col.getDefaultValue()).contains("0"));
            return null;
        });
        assertFalse(new CrateDBColumn().isAutoIncrement());
        assertFalse(ShellDBTableDesignData.class.getSimpleName().isEmpty());
    }

    @Test
    public void u06DriverManifestDeclaresCrateDBAndVersions() {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "cratedb-jdbc");
        assertNotNull("cratedb-jdbc missing in drivers.json", driver);
        assertEquals("CRATEDB", driver.getType());
        assertEquals("io.crate.client.jdbc.CrateDriver", driver.getDriverClass());
        assertTrue(driver.getUrlPatterns().stream().anyMatch(p -> p.startsWith("jdbc:crate://")));
        JdbcDriverVersion version = driver.findVersion("2.9.0");
        assertNotNull("cratedb-jdbc 2.9.0 missing", version);
        assertEquals("io.crate:crate-jdbc-standalone:2.9.0", version.getCoordinate());
        assertEquals("crate-jdbc-standalone-2.9.0.jar", version.getJarFile());
        assertTrue("cratedb-jdbc must declare jdbc protocol", driver.getProtocols() != null && driver.getProtocols().contains("jdbc"));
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

    private static boolean subtreeHasCrateDBGlyph(Node node) {
        if (node instanceof CrateDBSVGGlyph) {
            return true;
        }
        Object graphic = hasMethod(node.getClass(), "getGraphic") ? call0(node, "getGraphic") : null;
        if (graphic instanceof Node graphicNode && subtreeHasCrateDBGlyph(graphicNode)) {
            return true;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (subtreeHasCrateDBGlyph(child)) {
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
