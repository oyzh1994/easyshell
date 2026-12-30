package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.sequence.DBSequence;

/**
 * TDengine 序列模型（TDengine 不支持序列对象，保留模型以兼容公共模型工厂）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineSequence extends DBObject implements DBSequence, ObjectCopier<TdengineSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.TDENGINE;
    }

    /**
     * 构造序列对象
     */
    public TdengineSequence() {
    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public TdengineSequence(String name) {
        this.setName(name);
    }

    /**
     * 获取注释
     */
    public String getComment() {
        return this.getDataString("comment");
    }

    /**
     * 设置注释
     */
    public void setComment(String comment) {
        this.putData("comment", comment);
    }

    @Override
    public void copy(TdengineSequence sequence) {
        this.copySequence(sequence);
    }
}