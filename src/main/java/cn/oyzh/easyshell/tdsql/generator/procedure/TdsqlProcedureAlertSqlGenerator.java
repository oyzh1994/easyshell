package cn.oyzh.easyshell.tdsql.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdsql.object.TdsqlProcedure;
import cn.oyzh.easyshell.tdsql.object.TdsqlRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * TDSQL修改存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class TdsqlProcedureAlertSqlGenerator extends DBProcedureAlertSqlGenerator {

    public TdsqlProcedureAlertSqlGenerator( ) {
        super(DBDialect.TDSQL);
    }

    @Override
    protected void generateInner(DBProcedureAlertParam<?> param) {
        String fullName = DBUtil.wrap(param.getDbName(), param.getProcedureName(), this.getDialect());
        TdsqlProcedure procedure = (TdsqlProcedure) param.getProcedure();
        // 删除
        StringBuilder builder = new StringBuilder("DROP PROCEDURE IF EXISTS ");
        builder.append(fullName);
        builder.append(";");
        this.sqlList.add(builder.toString());
        StringUtil.clear(builder);

        builder.append("CREATE ");
        // 定义者
        if (StringUtil.isNotBlank(procedure.getDefiner())) {
            builder.append(" DEFINER = ")
                    .append(procedure.getDefiner());
        }
        builder.append(" PROCEDURE ")
                .append(fullName);
        // 参数
        builder.append(" (");
        List<TdsqlRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (TdsqlRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                builder.append("\n")
                        .append(routineParam.getDefinition(true))
                        .append(",");
            }
        }
        StringUtil.deleteLast(builder, ",");
        builder.append("\n) ");
        // 注释
        if (StringUtil.isNotBlank(procedure.getComment())) {
            builder.append(" \nCOMMENT ")
                    .append(DBUtil.wrapData(procedure.getComment(), this.getDialect()));
        }
        // 安全性
        if (StringUtil.isNotBlank(procedure.getSecurityType())) {
            builder.append(" \nSQL SECURITY ")
                    .append(procedure.getSecurityType());
        }
        // 特征
        if (StringUtil.isNotBlank(procedure.getCharacteristic())) {
            builder.append(" \n")
                    .append(procedure.getCharacteristic());
        }
        // 定义
        builder.append(" \n")
                .append(procedure.getDefinition());
        this.sqlList.add(builder.toString());
    }
}
