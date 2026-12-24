package cn.oyzh.easyshell.greatsql.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * GreatSQL事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class GreatsqlEvent extends DBObject implements DBEvent, ObjectCopier<GreatsqlEvent>, ObjectComparator<GreatsqlEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.GREATSQL;
    }

    @Override
    public void copy(GreatsqlEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(GreatsqlEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
