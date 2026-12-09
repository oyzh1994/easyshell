package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 表设计页字段类型下拉回填不得把副本误标为已变更。
 */
public class ShellDBColumnTypeControlTest {

    /**
     * 初始化 JavaFX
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
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * MySQL 初次回填类型不产生变更标记
     *
     * @throws Exception 异常
     */
    @Test
    public void mysqlInitialTypeDoesNotMarkChanged() throws Exception {
        MysqlColumn source = new MysqlColumn();
        source.setType("char(10)");
        source.setName("a");
        source.setSize(10);
        runOnFx(() -> {
            MysqlColumn copy = ShellDBModelUtil.copyOf(source);
            DBFiledTypeComboBox combo = ShellDBColumnControlHelper.typeControl(copy, DBDialect.MYSQL);
            assertEquals("char", combo.getSelectedItem());
            assertEquals("CHAR", combo.getConverter().toString("char"));
            assertEquals("char", copy.getType());
            assertFalse(copy.isChanged());
            assertTrue(copy.changedFlag().isEmpty());
            assertEquals("", copy.statusProperty().get());
        });
    }

    /**
     * MariaDB 初次回填类型不产生变更标记
     *
     * @throws Exception 异常
     */
    @Test
    public void mariadbInitialTypeDoesNotMarkChanged() throws Exception {
        MariadbColumn source = new MariadbColumn();
        source.setType("varchar(300)");
        source.setName("ab1");
        source.setSize(300);
        runOnFx(() -> {
            MariadbColumn copy = ShellDBModelUtil.copyOf(source);
            DBFiledTypeComboBox combo = ShellDBColumnControlHelper.typeControl(copy, DBDialect.MARIADB);
            assertEquals("varchar", combo.getSelectedItem());
            assertEquals("VARCHAR", combo.getConverter().toString("varchar"));
            assertEquals("varchar", copy.getType());
            assertFalse(copy.isChanged());
            assertTrue(copy.changedFlag().isEmpty());
            assertEquals("", copy.statusProperty().get());
        });
    }

    /**
     * 用户主动改类型仍要标记为已变更
     *
     * @throws Exception 异常
     */
    @Test
    public void userTypeChangeStillMarksChanged() throws Exception {
        runOnFx(() -> {
            MysqlColumn column = new MysqlColumn();
            column.setType("char(10)");
            column.setName("a");
            column.setSize(10);
            DBFiledTypeComboBox combo = ShellDBColumnControlHelper.typeControl(column, DBDialect.MYSQL);
            combo.getSelectionModel().select("VARCHAR");
            assertEquals("VARCHAR", column.getType());
            assertTrue(column.isChanged());
            assertTrue(column.changedFlag().containsKey("type"));
            assertEquals("*", column.statusProperty().get());
        });
    }

    /**
     * 程序化回填保留原始文本，但仍通知监听器刷新界面
     *
     * @throws Exception 异常
     */
    @Test
    public void programmaticSelectPreservesTextAndStillNotifies() throws Exception {
        runOnFx(() -> {
            DBFiledTypeComboBox combo = new DBFiledTypeComboBox();
            combo.setDialect(DBDialect.MYSQL);
            AtomicInteger changes = new AtomicInteger();
            combo.selectedItemChanged((observable, oldValue, newValue) -> changes.incrementAndGet());
            combo.select("char");
            assertEquals("char", combo.getSelectedItem());
            assertEquals("CHAR", combo.getConverter().toString("char"));
            assertEquals(1, changes.get());
        });
    }

    /**
     * 仅大小写不同不算文本变化
     *
     * @throws Exception 异常
     */
    @Test
    public void caseOnlySelectionIsNotAChange() throws Exception {
        runOnFx(() -> {
            DBFiledTypeComboBox combo = new DBFiledTypeComboBox();
            combo.setDialect(DBDialect.MYSQL);
            AtomicInteger changes = new AtomicInteger();
            combo.selectedItemChanged((observable, oldValue, newValue) -> changes.incrementAndGet());
            combo.select("CHAR");
            assertEquals(1, changes.get());
            combo.getItems().add("char");
            combo.getSelectionModel().select("char");
            assertEquals("char", combo.getSelectedItem());
            assertEquals(1, changes.get());
        });
    }

    /**
     * 在 JavaFX 线程执行断言
     *
     * @param runnable 执行体
     * @throws Exception 异常
     */
    private static void runOnFx(FxRunnable runnable) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError(error[0]);
        }
    }

    /**
     * JavaFX 执行体
     */
    @FunctionalInterface
    private interface FxRunnable {
        void run();
    }
}
