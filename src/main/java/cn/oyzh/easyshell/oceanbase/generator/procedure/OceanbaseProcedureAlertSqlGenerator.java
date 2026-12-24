package cn.oyzh.easyshell.oceanbase.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseProcedure;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * OceanBase修改存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class OceanbaseProcedureAlertSqlGenerator extends DBProcedureAlertSqlGenerator {
    public OceanbaseProcedureAlertSqlGenerator( ) {
        super(DBDialect.OCEANBASE);
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改存储过程参数
     */
    @Override
    protected void generateInner(DBProcedureAlertParam<?> param) {
        String fullName = DBUtil.wrap(param.getDbName(), param.getProcedureName(), this.getDialect());
        OceanbaseProcedure procedure = (OceanbaseProcedure) param.getProcedure();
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
        List<OceanbaseRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (OceanbaseRoutineParam routineParam : params) {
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
