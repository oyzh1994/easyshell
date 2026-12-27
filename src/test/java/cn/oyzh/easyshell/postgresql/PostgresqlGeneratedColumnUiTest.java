package cn.oyzh.easyshell.postgresql;

import cn.oyzh.fx.db.column.DBColumnKindComboBox;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.tabs.postgresql.table.ShellPostgresqlTableColumnExtraController;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL 表设计页字段额外面板的界面装载与生成列控件测试。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class PostgresqlGeneratedColumnUiTest {

    /**
     * 初始化 JavaFX 与字段类型注册表
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 额外面板能装载，且生成列控件齐全
     *
     * @throws Exception 异常
     */
    @Test
    public void loadsGeneratedColumnDesignControls() throws Exception {
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl(
                    "/tabs/postgresql/table/shellPostgresqlTableColumnExtra.fxml");
            assertNotNull(result.getNode());
            ShellPostgresqlTableColumnExtraController controller =
                    (ShellPostgresqlTableColumnExtraController) result.getController();
            assertTrue(getField(controller, "columnKind") instanceof DBColumnKindComboBox);
            DBColumnKindComboBox kind = (DBColumnKindComboBox) getField(controller, "columnKind");
            assertTrue(kind.getItems().contains(PostgresqlColumn.KIND_NORMAL));
            assertTrue(kind.getItems().contains(PostgresqlColumn.KIND_GENERATED));
            assertTrue(getField(controller, "generatedExpression") instanceof ClearableTextField);
            assertTrue(getField(controller, "generatedStorage") instanceof FXComboBox<?>);
            assertTrue(getField(controller, "generatedExpressionBox") instanceof FXHBox);
            assertTrue(getField(controller, "generatedStorageBox") instanceof FXHBox);
        });
    }

    /**
     * 生成列选中时显示表达式与存储方式，并隐藏默认值/自增
     *
     * @throws Exception 异常
     */
    @Test
    public void generatedColumnShowsExpressionAndStorage() throws Exception {
        runOnFx(() -> {
            ShellPostgresqlTableColumnExtraController controller = loadController();
            PostgresqlColumn column = column("c_upper");
            column.setGeneratedExpression("upper(\"c_text\")");
            column.setGeneratedStorage(PostgresqlColumn.STORAGE_STORED);
            column.normalizeGeneratedAttributes();
            controller.init(column, null);

            assertEquals(PostgresqlColumn.KIND_GENERATED,
                    ((FXComboBox<?>) getField(controller, "columnKind")).getValue());
            assertTrue(((FXHBox) getField(controller, "generatedExpressionBox")).isVisible());
            assertTrue(((FXHBox) getField(controller, "generatedStorageBox")).isVisible());
            assertEquals("upper(\"c_text\")",
                    ((ClearableTextField) getField(controller, "generatedExpression")).getTextTrim());
            assertEquals(PostgresqlColumn.STORAGE_STORED,
                    ((FXComboBox<?>) getField(controller, "generatedStorage")).getValue());
            assertFalse(((FXHBox) getField(controller, "defaultValueBox")).isVisible());
            assertFalse(((FXHBox) getField(controller, "autoIncrementBox")).isVisible());
        });
    }

    /**
     * 普通列选中时隐藏生成列控件，且存储方式回落到 STORED
     *
     * @throws Exception 异常
     */
    @Test
    public void normalColumnHidesGeneratedControls() throws Exception {
        runOnFx(() -> {
            ShellPostgresqlTableColumnExtraController controller = loadController();
            PostgresqlColumn column = column("c_text");
            controller.init(column, null);

            assertEquals(PostgresqlColumn.KIND_NORMAL,
                    ((FXComboBox<?>) getField(controller, "columnKind")).getValue());
            assertFalse(((FXHBox) getField(controller, "generatedExpressionBox")).isVisible());
            assertFalse(((FXHBox) getField(controller, "generatedStorageBox")).isVisible());
            assertEquals("", ((ClearableTextField) getField(controller, "generatedExpression")).getTextTrim());
            assertEquals(PostgresqlColumn.STORAGE_STORED,
                    ((FXComboBox<?>) getField(controller, "generatedStorage")).getValue());
        });
    }

    /**
     * 装载额外面板
     *
     * @return 控制器
     */
    private static ShellPostgresqlTableColumnExtraController loadController() {
        FXMLResult result = FXMLLoaderExt.loadFromUrl(
                "/tabs/postgresql/table/shellPostgresqlTableColumnExtra.fxml");
        return (ShellPostgresqlTableColumnExtraController) result.getController();
    }

    /**
     * 获取字段
     *
     * @param target 目标
     * @param name   字段名称
     * @return 处理结果
     * @throws Exception 异常
     */
    private static Object getField(Object target, String name) throws Exception {
        Field field = null;
        for (Class<?> type = target.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            try {
                field = type.getDeclaredField(name);
                break;
            } catch (NoSuchFieldException ignored) {
            }
        }
        if (field == null) {
            throw new NoSuchFieldException(name);
        }
        field.setAccessible(true);
        return field.get(target);
    }

    /**
     * 在 JavaFX 线程执行断言逻辑
     *
     * @param runnable 逻辑
     * @throws Exception 异常
     */
    private static void runOnFx(FxRunnable runnable) throws Exception {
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
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @return 处理结果
     */
    private static PostgresqlColumn column(String name) {
        PostgresqlColumn column = new PostgresqlColumn();
        column.setName(name);
        column.setType("TEXT");
        column.setSchema("demo");
        column.setTableName("dt_demo_text");
        column.setNullable(true);
        return column;
    }

    /**
     * JavaFX 断言逻辑
     */
    private interface FxRunnable {

        /**
         * 执行
         *
         * @throws Exception 异常
         */
        void run() throws Exception;
    }
}
