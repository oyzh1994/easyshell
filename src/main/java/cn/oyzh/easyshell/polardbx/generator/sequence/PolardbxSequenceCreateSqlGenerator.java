package cn.oyzh.easyshell.polardbx.generator.sequence;

import cn.oyzh.easyshell.polardbx.object.PolardbxSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigInteger;

/**
 * PolarDB-X 创建序列 SQL 生成器。
 * <p>
 * PolarDB-X 默认的 GROUP 序列仅支持 START WITH；SIMPLE/NEW 序列支持
 * START WITH/INCREMENT BY/MAXVALUE/CYCLE。MINVALUE、CACHE 不是 PolarDB-X
 * 对应序列语法和 SHOW SEQUENCES 暴露的能力，不能按通用序列模型生成后依赖服务端忽略。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class PolardbxSequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {

    public PolardbxSequenceCreateSqlGenerator() {
        super(DBDialect.POLARDBX);
    }

    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        DBSequence sequence = param.getSequence() instanceof DBSequence item ? item : null;
        if (sequence == null) {
            return;
        }
        this.sqlBuilder.append("CREATE ");
        String type = sequenceType(sequence);
        if (PolardbxSequence.TYPE_TIME.equalsIgnoreCase(type)) {
            this.sqlBuilder.append("TIME ");
        } else if (isSimpleType(type)) {
            this.sqlBuilder.append("SIMPLE ");
        }
        this.sqlBuilder.append("SEQUENCE ");
        this.sqlBuilder.append(DBUtil.wrap(sequence.getDbName(), sequence.getName(), this.getDialect()));
        appendOptions(this.sqlBuilder, sequence);
    }

    /**
     * 追加建序列选项。
     *
     * @param builder  SQL 构建器
     * @param sequence 序列对象
     */
    static void appendOptions(StringBuilder builder, DBSequence sequence) {
        if (sequence == null) {
            return;
        }
        String type = sequenceType(sequence);
        if (isTypedPolarDbX(type)) {
            // TIME 序列不支持起始值等序列参数。
            if (PolardbxSequence.TYPE_TIME.equalsIgnoreCase(type)) {
                return;
            }
            appendStartWith(builder, sequence);
            if (isSimpleType(type)) {
                appendIncrement(builder, sequence);
                appendMaxValue(builder, sequence);
                if (sequence.isCycle()) {
                    builder.append(" CYCLE");
                }
            }
            return;
        }

        // 非 PolarDB-X 或未携带类型的兼容路径，保留通用 MySQL 系序列选项。
        appendIncrement(builder, sequence);
        appendMinValue(builder, sequence);
        appendMaxValue(builder, sequence);
        appendStartWith(builder, sequence);
        appendCache(builder, sequence);
        if (sequence.isCycle()) {
            builder.append(" CYCLE");
        }
    }

    /**
     * 追加 START WITH。
     *
     * @param builder  SQL 构建器
     * @param sequence 序列对象
     */
    static void appendStartWith(StringBuilder builder, DBSequence sequence) {
        BigInteger start = startValue(sequence);
        if (start != null) {
            builder.append(" START WITH ").append(start);
        }
    }

    /**
     * 追加 INCREMENT BY。
     *
     * @param builder  SQL 构建器
     * @param sequence 序列对象
     */
    static void appendIncrement(StringBuilder builder, DBSequence sequence) {
        BigInteger increment = sequence.getIncrementBy();
        if (increment != null) {
            builder.append(" INCREMENT BY ").append(increment);
        }
    }

    /**
     * 追加 MINVALUE。
     *
     * @param builder  SQL 构建器
     * @param sequence 序列对象
     */
    static void appendMinValue(StringBuilder builder, DBSequence sequence) {
        BigInteger min = sequence.getMinVal();
        if (min != null) {
            builder.append(" MINVALUE ").append(min);
        }
    }

    /**
     * 追加 MAXVALUE。
     *
     * @param builder  SQL 构建器
     * @param sequence 序列对象
     */
    static void appendMaxValue(StringBuilder builder, DBSequence sequence) {
        BigInteger max = sequence.getMaxVal();
        if (max != null) {
            builder.append(" MAXVALUE ").append(max);
        }
    }

    /**
     * 追加 CACHE。
     *
     * @param builder  SQL 构建器
     * @param sequence 序列对象
     */
    static void appendCache(StringBuilder builder, DBSequence sequence) {
        BigInteger cache = sequence.getCacheSize();
        if (cache != null) {
            builder.append(" CACHE ").append(cache);
        }
    }

    /**
     * 获取建序列使用的起始值。
     * <p>
     * START_WITH 是目录中的定义值；普通表单提交时没有单独的 START_WITH 属性，
     * 此时使用当前值字段承载用户输入。
     *
     * @param sequence 序列对象
     * @return 起始值
     */
    static BigInteger startValue(DBSequence sequence) {
        if (sequence instanceof PolardbxSequence polarSequence && polarSequence.getStartWith() != null) {
            return polarSequence.getStartWith();
        }
        return sequence.getCurrentVal();
    }

    /**
     * 获取序列类型。
     *
     * @param sequence 序列对象
     * @return 类型；非 PolarDB-X 模型返回 {@code null}
     */
    static String sequenceType(DBSequence sequence) {
        if (sequence instanceof PolardbxSequence polarSequence) {
            return polarSequence.getSequenceType();
        }
        return null;
    }

    /**
     * 是否为携带明确类型的 PolarDB-X 序列。
     *
     * @param type 序列类型
     * @return 结果
     */
    static boolean isTypedPolarDbX(String type) {
        return PolardbxSequence.TYPE_GROUP.equalsIgnoreCase(type)
                || PolardbxSequence.TYPE_SIMPLE.equalsIgnoreCase(type)
                || PolardbxSequence.TYPE_NEW.equalsIgnoreCase(type)
                || PolardbxSequence.TYPE_TIME.equalsIgnoreCase(type);
    }

    /**
     * 是否为 SIMPLE/NEW 序列。
     *
     * @param type 序列类型
     * @return 结果
     */
    static boolean isSimpleType(String type) {
        return PolardbxSequence.TYPE_SIMPLE.equalsIgnoreCase(type)
                || PolardbxSequence.TYPE_NEW.equalsIgnoreCase(type);
    }
}
