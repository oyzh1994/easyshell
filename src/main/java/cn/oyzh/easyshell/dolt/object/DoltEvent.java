package cn.oyzh.easyshell.dolt.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Dolt事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DoltEvent extends DBObject implements DBEvent, ObjectCopier<DoltEvent>, ObjectComparator<DoltEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DOLT;
    }

    @Override
    public void copy(DoltEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(DoltEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
