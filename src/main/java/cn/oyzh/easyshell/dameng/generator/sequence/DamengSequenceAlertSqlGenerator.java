package cn.oyzh.easyshell.dameng.generator.sequence;

import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigInteger;
import java.util.List;
import java.util.Objects;

/**
 * 达梦修改序列SQL生成器
 *
 * @author oyzh
 * @since 2026-10-21
 */
public class DamengSequenceAlertSqlGenerator extends DBSqlGenerator {
    public DamengSequenceAlertSqlGenerator( ) {
        super(DBDialect.DAMENG);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改序列参数
     */
    private void _generate(DBSequenceAlertParam<?> param) {
        DamengSequence sequence = (DamengSequence) param.getSequence();
        DamengSequence original = param.originalSequence();
        String prefix = "ALTER SEQUENCE "
                + DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect());
        BigInteger current = sequence.getCurrentVal();
        boolean currentChanged = current != null
                && (original == null || !Objects.equals(current, original.getCurrentVal()));
        boolean minChanged = sequence.getMinVal() != null
                && (original == null || !Objects.equals(sequence.getMinVal(), original.getMinVal()));
        boolean maxChanged = sequence.getMaxVal() != null
                && (original == null || !Objects.equals(sequence.getMaxVal(), original.getMaxVal()));
        boolean rangeChanged = minChanged || maxChanged;
        // 达梦用内部已发放值（不是目录 LAST_NUMBER）校验 MIN/MAX。CYCLE/CACHE 后
        // 内部值可能低于 LAST_NUMBER，因此同时改当前值与范围时先取消边界，
        // 再安全落 CURRENT VALUE，最后应用最终范围。
        if (currentChanged && sequence.getMinVal() != null && sequence.getMaxVal() != null
                && !inRange(current, sequence.getMinVal(), sequence.getMaxVal())) {
            throw new IllegalArgumentException(
                    "Sequence current value must be between min and max: " + current);
        }
        if (currentChanged && rangeChanged && original != null) {
            this.sqlList.add(prefix + " NOMINVALUE NOMAXVALUE");
            this.sqlList.add(prefix + " CURRENT VALUE " + current);
        }
        StringBuilder main = new StringBuilder(prefix);
        if (sequence.getIncrementBy() != null) {
            main.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        if (currentChanged && (original == null || !rangeChanged)) {
            main.append(" CURRENT VALUE ").append(current);
        }
        if (sequence.getMaxVal() != null) {
            main.append(" MAXVALUE ").append(sequence.getMaxVal());
        }
        if (sequence.getMinVal() != null) {
            main.append(" MINVALUE ").append(sequence.getMinVal());
        }
        if (sequence.getCacheSize() != null) {
            main.append(" CACHE ").append(sequence.getCacheSize());
        }
        if (sequence.isOrder()) {
            main.append(" ORDER ");
        } else {
            main.append(" NOORDER ");
        }
        if (sequence.isCycle()) {
            main.append(" CYCLE ");
        } else {
            main.append(" NOCYCLE ");
        }
        if (main.length() != prefix.length()) {
            this.sqlList.add(main.toString());
        }
        // 无 original 的设计页预览：最终范围与当前值同在一条 ALTER，
        // 值已校验落在范围内，不会触发旧值校验。
    }

    private static boolean inRange(BigInteger value, BigInteger min, BigInteger max) {
        if (value == null) {
            return true;
        }
        return (min == null || value.compareTo(min) >= 0)
                && (max == null || value.compareTo(max) <= 0);
    }

    /**
     * 生成表修改SQL列表
     *
     * @param param 表修改参数
     * @return SQL列表
     */
    public List<String> generate(DBSequenceAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改序列参数
     * @return SQL语句
     */
    public String generateSingle(DBSequenceAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成建序列SQL列表
     *
     * @param param 建表参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBSequenceAlertParam<?> param) {
        return new DamengSequenceAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改序列参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBSequenceAlertParam<?> param) {
        return new DamengSequenceAlertSqlGenerator().generateSingle(param);
    }
}
