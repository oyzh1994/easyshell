package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.sequence.DBSequence;

/**
 * CrateDB 序列（占位模型）。
 * <p>
 * CrateDB 不提供序列对象，序列树与设计页签不启用，本类只用于满足公共模型工厂的类型约束。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBSequence extends DBObject implements DBSequence, ObjectCopier<CrateDBSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.CRATEDB;
    }

    /**
     * 构造序列对象
     */
    public CrateDBSequence() {
    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public CrateDBSequence(String name) {
        this.setName(name);
    }

    /**
     * 获取注释
     *
     * @return 注释
     */
    public String getComment() {
        return this.getDataString("comment");
    }

    /**
     * 设置注释
     *
     * @param comment 注释
     */
    public void setComment(String comment) {
        this.putData("comment", comment);
    }

    @Override
    public void copy(CrateDBSequence sequence) {
        this.copySequence(sequence);
    }
}
