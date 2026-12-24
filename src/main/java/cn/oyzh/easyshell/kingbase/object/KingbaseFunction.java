package cn.oyzh.easyshell.kingbase.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * Kingbase函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class KingbaseFunction extends KingbaseRoutine implements DBFunction, ObjectCopier<KingbaseFunction> {

    @Override
    public void copy(KingbaseFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
