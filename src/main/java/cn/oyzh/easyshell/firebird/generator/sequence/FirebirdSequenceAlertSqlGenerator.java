package cn.oyzh.easyshell.firebird.generator.sequence;

import cn.oyzh.easyshell.firebird.object.FirebirdSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Objects;

/**
 * Firebird修改序列SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdSequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {

    public FirebirdSequenceAlertSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        FirebirdSequence sequence = (FirebirdSequence) param.getSequence();
        FirebirdSequence original = param.originalSequence();
        String prefix = "ALTER SEQUENCE " + DBUtil.wrap(sequence.getName(), this.getDialect());
        boolean incrementChanged = sequence.getIncrementBy() != null
                && (original == null || !Objects.equals(sequence.getIncrementBy(), original.getIncrementBy()));
        boolean currentChanged = sequence.getCurrentVal() != null
                && (original == null || !Objects.equals(sequence.getCurrentVal(), original.getCurrentVal()));
        if (incrementChanged) {
            this.sqlList.add(prefix + " INCREMENT BY " + sequence.getIncrementBy());
        }
        if (currentChanged) {
            this.sqlList.add(prefix + " RESTART WITH " + sequence.getCurrentVal());
        }
    }
}