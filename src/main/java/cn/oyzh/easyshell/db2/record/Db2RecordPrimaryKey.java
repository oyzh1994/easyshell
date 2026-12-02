package cn.oyzh.easyshell.db2.record;

import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * Db2记录主键
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2RecordPrimaryKey extends DBRecordPrimaryKey<Db2Column> {

    @Override
    public void init(Db2Column column, DBRecord record) {
        super.init(column, record);
        if (this.data != null
                && column.isDefaultValueSequence()
                && this.data.toString().strip().equalsIgnoreCase(column.getDefaultValueString())) {
            this.data = null;
        }
    }
}
