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
