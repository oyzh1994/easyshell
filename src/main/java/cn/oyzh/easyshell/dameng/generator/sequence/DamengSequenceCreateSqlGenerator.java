package cn.oyzh.easyshell.dameng.generator.sequence;

import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * 达梦创建序列SQL生成器
 *
 * @author oyzh
 * @since 2026-10-21
 */
public class DamengSequenceCreateSqlGenerator extends DBSqlGenerator {
    public DamengSequenceCreateSqlGenerator( ) {
        super(DBDialect.DAMENG);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建序列参数
     */
    private void _generate(DBSequenceCreateParam<?> param) {
        DamengSequence sequence = (DamengSequence) param.getSequence();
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
        // 达梦建序列只认 START WITH，CURRENT VALUE 会报「第 1 行, 第 N 列附近出现错误」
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

    /**
     * 生成单条SQL
     *
     * @param param 创建序列参数
     * @return SQL语句
     */
    public String generateSingle(DBSequenceCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建序列参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBSequenceCreateParam<?> param) {
        return new DamengSequenceCreateSqlGenerator().generateSingle(param);
    }
}
