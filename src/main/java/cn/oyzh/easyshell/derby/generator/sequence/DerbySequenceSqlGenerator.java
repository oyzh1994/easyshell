package cn.oyzh.easyshell.derby.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.object.DerbySequence;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Derby 序列 SQL 支撑工具。
 *
 * <p>Derby 支持 {@code CREATE SEQUENCE ... AS BIGINT START WITH n INCREMENT BY n MINVALUE n MAXVALUE n CYCLE}，
 * 但不支持 {@code ALTER SEQUENCE}，也不支持 CACHE。修改序列统一按 DROP + CREATE 重建。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class DerbySequenceSqlGenerator {

    /**
     * 构造DerbySequenceSqlGenerator实例
     */
    private DerbySequenceSqlGenerator() {
    }

    /**
     * 生成创建SQL。
     *
     * @param sequence 序列
     * @return SQL
     */
    public static String create(DerbySequence sequence) {
        StringBuilder sql = new StringBuilder();
        appendCreate(sql, sequence);
        return sql.toString();
    }

    /**
     * 生成删除SQL。
     *
     * @param schema 模式
     * @param name   名称
     * @return SQL
     */
    public static String drop(String schema, String name) {
        DerbyGeneratorUtil.requireName(name);
        return "DROP SEQUENCE " + DerbyGeneratorUtil.qualified(schema, name) + " RESTRICT";
    }

    /**
     * 生成修改SQL列表（Derby 不支持 ALTER SEQUENCE，先删后建）。
     *
     * @param originalName 原始名称
     * @param original     原始序列
     * @param sequence     目标序列
     * @return SQL列表
     */
    public static List<String> alter(String originalName, DerbySequence original, DerbySequence sequence) {
        validate(sequence, original);
        String name = StringUtil.isBlank(originalName) ? sequence.getName() : originalName;
        DerbySequence target = new DerbySequence();
        target.setSchema(sequence.getSchema());
        target.setName(sequence.getName());
        target.setIncrementBy(sequence.getIncrementBy());
        target.setMinVal(sequence.getMinVal());
        target.setMaxVal(sequence.getMaxVal());
        target.setCycle(sequence.isCycle());
        BigInteger current = sequence.getCurrentVal() != null ? sequence.getCurrentVal()
                : original == null ? null : original.getCurrentVal();
        target.setCurrentVal(current);
        List<String> sqlList = new ArrayList<>();
        sqlList.add(drop(sequence.getSchema(), name));
        sqlList.add(create(target));
        return sqlList;
    }

    /**
     * 追加创建SQL片段。
     *
     * @param sql      目标构建器
     * @param sequence 序列
     */
    static void appendCreate(StringBuilder sql, DerbySequence sequence) {
        DerbyGeneratorUtil.requireName(sequence == null ? null : sequence.getName());
        validate(sequence, null);
        sql.append("CREATE SEQUENCE ")
                .append(DerbyGeneratorUtil.qualified(sequence.getSchema(), sequence.getName()))
                .append(" AS BIGINT");
        if (sequence.getCurrentVal() != null) {
            sql.append(" START WITH ").append(sequence.getCurrentVal());
        }
        if (sequence.getIncrementBy() != null) {
            sql.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        if (sequence.getMinVal() != null) {
            sql.append(" MINVALUE ").append(sequence.getMinVal());
        }
        if (sequence.getMaxVal() != null) {
            sql.append(" MAXVALUE ").append(sequence.getMaxVal());
        }
        if (sequence.isCycle()) {
            sql.append(" CYCLE");
        } else {
            sql.append(" NO CYCLE");
        }
    }

    /**
     * 校验派生序列属性。
     *
     * @param sequence 目标序列
     * @param original 原序列
     */
    public static void validate(DerbySequence sequence, DerbySequence original) {
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        BigInteger minimum = sequence.getMinVal();
        BigInteger maximum = sequence.getMaxVal();
        BigInteger increment = sequence.getIncrementBy();
        BigInteger target = sequence.getCurrentVal();
        if (minimum != null && maximum != null && minimum.compareTo(maximum) > 0) {
            throw new IllegalArgumentException(
                    "Sequence minimum value cannot be greater than maximum value");
        }
        if (increment != null && increment.signum() == 0) {
            throw new IllegalArgumentException("Sequence increment cannot be zero");
        }
        if (target == null && original == null) {
            target = BigInteger.ONE;
        }
        if (target != null) {
            requireInRange(target, minimum, maximum, "start value");
        }
        if (original != null) {
            BigInteger current = original.getCurrentVal();
            boolean restarted = sequence.getCurrentVal() != null
                    && !Objects.equals(current, sequence.getCurrentVal());
            requireInRange(restarted ? target : current, minimum, maximum, "current value");
        }
    }

    /**
     * 校验范围
     *
     * @param value   值
     * @param minimum 最小值
     * @param maximum 最大值
     * @param name    名称
     */
    private static void requireInRange(BigInteger value, BigInteger minimum,
                                       BigInteger maximum, String name) {
        if (value != null && !((minimum == null || value.compareTo(minimum) >= 0)
                && (maximum == null || value.compareTo(maximum) <= 0))) {
            throw new IllegalArgumentException("Sequence " + name + " must be within ["
                    + minimum + ", " + maximum + "]");
        }
    }
}
