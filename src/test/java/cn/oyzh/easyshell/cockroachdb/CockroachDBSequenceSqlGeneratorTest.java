package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.easyshell.cockroachdb.generator.sequence.CockroachDBSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.sequence.CockroachDBSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSequence;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import org.junit.Test;

import java.math.BigInteger;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CockroachDB 序列生成器禁用 CYCLE 的单元测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBSequenceSqlGeneratorTest {

    private CockroachDBSequence sequence(String name) {
        CockroachDBSequence sequence = new CockroachDBSequence();
        sequence.setDbName("demo");
        sequence.setSchema("demo");
        sequence.setName(name);
        return sequence;
    }

    @Test
    public void createIgnoresUnsupportedCycleOption() {
        CockroachDBSequence sequence = this.sequence("seq_create");
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.valueOf(2));
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(100));
        sequence.setCacheSize(BigInteger.valueOf(5));
        sequence.setCycle(true);

        DBSequenceCreateParam<CockroachDBSequence> param = new DBSequenceCreateParam<>("demo", "demo");
        param.setSequence(sequence);
        String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, CockroachDBSequenceCreateSqlGenerator.class);

        assertTrue(sql, sql.contains("CREATE SEQUENCE"));
        assertTrue(sql, sql.contains("START WITH 1"));
        assertTrue(sql, sql.contains("CACHE 5"));
        assertFalse("CockroachDB 不支持 CYCLE，不应生成该子句: " + sql,
                sql.toUpperCase().contains("CYCLE"));
        assertFalse("CockroachDB 不支持 ORDER，不应生成该子句: " + sql,
                sql.toUpperCase().contains("ORDER"));
    }

    @Test
    public void alertIgnoresCycleOnlyChangeAndOtherSqlHasNoCycle() {
        CockroachDBSequence original = this.sequence("seq_alert");
        original.setCurrentVal(BigInteger.TEN);
        original.setIncrementBy(BigInteger.ONE);
        original.setCacheSize(BigInteger.valueOf(5));

        CockroachDBSequence cycleOnly = this.sequence("seq_alert");
        cycleOnly.setCurrentVal(BigInteger.TEN);
        cycleOnly.setIncrementBy(BigInteger.ONE);
        cycleOnly.setCacheSize(BigInteger.valueOf(5));
        cycleOnly.setCycle(true);
        DBSequenceAlertParam<CockroachDBSequence> cycleParam = new DBSequenceAlertParam<>("demo", "demo");
        cycleParam.setOriginalSequence(original);
        cycleParam.setSequence(cycleOnly);
        List<String> cycleSql = DBSequenceAlertSqlGenerator.generateSql(cycleParam, CockroachDBSequenceAlertSqlGenerator.class);
        for (String cycleItem : cycleSql) {
            assertFalse("CYCLE 不支持，修改 SQL 不应生成该子句: " + cycleItem,
                    cycleItem.toUpperCase().contains("CYCLE"));
        }

        CockroachDBSequence changed = this.sequence("seq_alert");
        changed.setCurrentVal(BigInteger.valueOf(20));
        changed.setIncrementBy(BigInteger.valueOf(3));
        changed.setCacheSize(BigInteger.valueOf(10));
        changed.setCycle(true);
        DBSequenceAlertParam<CockroachDBSequence> changedParam = new DBSequenceAlertParam<>("demo", "demo");
        changedParam.setOriginalSequence(original);
        changedParam.setSequence(changed);
        List<String> changedSql = DBSequenceAlertSqlGenerator.generateSql(changedParam, CockroachDBSequenceAlertSqlGenerator.class);
        assertFalse("修改序列应生成 SQL", changedSql.isEmpty());
        String sql = changedSql.get(0);
        assertTrue(sql, sql.contains("ALTER SEQUENCE"));
        assertTrue(sql, sql.contains("RESTART WITH 20"));
        assertTrue(sql, sql.contains("CACHE 10"));
        assertFalse("CockroachDB 不支持 CYCLE，不应生成该子句: " + sql,
                sql.toUpperCase().contains("CYCLE"));
    }
}
