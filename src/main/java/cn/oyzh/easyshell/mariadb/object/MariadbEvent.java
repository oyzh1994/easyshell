package cn.oyzh.easyshell.mariadb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * MariaDB事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbEvent extends DBObject implements DBEvent, ObjectCopier<MariadbEvent>, ObjectComparator<MariadbEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.MARIADB;
    }

    @Override
    public void copy(MariadbEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(MariadbEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
