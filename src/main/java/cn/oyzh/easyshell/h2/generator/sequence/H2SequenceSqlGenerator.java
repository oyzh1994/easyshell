package cn.oyzh.easyshell.h2.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.object.H2Sequence;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * H2 序列 SQL 支撑工具。
 * <p>
 * 创建的生成器为 {@link H2SequenceCreateSqlGenerator}，修改的生成器为
 * {@link H2SequenceAlertSqlGenerator}；本类保留序列语句构建、校验与数值解析等
 * 公共语义，供两个生成器及业务侧复用。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public final class H2SequenceSqlGenerator {

    /**
     * 构造H2SequenceSqlGenerator实例
     */
    private H2SequenceSqlGenerator() {
    }

    /**
     * 生成创建SQL。
     *
     * @param sequence 序列
     * @return SQL
     */
    public static String create(H2Sequence sequence) {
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
    public static List<String> alter(String originalName, H2Sequence original,
                                     H2Sequence sequence) {
        StringBuilder sql = new StringBuilder();
        appendAlter(sql, originalName, original, sequence);
        List<String> list = new ArrayList<>();
        if (StringUtil.isNotEmpty(sql)) {
            list.add(sql.toString().trim());
        }
        return list;
    }

    /**
     * 追加创建SQL片段。
     *
     * @param sql 目标构建器
     * @param sequence 序列
     */
    static void appendCreate(StringBuilder sql, H2Sequence sequence) {
        H2GeneratorUtil.requireName(sequence == null ? null : sequence.getName());
        validate(sequence, null);
        sql.append("CREATE SEQUENCE ")
                .append(H2GeneratorUtil.qualified(sequence.getSchema(), sequence.getName()));
        appendOptions(sql, sequence, true, true, false);
    }

    /**
     * 追加修改SQL片段。
     *
     * @param sql 目标构建器
     * @param originalName 原始名称
     * @param original 原始序列
     * @param sequence 目标序列
     */
    static void appendAlter(StringBuilder sql, String originalName, H2Sequence original, H2Sequence sequence) {
        H2GeneratorUtil.requireName(sequence == null ? null : sequence.getName());
        validate(sequence, original);
        String name = StringUtil.isBlank(originalName) ? sequence.getName() : originalName;
        sql.append("ALTER SEQUENCE ")
                .append(H2GeneratorUtil.qualified(sequence.getSchema(), name));
        int optionStart = sql.length();
        BigInteger currentValue = original == null ? null : original.getCurrentVal();
        boolean restart = original == null || !Objects.equals(currentValue, sequence.getCurrentVal());
        // H2 同时校验 BASE_VALUE 和 START_VALUE：只改 MINVALUE/MAXVALUE 时，
        // 旧的 START_VALUE 可能落到新范围之外，必须一并 START WITH 当前目标值。
        boolean rangeChanged = original != null
                && (!Objects.equals(original.getMinVal(), sequence.getMinVal())
                || !Objects.equals(original.getMaxVal(), sequence.getMaxVal()));
        boolean updateStart = original != null
                && sequence.getCurrentVal() != null
                && (rangeChanged || !inRange(original.getCurrentVal(),
                sequence.getMinVal(), sequence.getMaxVal()));
        appendOptions(sql, sequence, false, updateStart, restart);
        if (optionStart == sql.length()) {
            StringUtil.clear(sql);
        }
    }

    /**
     * 追加Options
     *
     * @param sql SQL
     * @param sequence 序列
     * @param create 创建
     * @param updateStart 更新Start
     * @param restart 参数
     */
    private static void appendOptions(StringBuilder sql, H2Sequence sequence,
                                      boolean create, boolean updateStart, boolean restart) {
        if (updateStart && sequence.getCurrentVal() != null) {
            sql.append(" START WITH ").append(sequence.getCurrentVal());
        }
        if (restart && sequence.getCurrentVal() != null) {
            sql.append(" RESTART WITH ").append(sequence.getCurrentVal());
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
        if (sequence.getCacheSize() != null) {
            sql.append(" CACHE ").append(sequence.getCacheSize());
        }
        if (sequence.isCycle()) {
            sql.append(" CYCLE");
        } else if (!create) {
            sql.append(" NO CYCLE");
        }
    }

    /**
     * 校验 H2 序列属性。
     * <p>
     * H2 同时校验 BASE_VALUE 和 START_VALUE，因此修改范围时必须保证当前值仍在范围内。
     *
     * @param sequence 目标序列
     * @param original 原序列
     */
    public static void validate(H2Sequence sequence, H2Sequence original) {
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
        H2GeneratorUtil.requireName(name);
        return "DROP SEQUENCE IF EXISTS " + H2GeneratorUtil.qualified(schema, name);
    }
}
