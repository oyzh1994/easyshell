package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * OceanBase事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseEvent extends DBObject implements DBEvent, ObjectCopier<OceanbaseEvent>, ObjectComparator<OceanbaseEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.OCEANBASE;
    }

    @Override
    public void copy(OceanbaseEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(OceanbaseEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
