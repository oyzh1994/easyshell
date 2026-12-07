package cn.oyzh.easyshell.dameng.sequence;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

import java.math.BigInteger;

/**
 * 达梦序列对象。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2024/09/11
 */
public class DamengSequence extends DBObject
        implements DBSequence, ObjectCopier<DamengSequence>, ObjectComparator<DamengSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DAMENG;
    }

    /**
     * 构造序列对象
     */
    public DamengSequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public DamengSequence(String name) {
        this.setName(name);
    }

    @Override
    public BigInteger minCacheSize() {
        return BigInteger.TWO;
    }

    @Override
    public void copy(DamengSequence sequence) {
        this.copySequence(sequence);
    }

    @Override
    public boolean compare(DamengSequence sequence) {
        if (sequence == null) {
            return false;
        }
        if (!StringUtil.equals(this.getSchema(), sequence.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), sequence.getName());
    }
}
