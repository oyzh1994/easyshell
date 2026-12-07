package cn.oyzh.easyshell.postgresql.sequence;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.object.DBObject;

import java.math.BigInteger;

/**
 * PostgreSQL 序列对象。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护，
 * 本类仅保留方言差异。</p>
 *
 * @author oyzh
 * @since 2024/09/11
 */
public class PostgresqlSequence extends DBObject
        implements DBSequence, ObjectCopier<PostgresqlSequence>, ObjectComparator<PostgresqlSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.POSTGRESQL;
    }

    /**
     * 构造序列对象
     */
    public PostgresqlSequence() {

    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public PostgresqlSequence(String name) {
        this.setName(name);
    }

    @Override
    public BigInteger minCacheSize() {
        return BigInteger.ONE;
    }

    @Override
    public void copy(PostgresqlSequence sequence) {
        this.copySequence(sequence);
    }

    @Override
    public boolean compare(PostgresqlSequence sequence) {
        if (sequence == null) {
            return false;
        }
        if (!StringUtil.equals(this.getSchema(), sequence.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), sequence.getName());
    }
}
