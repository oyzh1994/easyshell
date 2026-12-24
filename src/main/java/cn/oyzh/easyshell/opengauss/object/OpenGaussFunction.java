package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * OpenGauss函数
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussFunction extends OpenGaussRoutine implements DBFunction, ObjectCopier<OpenGaussFunction> {

    @Override
    public void copy(OpenGaussFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
