package cn.oyzh.easyshell.oracle.generator.sequence;

import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Oracle创建序列SQL生成器
 *
 * @author oyzh
 * @since 2026-10-21
 */
public class OracleSequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {
    public OracleSequenceCreateSqlGenerator( ) {
        super(DBDialect.ORACLE);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建序列参数
     */
    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        OracleSequence sequence = (OracleSequence) param.getSequence();
        this.sqlBuilder.append("CREATE SEQUENCE ");
        this.sqlBuilder.append(DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect()));
        // 参数
        if (sequence.getIncrementBy() != null) {
            this.sqlBuilder.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        if (sequence.getMaxVal() != null) {
            this.sqlBuilder.append(" MAXVALUE ").append(sequence.getMaxVal());
        }
        if (sequence.getMinVal() != null) {
            this.sqlBuilder.append(" MINVALUE ").append(sequence.getMinVal());
        }
        if (sequence.getCurrentVal() != null) {
            this.sqlBuilder.append(" START WITH ").append(sequence.getCurrentVal());
        }
        if (sequence.getCacheSize() != null) {
            this.sqlBuilder.append(" CACHE ").append(sequence.getCacheSize());
        }
        if (sequence.isOrder()) {
            this.sqlBuilder.append(" ORDER ");
        } else {
            this.sqlBuilder.append(" NOORDER ");
        }
        if (sequence.isCycle()) {
            this.sqlBuilder.append(" CYCLE ");
        } else {
            this.sqlBuilder.append(" NOCYCLE ");
        }
    }
}
