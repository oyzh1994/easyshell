package cn.oyzh.easyshell.dameng.generator.function;

import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * 达梦修改函数SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengFunctionAlertSqlGenerator extends DBSqlGenerator {
    public DamengFunctionAlertSqlGenerator( ) {
        super(DBDialect.DAMENG);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改函数参数
     */
    private void _generate(DBFunctionAlertParam<?> param) {
        DamengFunction function = (DamengFunction) param.getFunction();
        this.sqlBuilder.append("CREATE OR REPLACE FUNCTION ");
        this.sqlBuilder.append(DBUtil.wrap(function.getSchema(), function.getName(), this.getDialect()));
        // 参数
        this.sqlBuilder.append(" (");
        List<DamengRoutineParam> params = function.getParams();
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
        // 返回值
        DamengRoutineParam returnParam = function.getReturnParam();
        if (returnParam != null) {
            this.sqlBuilder.append(" \nRETURN ")
                    .append(returnParam.getDefinition());
        }
        String characteristic = function.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic)) {
            if (characteristic.contains("PIPELINED")) {
                this.sqlBuilder.append(" \nPIPELINED");
            }
            if (characteristic.contains("PARALLEL_ENABLE")) {
                this.sqlBuilder.append(" \nPARALLEL_ENABLE");
            }
            if (characteristic.contains("DETERMINISTIC")) {
                this.sqlBuilder.append(" \nDETERMINISTIC");
            }
        }
        if (StringUtil.isNotBlank(function.getSecurityType())) {
            this.sqlBuilder.append(" \nAUTHID ")
                    .append(function.getSecurityType());
        }
        if (StringUtil.isNotBlank(characteristic)) {
            if (characteristic.contains("RESULT_CACHE")) {
                this.sqlBuilder.append(" \nRESULT_CACHE");
            }
            if (characteristic.contains("AGGREGATE")) {
                this.sqlBuilder.append(" \nAGGREGATE");
            }
        }
        // 函数体
        this.sqlBuilder.append(" \nAS\n")
                .append(function.getDefinition());
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改函数参数
     * @return SQL语句
     */
    public String generateSingle(DBFunctionAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改函数参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBFunctionAlertParam<?> param) {
        return new DamengFunctionAlertSqlGenerator().generateSingle(param);
    }
}
