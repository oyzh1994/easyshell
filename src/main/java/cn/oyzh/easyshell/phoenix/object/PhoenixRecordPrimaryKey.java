package cn.oyzh.easyshell.phoenix.object;

import java.util.Locale;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * Phoenix 记录主键。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class PhoenixRecordPrimaryKey extends DBRecordPrimaryKey<DBColumn> {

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
            if (defaultValue != null && defaultValue.toLowerCase(Locale.ROOT).contains("nextval(")) {
                return true;
            }
        }
        return super.shouldReturnData();
    }
}
