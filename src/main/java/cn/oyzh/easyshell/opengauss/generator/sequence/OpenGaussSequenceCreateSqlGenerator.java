package cn.oyzh.easyshell.opengauss.generator.sequence;

import cn.oyzh.easyshell.opengauss.object.OpenGaussSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * OpenGauss创建序列SQL生成器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussSequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {
    public OpenGaussSequenceCreateSqlGenerator( ) {
        super(DBDialect.OPENGAUSS);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建序列参数
     */
    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        OpenGaussSequence sequence = (OpenGaussSequence) param.getSequence();
        this.sqlBuilder.append("CREATE SEQUENCE ");
        this.sqlBuilder.append(DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect()));
        // 参数
        if (sequence.getIncrementBy() != null) {
            this.sqlBuilder.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        // OpenGauss中min/max为0或空时使用默认值
        if (sequence.getMinVal() != null && sequence.getMinVal().signum() != 0) {
            this.sqlBuilder.append(" MINVALUE ").append(sequence.getMinVal());
        } else {
            this.sqlBuilder.append(" NO MINVALUE");
        }
        if (sequence.getMaxVal() != null && sequence.getMaxVal().signum() != 0) {
            this.sqlBuilder.append(" MAXVALUE ").append(sequence.getMaxVal());
        } else {
            this.sqlBuilder.append(" NO MAXVALUE");
        }
        // OpenGauss使用START WITH指定起始值
        if (sequence.getCurrentVal() != null) {
            this.sqlBuilder.append(" START WITH ").append(sequence.getCurrentVal());
        }
        if (sequence.getCacheSize() != null) {
            this.sqlBuilder.append(" CACHE ").append(sequence.getCacheSize());
        }
        // OpenGauss无ORDER属性，仅保留CYCLE
        if (sequence.isCycle()) {
            this.sqlBuilder.append(" CYCLE");
        } else {
            this.sqlBuilder.append(" NO CYCLE");
        }
    }
}
