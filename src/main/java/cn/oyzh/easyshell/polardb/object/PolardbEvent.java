package cn.oyzh.easyshell.polardb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * PolarDB事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbEvent extends DBObject implements DBEvent, ObjectCopier<PolardbEvent>, ObjectComparator<PolardbEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.POLARDB;
    }

    @Override
    public void copy(PolardbEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(PolardbEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
