package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.sequence.DBSequence;

/**
 * ClickHouse 序列。
 * <p>
 * ClickHouse 2.0 仅支持 {@code CREATE SEQUENCE} / {@code DROP SEQUENCE}，
 * 不支持 {@code ALTER SEQUENCE} 的增量/范围/循环选项与重命名，相关修改由
 * 生成器以删除重建模拟。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseSequence extends DBObject implements DBSequence, ObjectCopier<ClickhouseSequence> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.CLICKHOUSE;
    }

    /**
     * 构造序列对象
     */
    public ClickhouseSequence() {
    }

    /**
     * 构造序列对象
     *
     * @param name 序列名称
     */
    public ClickhouseSequence(String name) {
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
    public void copy(ClickhouseSequence sequence) {
        this.copySequence(sequence);
    }
}