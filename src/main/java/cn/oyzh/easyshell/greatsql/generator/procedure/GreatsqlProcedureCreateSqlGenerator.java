package cn.oyzh.easyshell.greatsql.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.greatsql.object.GreatsqlProcedure;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * GreatSQL创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class GreatsqlProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {

    public GreatsqlProcedureCreateSqlGenerator( ) {
        super(DBDialect.GREATSQL);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建存储过程参数
     */
    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        String dbName = param.getDbName();
        GreatsqlProcedure procedure = (GreatsqlProcedure) param.getProcedure();
        this.sqlBuilder.append("CREATE ");
        // 定义者
        if (StringUtil.isNotBlank(procedure.getDefiner())) {
            this.sqlBuilder.append(" DEFINER = ")
                    .append(procedure.getDefiner());
        }
        this.sqlBuilder.append(" PROCEDURE ")
                .append(DBUtil.wrap(dbName, procedure.getName(), this.getDialect()));
        // 参数
        this.sqlBuilder.append(" (");
        List<GreatsqlRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (GreatsqlRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                this.sqlBuilder.append("\n")
                        .append(routineParam.getDefinition(true))
                        .append(",");
            }
        }
        StringUtil.deleteLast(this.sqlBuilder, ",");
        this.sqlBuilder.append("\n) ");
        // 注释
        if (StringUtil.isNotBlank(procedure.getComment())) {
            this.sqlBuilder.append(" \nCOMMENT ")
                    .append(DBUtil.wrapData(procedure.getComment(), this.getDialect()));
        }
        // 安全性
        if (StringUtil.isNotBlank(procedure.getSecurityType())) {
            this.sqlBuilder.append(" \nSQL SECURITY ")
                    .append(procedure.getSecurityType());
        }
        // 特征
        if (StringUtil.isNotBlank(procedure.getCharacteristic())) {
            this.sqlBuilder.append(" \n")
                    .append(procedure.getCharacteristic());
        }
        this.sqlBuilder.append(" \n")
                .append(procedure.getDefinition());
    }
}
