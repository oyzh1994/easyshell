package cn.oyzh.easyshell.db2.generator.sequence;

import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.param.ShellSequenceCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Db2创建序列SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2SequenceCreateSqlGenerator extends DBSqlGenerator {

    /**
     * 生成SQL片段
     *
     * @param param 创建序列参数
     */
    private void _generate(ShellSequenceCreateParam<?> param) {
        Db2Sequence sequence = (Db2Sequence) param.getSequence();
        this.sqlBuilder.append("CREATE SEQUENCE ");
        this.sqlBuilder.append(DBUtil.wrap(sequence.getSchema(), sequence.getName(), DBDialect.DB2));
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
            // DB2 LUW 缓存为 0 时使用 NO CACHE
            if (sequence.getCacheSize().compareTo(java.math.BigInteger.ZERO) <= 0) {
                this.sqlBuilder.append(" NO CACHE");
            } else {
                this.sqlBuilder.append(" CACHE ").append(sequence.getCacheSize());
            }
        }
        if (sequence.isOrder()) {
            this.sqlBuilder.append(" ORDER ");
        } else {
            // DB2 的写法是 NO ORDER（Oracle 为 NOORDER）
            this.sqlBuilder.append(" NO ORDER ");
        }
        if (sequence.isCycle()) {
            this.sqlBuilder.append(" CYCLE ");
        } else {
            // DB2 的写法是 NO CYCLE（Oracle 为 NOCYCLE）
            this.sqlBuilder.append(" NO CYCLE ");
        }
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建序列参数
     * @return SQL语句
     */
    public String generateSingle(ShellSequenceCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建序列参数
     * @return SQL语句
     */
    public static String generateSqlSingle(ShellSequenceCreateParam<?> param) {
        return new Db2SequenceCreateSqlGenerator().generateSingle(param);
    }
}
