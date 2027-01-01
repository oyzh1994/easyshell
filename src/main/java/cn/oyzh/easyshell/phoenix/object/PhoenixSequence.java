package cn.oyzh.easyshell.phoenix.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.sequence.DBSequence;

/**
 * Phoenix 序列。
 * <p>
 * 序列存放在 {@code SYSTEM."SEQUENCE"} 系统表中，支持 START WITH、INCREMENT BY、
 * MINVALUE、MAXVALUE、CYCLE 与 CACHE 选项；Phoenix 不支持 ALTER SEQUENCE，
 * 修改序列由客户端通过删除后重建完成。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixSequence extends DBObject implements DBSequence, ObjectCopier<PhoenixSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.PHOENIX;
    }

    /**
     * 构造序列对象
     */
    public PhoenixSequence() {
    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public PhoenixSequence(String name) {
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
    public void copy(PhoenixSequence sequence) {
        this.copySequence(sequence);
        if (sequence != null) {
            this.setComment(sequence.getComment());
        }
    }
}
