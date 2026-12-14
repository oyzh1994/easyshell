package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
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
 * H2 外键策略回显回归：SCRIPT 省略默认 NO ACTION 时不能回显成 CASCADE。
 *
 * <p>H2 的 SCRIPT NODATA 对默认 NO ACTION 的外键不输出 ON DELETE/ON UPDATE 子句，
 * 解析器若把策略留空，设计页下拉会选中首项 CASCADE 并写回模型，用户看到的就是
 * 「改成 NO ACTION 后回显 CASCADE」。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2ForeignKeyPolicyEchoTest {

    private static final String CREATE_SQL = """
            CREATE TABLE "DEMO"."CHILD" (
                "ID" INTEGER NOT NULL,
                "PID" INTEGER,
                CONSTRAINT "FK_NA" FOREIGN KEY("PID") REFERENCES "DEMO"."PARENT"("ID") NOCHECK
            )""";

    @BeforeClass
    public static void initFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 未显式声明动作时按 H2 真实语义回填 NO ACTION（包含 ON UPDATE）。
     */
    @Test
    public void omittedActionsAreNoAction() {
        List<H2ForeignKey> keys = H2ColumnDefinitionParser.foreignKeys(CREATE_SQL);
        assertEquals(1, keys.size());
        assertEquals("NO ACTION", keys.get(0).getDeletePolicy());
        assertEquals("NO ACTION", keys.get(0).getUpdatePolicy());
        assertFalse("回读到确定策略后不应被下拉首项改写", keys.get(0).isChanged());
    }

    /**
     * 显式动作不能被默认值覆盖（含多空格归一化）。
     */
    @Test
    public void explicitActionsArePreserved() {
        String sql = CREATE_SQL.replace("NOCHECK", "ON DELETE  NO   ACTION NOCHECK");
        List<H2ForeignKey> keys = H2ColumnDefinitionParser.foreignKeys(sql);
        assertEquals(1, keys.size());
        assertEquals("NO ACTION", keys.get(0).getDeletePolicy());
        assertEquals("NO ACTION", keys.get(0).getUpdatePolicy());

        String cascade = CREATE_SQL.replace("NOCHECK", "ON DELETE CASCADE ON UPDATE CASCADE NOCHECK");
        List<H2ForeignKey> cascadeKeys = H2ColumnDefinitionParser.foreignKeys(cascade);
        assertEquals("CASCADE", cascadeKeys.get(0).getDeletePolicy());
        assertEquals("CASCADE", cascadeKeys.get(0).getUpdatePolicy());
    }

    /**
     * 复刻设计页初始化：下拉不应把 NO ACTION 改成 CASCADE。
     */
    @Test
    public void policyControlsEchoNoAction() throws Exception {
        runOnFx(() -> {
            H2ForeignKey key = new H2ForeignKey("FK_NA");
            H2ForeignKey parsed = H2ColumnDefinitionParser.foreignKeys(CREATE_SQL).get(0);
            key.setDeletePolicy(parsed.getDeletePolicy());
            key.setUpdatePolicy(parsed.getUpdatePolicy());

            FXComboBox<String> delete = ShellDBForeignKeyControlHelper.deletePolicyControl(
                    new DBForeignKeyDeletePolicyComboBox(DBDialect.H2), key);
            FXComboBox<String> update = ShellDBForeignKeyControlHelper.updatePolicyControl(
                    new DBForeignKeyUpdatePolicyComboBox(DBDialect.H2), key);
            assertEquals("NO ACTION", delete.getSelectedItem());
            assertEquals("NO ACTION", update.getSelectedItem());
            assertEquals("NO ACTION", key.getDeletePolicy());
            assertEquals("NO ACTION", key.getUpdatePolicy());
            assertFalse("下拉初始化不应把外键标记为已变更", key.isChanged());
        });
    }

    /**
     * 在 JavaFX 线程执行断言。
     */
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
