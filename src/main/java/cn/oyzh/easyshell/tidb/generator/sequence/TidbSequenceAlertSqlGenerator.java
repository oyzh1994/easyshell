package cn.oyzh.easyshell.tidb.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tidb.object.TidbSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Objects;

/**
 * TiDB 修改序列 SQL 生成器
 * <p>
 * 仅输出发生变化的子句；未变化时不生成 SQL。TiDB 使用 RESTART WITH 调整下一次取值，
 * 不支持 ORDER 子句。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbSequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {

    public TidbSequenceAlertSqlGenerator() {
        super(DBDialect.TIDB);
    }

    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        TidbSequence sequence = (TidbSequence) param.getSequence();
        DBSequence original = param.originalSequence();
        StringBuilder body = new StringBuilder();
        if (original == null || !Objects.equals(original.getIncrementBy(), sequence.getIncrementBy())) {
            if (sequence.getIncrementBy() != null) {
                body.append(" INCREMENT BY ").append(sequence.getIncrementBy());
            }
        }
        if (original == null || !Objects.equals(original.getMinVal(), sequence.getMinVal())) {
            if (sequence.getMinVal() != null) {
                body.append(" MINVALUE ").append(sequence.getMinVal());
            }
        }
        if (original == null || !Objects.equals(original.getMaxVal(), sequence.getMaxVal())) {
            if (sequence.getMaxVal() != null) {
                body.append(" MAXVALUE ").append(sequence.getMaxVal());
            }
        }
        if (original == null || !Objects.equals(original.getCacheSize(), sequence.getCacheSize())) {
            if (sequence.getCacheSize() != null) {
                if (sequence.getCacheSize().signum() <= 0) {
                    body.append(" NOCACHE");
                } else {
                    body.append(" CACHE ").append(sequence.getCacheSize());
                }
            }
        }
        if (original == null || original.isCycle() != sequence.isCycle()) {
            body.append(sequence.isCycle() ? " CYCLE" : " NOCYCLE");
        }
        if (original != null && !Objects.equals(original.getCurrentVal(), sequence.getCurrentVal())
                && sequence.getCurrentVal() != null) {
            body.append(" RESTART WITH ").append(sequence.getCurrentVal());
        }
        if (StringUtil.isBlank(body.toString())) {
            StringUtil.clear(this.sqlBuilder);
            return;
        }
        this.sqlBuilder.append("ALTER SEQUENCE ")
                .append(DBUtil.wrap(sequence.getName(), this.getDialect()))
                .append(body);
    }
}