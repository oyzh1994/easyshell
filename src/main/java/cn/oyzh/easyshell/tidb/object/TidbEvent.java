package cn.oyzh.easyshell.tidb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * TiDB事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TidbEvent extends DBObject implements DBEvent, ObjectCopier<TidbEvent>, ObjectComparator<TidbEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.TIDB;
    }

    @Override
    public void copy(TidbEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(TidbEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
