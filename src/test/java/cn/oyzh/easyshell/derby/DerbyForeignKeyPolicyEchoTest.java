package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.derby.object.DerbyColumnDefinitionParser;
import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Derby 外键策略回显回归：系统目录/DDL 省略默认 NO ACTION 时不能回显成 CASCADE。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyForeignKeyPolicyEchoTest {

    private static final String CREATE_SQL = """
            CREATE TABLE "DEMO"."CHILD" (
                "ID" INTEGER NOT NULL,
                "PID" INTEGER,
                CONSTRAINT "FK_NA" FOREIGN KEY("PID") REFERENCES "DEMO"."PARENT"("ID")
            )""";

    @BeforeClass
    public static void initFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void omittedActionsAreNoAction() {
        List<DerbyForeignKey> keys = DerbyColumnDefinitionParser.foreignKeys(CREATE_SQL);
        assertEquals(1, keys.size());
        assertEquals("NO ACTION", keys.get(0).getDeletePolicy());
        assertEquals("NO ACTION", keys.get(0).getUpdatePolicy());
        assertFalse("回读到确定策略后不应被下拉首项改写", keys.get(0).isChanged());
    }

    @Test
    public void explicitActionsArePreserved() {
        String sql = CREATE_SQL.replace("\"ID\")", "\"ID\") ON DELETE  NO   ACTION");
        List<DerbyForeignKey> keys = DerbyColumnDefinitionParser.foreignKeys(sql);
        assertEquals(1, keys.size());
        assertEquals("NO ACTION", keys.get(0).getDeletePolicy());
        assertEquals("NO ACTION", keys.get(0).getUpdatePolicy());

        String cascade = CREATE_SQL.replace("\"ID\")", "\"ID\") ON DELETE CASCADE ON UPDATE RESTRICT");
        List<DerbyForeignKey> cascadeKeys = DerbyColumnDefinitionParser.foreignKeys(cascade);
        assertEquals("CASCADE", cascadeKeys.get(0).getDeletePolicy());
        assertEquals("RESTRICT", cascadeKeys.get(0).getUpdatePolicy());
    }

    @Test
    public void policyControlsEchoNoAction() throws Exception {
        runOnFx(() -> {
            DerbyForeignKey key = new DerbyForeignKey("FK_NA");
            DerbyForeignKey parsed = DerbyColumnDefinitionParser.foreignKeys(CREATE_SQL).get(0);
            key.setDeletePolicy(parsed.getDeletePolicy());
            key.setUpdatePolicy(parsed.getUpdatePolicy());

            FXComboBox<String> delete = ShellDBForeignKeyControlHelper.deletePolicyControl(
                    new DBForeignKeyDeletePolicyComboBox(DBDialect.DERBY), key);
            FXComboBox<String> update = ShellDBForeignKeyControlHelper.updatePolicyControl(
                    new DBForeignKeyUpdatePolicyComboBox(DBDialect.DERBY), key);
            assertEquals("NO ACTION", delete.getSelectedItem());
            assertEquals("NO ACTION", update.getSelectedItem());
            assertEquals("NO ACTION", key.getDeletePolicy());
            assertEquals("NO ACTION", key.getUpdatePolicy());
            assertFalse("下拉初始化不应把外键标记为已变更", key.isChanged());
        });
    }

    private static void runOnFx(Runnable runnable) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];
        javafx.application.Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX task timeout", done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError(error[0]);
        }
    }
}
