package cn.oyzh.easyshell.derby.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;

/**
 * Derby 创建序列 SQL 生成器。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class DerbySequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {

    /**
     * 构造DerbySequenceCreateSqlGenerator实例
     */
    public DerbySequenceCreateSqlGenerator() {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        DerbySequence sequence = param.sequence();
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        DerbySequenceSqlGenerator.appendCreate(this.sqlBuilder, sequence);
    }
}
