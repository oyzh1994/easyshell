package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * Oracle函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleFunction extends OracleRoutine implements DBFunction, ObjectCopier<OracleFunction> {

    @Override
    public void copy(OracleFunction function) {
        // 刷新函数列表走 selectFunctionsSimple(full=false)，源对象不带参数/返回值/定义
        // （params==null 是 simple 查询的标志，full 查询即使无参数也会 setParams(空列表)）。
        // simple 源只携带名称/模式/特征/安全类型等轻量字段；参数、返回值、定义等重字段
        // 在源未提供时必须保留当前值，避免误抹掉树上节点已加载的信息。
        boolean sourceCarriesRoutineDetail = function != null && function.getParams() != null;
        java.util.List<OracleRoutineParam> currentParams = this.getParams();
        OracleRoutineParam currentReturnParam = this.getReturnParam();
        OracleRoutineParam currentOriginalReturnParam = this.getOriginalReturnParam();
        java.util.List<OracleRoutineParam> currentOriginalParams = this.getOriginalParams();
        String currentDefinition = this.getDefinition();
        DBFunction.super.copyFunction(function);
        if (!sourceCarriesRoutineDetail) {
            this.setParams(currentParams);
            this.setReturnParam(currentReturnParam);
            this.setOriginalReturnParam(currentOriginalReturnParam);
            this.setOriginalParams(currentOriginalParams);
            this.setDefinition(currentDefinition);
        }
    }
}
