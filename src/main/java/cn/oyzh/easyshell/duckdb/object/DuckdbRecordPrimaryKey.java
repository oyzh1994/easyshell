package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * DuckDB 记录主键。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class DuckdbRecordPrimaryKey extends DBRecordPrimaryKey<DBColumn> {

    /**
     * 初始化主键信息
     * <p>
     * DuckDB 的自增列通过伴随序列 + {@code DEFAULT nextval('seq')} 建模，新增行填入单元格的
     * {@code nextval('seq')} 只是默认值表达式占位文本，并非真实主键值；INSERT 时该列会被省略交给
     * 数据库求值，若这里仍把表达式原文当成主键，插入后回查记录会把字符串绑到数值列上，
     * 触发 {@code Could not convert string 'nextval(...)' to INT64}。因此按“未指定主键”处理，
     * 由 INSERT ... RETURNING 回读真实主键值后再回查。</p>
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
        if (this.data == null && this.getColumn() != null) {
            String defaultValue = this.getColumn().getDefaultValue() == null ? null
                    : this.getColumn().getDefaultValue().toString();
            if (defaultValue != null && defaultValue.toLowerCase(java.util.Locale.ROOT).contains("nextval(")) {
                return true;
            }
        }
        return super.shouldReturnData();
    }
}
