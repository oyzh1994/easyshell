package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.derby.object.DerbySchema;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.trees.derby.ShellDerbyTreeView;
import cn.oyzh.easyshell.trees.derby.schema.ShellDerbySchemaTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import javafx.application.Platform;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import cn.oyzh.easyshell.derby.object.DerbyColumn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Derby 表设计页 UI 端到端冒烟：加载设计页 → UI 表格状态 → 参数 → 预览 SQL → 落库 → 重开回读。
 *
 * <p>走真实 JavaFX 控件与真实 {@link ShellDerbySchemaTreeItem} 作用域，反射调用设计页私有的
 * {@code doInit/alertParam/initPreview}。保存按钮的 {@code save()} 会弹出表名输入与遮罩，
 * 无头测试无法稳定驱动，故落库调用与设计页保存完全相同的
 * {@code client.alertTable(param)} 入口（见 {@code ShellTableTarget#alterTableDesign}），
 * 只跳过弹窗外壳，不改变被测的参数构建与 SQL 生成链路。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class DerbyTableDesignUiSmokeTest {

    private static final String SCHEMA = "APP";
    private static final String TABLE = "UI_SMOKE_T";

    private Path tempDir;
    private ShellDerbyClient client;
    private ShellDerbyTreeView treeView;
    private ShellDerbySchemaTreeItem schemaItem;

    @BeforeClass
    public static void startJavaFx() {
        ShellJdbcDriverContext.initialize();
        JavaFxToolkitSupport.ensureStarted();
    }

    @Before
    public void setUp() throws Throwable {
        this.tempDir = Files.createTempDirectory("easyshell-derby-ui-smoke-");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-ui-smoke");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(this.tempDir.resolve("smoke").toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        this.client = new ShellDerbyClient(connect);
        this.client.start(5);
        this.client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE " + TABLE + " (ID INT PRIMARY KEY, NAME VARCHAR(20) NOT NULL, NOTE VARCHAR(50))");
        this.client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO " + TABLE + " (ID, NAME, NOTE) VALUES (1, 'keep', 'memo')");

        runOnFx(() -> {
            treeView = new ShellDerbyTreeView();
            treeView.setClient(client);
            DerbySchema schema = client.schema(null, SCHEMA);
            schemaItem = new ShellDerbySchemaTreeItem(schema, treeView);
            treeView.root().addChild(schemaItem);
            return null;
        });
    }

    @After
    public void tearDown() throws Exception {
        if (this.client != null) {
            try {
                this.client.close();
            } catch (Exception ignored) {
            }
        }
        if (this.tempDir != null && Files.exists(this.tempDir)) {
            try (var paths = Files.walk(this.tempDir)) {
                paths.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 打开已有表：设计页表格从真实库加载字段、预览编辑器绑定方言、打开动作不标脏。
     */
    @Test
    public void existingTableOpensIntoDesignPage() throws Throwable {
        ShellDBTableDesignTabController controller = this.openDesign(TABLE);
        // 打开已有表不应被标记为未保存（doInit 期间 initiating=true 抑制脏标记）。
        Boolean unsaved = runOnFx(() -> (Boolean) getField(controller, "unsaved"));
        assertFalse("打开已有表被错误标脏", Boolean.TRUE.equals(unsaved));

        UIState state = runOnFx(() -> this.readUi(controller));
        assertTrue("UI 表格未加载字段: " + state.columnNames,
                state.columnNames.containsAll(List.of("ID", "NAME", "NOTE")));
        assertEquals(DBDialect.DERBY, state.previewDialect);
        assertNotNull("预览编辑器文本为空", state.previewSql);
    }

    /**
     * UI 表格中改字段长度 → 参数 → 预览 SQL → 落库 → 重开回读，数据保持不动。
     */
    @Test
    public void columnEditFlowsThroughParamPreviewSaveAndReopen() throws Throwable {
        ShellDBTableDesignTabController controller = this.openDesign(TABLE);

        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        AtomicReference<String> previewSqlRef = new AtomicReference<>();
        runOnFx(() -> {
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            DBColumn uiNameColumn = findColumn(columnsOf(view.getItems()), "NAME");
            assertNotNull("UI 表格缺少 NAME 字段", uiNameColumn);
            uiNameColumn.setSize(60);

            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            DBColumn paramName = findColumn(columnsOf(param.getColumns()), "NAME");
            assertNotNull("参数中缺少 NAME 字段", paramName);
            assertEquals("UI 字段长度未流入参数", Integer.valueOf(60), paramName.getSize());
            paramRef.set(param);

            // 与 previewTab 选中时走同一生成链路
            invoke(controller, "initPreview");
            Object preview = getField(controller, "preview");
            previewSqlRef.set((String) invoke(preview, "getTextTrim"));
            return null;
        });

        String sql = previewSqlRef.get();
        String upperSql = sql.toUpperCase(Locale.ROOT);
        assertTrue("预览 SQL 未反映 UI 字段长度: " + sql,
                upperSql.contains("(60)") && upperSql.contains("NAME"));

        // 与设计页保存调用同一落库入口（ShellTableTarget#alterTableDesign -> client.alertTable）
        this.client.alertTable(paramRef.get());

        List<DerbyColumn> columns =
                this.client.selectColumns(new DBColumnSelectParam(null, SCHEMA, TABLE));
        DerbyColumn nameColumn = columns.stream()
                .filter(c -> "NAME".equalsIgnoreCase(c.getName()))
                .findFirst().orElse(null);
        assertNotNull("落库后缺少 NAME 字段", nameColumn);
        assertEquals("落库字段长度不正确", Integer.valueOf(60), nameColumn.getSize());

        Object kept = this.client.executeSql(null, SCHEMA,
                        "SELECT NAME AS \"NAME\" FROM " + TABLE + " WHERE ID=1")
                .getResults().getFirst().getRecords().getFirst().getValue("NAME");
        assertEquals("改表后历史数据被改写", "keep", kept);

        // 重开设计页，确认 UI 回读到落库后的长度
        ShellDBTableDesignTabController reopened = this.openDesign(TABLE);
        UIState reopenedState = runOnFx(() -> {
            DBStatusTableView view = (DBStatusTableView) getField(reopened, "columnTable");
            DBColumn reopenedNameColumn = findColumn(columnsOf(view.getItems()), "NAME");
            return new UIState(List.of(),
                    reopenedNameColumn == null ? null : String.valueOf(reopenedNameColumn.getSize()), null);
        });
        assertEquals("重开后 UI 未回读落库长度", "60", reopenedState.previewSql);
    }

    /**
     * 从表节点子对象跳转设计页：选中指定页签并选中对应子对象行。
     */
    @Test
    public void selectSubItemSelectsTabAndRow() throws Throwable {
        ShellDBTableDesignTabController controller = this.openDesign(TABLE);
        runOnFx(() -> {
            // 通过控制器暴露入口调用，等价于 TabPane 收到设计事件后的 tab.selectSubItem(...)
            controller.selectSubItem("columnTab", "NAME");
            Object tabPane = getField(controller, "tabPane");
            assertEquals("columnTab", invoke(tabPane, "getSelectTabId"));
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            assertNotNull("未选中目标字段", view.getSelectedItem());
            assertEquals("NAME", ((DBColumn) view.getSelectedItem()).getName());

            controller.selectSubItem("indexTab", null);
            assertEquals("indexTab", invoke(tabPane, "getSelectTabId"));
            return null;
        });
    }

    /**
     * 新建页签初始化尚未完成时，选中请求先挂起，doInit 完成后自动应用。
     */
    @Test
    public void selectSubItemBeforeInitAppliesAfterInit() throws Throwable {
        AtomicReference<ShellDBTableDesignTabController> ref = new AtomicReference<>();
        runOnFx(() -> {
            TestableTab tab = new TestableTab();
            tab.loadForTest();
            ShellDBTableDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", schemaItem);
            setField(controller, "tableName", TABLE);
            setField(controller, "originalName", TABLE);
            setField(controller, "newData", false);
            controller.selectSubItem("columnTab", "NOTE");
            ref.set(controller);
            return null;
        });
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread loader = new Thread(() -> {
            try {
                invoke(ref.get(), "doInit");
            } catch (Throwable ex) {
                error.set(ex);
            }
        }, "h2-ui-smoke-pending-selection");
        loader.start();
        loader.join(30_000);
        assertFalse("doInit 线程超时", loader.isAlive());
        if (error.get() != null) {
            throw error.get();
        }
        runOnFx(() -> {
            ShellDBTableDesignTabController controller = ref.get();
            Object tabPane = getField(controller, "tabPane");
            assertEquals("columnTab", invoke(tabPane, "getSelectTabId"));
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            assertNotNull("未选中目标字段", view.getSelectedItem());
            assertEquals("NOTE", ((DBColumn) view.getSelectedItem()).getName());
            return null;
        });
    }

    /**
     * 加载设计页并注入真实作用域，在独立线程执行 doInit（内部含 FXUtil.runWait，不能在 FX 线程调用）。
     */
    private ShellDBTableDesignTabController openDesign(String tableName) throws Throwable {
        AtomicReference<ShellDBTableDesignTabController> ref = new AtomicReference<>();
        runOnFx(() -> {
            TestableTab tab = new TestableTab();
            tab.loadForTest();
            ShellDBTableDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", schemaItem);
            setField(controller, "tableName", tableName);
            setField(controller, "originalName", tableName);
            setField(controller, "newData", false);
            ref.set(controller);
            return null;
        });
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread loader = new Thread(() -> {
            try {
                invoke(ref.get(), "doInit");
            } catch (Throwable ex) {
                error.set(ex);
            }
        }, "h2-ui-smoke-init");
        loader.start();
        loader.join(30_000);
        assertFalse("doInit 线程超时", loader.isAlive());
        if (error.get() != null) {
            throw error.get();
        }
        return ref.get();
    }

    private UIState readUi(ShellDBTableDesignTabController controller) throws Exception {
        DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
        List<String> names = columnsOf(view.getItems()).stream()
                .map(DBColumn::getName)
                .collect(Collectors.toList());
        Object preview = getField(controller, "preview");
        Object dialect = invoke(preview, "getDialect");
        String sql = (String) invoke(preview, "getTextTrim");
        return new UIState(names, sql, (DBDialect) dialect);
    }

    /**
     * Derby 序列不支持 CACHE，设计页应禁用缓存字段，避免用户修改缓存后保存不生效。
     */
    @Test
    public void derbySequenceDisablesUnsupportedCacheField() {
        assertFalse("Derby 不支持 CACHE，应禁用缓存字段",
                this.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.CACHE));
        assertTrue(this.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.MIN));
        assertTrue(this.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.MAX));
        assertTrue(this.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.CURRENT));
        assertTrue(this.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.INCREMENT));
        assertTrue(this.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.CYCLE));
        assertFalse("Derby 不支持 ORDER", this.schemaItem.supportsSequenceOrder());
    }

    private static final class UIState {
        private final List<String> columnNames;
        private final String previewSql;
        private final DBDialect previewDialect;

        private UIState(List<String> columnNames, String previewSql, DBDialect previewDialect) {
            this.columnNames = columnNames;
            this.previewSql = previewSql;
            this.previewDialect = previewDialect;
        }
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
        assertTrue("JavaFX UI 任务超时", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private static List<DBColumn> columnsOf(Object raw) {
        List<DBColumn> result = new java.util.ArrayList<>();
        if (raw instanceof Iterable<?> iterable) {
            for (Object item : iterable) {
                if (item instanceof DBColumn column) {
                    result.add(column);
                }
            }
        }
        return result;
    }

    private static DBColumn findColumn(List<DBColumn> columns, String name) {
        for (DBColumn column : columns) {
            if (name.equalsIgnoreCase(column.getName())) {
                return column;
            }
        }
        return null;
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object invoke(Object target, String name) throws Exception {
        Method method = findMethod(target.getClass(), name);
        method.setAccessible(true);
        try {
            return method.invoke(target);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw new RuntimeException(cause);
        }
    }

    private static Method findMethod(Class<?> type, String name) throws NoSuchMethodException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredMethod(name);
            } catch (NoSuchMethodException ignored) {
                // 继续在父类中查找
            }
        }
        throw new NoSuchMethodException(type.getName() + "." + name);
    }

    private static class TestableTab extends ShellDBTableDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBTableDesignTabController controllerForTest() {
            return this.controller();
        }
    }
}
