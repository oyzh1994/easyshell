package cn.oyzh.easyshell.opengauss.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.util.DBUtil;

import java.math.BigInteger;
import java.util.Objects;

/**
 * OpenGauss修改序列SQL生成器
 *
 * <p>openGauss 5.x 的 ALTER SEQUENCE 仅支持修改 MAXVALUE 和 CACHE，且 MAXVALUE 不允许在事务块中执行；
 * 步长、最小值、循环选项只能删除重建后通过 setval 恢复当前值，当前值本身也只能通过 setval 修改。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussSequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {
    public OpenGaussSequenceAlertSqlGenerator() {
        super(DBDialect.OPENGAUSS);
    }

    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        OpenGaussSequence sequence = (OpenGaussSequence) param.getSequence();
        String fullName = DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect());
        DBSequence original = param.originalSequence();
        // 无原始序列时无法做差异比较，保持旧的完整 ALTER 预览
        if (original == null) {
            this.generateLegacy(sequence, fullName);
            return;
        }
        // 步长/最小值/循环无法通过 ALTER SEQUENCE 修改，只能重建
        if (requiresRebuild(param)) {
            this.generateRebuild(sequence, fullName, param);
            return;
        }
        // setval 放在 ALTER 之前：同时调低 MAXVALUE 和当前值时，先改当前值才能通过
        // MAXVALUE 必须大于 last_value 的校验
        if (isCurrentValueChanged(sequence, original)) {
            this.sqlList.add(setvalSql(fullName, sequence.getCurrentVal(), false));
        }
        StringBuilder alter = new StringBuilder("ALTER SEQUENCE ").append(fullName);
        int len = alter.length();
        if (isMaxValueChanged(sequence, original)) {
            if (sequence.getMaxVal().signum() != 0) {
                alter.append(" MAXVALUE ").append(sequence.getMaxVal());
            } else {
                alter.append(" NO MAXVALUE");
            }
        }
        if (isCacheSizeChanged(sequence, original)) {
            alter.append(" CACHE ").append(sequence.getCacheSize());
        }
        if (alter.length() > len) {
            this.sqlList.add(alter.toString());
        }
    }

    /**
     * 判断本次修改是否需要重建序列
     *
     * @param param 修改序列参数
     * @return 是否需要重建
     */
    public static boolean requiresRebuild(DBSequenceAlertParam<?> param) {
        DBSequence original = param.originalSequence();
        if (original == null) {
            return false;
        }
        OpenGaussSequence sequence = (OpenGaussSequence) param.getSequence();
        return isMinValueChanged(sequence, original)
                || isIncrementChanged(sequence, original)
                || isCycleChanged(sequence, original);
    }

    /**
     * 生成 setval 语句
     *
     * @param fullName 序列全限定名
     * @param value    目标值
     * @param isCalled 是否已消费该值（false 表示该值由下一次 nextval 返回）
     * @return setval 语句
     */
    public static String setvalSql(String fullName, BigInteger value, boolean isCalled) {
        String literal = String.valueOf(DBUtil.wrapData(fullName, DBDialect.OPENGAUSS));
        return "SELECT setval(" + literal + "::regclass, " + value + ", " + isCalled + ");";
    }

    /**
     * 生成重建序列预览
     *
     * @param sequence 目标序列
     * @param fullName 序列全限定名
     * @param param    修改参数
     */
    private void generateRebuild(OpenGaussSequence sequence, String fullName, DBSequenceAlertParam<?> param) {
        this.sqlList.add("-- openGauss does not support changing increment/min/max/cycle via ALTER SEQUENCE; saving will rebuild the sequence and restore dependencies and current value");
        this.sqlList.add("DROP SEQUENCE " + fullName + ";");
        DBSequenceCreateParam<OpenGaussSequence> createParam = new DBSequenceCreateParam<>(param.getDbName(), param.getSchema());
        createParam.setSequence(sequence);
        this.sqlList.add(DBSequenceCreateSqlGenerator.generateSqlSingle(createParam, OpenGaussSequenceCreateSqlGenerator.class) + ";");
        if (sequence.getCurrentVal() != null) {
            this.sqlList.add(setvalSql(fullName, sequence.getCurrentVal(), false));
        }
    }

    /**
     * 生成旧版完整 ALTER 语句（仅用于缺少原始序列的预览）
     *
     * @param sequence 序列
     * @param fullName 序列全限定名
     */
    private void generateLegacy(OpenGaussSequence sequence, String fullName) {
        StringBuilder sql = new StringBuilder("ALTER SEQUENCE ").append(fullName);
        int len = sql.length();
        if (sequence.getIncrementBy() != null) {
            sql.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        if (sequence.getMinVal() != null) {
            if (sequence.getMinVal().signum() != 0) {
                sql.append(" MINVALUE ").append(sequence.getMinVal());
            } else {
                sql.append(" NO MINVALUE");
            }
        }
        if (sequence.getMaxVal() != null) {
            if (sequence.getMaxVal().signum() != 0) {
                sql.append(" MAXVALUE ").append(sequence.getMaxVal());
            } else {
                sql.append(" NO MAXVALUE");
            }
        }
        if (sequence.getCurrentVal() != null) {
            sql.append(" RESTART WITH ").append(sequence.getCurrentVal());
        }
        if (sequence.getCacheSize() != null) {
            sql.append(" CACHE ").append(sequence.getCacheSize());
        }
        if (sequence.isCycle()) {
            sql.append(" CYCLE");
        } else {
            sql.append(" NO CYCLE");
        }
        if (sql.length() > len) {
            this.sqlBuilder.append(sql);
        }
    }

    private static boolean isMinValueChanged(DBSequence sequence, DBSequence original) {
        return sequence.getMinVal() != null && !Objects.equals(sequence.getMinVal(), original.getMinVal());
    }

    private static boolean isMaxValueChanged(DBSequence sequence, DBSequence original) {
        return sequence.getMaxVal() != null && !Objects.equals(sequence.getMaxVal(), original.getMaxVal());
    }

    private static boolean isIncrementChanged(DBSequence sequence, DBSequence original) {
        return sequence.getIncrementBy() != null && !Objects.equals(sequence.getIncrementBy(), original.getIncrementBy());
    }

    private static boolean isCacheSizeChanged(DBSequence sequence, DBSequence original) {
        return sequence.getCacheSize() != null && !Objects.equals(sequence.getCacheSize(), original.getCacheSize());
    }

    private static boolean isCurrentValueChanged(DBSequence sequence, DBSequence original) {
        return sequence.getCurrentVal() != null && !Objects.equals(sequence.getCurrentVal(), original.getCurrentVal());
    }

    private static boolean isCycleChanged(DBSequence sequence, DBSequence original) {
        return sequence.isCycle() != original.isCycle();
    }
}