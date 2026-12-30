package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Hsqldb 序列。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbSequence extends DBObject implements DBSequence, ObjectCopier<HsqldbSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.HSQLDB;
    }

    /**
     * 构造序列对象
     */
    public HsqldbSequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public HsqldbSequence(String name) {
        this.setName(name);
    }

    @Override
    public void copy(HsqldbSequence sequence) {
        this.copySequence(sequence);
    }
}
