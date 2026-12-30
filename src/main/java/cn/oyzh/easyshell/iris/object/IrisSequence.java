package cn.oyzh.easyshell.iris.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

import java.math.BigInteger;

/**
 * Iris 序列对象。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisSequence extends DBObject
        implements DBSequence, ObjectCopier<IrisSequence>, ObjectComparator<IrisSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.IRIS;
    }

    /**
     * 构造序列对象
     */
    public IrisSequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public IrisSequence(String name) {
        this.setName(name);
    }

    @Override
    public BigInteger minCacheSize() {
        return BigInteger.ONE;
    }

    @Override
    public void copy(IrisSequence sequence) {
        this.copySequence(sequence);
    }

    @Override
    public boolean compare(IrisSequence sequence) {
        if (sequence == null) {
            return false;
        }
        if (!StringUtil.equals(this.getSchema(), sequence.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), sequence.getName());
    }
}
