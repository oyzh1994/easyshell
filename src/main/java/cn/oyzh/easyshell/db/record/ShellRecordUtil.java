package cn.oyzh.easyshell.db.record;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 统一记录页公共工具。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellRecordUtil {

    /**
     * 构造ShellRecordUtil实例
     */
    private ShellRecordUtil() {
    }

    /**
     * 将回查记录的值复制回当前记录。
     *
     * @param target 目标记录
     * @param source 回查记录
     */
    public static void copyValues(DBRecord target, DBRecord source) {
        if (target == null || source == null) {
            return;
        }
        for (String column : source.columns()) {
            Object value = source.getValue(column);
            if (value != null) {
                target.putValue(column, value);
            }
        }
    }

    /**
     * 判断字段集合是否具备可用的主键或序列默认值。
     *
     * @param columns 字段集合
     * @return 具备返回 true
     */
    public static boolean hasPrimaryKey(List<? extends DBColumn> columns) {
        if (columns == null) {
            return false;
        }
        for (DBColumn column : columns) {
            if (column.isPrimaryKey() || column.isAutoIncrement() || column.isDefaultValueSequence()) {
                return true;
            }
        }
        return false;
    }
}
