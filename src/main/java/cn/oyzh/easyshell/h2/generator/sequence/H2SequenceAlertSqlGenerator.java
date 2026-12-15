package cn.oyzh.easyshell.h2.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;

/**
 * H2 修改序列 SQL 生成器。
 *
 * @since 2026-11-29
 */
public class H2SequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {

    /**
     * 构造H2SequenceAlertSqlGenerator实例
     */
    public H2SequenceAlertSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改序列参数
     */
    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        if (param == null || param.getSequence() == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        H2Sequence sequence = param.sequence();
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        H2Sequence original = param.getOriginalSequence() == null
                ? null : (H2Sequence) param.getOriginalSequence();
        String originalName = original == null ? sequence.getName() : original.getName();
        H2SequenceSqlGenerator.appendAlter(this.sqlBuilder, originalName, original, sequence);
    }
}
