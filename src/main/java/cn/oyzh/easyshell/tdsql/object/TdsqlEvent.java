package cn.oyzh.easyshell.tdsql.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * TDSQL事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TdsqlEvent extends DBObject implements DBEvent, ObjectCopier<TdsqlEvent>, ObjectComparator<TdsqlEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.TDSQL;
    }

    @Override
    public void copy(TdsqlEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(TdsqlEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
