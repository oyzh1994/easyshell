package cn.oyzh.easyshell.postgresql.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

import java.util.List;

/**
 * PostgreSQL函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlFunction extends PostgresqlRoutine implements DBFunction, ObjectCopier<PostgresqlFunction> {

    /**
     * 修改前的参数列表（用于判断函数签名是否变化）
     */
    private List<PostgresqlRoutineParam> originalParams;

    /**
     * 修改前的返回参数
     */
    private PostgresqlRoutineParam originalReturnParam;


    @Override
    public void copy(PostgresqlFunction function) {
        this.setOriginalParams(function.getOriginalParams());
        this.setOriginalReturnParam(function.getOriginalReturnParam());
        DBFunction.super.copyFunction(function);
    }

    /**
     * 获取修改前的参数列表
     *
     * @return 参数列表
     */
    public List<PostgresqlRoutineParam> getOriginalParams() {
        return originalParams;
    }

    /**
     * 设置修改前的参数列表
     *
     * @param originalParams 参数列表
     */
    public void setOriginalParams(List<PostgresqlRoutineParam> originalParams) {
        this.originalParams = originalParams;
    }

    /**
     * 获取修改前的返回参数
     *
     * @return 返回参数
     */
    public PostgresqlRoutineParam getOriginalReturnParam() {
        return originalReturnParam;
    }

    /**
     * 设置修改前的返回参数
     *
     * @param originalReturnParam 返回参数
     */
    public void setOriginalReturnParam(PostgresqlRoutineParam originalReturnParam) {
        this.originalReturnParam = originalReturnParam;
    }
}
