package cn.oyzh.easyshell.h2.generator.sequence;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;

/**
 * H2 创建序列 SQL 生成器。
 *
 * @since 2026-11-29
 */
public class H2SequenceCreateSqlGenerator extends DBSequenceCreateSqlGenerator {

    /**
     * 构造H2SequenceCreateSqlGenerator实例
     */
    public H2SequenceCreateSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建序列参数
     */
    @Override
    protected void generateInner(DBSequenceCreateParam<?> param) {
        H2Sequence sequence = param.sequence();
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        H2SequenceSqlGenerator.appendCreate(this.sqlBuilder, sequence);
    }
}
