package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * PolarDB-X事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxEvent extends DBObject implements DBEvent, ObjectCopier<PolardbxEvent>, ObjectComparator<PolardbxEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.POLARDBX;
    }

    @Override
    public void copy(PolardbxEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(PolardbxEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
