package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBObject;

/**
 * CockroachDB存储程序结构
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBRoutine extends DBObject implements DBRoutine, ObjectComparator<CockroachDBRoutine> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.COCKROACHDB;
    }

//    /**
//     * 参数列表
//     */
//    private List<CockroachDBRoutineParam> params;
//
//    /**
//     * 获取参数列表
//     *
//     * @return 参数列表
//     */
//    public List<CockroachDBRoutineParam> getParams() {
//        return params;
//    }
//
//    /**
//     * 设置参数列表
//     *
//     * @param params 参数列表
//     */
//    public void setParams(List<CockroachDBRoutineParam> params) {
//        this.params = params;
//    }

    @Override
    public boolean compare(CockroachDBRoutine routine) {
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
