package cn.oyzh.easyshell.h2.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * H2 序列 SQL 生成器。
 *
 * @since 2026-11-29
 */
public class H2SequenceSqlGenerator extends DBSqlGenerator {

    /**
     * 构造H2SequenceSqlGenerator实例
     */
    public H2SequenceSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成创建预览SQL。
     *
     * @param param 创建参数
     * @return SQL
     */
    public String generateSingle(DBSequenceCreateParam<?> param) {
        H2Sequence sequence = param.sequence();
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        return this.generateSingle(sequence);
    }

    /**
     * 生成创建SQL。
     *
     * @param sequence 序列
     * @return SQL
     */
    public String generateSingle(H2Sequence sequence) {
        this.appendCreate(sequence);
        return this.buildSqlSingle();
    }

    /**
     * 创建
     *
     * @param sequence 参数
     * @return 结果字符串
     */
    public static String create(H2Sequence sequence) {
        return new H2SequenceSqlGenerator().generateSingle(sequence);
    }

    /**
     * 创建预览静态入口。
     *
     * @param param 创建参数
     * @return SQL
     */
    public static String generateSqlSingle(DBSequenceCreateParam<?> param) {
        return new H2SequenceSqlGenerator().generateSingle(param);
    }

    /**
     * 追加创建SQL片段。
     *
     * @param sequence 序列
     */
    private void appendCreate(H2Sequence sequence) {
        H2GeneratorUtil.requireName(sequence == null ? null : sequence.getName());
        validate(sequence, null);
        this.sqlBuilder.append("CREATE SEQUENCE ")
                .append(H2GeneratorUtil.qualified(sequence.getSchema(), sequence.getName()));
        appendOptions(this.sqlBuilder, sequence, true, true, false);
    }

    /**
     * 生成修改SQL列表。
     *
     * @param param 修改参数
     * @return SQL列表
     */
    public List<String> generate(DBSequenceAlertParam<?> param) {
        if (param == null || param.getSequence() == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        H2Sequence sequence = param.sequence();
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        H2Sequence original = param.getOriginalSequence() == null
                ? null : (H2Sequence) param.getOriginalSequence();
        String originalName = original == null ? sequence.getName() : original.getName();
        return this.generate(originalName, original, sequence);
    }

    /**
     * 生成修改SQL列表。
     *
     * @param originalName 原始名称
     * @param original 原始序列
     * @param sequence 目标序列
     * @return SQL列表
     */
    public List<String> generate(String originalName, H2Sequence original, H2Sequence sequence) {
        this.appendAlter(originalName, original, sequence);
        return this.buildSql();
    }

    /**
     * 获取alter
     *
     * @param originalName 原始值名称
     * @param original 原始值
     * @param sequence 参数
     * @return 结果字符串
     */
    public static List<String> alter(String originalName, H2Sequence original,
                                     H2Sequence sequence) {
        return new H2SequenceSqlGenerator().generate(originalName, original, sequence);
    }

    /**
     * 修改预览静态入口。
     *
     * @param param 修改参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBSequenceAlertParam<?> param) {
        return new H2SequenceSqlGenerator().generate(param);
    }

    /**
     * 修改预览静态入口（单条）。
     *
     * @param param 修改参数
     * @return SQL
     */
    public static String generateSqlSingle(DBSequenceAlertParam<?> param) {
        List<String> scripts = generateSql(param);
        return scripts.isEmpty() ? "-- No changes" : String.join(";\n", scripts);
    }

    /**
     * 追加修改SQL片段。
     *
     * @param originalName 原始名称
     * @param original 原始序列
     * @param sequence 目标序列
     */
    private void appendAlter(String originalName, H2Sequence original, H2Sequence sequence) {
        H2GeneratorUtil.requireName(sequence == null ? null : sequence.getName());
        validate(sequence, original);
        String name = StringUtil.isBlank(originalName) ? sequence.getName() : originalName;
        this.sqlBuilder.append("ALTER SEQUENCE ")
                .append(H2GeneratorUtil.qualified(sequence.getSchema(), name));
        int optionStart = this.sqlBuilder.length();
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
        appendOptions(this.sqlBuilder, sequence, false, updateStart, restart);
        if (optionStart == this.sqlBuilder.length()) {
            StringUtil.clear(this.sqlBuilder);
        }
    }

    /**
     * 追加Options
     *
     * @param sql SQL
     * @param sequence 参数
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
