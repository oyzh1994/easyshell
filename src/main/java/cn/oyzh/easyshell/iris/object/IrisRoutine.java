package cn.oyzh.easyshell.iris.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Iris存储程序结构
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisRoutine extends DBObject implements DBRoutine, ObjectComparator<IrisRoutine> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.IRIS;
    }

    @Override
    public boolean compare(IrisRoutine routine) {
        if (routine == null) {
            return false;
        }
        if (routine == this) {
            return true;
        }
        if (!StringUtil.equals(this.getSchema(), routine.getSchema())) {
            return false;
        }
        return StringUtil.equals(this.getName(), routine.getName());
    }
}
