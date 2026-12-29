package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.object.DBObjectUtil;

import java.math.BigInteger;

/**
 * 达梦序列对象。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdSequence extends DBObject
        implements DBSequence, ObjectCopier<FirebirdSequence>, ObjectComparator<FirebirdSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.FIREBIRD;
    }

    /**
     * 获取初始值（RDB$INITIAL_VALUE）
     *
     * @return 初始值
     */
    public BigInteger getInitialVal() {
        return this.getDataBigInteger("initialVal");
    }

    /**
     * 设置初始值
     *
     * @param initialVal 初始值
     */
    public void setInitialVal(BigInteger initialVal) {
        DBObjectUtil.setObject(this, "initialVal", initialVal);
    }

    /**
     * 构造序列对象
     */
    public FirebirdSequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public FirebirdSequence(String name) {
        this.setName(name);
    }

    @Override
    public BigInteger minCacheSize() {
        return BigInteger.TWO;
    }

    @Override
    public void copy(FirebirdSequence sequence) {
        this.copySequence(sequence);
        if (sequence != null) {
            this.setInitialVal(sequence.getInitialVal());
        }
    }

    @Override
    public boolean compare(FirebirdSequence sequence) {
        if (sequence == null) {
            return false;
        }
        if (!StringUtil.equals(this.getSchema(), sequence.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), sequence.getName());
    }
}
