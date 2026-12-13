package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.generator.table.Db2TableCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexMethodComboBox;
import javafx.application.Platform;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 索引方式能力矩阵：验证 UI 下拉只暴露 DB2 真实支持的索引方式，
 * catalog 回读映射正确，DDL 生成不产生非法索引类型。
 *
 * <p>回归用户报告："修改索引为 BTREE 之外的两种类型（BITMAP/FUNCTION）后回显都是 BTREE"。
 * 根因是通用 {@link DBIndexMethodComboBox} 把 DB2 与 Oracle 归为一组，
 * 给出 BTREE/BITMAP/FUNCTION；而 DB2 LUW 实际只支持普通索引与 CLUSTER 聚簇索引，
 * 选后 DDL 生成忽略该值、重载又映射回 BTREE。修复后下拉只给 BTREE/CLUS。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class Db2IndexMethodMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "ui.method-options", "ui.method-binds-model", "ui.oracle-unchanged",
            "catalog.type-mapping", "ddl.create-index-type"
    };

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("DB2 索引方式能力矩阵"));
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    @Test
    public void uiMethodOptions() throws Throwable {
        checkThrows("DB2", MATRIX, "ui.method-options", "下拉只含 DB2 可创建方式", () -> {
            DBIndexMethodComboBox box = runFx(() -> new Db2Index().getMethodControl());
            List<String> items = runFx(() -> java.util.List.copyOf(box.getItems()));
            assertEquals("DB2 下拉选项", java.util.List.of("", "BTREE", "CLUS"), items);
            assertFalse("不应出现 BITMAP", items.contains("BITMAP"));
            assertFalse("不应出现 FUNCTION", items.contains("FUNCTION"));
        });
    }

    @Test
    public void uiMethodBindsModel() throws Throwable {
        checkThrows("DB2", MATRIX, "ui.method-binds-model", "选择 CLUS 后模型保留聚簇方式", () -> {
            Db2Index index = new Db2Index();
            DBIndexMethodComboBox box = runFx(index::getMethodControl);
            runFx(() -> {
                box.getSelectionModel().select("CLUS");
                return null;
            });
            assertEquals("模型方法应随选择更新为 CLUS", "CLUS", index.getMethod());
        });
    }

    @Test
    public void uiOracleUnchanged() throws Throwable {
        checkThrows("ORACLE", MATRIX, "ui.oracle-unchanged", "修复未影响 Oracle 的通用选项", () -> {
            DBIndexMethodComboBox box = runFx(() -> new DBIndexMethodComboBox(DBDialect.ORACLE));
            List<String> items = runFx(() -> java.util.List.copyOf(box.getItems()));
            assertTrue("Oracle 仍含 BITMAP", items.contains("BITMAP"));
            assertTrue("Oracle 仍含 FUNCTION", items.contains("FUNCTION"));
        });
    }

    @Test
    public void catalogTypeMapping() {
        check("DB2", MATRIX, "catalog.type-mapping", "SYSCAT.INDEXES.INDEXTYPE 回读映射", () -> {
            Db2Index reg = new Db2Index();
            reg.type("REG", 1);
            assertEquals("REG → BTREE", "BTREE", reg.methodName());

            Db2Index clus = new Db2Index();
            clus.type("CLUS", 1);
            assertEquals("CLUS → CLUS", "CLUS", clus.methodName());

            Db2Index blok = new Db2Index();
            blok.type("BLOK", 1);
            assertEquals("BLOK → BLOK", "BLOK", blok.methodName());

            Db2Index cluster = new Db2Index();
            cluster.type("CLUSTER", 0);
            assertEquals("CLUSTER → CLUS", "CLUS", cluster.methodName());
            assertTrue("Non_unique=0 → unique", cluster.isUnique());
        });
    }

    @Test
    public void ddlCreateIndexType() {
        check("DB2", MATRIX, "ddl.create-index-type", "BTREE/CLUS 生成正确 DDL，非法类型不落库", () -> {
            Db2Index btree = idx("IDX_B", "BTREE");
            String btreeSql = ShellDb2Helper.buildCreateIndexSql("DEMO", btree);
            assertTrue("BTREE 生成 CREATE INDEX", btreeSql.contains("CREATE INDEX"));
            assertFalse("BTREE 不应带 CLUSTER", btreeSql.contains("CLUSTER"));

            Db2Index clus = idx("IDX_C", "CLUS");
            String clusSql = ShellDb2Helper.buildCreateIndexSql("DEMO", clus);
            assertTrue("CLUS 生成 CREATE CLUSTER INDEX", clusSql.contains("CREATE CLUSTER INDEX"));

            // 即使被强行设为不支持的类型，DDL 也只能降级为普通索引，不能产生非法 DDL
            Db2Index bad = idx("IDX_X", "BITMAP");
            String badSql = ShellDb2Helper.buildCreateIndexSql("DEMO", bad);
            assertTrue("非法类型降级为普通索引", badSql.contains("CREATE INDEX"));
            assertFalse("不得生成 BITMAP 关键字", badSql.toUpperCase().contains("BITMAP"));
        });
    }

    private static Db2Index idx(String name, String method) {
        Db2Index index = new Db2Index();
        index.setName(name);
        index.setTableName("T_QA");
        index.setMethod(method);
        cn.oyzh.fx.db.index.DBIndexColumn col = new cn.oyzh.fx.db.index.DBIndexColumn("A");
        index.setColumns(java.util.List.of(col));
        return index;
    }

    private static <T> T runFx(java.util.concurrent.Callable<T> task) throws Throwable {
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
        assertTrue("FX 任务超时", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
