package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.sequence.DBSequence;

import java.math.BigInteger;

/**
 * PolarDB-X 序列。
 * <p>
 * 公共属性、原始快照与变更判断由 {@link DBSequence} 统一维护；本类额外保存
 * PolarDB-X 的序列类型和目录中的起始值。PolarDB-X 不同序列类型支持的参数差异较大，
 * 不能把 GROUP 序列的 N/A 列当成普通序列默认值。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class PolardbxSequence extends DBObject implements DBSequence {

    /**
     * GROUP 序列（PolarDB-X 默认类型）。
     */
    public static final String TYPE_GROUP = "GROUP";

    /**
     * 简单序列；部分版本 SHOW SEQUENCES 中展示为 NEW。
     */
    public static final String TYPE_SIMPLE = "SIMPLE";

    /**
     * 新版简单序列类型名。
     */
    public static final String TYPE_NEW = "NEW";

    /**
     * 时间序列。
     */
    public static final String TYPE_TIME = "TIME";

    @Override
    public DBDialect getDialect() {
        return DBDialect.POLARDBX;
    }

    /**
     * 获取 PolarDB-X 序列类型。
     *
     * @return 序列类型
     */
    public String getSequenceType() {
        return this.getDataString("sequenceType");
    }

    /**
     * 设置 PolarDB-X 序列类型。
     *
     * @param sequenceType 序列类型
     */
    public void setSequenceType(String sequenceType) {
        this.putData("sequenceType", sequenceType);
    }

    /**
     * 获取目录中的起始值。
     * <p>
     * {@link #getCurrentVal()} 对应 SHOW SEQUENCES 的 VALUE（最近分配值），
     * 本字段对应 START_WITH，用于重建定义和克隆。
     *
     * @return 起始值
     */
    public BigInteger getStartWith() {
        return this.getDataBigInteger("startWith");
    }

    /**
     * 设置目录中的起始值。
     *
     * @param startWith 起始值
     */
    public void setStartWith(BigInteger startWith) {
        this.putData("startWith", startWith);
    }

    @Override
    public void copySequence(DBSequence sequence) {
        DBSequence.super.copySequence(sequence);
        if (sequence instanceof PolardbxSequence source) {
            this.setSequenceType(source.getSequenceType());
            this.setStartWith(source.getStartWith());
        }
    }
}
