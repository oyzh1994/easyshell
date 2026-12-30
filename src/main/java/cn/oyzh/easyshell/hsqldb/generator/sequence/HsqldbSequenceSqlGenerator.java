package cn.oyzh.easyshell.hsqldb.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hsqldb 序列 SQL 支撑工具。
 * <p>
 * HSQLDB 2.x 的序列不支持 CACHE 选项，创建使用 START WITH/INCREMENT BY/MINVALUE/MAXVALUE/CYCLE，
 * 修改使用 ALTER SEQUENCE ... RENAME TO / RESTART WITH / INCREMENT BY 等子句。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public final class HsqldbSequenceSqlGenerator {

    /**
     * 构造HsqldbSequenceSqlGenerator实例
     */
    private HsqldbSequenceSqlGenerator() {
    }

    /**
     * 生成创建SQL。
     *
     * @param sequence 序列
     * @return SQL
     */
    public static String create(HsqldbSequence sequence) {
        StringBuilder sql = new StringBuilder();
        appendCreate(sql, sequence);
        return sql.toString();
    }

    /**
     * 生成修改SQL列表。
     *
     * @param originalName 原始名称
     * @param original 原始序列
     * @param sequence 目标序列
     * @return SQL列表
     */
    public static List<String> alter(String originalName, HsqldbSequence original,
                                     HsqldbSequence sequence) {
        List<String> sqlList = new ArrayList<>();
        validate(sequence, original);
        String sourceName = StringUtil.isBlank(originalName) ? sequence.getName() : originalName;
        String schema = sequence.getSchema();
        boolean renamed = StringUtil.isNotBlank(sequence.getName())
                && !StringUtil.equalsIgnoreCase(sequence.getName(), sourceName);
        String targetName = sequence.getName();
        if (renamed) {
            sqlList.add("ALTER SEQUENCE " + HsqldbGeneratorUtil.qualified(schema, sourceName)
                    + " RENAME TO " + HsqldbGeneratorUtil.quote(targetName));
        }
        StringBuilder sql = new StringBuilder();
        sql.append("ALTER SEQUENCE ")
                .append(HsqldbGeneratorUtil.qualified(schema, renamed ? targetName : sourceName));
        int optionStart = sql.length();
        boolean incrementChanged = original == null
                || !Objects.equals(original.getIncrementBy(), sequence.getIncrementBy());
        boolean rangeChanged = original != null
                && (!Objects.equals(original.getMinVal(), sequence.getMinVal())
                || !Objects.equals(original.getMaxVal(), sequence.getMaxVal()));
        boolean cycleChanged = original != null && original.isCycle() != sequence.isCycle();
        boolean restart = original == null
                || !Objects.equals(original.getCurrentVal(), sequence.getCurrentVal());
        if (restart && sequence.getCurrentVal() != null) {
            sql.append(" RESTART WITH ").append(sequence.getCurrentVal());
        }
        if (incrementChanged && sequence.getIncrementBy() != null) {
            sql.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        if (rangeChanged || original == null) {
            if (sequence.getMinVal() != null) {
                sql.append(" MINVALUE ").append(sequence.getMinVal());
            }
            if (sequence.getMaxVal() != null) {
                sql.append(" MAXVALUE ").append(sequence.getMaxVal());
            }
        }
        if (cycleChanged || original == null) {
            sql.append(sequence.isCycle() ? " CYCLE" : " NO CYCLE");
        }
        if (optionStart != sql.length()) {
            sqlList.add(sql.toString());
        }
        return sqlList;
    }

    /**
     * 追加创建SQL片段。
     *
     * @param sql 目标构建器
     * @param sequence 序列
     */
    static void appendCreate(StringBuilder sql, HsqldbSequence sequence) {
        HsqldbGeneratorUtil.requireName(sequence == null ? null : sequence.getName());
        validate(sequence, null);
        sql.append("CREATE SEQUENCE ")
                .append(HsqldbGeneratorUtil.qualified(sequence.getSchema(), sequence.getName()));
        BigInteger minimum = sequence.getMinVal();
        BigInteger maximum = sequence.getMaxVal();
        if (sequence.getCurrentVal() != null) {
            sql.append(" START WITH ").append(sequence.getCurrentVal());
        } else if (!inRange(BigInteger.ZERO, minimum, maximum)) {
            // HSQLDB 未指定 START WITH 时默认从 0 开始，需避开与 MINVALUE/MAXVALUE 冲突
            BigInteger start = minimum != null && minimum.signum() > 0 ? minimum : maximum;
            sql.append(" START WITH ").append(start);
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
        }
    }

    /**
     * 校验 Hsqldb 序列属性。
     *
     * @param sequence 目标序列
     * @param original 原序列
     */
    public static void validate(HsqldbSequence sequence, HsqldbSequence original) {
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        BigInteger minimum = sequence.getMinVal();
        BigInteger maximum = sequence.getMaxVal();
        BigInteger increment = sequence.getIncrementBy();
        BigInteger cache = sequence.getCacheSize();
        BigInteger target = sequence.getCurrentVal();
        if (minimum != null && maximum != null && minimum.compareTo(maximum) > 0) {
            throw new IllegalArgumentException(
                    "Sequence minimum value cannot be greater than maximum value");
        }
        if (increment != null && increment.signum() == 0) {
            throw new IllegalArgumentException("Sequence increment cannot be zero");
        }
        if (cache != null && cache.signum() <= 0) {
            throw new IllegalArgumentException("Sequence cache size must be greater than zero");
        }
        if (target != null) {
            requireInRange(target, minimum, maximum, "start value");
        }
        if (original != null) {
            BigInteger current = original.getCurrentVal();
            boolean restarted = sequence.getCurrentVal() != null
                    && !Objects.equals(current, sequence.getCurrentVal());
            requireInRange(restarted ? target : current,
                    minimum, maximum, "current value");
        }
    }

    /**
     * 判断是否in范围
     *
     * @param value 值
     * @param minimum 参数
     * @param maximum 参数
     * @return 是否满足条件
     */
    private static boolean inRange(BigInteger value, BigInteger minimum, BigInteger maximum) {
        if (value == null) {
            return true;
        }
        return (minimum == null || value.compareTo(minimum) >= 0)
                && (maximum == null || value.compareTo(maximum) <= 0);
    }

    /**
     * 校验In范围
     *
     * @param value 值
     * @param minimum 参数
     * @param maximum 参数
     * @param name 名称
     */
    private static void requireInRange(BigInteger value, BigInteger minimum,
                                       BigInteger maximum, String name) {
        if (value != null && !inRange(value, minimum, maximum)) {
            throw new IllegalArgumentException(
                    "Sequence " + name + " must be between minimum and maximum values");
        }
    }

    /**
     * 解析序列数值。
     *
     * @param value 数值文本
     * @param name  属性名称
     * @return 数值，文本为空时返回 {@code null}
     */
    public static BigInteger number(String value, String name) {
        if (StringUtil.isBlank(value)) {
            return null;
        }
        try {
            return new BigInteger(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid sequence " + name + ": " + value, ex);
        }
    }

    /**
     * 获取drop
     *
     * @param schema 参数
     * @param name 名称
     * @return 结果字符串
     */
    public static String drop(String schema, String name) {
        HsqldbGeneratorUtil.requireName(name);
        return "DROP SEQUENCE IF EXISTS " + HsqldbGeneratorUtil.qualified(schema, name);
    }
}
