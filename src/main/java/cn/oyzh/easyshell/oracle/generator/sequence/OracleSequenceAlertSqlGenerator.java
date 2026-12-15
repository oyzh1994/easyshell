package cn.oyzh.easyshell.oracle.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;
import java.util.Objects;

/**
 * Oracle修改序列SQL生成器
 *
 * @author oyzh
 * @since 2026-10-21
 */
public class OracleSequenceAlertSqlGenerator extends DBSqlGenerator {
    public OracleSequenceAlertSqlGenerator( ) {
        super(DBDialect.ORACLE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改序列参数
     */
    private void _generate(DBSequenceAlertParam<?> param) {
        OracleSequence sequence = param.sequence();
        OracleSequence originalSequence = param.originalSequence();
        this.sqlBuilder.append("ALTER SEQUENCE ");
        this.sqlBuilder.append(DBUtil.wrap(sequence.getSchema(), sequence.getName(), this.getDialect()));
        int len = this.sqlBuilder.length();
        // 参数
        if (changed(sequence.getIncrementBy(), originalSequence == null ? null : originalSequence.getIncrementBy())) {
            this.sqlBuilder.append(" INCREMENT BY ").append(sequence.getIncrementBy());
        }
        if (changed(sequence.getMaxVal(), originalSequence == null ? null : originalSequence.getMaxVal())) {
            this.sqlBuilder.append(" MAXVALUE ").append(sequence.getMaxVal());
        }
        if (changed(sequence.getMinVal(), originalSequence == null ? null : originalSequence.getMinVal())) {
            this.sqlBuilder.append(" MINVALUE ").append(sequence.getMinVal());
        }
        if (changed(sequence.getCacheSize(), originalSequence == null ? null : originalSequence.getCacheSize())) {
            this.sqlBuilder.append(" CACHE ").append(sequence.getCacheSize());
        }
        if (originalSequence == null || sequence.isOrder() != originalSequence.isOrder()) {
            if (sequence.isOrder()) {
                this.sqlBuilder.append(" ORDER ");
            } else {
                this.sqlBuilder.append(" NOORDER ");
            }
        }
        if (originalSequence == null || sequence.isCycle() != originalSequence.isCycle()) {
            if (sequence.isCycle()) {
                this.sqlBuilder.append(" CYCLE ");
            } else {
                this.sqlBuilder.append(" NOCYCLE ");
            }
        }
        if (changed(sequence.getCurrentVal(),
                originalSequence == null ? null : originalSequence.getCurrentVal())) {
            if (param.isRestartSupported()) {
                this.sqlBuilder.append(" RESTART START WITH ").append(sequence.getCurrentVal());
            } else {
                this.addCurrentValueFallback(param);
            }
        }
        if (len == this.sqlBuilder.length()) {
            StringUtil.clear(this.sqlBuilder);
        }
    }

    /**
     * Oracle 11g没有RESTART语法，通过临时增量将下一值移动到目标位置。
     *
     * @param param 参数
     */
    private void addCurrentValueFallback(DBSequenceAlertParam<?> param) {
        OracleSequence sequence = param.sequence();
        OracleSequence originalSequence = param.originalSequence();
        String sequenceName = DBUtil.wrap(
                sequence.getSchema(), sequence.getName(), this.getDialect());
        String sequenceLiteral = sequenceName.replace("'", "''");
        Object increment = sequence.getIncrementBy() != null
                ? sequence.getIncrementBy()
                : originalSequence == null ? null : originalSequence.getIncrementBy();
        if (increment == null) {
            increment = 1;
        }
        this.sqlList.add("DECLARE\n"
                + "    V_CURRENT NUMBER;\n"
                + "    V_TARGET NUMBER := " + sequence.getCurrentVal() + ";\n"
                + "    V_INCREMENT NUMBER := " + increment + ";\n"
                + "BEGIN\n"
                + "    SELECT " + sequenceName + ".NEXTVAL INTO V_CURRENT FROM DUAL;\n"
                + "    EXECUTE IMMEDIATE 'ALTER SEQUENCE " + sequenceLiteral
                + " INCREMENT BY ' || TO_CHAR(V_TARGET - V_CURRENT - V_INCREMENT);\n"
                + "    SELECT " + sequenceName + ".NEXTVAL INTO V_CURRENT FROM DUAL;\n"
                + "    EXECUTE IMMEDIATE 'ALTER SEQUENCE " + sequenceLiteral
                + " INCREMENT BY ' || TO_CHAR(V_INCREMENT);\n"
                + "END;");
    }

    /**
     * 判断是否changed
     *
     * @param value 值
     * @param originalValue 原始值值
     * @return 是否满足条件
     */
    private static boolean changed(Object value, Object originalValue) {
        return value != null && (originalValue == null || !Objects.equals(value, originalValue));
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
        return new OracleSequenceAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改序列参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBSequenceAlertParam<?> param) {
        return new OracleSequenceAlertSqlGenerator().generateSingle(param);
    }

}
