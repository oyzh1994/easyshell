package cn.oyzh.easyshell.mysql.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBObject;

/**
 * MySQL事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlEvent extends DBObject implements DBEvent, ObjectCopier<MysqlEvent>, ObjectComparator<MysqlEvent> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.MYSQL;
    }

    @Override
    public void copy(MysqlEvent obj) {
        this.copyEvent(obj);
    }

    @Override
    public boolean compare(MysqlEvent value) {
        if (value == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(this.getDbName(), value.getDbName())
                && StringUtil.equalsIgnoreCase(this.getName(), value.getName());
    }
}
