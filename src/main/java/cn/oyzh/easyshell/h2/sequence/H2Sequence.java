package cn.oyzh.easyshell.h2.sequence;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

/**
 * H2 序列。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class H2Sequence extends DBObject implements DBSequence, ObjectCopier<H2Sequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.H2;
    }

    /**
     * 构造序列对象
     */
    public H2Sequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public H2Sequence(String name) {
        this.setName(name);
    }

    @Override
    public void copy(H2Sequence sequence) {
        this.copySequence(sequence);
    }
}
