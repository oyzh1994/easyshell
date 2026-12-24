package cn.oyzh.easyshell.polardb;

import cn.oyzh.easyshell.polardb.generator.sequence.PolardbSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.polardb.generator.sequence.PolardbSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.polardb.object.PolardbSequence;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import org.junit.Test;

import java.math.BigInteger;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * PolarDB-X 序列按类型生成 DDL 的单元测试。
 */
public class PolardbSequenceSqlGeneratorTest {

    private PolardbSequence sequence(String type, String name) {
        PolardbSequence sequence = new PolardbSequence();
        sequence.setDbName("demo");
        sequence.setSchema("demo");
        sequence.setName(name);
        sequence.setSequenceType(type);
        return sequence;
    }

    @Test
    public void groupCreateOnlyGeneratesSupportedStart() {
        PolardbSequence sequence = this.sequence(PolardbSequence.TYPE_GROUP, "seq_group");
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.valueOf(2));
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(100));
        sequence.setCacheSize(BigInteger.valueOf(20));
        sequence.setCycle(true);

        DBSequenceCreateParam<PolardbSequence> param = new DBSequenceCreateParam<>("demo", "demo");
        param.setSequence(sequence);
        String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, PolardbSequenceCreateSqlGenerator.class);

        assertTrue(sql, sql.startsWith("CREATE SEQUENCE"));
        assertTrue(sql, sql.contains("START WITH 1"));
        assertFalse(sql, sql.contains("INCREMENT BY"));
        assertFalse(sql, sql.contains("MINVALUE"));
        assertFalse(sql, sql.contains("MAXVALUE"));
        assertFalse(sql, sql.contains("CACHE"));
        assertFalse(sql, sql.contains("CYCLE"));
    }

    @Test
    public void simpleCreateDoesNotGenerateUnsupportedMinAndCache() {
        PolardbSequence sequence = this.sequence(PolardbSequence.TYPE_NEW, "seq_new");
        sequence.setCurrentVal(BigInteger.TEN);
        sequence.setIncrementBy(BigInteger.valueOf(2));
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(100));
        sequence.setCacheSize(BigInteger.valueOf(20));
        sequence.setCycle(true);

        DBSequenceCreateParam<PolardbSequence> param = new DBSequenceCreateParam<>("demo", "demo");
        param.setSequence(sequence);
        String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, PolardbSequenceCreateSqlGenerator.class);

        assertTrue(sql, sql.contains("CREATE SIMPLE SEQUENCE"));
        assertTrue(sql, sql.contains("START WITH 10"));
        assertTrue(sql, sql.contains("INCREMENT BY 2"));
        assertTrue(sql, sql.contains("MAXVALUE 100"));
        assertTrue(sql, sql.contains("CYCLE"));
        assertFalse(sql, sql.contains("MINVALUE"));
        assertFalse(sql, sql.contains("CACHE"));
    }

    @Test
    public void unchangedGroupAlertGeneratesNoSql() {
        PolardbSequence original = this.sequence(PolardbSequence.TYPE_GROUP, "seq_group");
        original.setCurrentVal(BigInteger.ZERO);

        PolardbSequence target = this.sequence(PolardbSequence.TYPE_GROUP, "seq_group");
        target.setCurrentVal(BigInteger.ZERO);
        // 即使公共表单对象残留了其他属性，GROUP 生成器也不能下发这些会被忽略的子句。
        target.setIncrementBy(BigInteger.valueOf(2));
        target.setMaxVal(BigInteger.valueOf(100));
        target.setCycle(true);

        DBSequenceAlertParam<PolardbSequence> param = new DBSequenceAlertParam<>("demo", "demo");
        param.setOriginalSequence(original);
        param.setSequence(target);
        List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, PolardbSequenceAlertSqlGenerator.class);

        assertTrue(sqlList.toString(), sqlList.isEmpty());
    }

    @Test
    public void changedGroupAlertOnlyGeneratesStartWith() {
        PolardbSequence original = this.sequence(PolardbSequence.TYPE_GROUP, "seq_group");
        original.setCurrentVal(BigInteger.ZERO);

        PolardbSequence target = this.sequence(PolardbSequence.TYPE_GROUP, "seq_group");
        target.setCurrentVal(BigInteger.valueOf(20));
        target.setIncrementBy(BigInteger.valueOf(2));
        target.setMaxVal(BigInteger.valueOf(100));
        target.setCacheSize(BigInteger.valueOf(20));
        target.setCycle(true);

        DBSequenceAlertParam<PolardbSequence> param = new DBSequenceAlertParam<>("demo", "demo");
        param.setOriginalSequence(original);
        param.setSequence(target);
        List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, PolardbSequenceAlertSqlGenerator.class);

        assertEquals(sqlList.toString(), 1, sqlList.size());
        String sql = sqlList.get(0);
        assertTrue(sql, sql.contains("ALTER SEQUENCE"));
        assertTrue(sql, sql.contains("START WITH 20"));
        assertFalse(sql, sql.contains("INCREMENT BY"));
        assertFalse(sql, sql.contains("MAXVALUE"));
        assertFalse(sql, sql.contains("CACHE"));
        assertFalse(sql, sql.contains("CYCLE"));
    }

    @Test
    public void changedSimpleAlertGeneratesSupportedOptions() {
        PolardbSequence original = this.sequence(PolardbSequence.TYPE_NEW, "seq_new");
        original.setCurrentVal(BigInteger.valueOf(100));
        original.setIncrementBy(BigInteger.valueOf(2));
        original.setMaxVal(BigInteger.valueOf(100));
        original.setCycle(false);

        PolardbSequence target = this.sequence(PolardbSequence.TYPE_NEW, "seq_new");
        target.setCurrentVal(BigInteger.valueOf(100));
        target.setIncrementBy(BigInteger.valueOf(5));
        target.setMaxVal(BigInteger.valueOf(200));
        target.setCycle(true);

        DBSequenceAlertParam<PolardbSequence> param = new DBSequenceAlertParam<>("demo", "demo");
        param.setOriginalSequence(original);
        param.setSequence(target);
        List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, PolardbSequenceAlertSqlGenerator.class);

        assertEquals(sqlList.toString(), 1, sqlList.size());
        String sql = sqlList.get(0);
        assertFalse(sql, sql.contains("START WITH"));
        assertTrue(sql, sql.contains("INCREMENT BY 5"));
        assertTrue(sql, sql.contains("MAXVALUE 200"));
        assertTrue(sql, sql.contains("CYCLE"));
        assertFalse(sql, sql.contains("NOCYCLE"));
    }

    @Test
    public void disabledCycleChangeGeneratesNoCycle() {
        PolardbSequence original = this.sequence(PolardbSequence.TYPE_NEW, "seq_new");
        original.setCycle(true);

        PolardbSequence target = this.sequence(PolardbSequence.TYPE_NEW, "seq_new");
        target.setCycle(false);

        DBSequenceAlertParam<PolardbSequence> param = new DBSequenceAlertParam<>("demo", "demo");
        param.setOriginalSequence(original);
        param.setSequence(target);
        List<String> sqlList = DBSequenceAlertSqlGenerator.generateSql(param, PolardbSequenceAlertSqlGenerator.class);

        assertEquals(sqlList.toString(), 1, sqlList.size());
        assertTrue(sqlList.get(0), sqlList.get(0).contains("NOCYCLE"));
    }
}
