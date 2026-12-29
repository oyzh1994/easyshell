package cn.oyzh.easyshell.firebird.generator.function;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.easyshell.firebird.object.FirebirdFunction;
import cn.oyzh.easyshell.firebird.object.FirebirdRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Firebird创建函数SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdFunctionCreateSqlGenerator extends DBFunctionCreateSqlGenerator {

    public FirebirdFunctionCreateSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBFunctionCreateParam<?> param) {
        FirebirdFunction function = (FirebirdFunction) param.getFunction();
        this.sqlBuilder.append("CREATE OR ALTER FUNCTION ")
                .append(DBUtil.wrap(function.getName(), this.getDialect()))
                .append(" (");
        List<FirebirdRoutineParam> params = function.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            boolean first = true;
            for (FirebirdRoutineParam routineParam : params) {
                if (routineParam == null || routineParam.isDeleted() || routineParam.isReturnParam()) {
                    continue;
                }
                if (!first) {
                    this.sqlBuilder.append(",");
                }
                first = false;
                this.sqlBuilder.append("\n    ")
                        .append(DBUtil.wrap(routineParam.getName(), this.getDialect()))
                        .append(" ").append(ShellFirebirdHelper.routineType(routineParam));
            }
        }
        this.sqlBuilder.append("\n) RETURNS ");
        FirebirdRoutineParam returnParam = function.getReturnParam();
        if (returnParam != null) {
            this.sqlBuilder.append(ShellFirebirdHelper.routineType(returnParam));
        }
        String characteristic = function.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic)
                && StringUtil.containsIgnoreCase(characteristic, "DETERMINISTIC")) {
            this.sqlBuilder.append(" DETERMINISTIC");
        }
        this.sqlBuilder.append("\nAS\n")
                .append(ShellFirebirdHelper.routineBody(function.getDefinition()));
    }
}