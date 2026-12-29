package cn.oyzh.easyshell.firebird.generator.sequence;

import cn.oyzh.easyshell.firebird.object.FirebirdSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Firebird创建序列SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdSequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {

    public FirebirdSequenceCreateSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        FirebirdSequence sequence = (FirebirdSequence) param.getSequence();
        this.sqlBuilder.append("CREATE SEQUENCE ")
                .append(DBUtil.wrap(sequence.getName(), this.getDialect()));
        if (sequence.getCurrentVal() != null) {
            this.sqlBuilder.append(" START WITH ").append(sequence.getCurrentVal());
        }
        if (sequence.getIncrementBy() != null) {
            this.sqlBuilder.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
    }
}