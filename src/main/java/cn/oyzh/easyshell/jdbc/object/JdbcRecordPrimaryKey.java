package cn.oyzh.easyshell.jdbc.object;

import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDefaultValueUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * 通用 JDBC 记录主键。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class JdbcRecordPrimaryKey extends DBRecordPrimaryKey<DBColumn> {

    /**
     * 初始化主键信息
     * <p>
     * 字段默认值若为数据库侧求值的表达式（如序列 {@code nextval('seq'::regclass)}、时间函数等），
     * 新增行中填入的表达式文本只是占位提示，并不是主键真实值。这里按“未指定主键”处理，
     * 让 INSERT 省略该列并由数据库生成，再由生成键/序列回读真实主键值；否则后续按主键
     * 刷新记录时会把表达式原文当成主键参数去匹配数值列，触发类型转换错误。</p>
     *
     * @param column 字段
     * @param record 记录
     */
    @Override
    public void init(DBColumn column, DBRecord record) {
        super.init(column, record);
        if (ShellRecordUtil.isUnresolvedDefaultExpression(column, this.data)) {
            this.data = null;
            this.originalData = null;
        }
    }

    @Override
    public boolean shouldReturnData() {
        if (this.data == null && this.getColumn() != null
                && ShellJdbcDefaultValueUtil.isNextval(this.getColumn().getDefaultValue())) {
            return true;
        }
        return super.shouldReturnData();
    }
}
