package cn.oyzh.easyshell.data.db;

import cn.oyzh.easyshell.controller.db.data.ShellDBDataExportController;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportOptions;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportFile;
import cn.oyzh.easyshell.db.data.dto.ShellDataImportOptions;
import cn.oyzh.easyshell.db.data.ui.ShellDataExportTableTableView;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DataDumpHandler;
import cn.oyzh.fx.db.data.handler.DataExportHandler;
import cn.oyzh.fx.db.data.handler.DataImportHandler;
import cn.oyzh.fx.db.data.handler.DataRunFileHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.toggle.FXToggleGroup;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.scene.control.RadioButton;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 数据导出页 initTables 回归测试。
 * <p>
 * initTables 既会在 FX 线程（onWindowShown）调用，也会被 StageManager.showMask 在后台线程回调；
 * 旧实现直接在回调线程清空/填充表格、读取 fileType 选中项且未判空 button，存在跨线程访问控件与 NPE。
 * 本测试从后台线程直接调用 initTables，覆盖未选文件类型与查询导出的分支。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class DataExportInitTablesUiTest {

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void initTablesFromBackgroundThreadWithNoSelectedFileType() throws Throwable {
        ShellDBDataExportController controller = loadController();
        StubAdapter adapter = new StubAdapter(List.of(table("t1"), table("t2")));
        setField(controller, "adapter", adapter);
        setField(controller, "dbClient", new Object());
        setField(controller, "scope", "scope1");
        setField(controller, "tableName", "t1");
        setField(controller, "exportMode", 0);
        setField(controller, "viewObjects", false);
        setField(controller, "tableName", "t1");
        java.util.concurrent.atomic.AtomicBoolean listChanged = new java.util.concurrent.atomic.AtomicBoolean();
        java.util.concurrent.atomic.AtomicBoolean offFxMutation = new java.util.concurrent.atomic.AtomicBoolean();
        runOnFx(() -> {
            FXToggleGroup fileType = getField(controller, "fileType");
            fileType.selectToggle(null);
            ShellDataExportTableTableView view = getField(controller, "exportTableView");
            view.getItems().addListener((javafx.collections.ListChangeListener<ShellDataExportTable>) change -> {
                listChanged.set(true);
                if (!javafx.application.Platform.isFxApplicationThread()) {
                    offFxMutation.set(true);
                }
            });
            return null;
        });

        // 后台线程回调：旧实现在此处跨线程操作控件且 fileType.selectedToggle()==null 时 NPE
        invokeOnBackground(controller, "initTables");
        assertTrue("initTables 应刷新表格行", listChanged.get());
        assertTrue("initTables 不得在后台线程直接修改 FX 表格", !offFxMutation.get());

        runOnFx(() -> {
            ShellDataExportTableTableView view = getField(controller, "exportTableView");
            assertEquals(2, view.getItems().size());
            assertEquals("t1", view.getItems().get(0).getName());
            assertEquals("t2", view.getItems().get(1).getName());
            assertTrue("当前表应预选", view.getItems().get(0).isSelected());
            assertNull("未选文件类型时不应设置扩展名", view.getItems().get(0).getExtension());
            return null;
        });

        // 选择文件类型后重跑，所有行都应带上对应格式的扩展名过滤器
        runOnFx(() -> {
            FXToggleGroup fileType = getField(controller, "fileType");
            for (javafx.scene.control.Toggle toggle : fileType.getToggles()) {
                if (toggle instanceof RadioButton button && "json".equals(button.getUserData())) {
                    fileType.selectToggle(button);
                    break;
                }
            }
            assertNotNull(fileType.selectedToggle());
            return null;
        });
        invokeOnBackground(controller, "initTables");
        runOnFx(() -> {
            ShellDataExportTableTableView view = getField(controller, "exportTableView");
            assertEquals(2, view.getItems().size());
            for (ShellDataExportTable item : view.getItems()) {
                assertNotNull("已选文件类型时应设置扩展名", item.getExtension());
            }
            return null;
        });
    }

    @Test
    public void queryExportModeAddsSingleRow() throws Throwable {
        ShellDBDataExportController controller = loadController();
        ShellDBDataExportTable query = new ShellDBDataExportTable();
        query.setName("query_result");
        setField(controller, "adapter", new StubAdapter(List.of()));
        setField(controller, "dbClient", new Object());
        setField(controller, "scope", "scope1");
        setField(controller, "exportMode", 1);
        setField(controller, "viewObjects", false);
        setField(controller, "exportTable", query);
        runOnFx(() -> {
            FXToggleGroup fileType = getField(controller, "fileType");
            fileType.selectToggle(null);
            return null;
        });
        invokeOnBackground(controller, "initTables");
        runOnFx(() -> {
            ShellDataExportTableTableView view = getField(controller, "exportTableView");
            assertEquals(1, view.getItems().size());
            assertEquals("query_result", view.getItems().get(0).getName());
            return null;
        });
    }

    private static ShellDBDataExportTable table(String name) {
        ShellDBDataExportTable table = new ShellDBDataExportTable();
        table.setName(name);
        return table;
    }

    private static ShellDBDataExportController loadController() throws Throwable {
        AtomicReference<ShellDBDataExportController> ref = new AtomicReference<>();
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/db/data/shellDBDataExport.fxml");
            assertNotNull(result.getNode());
            ref.set((ShellDBDataExportController) result.getController());
            return null;
        });
        return ref.get();
    }

    private static void invokeOnBackground(ShellDBDataExportController controller, String methodName) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread thread = new Thread(() -> {
            try {
                Method method = ShellDBDataExportController.class.getDeclaredMethod(methodName);
                method.setAccessible(true);
                method.invoke(controller);
            } catch (Throwable ex) {
                error.set(ex instanceof java.lang.reflect.InvocationTargetException ite ? ite.getCause() : ex);
            }
        }, "init-tables-bg");
        thread.start();
        thread.join(5000);
        assertTrue("后台线程调用 initTables 超时/死锁", !thread.isAlive());
        if (error.get() != null) {
            throw error.get();
        }
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(target);
    }

    private static <T> T runOnFx(java.util.concurrent.Callable<T> task) throws Throwable {
        if (javafx.application.Platform.isFxApplicationThread()) {
            return task.call();
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        javafx.application.Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("FX task timeout", done.await(20, java.util.concurrent.TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    /**
     * 仅实现导出页 initTables 所需元数据的最小适配器
     */
    private static class StubAdapter implements ShellDataAdapter {

        private final List<ShellDataExportTable> objects;

        private StubAdapter(List<ShellDataExportTable> objects) {
            this.objects = objects;
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.H2;
        }

        @Override
        public ShellDataCapabilities capabilities() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<String> scopes(Object client) {
            return List.of("scope1");
        }

        @Override
        public List<? extends DBName> objects(Object client, String scope, ShellDataObjectType type) {
            return List.of();
        }

        @Override
        public List<? extends DBName> exportObjects(Object client, String scope) {
            return this.objects;
        }

        @Override
        public List<? extends DBColumn> columns(Object client, String scope, String objectName) {
            return List.of();
        }

        @Override
        public FXComboBox<String> createObjectComboBox(Object client, String scope, String defaultName) {
            throw new UnsupportedOperationException();
        }

        @Override
        public String version(Object client) {
            return "1";
        }

        @Override
        public String defaultScope(Object client) {
            return "scope1";
        }

        @Override
        public DataDumpHandler createDumpHandler(Object client, String scope) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DataExportHandler createExportHandler(Object client, String scope) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DataImportHandler createImportHandler(Object client, String scope) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DataRunFileHandler createRunFileHandler(Object client, String scope) {
            throw new UnsupportedOperationException();
        }

        @Override
        public DataTransportHandler createTransportHandler() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void applyExportHandler(DataExportHandler handler, List<ShellDataExportTable> tables, ShellDataExportOptions options) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void applyImportHandler(DataImportHandler handler, List<ShellDataImportFile> files, ShellDataImportOptions options) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void applyTransportHandler(DataTransportHandler handler, Object sourceClient, Object targetClient,
                                          String sourceScope, String targetScope, int dataType,
                                          Map<ShellDataObjectType, List<DBDataTransportObject>> objects) {
            throw new UnsupportedOperationException();
        }

        @Override
        public ShellDataExportTable wrapExportTable(Object origin) {
            return null;
        }

        @Override
        public ShellDataImportFile createImportFile(Object client, String scope) {
            throw new UnsupportedOperationException();
        }
    }
}
