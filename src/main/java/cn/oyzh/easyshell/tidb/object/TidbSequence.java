package cn.oyzh.easyshell.tidb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.sequence.DBSequence;

/**
 * TiDB 序列对象
 * <p>
 * TiDB 序列属于库级对象，不存在独立模式，公共属性与变更判断由 {@link DBSequence} 维护。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbSequence extends DBObject implements DBSequence, ObjectCopier<TidbSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.TIDB;
    }

    /**
     * 构造序列对象
     */
    public TidbSequence() {
    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public TidbSequence(String name) {
        this.setName(name);
    }

    @Override
    public void copy(TidbSequence sequence) {
        this.copySequence(sequence);
    }
}