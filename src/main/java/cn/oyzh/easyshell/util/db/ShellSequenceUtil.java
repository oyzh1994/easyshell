package cn.oyzh.easyshell.util.db;

import cn.oyzh.fx.db.sequence.DBSequence;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 序列值工具类
 *
 * @author oyzh
 * @since 2026-11-18
 */
public final class ShellSequenceUtil {

    /**
     * 构造ShellSequenceUtil实例
     */
    private ShellSequenceUtil() {
    }

    /**
     * 获取任意精度整数序列值
     *
     * @param resultSet 结果集
     * @param column    字段名称
     * @return 序列值
     * @throws SQLException 查询异常
     */
    public static BigInteger getBigInteger(ResultSet resultSet, String column) throws SQLException {
        BigDecimal value = resultSet.getBigDecimal(column);
        return value == null ? null : value.toBigInteger();
    }

    /**
     * 校验序列的通用非法参数。
     * <p>
     * 某些数据库（如 DB2）会接受 INCREMENT BY 0 并把序列写成不再递增的对象，
     * 因此需要在使用方言生成器之前统一拒绝，不能静默落库。
     *
     * @param sequence 序列对象
     */
    public static void validateSequence(DBSequence sequence) {
        if (sequence == null) {
            throw new IllegalArgumentException("Sequence is required");
        }
        if (sequence.getIncrementBy() != null && sequence.getIncrementBy().signum() == 0) {
            throw new IllegalArgumentException("Sequence increment cannot be zero");
        }
        if (sequence.getMinVal() != null && sequence.getMaxVal() != null
                && sequence.getMinVal().compareTo(sequence.getMaxVal()) > 0) {
            throw new IllegalArgumentException(
                    "Sequence minimum value cannot be greater than maximum value");
        }
    }
}
