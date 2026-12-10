package cn.oyzh.easyshell.db;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import javafx.application.Platform;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 外键删除/更新策略下拉框的方言适配测试。
 *
 * <p>ON DELETE 与 ON UPDATE 的引用动作支持集在各方言间不同，两套组件必须分别
 * 按方言给出正确选项，不能共用一套笼统策略。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellFKPolicyComboBoxTest {

    @BeforeClass
    public static void initFx() {
        try {
            Platform.startup(() -> {
            });
        } catch (IllegalStateException ignored) {
            // JavaFX 工具包已启动
        }
    }

    private static List<String> deleteItems(DBDialect dialect) throws Exception {
        return fxItems(() -> new DBForeignKeyDeletePolicyComboBox(dialect).getItems());
    }

    private static List<String> updateItems(DBDialect dialect) throws Exception {
        return fxItems(() -> new DBForeignKeyUpdatePolicyComboBox(dialect).getItems());
    }

    private static List<String> fxItems(java.util.function.Supplier<List<String>> supplier) throws Exception {
        List<List<String>> box = new java.util.ArrayList<>();
        Throwable[] error = new Throwable[1];
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                box.add(List.copyOf(supplier.get()));
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        Assert.assertTrue("JavaFX task timeout", done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError(error[0]);
        }
        return box.get(0);
    }

    @Test
    public void oracleUpdateOnlyNoAction() throws Exception {
        Assert.assertEquals(List.of("NO ACTION"), updateItems(DBDialect.ORACLE));
    }

    @Test
    public void oracleDeleteHasNoRestrictAndNoSetDefault() throws Exception {
        List<String> items = deleteItems(DBDialect.ORACLE);
        Assert.assertTrue(items.contains("CASCADE"));
        Assert.assertTrue(items.contains("SET NULL"));
        Assert.assertFalse(items.contains("RESTRICT"));
        Assert.assertFalse(items.contains("SET DEFAULT"));
    }

    @Test
    public void db2UpdateOnlyRestrictAndNoAction() throws Exception {
        List<String> items = updateItems(DBDialect.DB2);
        Assert.assertTrue(items.contains("NO ACTION"));
        Assert.assertTrue(items.contains("RESTRICT"));
        Assert.assertFalse(items.contains("CASCADE"));
        Assert.assertFalse(items.contains("SET NULL"));
        Assert.assertFalse(items.contains("SET DEFAULT"));
    }

    @Test
    public void mySqlRejectsSetDefaultInBothActions() throws Exception {
        Assert.assertFalse(deleteItems(DBDialect.MYSQL).contains("SET DEFAULT"));
        Assert.assertFalse(updateItems(DBDialect.MYSQL).contains("SET DEFAULT"));
        Assert.assertFalse(deleteItems(DBDialect.MARIADB).contains("SET DEFAULT"));
        Assert.assertFalse(updateItems(DBDialect.MARIADB).contains("SET DEFAULT"));
    }

    @Test
    public void sqlServerHasNoRestrictButSetDefault() throws Exception {
        for (DBDialect dialect : List.of(DBDialect.SQLSERVER)) {
            List<String> delete = deleteItems(dialect);
            List<String> update = updateItems(dialect);
            Assert.assertFalse(delete.contains("RESTRICT"));
            Assert.assertFalse(update.contains("RESTRICT"));
            Assert.assertTrue(delete.contains("SET DEFAULT"));
            Assert.assertTrue(update.contains("SET DEFAULT"));
        }
    }

    @Test
    public void damengAndPostgreSqlSupportAllInBothActions() throws Exception {
        for (DBDialect dialect : List.of(DBDialect.DAMENG, DBDialect.POSTGRESQL)) {
            List<String> expected = List.of("CASCADE", "NO ACTION", "RESTRICT", "SET NULL", "SET DEFAULT");
            Assert.assertEquals(expected, deleteItems(dialect));
            Assert.assertEquals(expected, updateItems(dialect));
        }
    }

    @Test
    public void h2AndSqliteSupportAllInBothActions() throws Exception {
        for (DBDialect dialect : List.of(DBDialect.H2, DBDialect.SQLITE)) {
            List<String> expected = List.of("CASCADE", "NO ACTION", "RESTRICT", "SET NULL", "SET DEFAULT");
            Assert.assertEquals(expected, deleteItems(dialect));
            Assert.assertEquals(expected, updateItems(dialect));
        }
    }

    @Test
    public void deleteAndUpdateDifferWhereDatabaseRequires() throws Exception {
        Assert.assertNotEquals(deleteItems(DBDialect.ORACLE), updateItems(DBDialect.ORACLE));
        Assert.assertNotEquals(deleteItems(DBDialect.DB2), updateItems(DBDialect.DB2));
        Assert.assertEquals(deleteItems(DBDialect.POSTGRESQL), updateItems(DBDialect.POSTGRESQL));
    }
}
