package cn.oyzh.easyshell.sqlserver.sequence;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

import java.math.BigInteger;

/**
 * SqlServer 序列对象。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2024/09/11
 */
public class SqlServerSequence extends DBObject
        implements DBSequence, ObjectCopier<SqlServerSequence>, ObjectComparator<SqlServerSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLSERVER;
    }

    /**
     * 构造序列对象
     */
    public SqlServerSequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public SqlServerSequence(String name) {
        this.setName(name);
    }

    @Override
    public BigInteger minCacheSize() {
        return BigInteger.ONE;
    }

    @Override
    public void copy(SqlServerSequence sequence) {
        this.copySequence(sequence);
    }

    @Override
    public boolean compare(SqlServerSequence sequence) {
        if (sequence == null) {
            return false;
        }
        if (!StringUtil.equals(this.getSchema(), sequence.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), sequence.getName());
    }
}
