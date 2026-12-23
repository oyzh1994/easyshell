package cn.oyzh.easyshell.tidb.generator.sequence;

import cn.oyzh.easyshell.tidb.object.TidbSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * TiDB 创建序列 SQL 生成器
 * <p>
 * TiDB 语法：CREATE SEQUENCE [IF NOT EXISTS] seq [INCREMENT [BY] n]
 * [MINVALUE n | NO MINVALUE] [MAXVALUE n | NO MAXVALUE] [START [WITH] n]
 * [CACHE n | NOCACHE] [CYCLE | NOCYCLE]。TiDB 不支持 ORDER 属性。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbSequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {

    public TidbSequenceCreateSqlGenerator() {
        super(DBDialect.TIDB);
    }

    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        TidbSequence sequence = (TidbSequence) param.getSequence();
        this.sqlBuilder.append("CREATE SEQUENCE ");
        this.sqlBuilder.append(DBUtil.wrap(sequence.getName(), this.getDialect()));
        if (sequence.getIncrementBy() != null) {
            this.sqlBuilder.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        // 留空交由 TiDB 按递增方向自动推导默认边界，避免把默认极值写死
        if (sequence.getMinVal() != null) {
            this.sqlBuilder.append(" MINVALUE ").append(sequence.getMinVal());
        }
        if (sequence.getMaxVal() != null) {
            this.sqlBuilder.append(" MAXVALUE ").append(sequence.getMaxVal());
        }
        if (sequence.getCurrentVal() != null) {
            this.sqlBuilder.append(" START WITH ").append(sequence.getCurrentVal());
        }
        if (sequence.getCacheSize() != null) {
            if (sequence.getCacheSize().signum() <= 0) {
                this.sqlBuilder.append(" NOCACHE");
            } else {
                this.sqlBuilder.append(" CACHE ").append(sequence.getCacheSize());
            }
        }
        this.sqlBuilder.append(sequence.isCycle() ? " CYCLE" : " NOCYCLE");
    }
}