package cn.oyzh.easyshell.tidb.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tidb.object.TidbSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigInteger;
import java.util.Objects;

/**
 * TiDB 修改序列 SQL 生成器
 * <p>
 * 仅输出发生变化的子句；未变化时不生成 SQL。TiDB 使用 START WITH 维护起始元数据，
 * 使用 RESTART WITH 调整下一次取值，不支持 ORDER 子句。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbSequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {

    public TidbSequenceAlertSqlGenerator() {
        super(DBDialect.TIDB);
    }

    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        TidbSequence sequence = (TidbSequence) param.getSequence();
        DBSequence original = param.originalSequence();
        BigInteger requestedCurrent = sequence.getCurrentVal();
        BigInteger originalCurrent = original == null ? null : original.getCurrentVal();
        BigInteger targetCurrent = requestedCurrent != null ? requestedCurrent : originalCurrent;
        BigInteger effectiveMin = sequence.getMinVal() != null
                ? sequence.getMinVal() : original == null ? null : original.getMinVal();
        BigInteger effectiveMax = sequence.getMaxVal() != null
                ? sequence.getMaxVal() : original == null ? null : original.getMaxVal();
        boolean rangeChanged = original == null
                || !Objects.equals(original.getMinVal(), sequence.getMinVal())
                || !Objects.equals(original.getMaxVal(), sequence.getMaxVal());
        boolean currentChanged = original != null && requestedCurrent != null
                && !Objects.equals(originalCurrent, requestedCurrent);
        // TiDB 将 START 作为独立元数据保存，并在 ALTER 时校验其位于 min/max 区间内；
        // 只改范围或当前值时旧 START 可能落到新范围外并报 values are conflicting，必须同步更新 START。
        BigInteger effectiveStart = targetCurrent;
        if (effectiveStart != null) {
            if (effectiveMin != null && effectiveStart.compareTo(effectiveMin) < 0) {
                effectiveStart = effectiveMin;
            }
            if (effectiveMax != null && effectiveStart.compareTo(effectiveMax) > 0) {
                effectiveStart = effectiveMax;
            }
        } else if (rangeChanged) {
            BigInteger increment = sequence.getIncrementBy() != null
                    ? sequence.getIncrementBy() : original == null ? null : original.getIncrementBy();
            effectiveStart = increment != null && increment.signum() < 0 ? effectiveMax : effectiveMin;
        }
        boolean startAdjusted = targetCurrent != null && !Objects.equals(effectiveStart, targetCurrent);
        boolean needStart = rangeChanged || currentChanged;
        boolean needRestart = currentChanged || (rangeChanged && startAdjusted);

        StringBuilder body = new StringBuilder();
        if (original == null || !Objects.equals(original.getIncrementBy(), sequence.getIncrementBy())) {
            if (sequence.getIncrementBy() != null) {
                body.append(" INCREMENT BY ").append(sequence.getIncrementBy());
            }
        }
        if (original == null || !Objects.equals(original.getMinVal(), sequence.getMinVal())) {
            if (sequence.getMinVal() != null) {
                body.append(" MINVALUE ").append(sequence.getMinVal());
            }
        }
        if (original == null || !Objects.equals(original.getMaxVal(), sequence.getMaxVal())) {
            if (sequence.getMaxVal() != null) {
                body.append(" MAXVALUE ").append(sequence.getMaxVal());
            }
        }
        if (needStart && effectiveStart != null) {
            body.append(" START WITH ").append(effectiveStart);
        }
        if (original == null || !Objects.equals(original.getCacheSize(), sequence.getCacheSize())) {
            if (sequence.getCacheSize() != null) {
                if (sequence.getCacheSize().signum() <= 0) {
                    body.append(" NOCACHE");
                } else {
                    body.append(" CACHE ").append(sequence.getCacheSize());
                }
            }
        }
        if (original == null || original.isCycle() != sequence.isCycle()) {
            body.append(sequence.isCycle() ? " CYCLE" : " NOCYCLE");
        }
        if (needRestart && effectiveStart != null) {
            body.append(" RESTART WITH ").append(effectiveStart);
        }
        if (StringUtil.isBlank(body.toString())) {
            StringUtil.clear(this.sqlBuilder);
            return;
        }
        this.sqlBuilder.append("ALTER SEQUENCE ")
                .append(DBUtil.wrap(sequence.getName(), this.getDialect()))
                .append(body);
    }
}