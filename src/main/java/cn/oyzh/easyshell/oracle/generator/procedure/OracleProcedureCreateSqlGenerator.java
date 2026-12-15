package cn.oyzh.easyshell.oracle.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.object.OracleProcedure;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Oracle创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleProcedureCreateSqlGenerator extends DBSqlGenerator {
    public OracleProcedureCreateSqlGenerator( ) {
        super(DBDialect.ORACLE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建存储过程参数
     */
    private void _generate(DBProcedureCreateParam<?> param) {
        OracleProcedure procedure = (OracleProcedure) param.getProcedure();
        this.sqlBuilder.append("CREATE PROCEDURE ");
        this.sqlBuilder.append(DBUtil.wrap(procedure.getSchema(), procedure.getName(), this.getDialect()));
        // 参数
        List<OracleRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            this.sqlBuilder.append(" (");
            for (OracleRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                this.sqlBuilder.append("\n")
                        .append(routineParam.getDefinition())
                        .append(",");
            }
            StringUtil.deleteLast(this.sqlBuilder, ",");
            this.sqlBuilder.append("\n) ");
        } else {
            this.sqlBuilder.append(" ");
        }
        String characteristic = procedure.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic)) {
            if (StringUtil.containsIgnoreCase(characteristic, "PARALLEL_ENABLE")) {
                this.sqlBuilder.append(" \nPARALLEL_ENABLE");
            }
        }
        if (StringUtil.isNotBlank(procedure.getSecurityType())) {
            this.sqlBuilder.append(" \nAUTHID ")
                    .append(procedure.getSecurityType());
        }
        // 存储过程体
        this.sqlBuilder.append(" \nAS\n")
                .append(procedure.getDefinition());
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建存储过程参数
     * @return SQL语句
     */
    public String generateSingle(DBProcedureCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建存储过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBProcedureCreateParam<?> param) {
        return new OracleProcedureCreateSqlGenerator().generateSingle(param);
    }
}
