package cn.oyzh.easyshell.kingbase.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Kingbase存储程序结构
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class KingbaseRoutine extends DBObject implements DBRoutine, ObjectComparator<KingbaseRoutine> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.KINGBASE;
    }

//    /**
//     * 参数列表
//     */
//    private List<KingbaseRoutineParam> params;
//
//    /**
//     * 获取参数列表
//     *
//     * @return 参数列表
//     */
//    public List<KingbaseRoutineParam> getParams() {
//        return params;
//    }
//
//    /**
//     * 设置参数列表
//     *
//     * @param params 参数列表
//     */
//    public void setParams(List<KingbaseRoutineParam> params) {
//        this.params = params;
//    }

    @Override
    public boolean compare(KingbaseRoutine routine) {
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
