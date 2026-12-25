package cn.oyzh.easyshell.polardbx.generator.sequence;

import cn.oyzh.easyshell.polardbx.object.PolardbxSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Objects;

/**
 * PolarDB-X 修改序列 SQL 生成器。
 * <p>
 * PolarDB-X GROUP 序列仅支持修改 START WITH；SIMPLE/NEW 序列支持起始值、步长、
 * 最大值和循环属性。生成器只拼接发生变化且当前序列类型支持的子句，避免把服务端
 * 会静默忽略的 INCREMENT/MAXVALUE/CACHE/CYCLE 当成修改成功。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class PolardbxSequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {

    public PolardbxSequenceAlertSqlGenerator() {
        super(DBDialect.POLARDBX);
    }

    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        DBSequence sequence = param.getSequence();
        DBSequence original = param.getOriginalSequence();
        if (sequence == null) {
            return;
        }
        String originalName = original == null ? sequence.getName() : original.getName();
        StringBuilder builder = new StringBuilder("ALTER SEQUENCE ");
        builder.append(DBUtil.wrap(sequence.getDbName(), originalName, this.getDialect()));
        int before = builder.length();

        String type = PolardbxSequenceCreateSqlGenerator.sequenceType(original);
        if (type == null || type.isBlank()) {
            type = PolardbxSequenceCreateSqlGenerator.sequenceType(sequence);
        }

        if (PolardbxSequenceCreateSqlGenerator.isTypedPolarDbX(type)) {
            appendPolarDbXChanges(builder, sequence, original, type);
        } else {
            appendLegacyChanges(builder, sequence, original);
        }

        if (builder.length() > before) {
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 追加 PolarDB-X 按序列类型支持的变更。
     *
     * @param builder  SQL 构建器
     * @param sequence 新序列
     * @param original 原序列
     * @param type     PolarDB-X 序列类型
     */
    private void appendPolarDbXChanges(StringBuilder builder, DBSequence sequence,
                                      DBSequence original, String type) {
        if (PolardbxSequence.TYPE_TIME.equalsIgnoreCase(type)) {
            // TIME 序列的参数转换需要 CHANGE TO，当前设计页不提供类型转换。
            return;
        }

        if (changed(sequence.getCurrentVal(), original == null ? null : original.getCurrentVal())) {
            PolardbxSequenceCreateSqlGenerator.appendStartWith(builder, sequence);
        }

        if (!PolardbxSequenceCreateSqlGenerator.isSimpleType(type)) {
            // GROUP/UNIT GROUP 除 START WITH 外的参数不会被直接 ALTER 接受。
            return;
        }

        if (changed(sequence.getIncrementBy(), original == null ? null : original.getIncrementBy())) {
            PolardbxSequenceCreateSqlGenerator.appendIncrement(builder, sequence);
        }
        if (changed(sequence.getMaxVal(), original == null ? null : original.getMaxVal())) {
            PolardbxSequenceCreateSqlGenerator.appendMaxValue(builder, sequence);
        }
        if (original == null || sequence.isCycle() != original.isCycle()) {
            builder.append(sequence.isCycle() ? " CYCLE" : " NOCYCLE");
        }
    }

    /**
     * 追加未明确序列类型时的通用变更，保留旧版 PolarDB-X 兼容路径。
     *
     * @param builder  SQL 构建器
     * @param sequence 新序列
     * @param original 原序列
     */
    private void appendLegacyChanges(StringBuilder builder, DBSequence sequence, DBSequence original) {
        if (changed(sequence.getIncrementBy(), original == null ? null : original.getIncrementBy())) {
            PolardbxSequenceCreateSqlGenerator.appendIncrement(builder, sequence);
        }
        if (changed(sequence.getMinVal(), original == null ? null : original.getMinVal())) {
            PolardbxSequenceCreateSqlGenerator.appendMinValue(builder, sequence);
        }
        if (changed(sequence.getMaxVal(), original == null ? null : original.getMaxVal())) {
            PolardbxSequenceCreateSqlGenerator.appendMaxValue(builder, sequence);
        }
        if (changed(sequence.getCurrentVal(), original == null ? null : original.getCurrentVal())) {
            PolardbxSequenceCreateSqlGenerator.appendStartWith(builder, sequence);
        }
        if (changed(sequence.getCacheSize(), original == null ? null : original.getCacheSize())) {
            PolardbxSequenceCreateSqlGenerator.appendCache(builder, sequence);
        }
        if (original == null || sequence.isCycle() != original.isCycle()) {
            builder.append(sequence.isCycle() ? " CYCLE" : " NOCYCLE");
        }
    }

    /**
     * 判断值是否变化。
     *
     * @param next     新值
     * @param original 原值
     * @return 是否变化
     */
    private boolean changed(Object next, Object original) {
        return !Objects.equals(next, original);
    }
}
