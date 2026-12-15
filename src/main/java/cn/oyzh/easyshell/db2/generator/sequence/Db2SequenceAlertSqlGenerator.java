package cn.oyzh.easyshell.db2.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;
import java.util.Objects;

/**
 * Db2修改序列SQL生成器
 *
 * @author oyzh
 * @since 2026-10-21
 */
public class Db2SequenceAlertSqlGenerator extends DBSqlGenerator {
    public Db2SequenceAlertSqlGenerator( ) {
        super(DBDialect.DB2);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改序列参数
     */
    private void _generate(DBSequenceAlertParam<?> param) {
        Db2Sequence sequence = param.sequence();
        Db2Sequence originalSequence = param.originalSequence();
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
            // DB2 LUW 缓存为 0 时使用 NO CACHE
            if (sequence.getCacheSize() == null
                    || sequence.getCacheSize().compareTo(java.math.BigInteger.ZERO) <= 0) {
                this.sqlBuilder.append(" NO CACHE");
            } else {
                this.sqlBuilder.append(" CACHE ").append(sequence.getCacheSize());
            }
        }
        if (originalSequence == null || sequence.isOrder() != originalSequence.isOrder()) {
            if (sequence.isOrder()) {
                this.sqlBuilder.append(" ORDER ");
            } else {
                // DB2 的写法是 NO ORDER（Oracle 为 NOORDER）
                this.sqlBuilder.append(" NO ORDER ");
            }
        }
        if (originalSequence == null || sequence.isCycle() != originalSequence.isCycle()) {
            if (sequence.isCycle()) {
                this.sqlBuilder.append(" CYCLE ");
            } else {
                // DB2 的写法是 NO CYCLE（Oracle 为 NOCYCLE）
                this.sqlBuilder.append(" NO CYCLE ");
            }
        }
        if (changed(sequence.getCurrentVal(),
                originalSequence == null ? null : originalSequence.getCurrentVal())) {
            if (param.isRestartSupported()) {
                // DB2 LUW 使用 ALTER SEQUENCE ... RESTART WITH n
                this.sqlBuilder.append(" RESTART WITH ").append(sequence.getCurrentVal());
            } else {
                this.addCurrentValueFallback(param);
            }
        }
        if (len == this.sqlBuilder.length()) {
            StringUtil.clear(this.sqlBuilder);
        }
    }

    /**
     * DB2 LUW 的 ALTER SEQUENCE 支持 RESTART WITH，无需 Oracle 那种通过临时增量移动下一值的方案。
     * 这里保留方法签名，直接生成 RESTART WITH 语句。
     *
     * @param param 参数
     */
    private void addCurrentValueFallback(DBSequenceAlertParam<?> param) {
        Db2Sequence sequence = param.sequence();
        String sequenceName = DBUtil.wrap(
                sequence.getSchema(), sequence.getName(), this.getDialect());
        this.sqlList.add("ALTER SEQUENCE " + sequenceName
                + " RESTART WITH " + sequence.getCurrentVal() + ";");

        // 原Oracle实现：DB2 11g 之前没有 RESTART 语法，通过临时增量推进下一值
        //        String sequenceLiteral = sequenceName.replace("'", "''");
        //        this.sqlList.add("DECLARE\n"
        //                + "    V_CURRENT NUMBER;\n"
        //                + "BEGIN\n"
        //                + "    SELECT " + sequenceName + ".NEXTVAL INTO V_CURRENT FROM DUAL;\n"
        //                + ...
        //                + "END;");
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
        return new Db2SequenceAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改序列参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBSequenceAlertParam<?> param) {
        return new Db2SequenceAlertSqlGenerator().generateSingle(param);
    }

}
