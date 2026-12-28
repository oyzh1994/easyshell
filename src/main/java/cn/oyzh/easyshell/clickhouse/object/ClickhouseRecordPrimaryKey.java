package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * ClickHouse 记录主键。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseRecordPrimaryKey extends DBRecordPrimaryKey<DBColumn> {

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
        return super.shouldReturnData();
    }
}
