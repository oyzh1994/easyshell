package cn.oyzh.easyshell.derby.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;

/**
 * Derby 修改序列 SQL 生成器。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class DerbySequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {

    /**
     * 构造DerbySequenceAlertSqlGenerator实例
     */
    public DerbySequenceAlertSqlGenerator() {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        if (param == null || param.getSequence() == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        DerbySequence sequence = param.sequence();
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        DerbySequence original = param.getOriginalSequence() == null
                ? null : (DerbySequence) param.getOriginalSequence();
        String originalName = original == null ? sequence.getName() : original.getName();
        for (String sql : DerbySequenceSqlGenerator.alter(originalName, original, sequence)) {
            this.sqlList.add(sql + ";");
        }
    }
}
