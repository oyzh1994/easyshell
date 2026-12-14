package cn.oyzh.easyshell.db2.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2存储程序结构
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Routine extends DBObject implements DBRoutine, ObjectComparator<Db2Routine> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DB2;
    }

//    /**
//     * 参数列表
//     */
//    private List<Db2RoutineParam> params;
//
//    /**
//     * 获取参数列表
//     *
//     * @return 参数列表
//     */
//    @Override
//    public List<Db2RoutineParam> getParams() {
//        return params;
//    }
//
//    /**
//     * 设置参数列表
//     *
//     * @param params 参数列表
//     */
//    @Override
//    public void setParams(List<Db2RoutineParam> params) {
//        this.params = params;
//    }

    @Override
    public boolean compare(Db2Routine routine) {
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
