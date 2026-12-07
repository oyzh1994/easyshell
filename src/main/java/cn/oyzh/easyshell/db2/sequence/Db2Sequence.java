package cn.oyzh.easyshell.db2.sequence;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2 序列对象。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2024/09/11
 */
public class Db2Sequence extends DBObject
        implements DBSequence, ObjectCopier<Db2Sequence>, ObjectComparator<Db2Sequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DB2;
    }

    /**
     * 构造序列对象
     */
    public Db2Sequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public Db2Sequence(String name) {
        this.setName(name);
    }

    @Override
    public void copy(Db2Sequence sequence) {
        this.copySequence(sequence);
    }

    @Override
    public boolean compare(Db2Sequence sequence) {
        if (sequence == null) {
            return false;
        }
        if (!StringUtil.equals(this.getSchema(), sequence.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), sequence.getName());
    }
}
