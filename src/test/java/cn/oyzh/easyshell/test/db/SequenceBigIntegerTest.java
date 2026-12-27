package cn.oyzh.easyshell.test.db;

import cn.oyzh.easyshell.dameng.generator.sequence.DamengSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.sequence.DamengSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.oracle.generator.sequence.OracleSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.sequence.OracleSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.postgresql.generator.sequence.PostgresqlSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.sequence.PostgresqlSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSequence;
import cn.oyzh.easyshell.util.db.ShellSequenceUtil;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import org.junit.Test;

import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetMetaDataImpl;
import javax.sql.rowset.RowSetProvider;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Types;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;

/**
 * SequenceBigIntegerTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class SequenceBigIntegerTest {

    private static final BigInteger MIN_VAL = new BigInteger("-99999999999999999999999999999");

    private static final BigInteger MAX_VAL = new BigInteger("9999999999999999999999999999");

    private static final BigInteger CURRENT_VAL = new BigInteger("9223372036854775808");

    private static final BigInteger CACHE_SIZE = new BigInteger("100000000000000000000");

    private static final BigInteger INCREMENT_BY = new BigInteger("9223372036854775808");

    /**
     * 执行readsSequence值列表BeyondLong范围处理
     *
     * @throws Exception 异常
     */
    @Test
    public void readsSequenceValuesBeyondLongRange() throws Exception {
        CachedRowSet rowSet = RowSetProvider.newFactory().createCachedRowSet();
        RowSetMetaDataImpl metaData = new RowSetMetaDataImpl();
        metaData.setColumnCount(1);
        metaData.setColumnName(1, "SEQUENCE_VALUE");
        metaData.setColumnLabel(1, "SEQUENCE_VALUE");
        metaData.setColumnType(1, Types.NUMERIC);
        metaData.setColumnTypeName(1, "NUMERIC");
        rowSet.setMetaData(metaData);
        rowSet.moveToInsertRow();
        rowSet.updateBigDecimal(1, new BigDecimal(MAX_VAL));
        rowSet.insertRow();
        rowSet.moveToCurrentRow();
        rowSet.beforeFirst();
        assertTrue(rowSet.next());

        assertEquals(MAX_VAL, ShellSequenceUtil.getBigInteger(rowSet, "SEQUENCE_VALUE"));
    }

    /**
     * 执行oracleSequenceRetainsBig整数值列表处理
     */
    @Test
    public void oracleSequenceRetainsBigIntegerValues() {
        OracleSequence sequence = oracleSequence();

        assertEquals(MIN_VAL, sequence.getMinVal());
        assertEquals(MAX_VAL, sequence.getMaxVal());
        assertEquals(CURRENT_VAL, sequence.getCurrentVal());
        assertEquals(CACHE_SIZE, sequence.getCacheSize());
        assertEquals(INCREMENT_BY, sequence.getIncrementBy());
        assertSequenceSql(DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(sequence), OracleSequenceCreateSqlGenerator.class),
                DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(sequence), OracleSequenceAlertSqlGenerator.class));
    }

    /**
     * 执行oracleAlertSQLOmitsUnchanged最小值值处理
     */
    @Test
    public void oracleAlertSqlOmitsUnchangedMinValue() {
        OracleSequence original = oracleSequence();
        OracleSequence changed = oracleSequence();
        changed.setMaxVal(MAX_VAL.subtract(BigInteger.ONE));

        DBSequenceAlertParam<OracleSequence> param = alertParam(changed);
        param.setOriginalSequence(original);
        String sql = DBSequenceAlertSqlGenerator.generateSqlSingle(param, OracleSequenceAlertSqlGenerator.class);

        assertFalse(sql.contains(" MINVALUE "));
        assertTrue(sql.contains(" MAXVALUE " + changed.getMaxVal()));
        assertFalse(sql.endsWith(";"));
    }

    /**
     * 执行oracleAlertChanges当前值版本Fallback处理
     */
    @Test
    public void oracleAlertChangesCurrentValueWithVersionFallback() {
        OracleSequence original = oracleSequence();
        original.setCurrentVal(BigInteger.TEN);
        OracleSequence changed = oracleSequence();
        changed.setCurrentVal(BigInteger.valueOf(1000));

        DBSequenceAlertParam<OracleSequence> param = alertParam(changed);
        param.setOriginalSequence(original);

        param.setRestartSupported(true);
        List<String> modernSql = DBSequenceAlertSqlGenerator.generateSql(param, OracleSequenceAlertSqlGenerator.class);
        assertEquals(1, modernSql.size());
        assertTrue(modernSql.getFirst().contains(" RESTART START WITH 1000"));

        param.setRestartSupported(false);
        List<String> legacySql = DBSequenceAlertSqlGenerator.generateSql(param, OracleSequenceAlertSqlGenerator.class);
        assertEquals(1, legacySql.size());
        String fallback = legacySql.getFirst();
        assertFalse(fallback.contains(" RESTART "));
        assertTrue(fallback.contains("V_TARGET NUMBER := 1000"));
        assertTrue(fallback.contains("\"SYSTEM\".\"LARGE_SEQ\".NEXTVAL"));
        assertTrue(fallback.contains("INCREMENT BY ' || TO_CHAR(V_TARGET - V_CURRENT - V_INCREMENT)"));
    }

    /**
     * 执行damengSequenceRetainsBig整数值列表处理
     */
    @Test
    public void damengSequenceRetainsBigIntegerValues() {
        DamengSequence sequence = damengSequence();

        assertEquals(MIN_VAL, sequence.getMinVal());
        assertEquals(MAX_VAL, sequence.getMaxVal());
        assertEquals(CURRENT_VAL, sequence.getCurrentVal());
        assertEquals(CACHE_SIZE, sequence.getCacheSize());
        assertEquals(INCREMENT_BY, sequence.getIncrementBy());
        assertSequenceSql(DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(sequence), DamengSequenceCreateSqlGenerator.class),
                DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(sequence), DamengSequenceAlertSqlGenerator.class));
    }

    /**
     * 执行postgresqlSequenceRetainsBig整数值列表处理
     */
    @Test
    public void postgresqlSequenceRetainsBigIntegerValues() {
        PostgresqlSequence sequence = postgresqlSequence();

        assertEquals(MIN_VAL, sequence.getMinVal());
        assertEquals(MAX_VAL, sequence.getMaxVal());
        assertEquals(CURRENT_VAL, sequence.getCurrentVal());
        assertEquals(CACHE_SIZE, sequence.getCacheSize());
        assertEquals(INCREMENT_BY, sequence.getIncrementBy());
        assertSequenceSql(DBSequenceCreateSqlGenerator.generateSqlSingle(createParam(sequence), PostgresqlSequenceCreateSqlGenerator.class),
                DBSequenceAlertSqlGenerator.generateSqlSingle(alertParam(sequence), PostgresqlSequenceAlertSqlGenerator.class));
    }

    /**
     * 获取oracleSequence
     *
     * @return 处理结果
     */
    private static OracleSequence oracleSequence() {
        OracleSequence sequence = new OracleSequence("LARGE_SEQ");
        sequence.setSchema("SYSTEM");
        setValues(sequence::setMinVal, sequence::setMaxVal, sequence::setCurrentVal,
                sequence::setCacheSize, sequence::setIncrementBy);
        return sequence;
    }

    /**
     * 获取damengSequence
     *
     * @return 处理结果
     */
    private static DamengSequence damengSequence() {
        DamengSequence sequence = new DamengSequence("LARGE_SEQ");
        sequence.setSchema("SYSDBA");
        setValues(sequence::setMinVal, sequence::setMaxVal, sequence::setCurrentVal,
                sequence::setCacheSize, sequence::setIncrementBy);
        return sequence;
    }

    /**
     * 获取postgresqlSequence
     *
     * @return 处理结果
     */
    private static PostgresqlSequence postgresqlSequence() {
        PostgresqlSequence sequence = new PostgresqlSequence("LARGE_SEQ");
        sequence.setSchema("public");
        setValues(sequence::setMinVal, sequence::setMaxVal, sequence::setCurrentVal,
                sequence::setCacheSize, sequence::setIncrementBy);
        return sequence;
    }

    /**
     * 设置值列表
     *
     * @param minVal 最小值值
     * @param maxVal 最大值值
     * @param currentVal 当前值
     * @param cacheSize 缓存大小
     * @param incrementBy incrementBy
     */
    private static void setValues(SequenceValueConsumer minVal, SequenceValueConsumer maxVal,
                                  SequenceValueConsumer currentVal, SequenceValueConsumer cacheSize,
                                  SequenceValueConsumer incrementBy) {
        minVal.accept(MIN_VAL);
        maxVal.accept(MAX_VAL);
        currentVal.accept(CURRENT_VAL);
        cacheSize.accept(CACHE_SIZE);
        incrementBy.accept(INCREMENT_BY);
    }

    /**
     * 断言SequenceSQL
     *
     * @param createSql 创建SQL
     * @param alertSql alertSQL
     */
    private static void assertSequenceSql(String createSql, String alertSql) {
        for (String sql : new String[]{createSql, alertSql}) {
            assertFalse(sql.endsWith(";"));
            assertTrue(sql.contains(" INCREMENT BY " + INCREMENT_BY));
            assertTrue(sql.contains(" MAXVALUE " + MAX_VAL));
            assertTrue(sql.contains(" MINVALUE " + MIN_VAL));
            assertTrue(sql.contains(" CACHE " + CACHE_SIZE));
        }
    }

    /**
     * 创建参数
     *
     * @param sequence 参数
     * @return 处理结果
     */
    private static DBSequenceCreateParam<OracleSequence> createParam(OracleSequence sequence) {
        DBSequenceCreateParam<OracleSequence> param = new DBSequenceCreateParam<>(null, null);
        param.setSequence(sequence);
        return param;
    }

    /**
     * 获取alert参数
     *
     * @param sequence 参数
     * @return 处理结果
     */
    private static DBSequenceAlertParam<OracleSequence> alertParam(OracleSequence sequence) {
        DBSequenceAlertParam<OracleSequence> param = new DBSequenceAlertParam<>(null, null);
        param.setSequence(sequence);
        param.setRestartSupported(true);
        return param;
    }

    /**
     * 创建参数
     *
     * @param sequence 参数
     * @return 处理结果
     */
    private static DBSequenceCreateParam<DamengSequence> createParam(DamengSequence sequence) {
        DBSequenceCreateParam<DamengSequence> param = new DBSequenceCreateParam<>(null, null);
        param.setSequence(sequence);
        return param;
    }

    /**
     * 获取alert参数
     *
     * @param sequence 参数
     * @return 处理结果
     */
    private static DBSequenceAlertParam<DamengSequence> alertParam(DamengSequence sequence) {
        DBSequenceAlertParam<DamengSequence> param = new DBSequenceAlertParam<>(null, null);
        param.setSequence(sequence);
        return param;
    }

    /**
     * 创建参数
     *
     * @param sequence 参数
     * @return 处理结果
     */
    private static DBSequenceCreateParam<PostgresqlSequence> createParam(PostgresqlSequence sequence) {
        DBSequenceCreateParam<PostgresqlSequence> param = new DBSequenceCreateParam<>(null, null);
        param.setSequence(sequence);
        return param;
    }

    /**
     * 获取alert参数
     *
     * @param sequence 参数
     * @return 处理结果
     */
    private static DBSequenceAlertParam<PostgresqlSequence> alertParam(PostgresqlSequence sequence) {
        DBSequenceAlertParam<PostgresqlSequence> param = new DBSequenceAlertParam<>(null, null);
        param.setSequence(sequence);
        return param;
    }

    @FunctionalInterface
    private interface SequenceValueConsumer {
        /**
         * 接受
         *
         * @param value 值
         */
        void accept(BigInteger value);
    }
}
