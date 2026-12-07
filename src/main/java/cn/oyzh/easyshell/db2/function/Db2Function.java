package cn.oyzh.easyshell.db2.function;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.db2.routine.Db2RoutineParam;
import cn.oyzh.easyshell.db2.routine.Db2RoutineSchema;

import java.util.ArrayList;
import java.util.List;

/**
 * Db2函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Function extends Db2RoutineSchema implements DBFunction, ObjectCopier<Db2Function> {

    /**
     * 返回参数
     */
    private Db2RoutineParam returnParam;

    @Override
    public void setParams(List<Db2RoutineParam> params) {
        List<Db2RoutineParam> paramsList = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(params)) {
            for (Db2RoutineParam param : params) {
                if (param.isReturnParam()) {
                    this.returnParam = param;
                } else {
                    paramsList.add(param);
                }
            }
        }
        super.setParams(paramsList);
    }

    /**
     * 获取返回类型
     *
     * @return 返回类型
     */
    public String getReturnType() {
        return this.returnParam == null ? null : this.returnParam.getType();
    }

    @Override
    public void copy(Db2Function function) {
        this.setParams(function.getParams());
//        this.setComment(function.getComment());
//        this.setDefiner(function.getDefiner());
        this.setDefinition(function.getDefinition());
        this.setReturnParam(function.getReturnParam());
        this.setSecurityType(function.getSecurityType());
        this.setCharacteristic(function.getCharacteristic());
    }

    /**
     * 获取返回参数
     *
     * @return 返回参数
     */
    public Db2RoutineParam getReturnParam() {
        return returnParam;
    }

    /**
     * 设置返回参数
     *
     * @param returnParam 返回参数
     */
    public void setReturnParam(Db2RoutineParam returnParam) {
        this.returnParam = returnParam;
    }
}
