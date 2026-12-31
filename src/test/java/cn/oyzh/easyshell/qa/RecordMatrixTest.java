package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.qa.driver.DbDriverSupport;
import cn.oyzh.easyshell.qa.record.AdvancedFilterScenario;
import cn.oyzh.easyshell.qa.record.ColumnMetadataScenario;
import cn.oyzh.easyshell.qa.record.CompositeRecordScenario;
import cn.oyzh.easyshell.qa.record.ConstraintEffectScenario;
import cn.oyzh.easyshell.qa.record.DataTypeScenario;
import cn.oyzh.easyshell.qa.record.DefaultValueScenario;
import cn.oyzh.easyshell.qa.record.DeleteScenario;
import cn.oyzh.easyshell.qa.record.FilterScenario;
import cn.oyzh.easyshell.qa.record.GeneratedColumnScenario;
import cn.oyzh.easyshell.qa.record.DerbyRecordDriver;
import cn.oyzh.easyshell.qa.record.H2RecordDriver;
import cn.oyzh.easyshell.qa.record.HsqldbRecordDriver;
import cn.oyzh.easyshell.qa.record.InsertScenario;
import cn.oyzh.easyshell.qa.record.MultiDeleteFailureScenario;
import cn.oyzh.easyshell.qa.record.NoPrimaryKeyScenario;
import cn.oyzh.easyshell.qa.record.PagingScenario;
import cn.oyzh.easyshell.qa.record.RecordDriver;
import cn.oyzh.easyshell.qa.record.RecordScenario;
import cn.oyzh.easyshell.qa.record.SqliteRecordDriver;
import cn.oyzh.easyshell.qa.record.TriggerEffectScenario;
import cn.oyzh.easyshell.qa.record.UpdateScenario;
import cn.oyzh.easyshell.qa.record.ViewScenario;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 表记录 / 视图记录页测试矩阵运行器。
 *
 * <p>遍历「已接入方言 × 已注册场景」，每个方言用独立临时库运行，通过真实树节点 target
 * 走与 UI 相同的增删改查/过滤/分页链路。结果汇总为覆盖矩阵，杜绝静默跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class RecordMatrixTest {

    /**
     * 启动 JavaFX toolkit。
     */
    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 已接入的方言驱动。
     *
     * @return 驱动列表
     */
    private static List<RecordDriver> drivers() {
        return List.of(new H2RecordDriver(), new SqliteRecordDriver(), new HsqldbRecordDriver(), new DerbyRecordDriver());
    }

    /**
     * 已注册的记录页场景。
     *
     * @return 场景列表
     */
    private static List<RecordScenario> scenarios() {
        return List.of(
                new ColumnMetadataScenario(),
                new DefaultValueScenario(),
                new GeneratedColumnScenario(),
                new ConstraintEffectScenario(),
                new TriggerEffectScenario(),
                new InsertScenario(),
                new DeleteScenario(),
                new MultiDeleteFailureScenario(),
                new UpdateScenario(),
                new NoPrimaryKeyScenario(),
                new DataTypeScenario(),
                new FilterScenario(),
                new AdvancedFilterScenario(),
                new PagingScenario(),
                new ViewScenario(),
                new CompositeRecordScenario());
    }

    /**
     * 运行整个矩阵并断言无失败单元格。
     */
    @Test
    public void runRecordMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (RecordDriver driver : this.drivers()) {
            if (!DbDriverSupport.safeOpen(driver.db())) {
                matrix.record("driver-open", driver.id(), CoverageMatrix.Status.SKIP, "方言不可用");
                continue;
            }
            try {
                for (RecordScenario scenario : this.scenarios()) {
                    this.runScenario(scenario, driver, matrix);
                }
            } finally {
                driver.db().close();
            }
        }
        String report = matrix.render();
        System.out.println(report);
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 运行单个场景，失败不影响后续场景。
     */
    private void runScenario(RecordScenario scenario, RecordDriver driver, CoverageMatrix matrix) {
        int before = matrix.failureCount();
        try {
            scenario.run(driver, matrix);
        } catch (AssertionError ex) {
            if (matrix.failureCount() == before) {
                matrix.record(scenario.name(), driver.id(), CoverageMatrix.Status.FAIL,
                        String.valueOf(ex.getMessage()));
            }
        } catch (Exception ex) {
            matrix.record(scenario.name(), driver.id(), CoverageMatrix.Status.FAIL,
                    "场景异常: " + ex);
        }
    }
}
