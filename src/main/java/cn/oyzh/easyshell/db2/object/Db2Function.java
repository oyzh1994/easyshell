package cn.oyzh.easyshell.db2.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Db2函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Function extends Db2Routine implements DBFunction, ObjectCopier<Db2Function> {

    @Override
    public void copy(Db2Function function) {
        DBFunction.super.copyFunction(function);
    }

}
