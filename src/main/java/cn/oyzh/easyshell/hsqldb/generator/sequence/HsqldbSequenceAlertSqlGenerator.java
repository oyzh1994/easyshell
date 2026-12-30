package cn.oyzh.easyshell.hsqldb.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;

/**
 * Hsqldb 修改序列 SQL 生成器。
 * <p>HSQLDB 一条 ALTER SEQUENCE 可同时设置 RESTART/INCREMENT/MINVALUE/MAXVALUE/CYCLE，
 * 改名时先 RENAME TO，再按需追加属性调整。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbSequenceAlertSqlGenerator extends DBSequenceAlertSqlGenerator {

    /**
     * 构造HsqldbSequenceAlertSqlGenerator实例
     */
    public HsqldbSequenceAlertSqlGenerator() {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBSequenceAlertParam<?> param) {
        if (param == null || param.getSequence() == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        HsqldbSequence sequence = param.sequence();
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        HsqldbSequence original = param.getOriginalSequence() == null
                ? null : (HsqldbSequence) param.getOriginalSequence();
        String originalName = original == null ? sequence.getName() : original.getName();
        this.sqlList.addAll(HsqldbSequenceSqlGenerator.alter(originalName, original, sequence));
    }
}
