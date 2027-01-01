package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * CockroachDB函数
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBFunction extends CockroachDBRoutine implements DBFunction, ObjectCopier<CockroachDBFunction> {

    @Override
    public void copy(CockroachDBFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
