package cn.oyzh.easyshell.dameng.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * 达梦创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengProcedureCreateSqlGenerator extends DBSqlGenerator {
    public DamengProcedureCreateSqlGenerator( ) {
        super(DBDialect.DAMENG);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建存储过程参数
     */
    private void _generate(DBProcedureCreateParam<?> param) {
        DamengProcedure procedure = (DamengProcedure) param.getProcedure();
        this.sqlBuilder.append("CREATE PROCEDURE ");
        this.sqlBuilder.append(DBUtil.wrap(procedure.getName(), this.getDialect()));
        // 参数
        this.sqlBuilder.append(" (");
        List<DamengRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (DamengRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                this.sqlBuilder.append("\n")
                        .append(routineParam.getDefinition())
                        .append(",");
            }
        }
        StringUtil.deleteLast(this.sqlBuilder, ",");
        this.sqlBuilder.append("\n) ");
        // 【已取代】达梦 DM8 的 CREATE PROCEDURE 不接受 PARALLEL_ENABLE（真库实测任何
        // 参数形式/顺序均报「PARALLEL_ENABLE 附近语法分析出错」），不再输出该特征。
        // String characteristic = procedure.getCharacteristic();
        // if (StringUtil.isNotBlank(characteristic)) {
        //     if (characteristic.contains("PARALLEL_ENABLE")) {
        //         this.sqlBuilder.append(" \nPARALLEL_ENABLE");
        //     }
        // }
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
        return new DamengProcedureCreateSqlGenerator().generateSingle(param);
    }
}
