package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * Oracle记录主键
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleRecordPrimaryKey extends DBRecordPrimaryKey<OracleColumn> {

    @Override
    public void init(OracleColumn column, DBRecord record) {
        super.init(column, record);
        if (this.data != null
                && column.isDefaultValueSequence()
                && this.data.toString().strip().equalsIgnoreCase(column.getDefaultValueString())) {
            this.data = null;
        }
    }
}
