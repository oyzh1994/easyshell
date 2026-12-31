package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DbDriverSupport;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.CheckScenario;
import cn.oyzh.easyshell.qa.scenario.ColumnAlterScenario;
import cn.oyzh.easyshell.qa.scenario.ColumnAttributeScenario;
import cn.oyzh.easyshell.qa.scenario.ColumnConstraintScenario;
import cn.oyzh.easyshell.qa.scenario.ColumnLifecycleScenario;
import cn.oyzh.easyshell.qa.scenario.ColumnOrderScenario;
import cn.oyzh.easyshell.qa.scenario.ColumnTypeScenario;
import cn.oyzh.easyshell.qa.scenario.CompositeAlterScenario;
import cn.oyzh.easyshell.qa.scenario.CompositeKeyScenario;
import cn.oyzh.easyshell.qa.scenario.CompositeUiScenario;
import cn.oyzh.easyshell.qa.scenario.DefaultValueExpressionScenario;
import cn.oyzh.easyshell.qa.scenario.DeepColumnScenario;
import cn.oyzh.easyshell.qa.scenario.FailedAlterAtomicityScenario;
import cn.oyzh.easyshell.qa.scenario.DeepConstraintScenario;
import cn.oyzh.easyshell.qa.scenario.ForeignKeyPolicyEchoScenario;
import cn.oyzh.easyshell.qa.scenario.ForeignKeyScenario;
import cn.oyzh.easyshell.qa.scenario.ForeignKeySchemaScopeScenario;
import cn.oyzh.easyshell.qa.scenario.InitFixtureScenario;
import cn.oyzh.easyshell.qa.scenario.GeneratedColumnScenario;
import cn.oyzh.easyshell.qa.scenario.IndexDefinitionNormalizationScenario;
import cn.oyzh.easyshell.qa.scenario.IndexScenario;
import cn.oyzh.easyshell.qa.scenario.InvalidDesignItemScenario;
import cn.oyzh.easyshell.qa.scenario.LargeDataRebuildScenario;
import cn.oyzh.easyshell.qa.scenario.RenameThenDropColumnScenario;
import cn.oyzh.easyshell.qa.scenario.RenameThenDropObjectsScenario;
import cn.oyzh.easyshell.qa.scenario.RoundTripAlterScenario;
import cn.oyzh.easyshell.qa.scenario.SchemaChangeParityScenario;
import cn.oyzh.easyshell.qa.scenario.Scenario;
import cn.oyzh.easyshell.qa.scenario.SchemaDiffExactScenario;
import cn.oyzh.easyshell.qa.scenario.ScenarioContext;
import cn.oyzh.easyshell.qa.scenario.ShadowReplayScenario;
import cn.oyzh.easyshell.qa.scenario.SqlRiskScenario;
import cn.oyzh.easyshell.qa.scenario.TableCommentScenario;
import cn.oyzh.easyshell.qa.scenario.TableOptionsScenario;
import cn.oyzh.easyshell.qa.scenario.TriggerScenario;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 表编辑数据库测试工具：矩阵运行器。
 *
 * <p>遍历「已接入方言 × 已注册场景」，每个方言用独立的临时库运行，结果汇总成
 * 覆盖矩阵并打印。新增方言：在 {@link #drivers()} 注册；新增场景：在
 * {@link #scenarios()} 注册。两者自动组合，无需为新组合写测试类。</p>
 *
 * <p>当前接入：H2、SQLite（文件型，无需 Docker）；场景：列生命周期。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class TableDesignMatrixTest {

    /**
     * 启动 JavaFX toolkit：部分方言客户端 {@code start} 依赖 {@link Platform}。
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 已接入的方言驱动。
     *
     * @return 驱动列表
     */
    private static List<DbDriver> drivers() {
        return List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver());
    }

    /**
     * 已注册的表编辑场景。
     *
     * @return 场景列表
     */
    private static List<Scenario> scenarios() {
        return List.of(
                new ColumnLifecycleScenario(),
                new ColumnTypeScenario(),
                new ColumnAlterScenario(),
                new IndexScenario(),
                new IndexDefinitionNormalizationScenario(),
                new TriggerScenario(),
                new ForeignKeyScenario(),
                new ForeignKeySchemaScopeScenario(),
                new ForeignKeyPolicyEchoScenario(),
                new CheckScenario(),
                new TableCommentScenario(),
                new GeneratedColumnScenario(),
                new ColumnConstraintScenario(),
                new CompositeAlterScenario(),
                new DefaultValueExpressionScenario(),
                new ColumnAttributeScenario(),
                new ColumnOrderScenario(),
                new TableOptionsScenario(),
                new CompositeUiScenario(),
                new InvalidDesignItemScenario(),
                new DeepColumnScenario(),
                new CompositeKeyScenario(),
                new DeepConstraintScenario(),
                new InitFixtureScenario(),
                new RoundTripAlterScenario(),
                new RenameThenDropColumnScenario(),
                new RenameThenDropObjectsScenario(),
                new SchemaChangeParityScenario(),
                new SqlRiskScenario(),
                new FailedAlterAtomicityScenario(),
                new SchemaDiffExactScenario(),
                new ShadowReplayScenario(),
                new LargeDataRebuildScenario());
    }

    /**
     * 运行整个矩阵并断言无失败单元格。
     */
    @Test
    public void runTableDesignMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        String prefix = "QA_" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();

        for (DbDriver driver : this.drivers()) {
            if (!DbDriverSupport.safeOpen(driver)) {
                matrix.record("driver-open", driver.id(), CoverageMatrix.Status.SKIP, "方言不可用");
                continue;
            }
            try {
                ScenarioContext context = new ScenarioContext(prefix + "_" + driver.id().toUpperCase());
                for (Scenario scenario : this.scenarios()) {
                    this.runScenario(scenario, driver, matrix, context);
                }
            } finally {
                driver.close();
            }
        }

        String report = matrix.render();
        System.out.println(report);
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary(),
                matrix.hasFailure());
    }

    /**
     * 运行单个场景。某场景失败不影响后续场景执行，便于一次性收集全部问题。
     *
     * @param scenario 场景
     * @param driver   驱动
     * @param matrix   矩阵
     * @param context  上下文
     */
    private void runScenario(Scenario scenario, DbDriver driver,
                             CoverageMatrix matrix, ScenarioContext context) {
        int before = matrix.failureCount();
        try {
            scenario.run(driver, matrix, context);
        } catch (AssertionError ex) {
            // 失败已由 ScenarioAssert 记录到矩阵；这里保证矩阵状态与异常一致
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
