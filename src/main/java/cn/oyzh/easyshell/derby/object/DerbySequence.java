package cn.oyzh.easyshell.derby.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Derby 序列。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class DerbySequence extends DBObject implements DBSequence, ObjectCopier<DerbySequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DERBY;
    }

    /**
     * 构造序列对象
     */
    public DerbySequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public DerbySequence(String name) {
        this.setName(name);
    }

    @Override
    public void copy(DerbySequence sequence) {
        this.copySequence(sequence);
    }
}
