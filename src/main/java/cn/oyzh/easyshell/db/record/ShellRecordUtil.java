package cn.oyzh.easyshell.db.record;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.util.DBUtil;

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

    /**
     * 归一化新建行填入的字段默认值。
     *
     * <p>达梦/Oracle 等方言的数据字典（DATA_DEFAULT）会把字符型默认值回读成带引号的 SQL 字面量，
     * 例如用户在设计页填的 {@code aaa} 会回读成 {@code 'aaa'}。设计页回显保留原文无妨（DDL 生成时
     * wrapData 能兼容首尾引号），但新建数据行填入单元格后，INSERT 用绑定参数会把带引号的字符串
     * 原样写进库，导致真实值变成含引号的 {@code 'aaa'}。因此仅在“新增行填默认值”这一处按方言
     * 去掉成对首尾引号，还原为实际数据值；数字、函数、普通字符串不受影响。</p>
     *
     * @param defaultValue 字段默认值（可能来自数据字典的 SQL 字面量文本）
     * @param dialect      方言
     * @return 归一化后的默认值
     */
    public static Object normalizeNewRecordDefault(Object defaultValue, DBDialect dialect) {
        return DBUtil.unwrapData(defaultValue, dialect);
    }

    /**
     * 判断记录页是否需要显示“缺少主键”警告。
     *
     * <p>该警告针对的是“更新及删除时按全字段条件定位记录”的风险，只有可编辑目标才需要主键。
     * 只读目标（如 SQLite 视图、其它数据库的只读视图）不能更新/删除记录，即使列上没有主键标记也不应告警，
     * 否则会把“底层表有主键但视图元数据不暴露主键”的情况误报成异常。</p>
     *
     * @param editable 目标是否可编辑
     * @param columns  字段集合
     * @return 需要显示警告返回 true
     */
    public static boolean shouldWarnMissingPrimaryKey(boolean editable, List<? extends DBColumn> columns) {
        return editable && !hasPrimaryKey(columns);
    }
}
