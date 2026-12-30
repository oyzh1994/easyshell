package cn.oyzh.easyshell.hsqldb.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;

/**
 * Hsqldb 创建序列 SQL 生成器。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class HsqldbSequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {

    /**
     * 构造HsqldbSequenceCreateSqlGenerator实例
     */
    public HsqldbSequenceCreateSqlGenerator() {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        HsqldbSequence sequence = param.sequence();
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        HsqldbSequenceSqlGenerator.appendCreate(this.sqlBuilder, sequence);
    }
}
