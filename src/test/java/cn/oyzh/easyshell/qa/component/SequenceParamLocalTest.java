package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.dameng.generator.sequence.DamengSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.sequence.DamengSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.oracle.generator.sequence.OracleSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.sequence.OracleSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.postgresql.generator.sequence.PostgresqlSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.sequence.PostgresqlSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSequence;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.generator.sequence.SqlServerSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.sequence.SqlServerSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.util.List;
import cn.oyzh.easyshell.h2.ShellH2Client;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;

/**
 * 序列定义与参数本地矩阵。
 *
 * <p>H2 用真实文件库和真实 DBClient 入口逐项验证 min/max/current/increment/cache/cycle；
 * SQLite 无序列对象，所有场景显式 SKIP。另有无库生成器断言，确认设计页预览所用的
 * 各方言 Create/Alert SQL 都带上可编辑参数，而不是只回读目录文本。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class SequenceParamLocalTest {

    private static final String NAME = "QA_SEQ_PARAM";
    private static final String DESCENDING = "QA_SEQ_PARAM_DESC";

    private static final List<String> SCENARIOS = List.of(
            "seq-param-create-full",
            "seq-param-alter-increment",
            "seq-param-alter-range",
            "seq-param-alter-cache",
            "seq-param-alter-cycle",
            "seq-param-alter-restart",
            "seq-param-negative-increment",
            "seq-param-invalid-range-keeps-old",
            "seq-param-invalid-increment-zero-keeps-old",
            "seq-param-invalid-cache-zero-keeps-old",
            "seq-param-preview-tokens",
            "seq-param-dameng-alter-order",
            "seq-param-dameng-invalid-current-rejected"
    );

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void sequenceParamMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver())) {
            d.open();
            try {
                if (!"h2".equals(d.id())) {
                    for (String scenario : SCENARIOS) {
                        ScenarioAssert.skip(d, matrix, scenario, "capability", "方言不支持序列对象");
                    }
                    continue;
                }
                this.runH2(d, matrix);
            } finally {
                for (String name : List.of(NAME, DESCENDING)) {
                    try {
                        d.execute("DROP SEQUENCE IF EXISTS \"" + name + "\"");
                    } catch (Exception ignored) {
                    }
                }
                d.close();
            }
        }
        this.runPreviewTokens(matrix);
        System.out.println(matrix.render());
        assertFalse("序列参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private void runH2(DbDriver d, CoverageMatrix matrix) {
        ScenarioAssert.check(d, matrix, "seq-param-create-full", "按全部参数新建并验证真实取值", () -> {
            this.create(d, NAME, 1, 100, 1, 3, 2, false);
            H2Sequence s = this.select(d, NAME);
            assertNotNull("新建序列未回读", s);
            ScenarioAssert.equals(1, s.getMinVal().intValue(), "最小值不正确");
            ScenarioAssert.equals(100, s.getMaxVal().intValue(), "最大值不正确");
            ScenarioAssert.equals(3, s.getIncrementBy().intValue(), "步长不正确");
            ScenarioAssert.equals(2, s.getCacheSize().intValue(), "缓存不正确");
            ScenarioAssert.equals(false, s.isCycle(), "cycle 不正确");
            ScenarioAssert.equals(1L, this.next(d, NAME), "起始值不正确");
            ScenarioAssert.equals(4L, this.next(d, NAME), "步长未生效");
        });

        ScenarioAssert.check(d, matrix, "seq-param-alter-increment", "只改步长后目录与取值同步变化", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setIncrementBy(BigInteger.valueOf(7));
            this.alter(d, before, target);
            H2Sequence after = this.select(d, NAME);
            ScenarioAssert.equals(7, after.getIncrementBy().intValue(), "步长未落库");
            long first = this.next(d, NAME);
            long second = this.next(d, NAME);
            ScenarioAssert.equals(7L, second - first, "新步长未生效");
        });

        ScenarioAssert.check(d, matrix, "seq-param-alter-range", "同时改最小/最大值并重启到范围内", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setMinVal(BigInteger.TEN);
            target.setMaxVal(BigInteger.valueOf(50));
            target.setCurrentVal(BigInteger.TEN);
            this.alter(d, before, target);
            H2Sequence after = this.select(d, NAME);
            ScenarioAssert.equals(10, after.getMinVal().intValue(), "最小值未落库");
            ScenarioAssert.equals(50, after.getMaxVal().intValue(), "最大值未落库");
            ScenarioAssert.equals(10L, this.next(d, NAME), "范围内重启未生效");
        });

        ScenarioAssert.check(d, matrix, "seq-param-alter-cache", "只改缓存参数后目录生效且仍可取下一值", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setCacheSize(BigInteger.valueOf(4));
            this.alter(d, before, target);
            H2Sequence after = this.select(d, NAME);
            ScenarioAssert.equals(4, after.getCacheSize().intValue(), "缓存未落库");
            assertTrue("改缓存后无法取值", this.next(d, NAME) >= 10);
        });

        ScenarioAssert.check(d, matrix, "seq-param-alter-cycle", "开启 cycle 后越过最大值回绕到最小值", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setMinVal(BigInteger.TEN);
            target.setMaxVal(BigInteger.valueOf(12));
            target.setCurrentVal(BigInteger.TEN);
            target.setIncrementBy(BigInteger.ONE);
            target.setCacheSize(BigInteger.ONE);
            target.setCycle(true);
            this.alter(d, before, target);
            H2Sequence after = this.select(d, NAME);
            ScenarioAssert.equals(true, after.isCycle(), "cycle 未落库");
            ScenarioAssert.equals(10L, this.next(d, NAME), "回绕起始值不正确");
            ScenarioAssert.equals(11L, this.next(d, NAME), "回绕步长不正确");
            ScenarioAssert.equals(12L, this.next(d, NAME), "回绕边界不正确");
            ScenarioAssert.equals(10L, this.next(d, NAME), "cycle 未回绕到最小值");
        });

        ScenarioAssert.check(d, matrix, "seq-param-alter-restart", "只改当前值后下一次取值从新值开始", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setCurrentVal(BigInteger.valueOf(12));
            this.alter(d, before, target);
            ScenarioAssert.equals(12L, this.next(d, NAME), "RESTART WITH 未生效");
        });

        ScenarioAssert.check(d, matrix, "seq-param-negative-increment", "负步长序列按降序取值", () -> {
            this.create(d, DESCENDING, -10, 10, 10, -3, 1, false);
            H2Sequence s = this.select(d, DESCENDING);
            ScenarioAssert.equals(-3, s.getIncrementBy().intValue(), "负步长未落库");
            ScenarioAssert.equals(10L, this.next(d, DESCENDING), "降序起始值不正确");
            ScenarioAssert.equals(7L, this.next(d, DESCENDING), "负步长未生效");
        });

        ScenarioAssert.check(d, matrix, "seq-param-invalid-range-keeps-old", "最小值大于最大值必须被拒绝且旧序列仍可用", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setMinVal(BigInteger.valueOf(100));
            target.setMaxVal(BigInteger.TEN);
            this.rejectAlter(d, before, target);
            H2Sequence after = this.select(d, NAME);
            assertNotNull("非法改范围后旧序列丢失", after);
            ScenarioAssert.equals(before.getMinVal(), after.getMinVal(), "旧最小值被污染");
            ScenarioAssert.equals(before.getMaxVal(), after.getMaxVal(), "旧最大值被污染");
            assertTrue("非法改范围后旧序列不可用", this.next(d, NAME) >= 10);
        });

        ScenarioAssert.check(d, matrix, "seq-param-invalid-increment-zero-keeps-old", "步长 0 必须被拒绝且旧序列仍可用", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setIncrementBy(BigInteger.ZERO);
            this.rejectAlter(d, before, target);
            H2Sequence after = this.select(d, NAME);
            assertNotNull("非法步长后旧序列丢失", after);
            ScenarioAssert.equals(before.getIncrementBy(), after.getIncrementBy(), "旧步长被污染");
        });

        ScenarioAssert.check(d, matrix, "seq-param-invalid-cache-zero-keeps-old", "缓存 0 必须被拒绝且旧序列仍可用", () -> {
            H2Sequence before = this.select(d, NAME);
            H2Sequence target = this.copy(before);
            target.setCacheSize(BigInteger.ZERO);
            this.rejectAlter(d, before, target);
            H2Sequence after = this.select(d, NAME);
            assertNotNull("非法缓存后旧序列丢失", after);
            ScenarioAssert.equals(before.getCacheSize(), after.getCacheSize(), "旧缓存被污染");
        });
    }

    private void runPreviewTokens(CoverageMatrix matrix) {
        DbDriver d = new H2Driver();
        ScenarioAssert.check(d, matrix, "seq-param-preview-tokens", "设计页预览所用生成器覆盖全部可编辑参数", () -> {
            for (String sql : List.of(
                    DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(new PostgresqlSequence("S")), PostgresqlSequenceCreateSqlGenerator.class),
                    DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(new SqlServerSequence("S")), SqlServerSequenceCreateSqlGenerator.class),
                    DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(new Db2Sequence("S")), Db2SequenceCreateSqlGenerator.class),
                    DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(new OracleSequence("S")), OracleSequenceCreateSqlGenerator.class),
                    DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(new DamengSequence("S")), DamengSequenceCreateSqlGenerator.class))) {
                assertToken(sql, "INCREMENT BY 3", "步长");
                assertToken(sql, "MINVALUE 1", "最小值");
                assertToken(sql, "MAXVALUE 100", "最大值");
                assertToken(sql, "CACHE 2", "缓存");
            }
            String h2Create = H2SequenceSqlGenerator.create((H2Sequence)
                    configure(new H2Sequence("S"), 1, 100, 5, 3, 2, false));
            assertToken(h2Create, "INCREMENT BY 3", "H2 步长");
            assertToken(h2Create, "CACHE 2", "H2 缓存");

            for (String sql : List.of(
                    DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(new PostgresqlSequence("S")), PostgresqlSequenceAlertSqlGenerator.class),
                    DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(new SqlServerSequence("S")), SqlServerSequenceAlertSqlGenerator.class),
                    DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(new Db2Sequence("S")), Db2SequenceAlertSqlGenerator.class),
                    DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(new OracleSequence("S")), OracleSequenceAlertSqlGenerator.class),
                    DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(new DamengSequence("S")), DamengSequenceAlertSqlGenerator.class))) {
                assertToken(sql, "INCREMENT BY 7", "改步长");
                assertToken(sql, "MINVALUE 2", "改最小值");
                assertToken(sql, "MAXVALUE 200", "改最大值");
                assertToken(sql, "CACHE 4", "改缓存");
            }
            String h2Alter = String.join("\n", H2SequenceSqlGenerator.alter("S",
                    (H2Sequence) configure(new H2Sequence("S"), 1, 100, 5, 3, 2, false),
                    (H2Sequence) configure(new H2Sequence("S"), 2, 200, 9, 7, 4, true)));
            assertToken(h2Alter, "INCREMENT BY 7", "H2 改步长");
            assertToken(h2Alter, "CACHE 4", "H2 改缓存");
            assertToken(h2Alter, "RESTART WITH 9", "H2 改当前值");
            assertToken(h2Alter, "CYCLE", "H2 改 cycle");
        });

        ScenarioAssert.check(d, matrix, "seq-param-dameng-alter-order",
                "达梦同时改当前值与范围时先取消边界再落当前值", () -> {
                    DamengSequence damengOriginal = damengSequence(10, 12, 6, true);
                    DamengSequence changed = damengSequence(10, 1000, 11, false);
                    DBSequenceAlertParam<DamengSequence> param = new DBSequenceAlertParam<>(null, "SYSDBA");
                    param.setOriginalSequence(damengOriginal);
                    param.setSequence(changed);
                    param.setRestartSupported(true);
                    List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, DamengSequenceAlertSqlGenerator.class);
                    assertTrue("达梦范围+当前值变更应拆成三步: " + sqlList, sqlList.size() == 3);
                    assertToken(sqlList.get(0), "NOMINVALUE NOMAXVALUE", "达梦临时取消边界");
                    assertToken(sqlList.get(1), "CURRENT VALUE 11", "达梦独立落当前值");
                    assertToken(sqlList.get(2), "MAXVALUE 1000 MINVALUE 10", "达梦最终范围");
                    assertToken(sqlList.get(2), "NOCYCLE", "达梦最终 cycle");
                });

        ScenarioAssert.check(d, matrix, "seq-param-dameng-invalid-current-rejected",
                "达梦当前值超出目标范围必须在发 SQL 前拒绝", () -> {
                    DamengSequence original = damengSequence(10, 12, 6, true);
                    DamengSequence changed = damengSequence(10, 20, 30, false);
                    DBSequenceAlertParam<DamengSequence> param = new DBSequenceAlertParam<>(null, "SYSDBA");
                    param.setOriginalSequence(original);
                    param.setSequence(changed);
                    param.setRestartSupported(true);
                    try {
                        DBSequenceAlertSqlGenerator.generateSql(param, DamengSequenceAlertSqlGenerator.class);
                        fail("超出目标范围的当前值不应生成 SQL");
                    } catch (IllegalArgumentException expected) {
                        assertTrue("校验信息应说明当前值范围: " + expected.getMessage(),
                                expected.getMessage().contains("current value"));
                    }
                });
    }

    private static DamengSequence damengSequence(int min, int max, int current, boolean cycle) {
        DamengSequence sequence = new DamengSequence("S");
        sequence.setSchema("SYSDBA");
        sequence.setMinVal(BigInteger.valueOf(min));
        sequence.setMaxVal(BigInteger.valueOf(max));
        sequence.setCurrentVal(BigInteger.valueOf(current));
        sequence.setIncrementBy(BigInteger.ONE);
        sequence.setCacheSize(BigInteger.TWO);
        sequence.setCycle(cycle);
        sequence.setOrder(false);
        return sequence;
    }

    private static void assertToken(String sql, String token, String label) {
        assertTrue(label + " 未出现在预览 SQL: " + sql,
                sql != null && sql.toUpperCase().contains(token.toUpperCase()));
    }

    private static DBSequenceCreateParam<DBSequence> createParam(DBSequence sequence) {
        configure(sequence, 1, 100, 5, 3, 2, false);
        DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(null, "SCHEMA");
        param.setSequence(sequence);
        return param;
    }

    private static DBSequenceAlertParam<DBSequence> alertParam(DBSequence sequence) {
        DBSequenceAlertParam<DBSequence> param = new DBSequenceAlertParam<>(null, "SCHEMA");
        DBSequence original = configure(newSequence(sequence), 1, 100, 5, 3, 2, false);
        DBSequence target = configure(sequence, 2, 200, 9, 7, 4, true);
        target.setOrder(true);
        param.setOriginalSequence(original);
        param.setSequence(target);
        param.setRestartSupported(true);
        return param;
    }

    private static DBSequence newSequence(DBSequence sample) {
        if (sample instanceof PostgresqlSequence) {
            return new PostgresqlSequence("S");
        }
        if (sample instanceof SqlServerSequence) {
            return new SqlServerSequence("S");
        }
        if (sample instanceof Db2Sequence) {
            return new Db2Sequence("S");
        }
        if (sample instanceof OracleSequence) {
            return new OracleSequence("S");
        }
        return new DamengSequence("S");
    }

    private static DBSequence configure(DBSequence sequence, long min, long max, long current,
                                        long increment, long cache, boolean cycle) {
        sequence.setSchema("SCHEMA");
        sequence.setName("S");
        sequence.setMinVal(BigInteger.valueOf(min));
        sequence.setMaxVal(BigInteger.valueOf(max));
        sequence.setCurrentVal(BigInteger.valueOf(current));
        sequence.setIncrementBy(BigInteger.valueOf(increment));
        sequence.setCacheSize(BigInteger.valueOf(cache));
        sequence.setCycle(cycle);
        sequence.setOrder(false);
        return sequence;
    }

    private void create(DbDriver d, String name, long min, long max, long current,
                        long increment, long cache, boolean cycle) {
        H2Sequence sequence = new H2Sequence();
        sequence.setSchema("PUBLIC");
        sequence.setName(name);
        sequence.setMinVal(BigInteger.valueOf(min));
        sequence.setMaxVal(BigInteger.valueOf(max));
        sequence.setCurrentVal(BigInteger.valueOf(current));
        sequence.setIncrementBy(BigInteger.valueOf(increment));
        sequence.setCacheSize(BigInteger.valueOf(cache));
        sequence.setCycle(cycle);
        DBSequenceCreateParam<H2Sequence> param = new DBSequenceCreateParam<>(null, "PUBLIC");
        param.setSequence(sequence);
        ((ShellH2Client) d.client()).createSequence(param);
    }

    private void alter(DbDriver d, H2Sequence original, H2Sequence target) {
        DBSequenceAlertParam<H2Sequence> param = new DBSequenceAlertParam<>(null, "PUBLIC");
        param.setOriginalSequence(original);
        param.setSequence(target);
        ((ShellH2Client) d.client()).alertSequence(param);
    }

    private void rejectAlter(DbDriver d, H2Sequence original, H2Sequence target) {
        boolean rejected = false;
        try {
            this.alter(d, original, target);
        } catch (Throwable expected) {
            rejected = true;
        }
        assertTrue("非法序列参数不应保存成功", rejected);
    }

    private H2Sequence copy(H2Sequence source) {
        H2Sequence target = new H2Sequence();
        target.setSchema(source.getSchema());
        target.setName(source.getName());
        target.setMinVal(source.getMinVal());
        target.setMaxVal(source.getMaxVal());
        target.setCurrentVal(source.getCurrentVal());
        target.setIncrementBy(source.getIncrementBy());
        target.setCacheSize(source.getCacheSize());
        target.setCycle(source.isCycle());
        target.setOrder(source.isOrder());
        return target;
    }

    private H2Sequence select(DbDriver d, String name) {
        return ((ShellH2Client) d.client())
                .selectSequence(new DBSequenceSelectParam(null, "PUBLIC", name));
    }

    private long next(DbDriver d, String name) {
        Object value = scalar(d, "SELECT NEXT VALUE FOR \"" + name + "\" AS \"V\"");
        assertTrue("序列取值为空: " + name, value instanceof Number);
        return ((Number) value).longValue();
    }
}
