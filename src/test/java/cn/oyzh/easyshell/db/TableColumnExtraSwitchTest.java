package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 表设计页字段额外面板切换字段时的回归测试。
 * <p>
 * 额外面板在 {@code init} 里会重置「自动递增类型」下拉选项，清空选项会触发下拉值变化事件。
 * 若这一步没有屏蔽变更回调，就会拿上一个字段的控件状态（默认值、自增、键长度等）回写进新选中的字段：
 * 界面上表现为「点一下某一行，该行立刻变成已变更」，实际上字段属性已经被悄悄改掉。
 * <p>
 * 该缺陷存在于同样在 {@code init} 里重置自动递增类型选项的四种方言：PostgreSQL、DB2、Oracle、达梦。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class TableColumnExtraSwitchTest {

    /**
     * 初始化 JavaFX 与各方言字段类型注册表
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DB2, ShellDb2ColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.ORACLE, ShellOracleColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.DAMENG, ShellDamengColumnUtil::init);
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 切换字段不得把新字段标记为已变更，也不得写入上一个字段的属性
     *
     * @throws Exception 异常
     */
    @Test
    public void switchingColumnDoesNotPolluteTarget() throws Exception {
        runOnFx(() -> {
            for (Map.Entry<String, Class<? extends DBColumn>> entry : panels().entrySet()) {
                String name = entry.getKey();
                Class<? extends DBColumn> columnType = entry.getValue();
                Object controller = loadController(name, columnType);
                DBColumn source = column(name + "-source", columnType, "INTEGER");
                source.setAutoIncrement(true);
                source.setDefaultValue("1");
                // 记录原始快照后，后续改动才会被判定为「已变更」
                source.initStatus();
                DBColumn target = column(name + "-target", columnType, "CHAR");
                target.initStatus();

                init(controller, columnType, source);
                init(controller, columnType, target);

                assertFalse(name + "：切换字段不应把目标字段标记为已变更", target.isChanged());
                assertFalse(name + "：目标字段不应继承上一个字段的自增属性", target.isAutoIncrement());
                assertNull(name + "：目标字段不应继承上一个字段的默认值", target.getDefaultValue());
            }
        });
    }

    /**
     * 同一个字段重复初始化不应产生变更
     *
     * @throws Exception 异常
     */
    @Test
    public void reinitSameColumnKeepsClean() throws Exception {
        runOnFx(() -> {
            for (Map.Entry<String, Class<? extends DBColumn>> entry : panels().entrySet()) {
                String name = entry.getKey();
                Class<? extends DBColumn> columnType = entry.getValue();
                Object controller = loadController(name, columnType);
                DBColumn column = column(name + "-self", columnType, "INTEGER");
                column.setAutoIncrement(true);
                column.setDefaultValue("1");
                column.initStatus();

                init(controller, columnType, column);
                init(controller, columnType, column);

                assertFalse(name + "：重复初始化同一字段不应标记变更", column.isChanged());
                assertTrue(name + "：重复初始化不应清掉自增属性", column.isAutoIncrement());
                assertEquals(name + "：重复初始化不应清掉默认值", "1", column.getDefaultValue());
            }
        });
    }

    /**
     * 待测试的额外面板
     *
     * @return 方言名称与字段类型的映射
     */
    private static Map<String, Class<? extends DBColumn>> panels() {
        Map<String, Class<? extends DBColumn>> panels = new LinkedHashMap<>();
        panels.put("postgresql", PostgresqlColumn.class);
        panels.put("db2", Db2Column.class);
        panels.put("oracle", OracleColumn.class);
        panels.put("dameng", DamengColumn.class);
        return panels;
    }

    /**
     * 装载额外面板，并补上运行期才会注册的变更监听器
     *
     * @param dialect    方言名称
     * @param columnType 字段类型
     * @return 控制器
     * @throws Exception 异常
     */
    private static Object loadController(String dialect, Class<? extends DBColumn> columnType) throws Exception {
        String resource = "/tabs/" + dialect + "/table/shell" + dialect.substring(0, 1).toUpperCase()
                + dialect.substring(1) + "TableColumnExtra.fxml";
        assertTrue("缺少额外面板资源：" + resource, resourceExists(resource));
        Object controller = FXMLLoaderExt.loadFromUrl(resource).getController();
        // 控件的变更监听器由 bindListeners 注册，FXML 装载时不会调用，需手动触发以贴近真实运行
        Method bindListeners = controller.getClass().getDeclaredMethod("bindListeners");
        bindListeners.setAccessible(true);
        bindListeners.invoke(controller);
        return controller;
    }

    /**
     * 判断资源是否存在
     *
     * @param resource 资源路径
     * @return 结果
     */
    private static boolean resourceExists(String resource) {
        return TableColumnExtraSwitchTest.class.getResource(resource) != null;
    }

    /**
     * 调用额外面板的 init
     *
     * @param controller 控制器
     * @param columnType 字段类型
     * @param column     字段
     * @throws Exception 异常
     */
    private static void init(Object controller, Class<? extends DBColumn> columnType, DBColumn column) throws Exception {
        for (Method method : controller.getClass().getMethods()) {
            if (method.getName().equals("init") && method.getParameterCount() == 2
                    && method.getParameterTypes()[0].isAssignableFrom(columnType)) {
                method.invoke(controller, column, null);
                return;
            }
        }
        throw new AssertionError("未找到 " + controller.getClass().getSimpleName() + "#init");
    }

    /**
     * 构造字段
     *
     * @param name       名称
     * @param columnType 字段类型
     * @param type       字段类型名称
     * @return 字段
     */
    private static DBColumn column(String name, Class<? extends DBColumn> columnType, String type) throws Exception {
        DBColumn column = columnType.getDeclaredConstructor().newInstance();
        column.setName(name);
        column.setType(type);
        column.setSchema("demo");
        column.setTableName("dt_demo_text");
        column.setNullable(true);
        return column;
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
