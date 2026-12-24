package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * OceanBase函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseFunction extends OceanbaseRoutine implements DBFunction, ObjectCopier<OceanbaseFunction> {

    @Override
    public void copy(OceanbaseFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
