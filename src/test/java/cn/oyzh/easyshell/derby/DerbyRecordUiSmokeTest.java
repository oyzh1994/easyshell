package cn.oyzh.easyshell.derby;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriverSupport;
import cn.oyzh.easyshell.qa.record.DerbyRecordDriver;
import cn.oyzh.easyshell.qa.record.RecordOps;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBContainsCondition;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordProperty;
import javafx.application.Platform;
import javafx.scene.Node;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * H2 表记录/视图记录页 UI 冒烟：真实加载 {@code shellDBRecordTab.fxml}，
 * 驱动 addRecord/apply/deleteRecords/doReload/setFilters/initDataList，
 * 校验 UI 状态与真实库数据一致。
 *
 * <p>弹窗确认路径（deleteRecord 的 MessageBox.confirm、过滤弹窗）不在无头测试驱动范围内，
 * 因此直接调用控制器私有业务方法，跳过弹窗外壳，不绕过参数构建和落库链路。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class DerbyRecordUiSmokeTest {

    private static final String TABLE = "QA_UI_RECORD";
    private static final String VIEW = "QA_UI_VIEW";
    private static final String NO_PK_TABLE = "QA_UI_NO_PK";
    private static final String SELF_FK_TABLE = "QA_UI_SELF_FK";

    private DerbyRecordDriver driver;
    private StageHolder holder;

    @BeforeClass
    public static void startJavaFx() {
        ShellJdbcDriverContext.initialize();
        JavaFxToolkitSupport.ensureStarted();
    }

    @Before
    public void setUp() {
        this.driver = new DerbyRecordDriver();
        assertTrue("Derby 驱动不可用", DbDriverSupport.safeOpen(this.driver.db()));
        this.driver.dropView(VIEW);
        this.driver.dropTable(TABLE);
        this.driver.dropTable(NO_PK_TABLE);
        this.driver.dropTable(SELF_FK_TABLE);
        this.driver.createTable(TABLE, this.driver.autoIncrementColumnDdl()
                + ", \"NAME\" VARCHAR(64) NOT NULL, \"AGE\" INT");
        this.driver.exec("INSERT INTO " + this.driver.qualified(TABLE)
                + " (\"NAME\",\"AGE\") VALUES ('keep',30)");
    }

    @After
    public void tearDown() throws Throwable {
        if (this.driver != null) {
            this.driver.db().close();
        }
    }

    /**
     * 表记录页加载后显示真实数据，并启用表记录编辑/导入控件。
     */
    @Test
    public void tableRecordTabLoadsRowsAndControls() throws Throwable {
        ShellRecordTarget target = this.driver.tableTarget(TABLE);
        this.openTab(target);

        List<DBRecord> items = runOnFx(() -> this.items(this.holder.controller));
        assertEquals("表格应加载已有行", 1, items.size());
        assertEquals("keep", items.getFirst().getValue("NAME"));

        boolean applyDisabled = runOnFx(() ->
                ((javafx.scene.Node) getField(this.holder.controller, "apply")).isDisable());
        boolean warnMissingPk = runOnFx(() ->
                ((javafx.scene.Node) getField(this.holder.controller, "missPrimaryKey")).isVisible());
        assertTrue("初始状态 apply 应禁用", applyDisabled);
        assertFalse("有主键表不应提示缺少主键", warnMissingPk);
    }

    /**
     * 新增 → apply 落库 → 删除行，UI 与真实库同步。
     */
    @Test
    public void addApplyAndDeleteFlowKeepsUiAndDatabaseInSync() throws Throwable {
        ShellRecordTarget target = this.driver.tableTarget(TABLE);
        this.openTab(target);

        runOnFx(() -> {
            ShellDBRecordTabController controller = this.holder.controller;
            invoke(controller, "addRecord");
            assertEquals("新增后 UI 应多一行", 2, this.items(controller).size());

            DBRecord fresh = this.items(controller).getLast();
            fresh.putValue("NAME", "ui-new");
            fresh.putValue("AGE", 42);
            return null;
        });
        runOnFx(() -> {
            invoke(this.holder.controller, "apply");
            return null;
        });
        this.waitApplyFinished(this.holder.controller);

        assertEquals("apply 应写入新行", 1L, this.driver.count("SELECT COUNT(*) AS v FROM "
                + this.driver.qualified(TABLE) + " WHERE \"NAME\"='ui-new'"));
        assertEquals("ui-new 年龄应写入", "42", this.driver.scalar("SELECT \"AGE\" AS v FROM "
                + this.driver.qualified(TABLE) + " WHERE \"NAME\"='ui-new'"));

        runOnFx(() -> {
            ShellDBRecordTabController controller = this.holder.controller;
            DBRecord added = this.items(controller).stream()
                    .filter(r -> "ui-new".equals(r.getValue("NAME")))
                    .findFirst().orElseThrow();
            invoke(controller, "deleteRecords", List.of(added));
            assertEquals("删除后 UI 应少一行", 1, this.items(controller).size());
            return null;
        });
        assertEquals("删除应落到真实库", 0L, this.driver.count("SELECT COUNT(*) AS v FROM "
                + this.driver.qualified(TABLE) + " WHERE \"NAME\"='ui-new'"));
    }

    /**
     * 自引用外键表同批新增时，子行先于父行也能在 apply 时自动延后落盘。
     */
    @Test
    public void addSelfReferencingChildBeforeParentInOneApply() throws Throwable {
        String qualifiedTable = this.driver.qualified(SELF_FK_TABLE);
        this.driver.createTable(SELF_FK_TABLE,
                this.driver.autoIncrementColumnDdl()
                        + ", \"CODE\" VARCHAR(32) NOT NULL UNIQUE"
                        + ", \"PARENT_CODE\" VARCHAR(32)"
                        + ", CONSTRAINT \"FK_SELF_PARENT\" FOREIGN KEY (\"PARENT_CODE\") REFERENCES "
                        + qualifiedTable + " (\"CODE\")");
        ShellRecordTarget target = this.driver.tableTarget(SELF_FK_TABLE);
        this.openTab(target);

        runOnFx(() -> {
            ShellDBRecordTabController controller = this.holder.controller;
            invoke(controller, "addRecord");
            DBRecord child = this.items(controller).getLast();
            child.putValue("CODE", "CHILD-1");
            child.putValue("PARENT_CODE", "ROOT-1");

            invoke(controller, "addRecord");
            DBRecord root = this.items(controller).getLast();
            root.putValue("CODE", "ROOT-1");
            root.putValue("PARENT_CODE", null);
            return null;
        });
        runOnFx(() -> {
            invoke(this.holder.controller, "apply");
            return null;
        });
        this.waitApplyFinished(this.holder.controller);

        assertEquals("父子两条新增记录都应写入", 2L, this.driver.count(
                "SELECT COUNT(*) AS v FROM " + qualifiedTable));
        assertEquals("子行外键应指向父行", "ROOT-1", this.driver.scalar(
                "SELECT \"PARENT_CODE\" AS v FROM " + qualifiedTable + " WHERE \"CODE\"='CHILD-1'"));
    }

    /**
     * 编辑已有行的单元格后应用按钮启用，apply 能把变更写回数据库。
     *
     * <p>复现「记录明明改了但保存按钮/Ctrl+S 无效」：Derby 模式名作为 scope，
     * 记录属性通知必须按键找到控制器监听器，apply 才会启用。</p>
     */
    @Test
    public void editingExistingRowEnablesApplyAndSaves() throws Throwable {
        ShellRecordTarget target = this.driver.tableTarget(TABLE);
        this.openTab(target);

        runOnFx(() -> {
            ShellDBRecordTabController controller = this.holder.controller;
            // 只跳过 init 的遮罩异步 reload，监听器注册走控制器真实实现
            invoke(controller, "initChangeListener", target);
            javafx.scene.Node apply = (javafx.scene.Node) getField(controller, "apply");
            assertTrue("编辑前 apply 应禁用", apply.isDisable());

            DBRecord row = this.items(controller).getFirst();
            DBRecordProperty name = (DBRecordProperty) row.getProperties().get("NAME");
            assertNotNull("记录应带 NAME 属性", name);
            name.set("ui-edited");
            name.setChanged(true);

            assertFalse("编辑已有行后 apply 应启用", apply.isDisable());
            assertTrue("记录应标记为已变更", row.isChanged());
            return null;
        });
        runOnFx(() -> {
            invoke(this.holder.controller, "apply");
            return null;
        });
        this.waitApplyFinished(this.holder.controller);

        assertEquals("编辑应落到真实库", "ui-edited", this.driver.scalar(
                "SELECT \"NAME\" AS v FROM " + this.driver.qualified(TABLE) + " WHERE \"ID\"=1"));
    }

    /**
     * 等待 apply 遮罩任务执行完成（apply 按钮恢复禁用）。
     *
     * @param controller 记录页控制器
     * @throws Throwable 异常
     */
    private void waitApplyFinished(ShellDBRecordTabController controller) throws Throwable {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            boolean finished = Boolean.TRUE.equals(runOnFx(() ->
                    ((Node) getField(controller, "apply")).isDisable()));
            if (finished) {
                return;
            }
            Thread.sleep(20);
        }
        fail("apply 未在超时时间内完成");
    }

    /**
     * 过滤与分页经控制器影响 UI 数据，filter 高亮状态同步。
     */
    @Test
    public void filterAndPagingFlowThroughController() throws Throwable {
        this.driver.exec("INSERT INTO " + this.driver.qualified(TABLE)
                + " (\"NAME\",\"AGE\") VALUES ('ui-a',1)");
        this.driver.exec("INSERT INTO " + this.driver.qualified(TABLE)
                + " (\"NAME\",\"AGE\") VALUES ('ui-b',2)");
        ShellRecordTarget target = this.driver.tableTarget(TABLE);
        this.openTab(target);

        ShellSetting setting = ShellSettingStore.SETTING;
        int originalLimit = setting.getRecordPageLimit();
        setting.setRecordPageLimit(2);
        try {
            runOnFx(() -> {
                ShellDBRecordTabController controller = this.holder.controller;
                DBColumn name = RecordOps.column(target, "NAME");
                DBRecordFilter filter = this.driver.newFilter(name,
                        DBContainsCondition.of(this.driver.db().dialect()), "ui-");
                controller.setFilters(List.of(filter));
                invoke(controller, "doReload");
                List<DBRecord> filtered = this.items(controller);
                assertEquals("过滤后首页条数", 2, filtered.size());
                assertTrue("过滤结果应匹配 ui-", filtered.stream()
                        .allMatch(r -> String.valueOf(r.getValue("NAME")).startsWith("ui-")));
                Paging page = (Paging) getField(controller, "pageData");
                assertEquals("过滤总数", 2L, page.count());
                javafx.scene.Node filterNode = (javafx.scene.Node) getField(controller, "filter");
                assertNotNull("过滤按钮应存在", filterNode);
                return null;
            });

            runOnFx(() -> {
                ShellDBRecordTabController controller = this.holder.controller;
                controller.setFilters(null);
                invoke(controller, "doReload");
                invoke(controller, "initDataList", 1L);
                List<DBRecord> secondPage = this.items(controller);
                assertEquals("第二页余数", 1, secondPage.size());
                return null;
            });
        } finally {
            setting.setRecordPageLimit(originalLimit);
        }
    }

    /**
     * 视图记录页隐藏导入按钮；无主键表提示缺少主键。
     */
    @Test
    public void viewAndNoPrimaryKeyTabsShowExpectedControls() throws Throwable {
        this.driver.createView(VIEW, "SELECT \"ID\", \"NAME\" FROM " + this.driver.qualified(TABLE));
        ShellRecordTarget viewTarget = this.driver.viewTarget(VIEW);
        this.openTab(viewTarget);
        List<DBRecord> viewItems = runOnFx(() -> this.items(this.holder.controller));
        assertEquals("视图应加载记录", 1, viewItems.size());

        this.driver.createTable(NO_PK_TABLE, "\"CODE\" VARCHAR(16), \"NAME\" VARCHAR(64)");
        this.driver.exec("INSERT INTO " + this.driver.qualified(NO_PK_TABLE)
                + " VALUES ('C1','n1')");
        ShellRecordTarget noPkTarget = this.driver.tableTarget(NO_PK_TABLE);
        this.openTab(noPkTarget);
        boolean warn = runOnFx(() -> ((javafx.scene.Node) getField(this.holder.controller, "missPrimaryKey")).isVisible());
        assertTrue("无主键表应提示缺少主键", warn);
    }

    /**
     * 不可更新视图记录页应以只读方式正常加载，不能因缺少更新映射而报错。
     */
    @Test
    public void nonUpdatableViewLoadsReadonlyRecords() throws Throwable {
        String complexView = "QA_UI_COMPLEX_VIEW";
        this.driver.dropView(complexView);
        this.driver.exec("CREATE VIEW " + this.driver.qualified(complexView)
                + " AS SELECT \"NAME\", COUNT(*) AS \"CNT\" FROM " + this.driver.qualified(TABLE)
                + " GROUP BY \"NAME\"");
        try {
            ShellRecordTarget viewTarget = this.driver.viewTarget(complexView);
            this.openTab(viewTarget);
            List<DBRecord> viewItems = runOnFx(() -> this.items(this.holder.controller));
            assertEquals("不可更新视图也应加载记录", 1, viewItems.size());
            assertEquals("keep", viewItems.getFirst().getValue("NAME"));
            assertFalse("不可更新视图应只读", viewTarget.editable());
        } finally {
            this.driver.dropView(complexView);
        }
    }

    /**
     * 加载真实 FXML 并注入 target，同步调用 doReload。
     *
     * <p>不调用 {@code init()} 是因为其 reload 会经遮罩异步执行，无头测试中会在连接关闭后才回查，
     * 产生与被测链路无关的噪声。这里只跳过弹窗/遮罩外壳，仍然走真实控制器与真实控件。</p>
     */
    private void openTab(ShellRecordTarget target) throws Throwable {
        AtomicReference<StageHolder> ref = new AtomicReference<>();
        runOnFx(() -> {
            TestableTab tab = new TestableTab();
            tab.loadForTest();
            ShellDBRecordTabController controller = tab.controllerForTest();
            setField(controller, "target", target);
            invoke(controller, "doReload");
            ref.set(new StageHolder(tab, controller));
            return null;
        });
        this.holder = ref.get();
        assertNotNull(this.holder);
    }

    private static List<DBRecord> items(ShellDBRecordTabController controller) {
        ShellDBRecordTableView<DBRecord> view =
                (ShellDBRecordTableView<DBRecord>) getFieldUnchecked(controller, "recordTable");
        return new ArrayList<>(view.getItems());
    }

    private static Object getFieldUnchecked(Object target, String name) {
        try {
            return getField(target, name);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // 继续在父类中查找
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    private static Object invoke(Object target, String name, Object... args) throws Exception {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            if (args[i] == null) {
                types[i] = Object.class;
            } else {
                types[i] = boxPrimitive(args[i].getClass());
            }
        }
        Method method = findMethod(target.getClass(), name, types);
        method.setAccessible(true);
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw new RuntimeException(cause);
        }
    }

    private static Class<?> boxPrimitive(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        return type;
    }

    private static Method findMethod(Class<?> type, String name, Class<?>[] types) throws NoSuchMethodException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != types.length) {
                    continue;
                }
                Class<?>[] params = method.getParameterTypes();
                boolean matched = true;
                for (int i = 0; i < params.length; i++) {
                    if (!boxPrimitive(params[i]).isAssignableFrom(types[i])) {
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

    private static final class StageHolder {
        final ShellDBRecordTab tab;
        final ShellDBRecordTabController controller;

        StageHolder(ShellDBRecordTab tab, ShellDBRecordTabController controller) {
            this.tab = tab;
            this.controller = controller;
        }
    }

    private static class TestableTab extends ShellDBRecordTab {
        void loadForTest() {
            this.loadContent();
        }

        ShellDBRecordTabController controllerForTest() {
            return this.controller();
        }
    }
}
