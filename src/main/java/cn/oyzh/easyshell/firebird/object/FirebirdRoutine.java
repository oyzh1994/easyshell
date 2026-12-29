package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBObject;

/**
 * 达梦存储程序结构
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdRoutine extends DBObject implements DBRoutine, ObjectComparator<FirebirdRoutine> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.FIREBIRD;
    }

//    /**
//     * 参数列表
//     */
//    private List<FirebirdRoutineParam> params;
//
//    /**
//     * 获取参数列表
//     *
//     * @return 参数列表
//     */
//    public List<FirebirdRoutineParam> getParams() {
//        return params;
//    }
//
//    /**
//     * 设置参数列表
//     *
//     * @param params 参数列表
//     */
//    public void setParams(List<FirebirdRoutineParam> params) {
//        this.params = params;
//    }

    @Override
    public boolean compare(FirebirdRoutine routine) {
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
