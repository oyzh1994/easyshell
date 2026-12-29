package cn.oyzh.easyshell.firebird.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.easyshell.firebird.object.FirebirdProcedure;
import cn.oyzh.easyshell.firebird.object.FirebirdRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Firebird创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {

    public FirebirdProcedureCreateSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        FirebirdProcedure procedure = (FirebirdProcedure) param.getProcedure();
        this.sqlBuilder.append("CREATE OR ALTER PROCEDURE ")
                .append(DBUtil.wrap(procedure.getName(), this.getDialect()))
                .append(" (");
        List<FirebirdRoutineParam> params = procedure.getParams();
        boolean firstInput = true;
        if (CollectionUtil.isNotEmpty(params)) {
            for (FirebirdRoutineParam routineParam : params) {
                if (routineParam == null || routineParam.isDeleted() || routineParam.isReturnParam()
                        || StringUtil.containsIgnoreCase(routineParam.getMode(), "OUT")) {
                    continue;
                }
                if (!firstInput) {
                    this.sqlBuilder.append(",");
                }
                firstInput = false;
                this.sqlBuilder.append("\n    ")
                        .append(DBUtil.wrap(routineParam.getName(), this.getDialect()))
                        .append(" ").append(ShellFirebirdHelper.routineType(routineParam));
            }
        }
        this.sqlBuilder.append("\n)");
        // 输出参数
        boolean hasReturn = false;
        StringBuilder returns = new StringBuilder();
        if (CollectionUtil.isNotEmpty(params)) {
            for (FirebirdRoutineParam routineParam : params) {
                if (routineParam == null || routineParam.isDeleted() || routineParam.isReturnParam()) {
                    continue;
                }
                if (!StringUtil.containsIgnoreCase(routineParam.getMode(), "OUT")) {
                    continue;
                }
                if (hasReturn) {
                    returns.append(",");
                }
                hasReturn = true;
                returns.append("\n    ")
                        .append(DBUtil.wrap(routineParam.getName(), this.getDialect()))
                        .append(" ").append(ShellFirebirdHelper.routineType(routineParam));
            }
        }
        if (hasReturn) {
            this.sqlBuilder.append(" RETURNS (").append(returns).append("\n)");
        }
        this.sqlBuilder.append("\nAS\n")
                .append(ShellFirebirdHelper.routineBody(procedure.getDefinition()));
    }
}