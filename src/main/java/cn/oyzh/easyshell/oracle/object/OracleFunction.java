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
//        // 刷新函数列表走 selectFunctionsSimple(full=false)，源对象不带参数/返回值/定义
//        // （params==null 是 simple 查询的标志，full 查询即使无参数也会 setParams(空列表)）。
//        // 旧实现无条件用这些 null 覆盖当前对象，导致树上函数对象的 returnParam 被清空，
//        // 后续克隆/信息/再次设计等复用该对象的场景返回值丢失，与「刷新函数列表后返回值丢失」一致。
//        // simple 源只携带名称/模式/特征/安全类型等轻量字段，这些字段照常覆盖；
//        // 参数、返回值、定义等重字段在源未提供时保留当前值，避免误抹掉已加载的信息。
//        boolean sourceCarriesRoutineDetail = function.getParams() != null;
//        if (sourceCarriesRoutineDetail) {
//            this.setParams(function.getParams());
//            this.setReturnParam(function.getReturnParam());
//            this.setDefinition(function.getDefinition());
//        }
////        this.setComment(function.getComment());
////        this.setDefiner(function.getDefiner());
//        this.setSecurityType(function.getSecurityType());
//        this.setCharacteristic(function.getCharacteristic());
        DBFunction.super.copyFunction(function);
    }
}
