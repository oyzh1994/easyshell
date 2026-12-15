package cn.oyzh.easyshell.oracle.generator.function;

import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.OracleFunctionCharacteristicHelper;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Oracle修改函数SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleFunctionAlertSqlGenerator extends DBSqlGenerator {
    public OracleFunctionAlertSqlGenerator( ) {
        super(DBDialect.ORACLE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改函数参数
     */
    private void _generate(DBFunctionAlertParam<?> param) {
        OracleFunction function = (OracleFunction) param.getFunction();
        this.sqlBuilder.append("CREATE OR REPLACE FUNCTION ");
        this.sqlBuilder.append(DBUtil.wrap(function.getSchema(), function.getName(), this.getDialect()));
        // 参数
        List<OracleRoutineParam> params = function.getParams();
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
        // 返回值
        OracleRoutineParam returnParam = function.getReturnParam();
        if (returnParam != null) {
            this.sqlBuilder.append(" \nRETURN ")
                    .append(returnParam.getTypeDefinition());
        }
        // 保存前 ShellOracleClient 已按元数据归一化；这里兜底保证预览也不会输出
        // 标量返回 + PIPELINED / PIPELINED + RESULT_CACHE / OUT 参数 + RESULT_CACHE 等必然失败的组合。
        String characteristic = OracleFunctionCharacteristicHelper.normalizeForGenerator(function);
        if (StringUtil.isNotBlank(characteristic)) {
            if (StringUtil.containsIgnoreCase(characteristic, "PIPELINED")) {
                this.sqlBuilder.append(" \nPIPELINED");
            }
            if (StringUtil.containsIgnoreCase(characteristic, "PARALLEL_ENABLE")) {
                this.sqlBuilder.append(" \nPARALLEL_ENABLE");
            }
            if (StringUtil.containsIgnoreCase(characteristic, "DETERMINISTIC")) {
                this.sqlBuilder.append(" \nDETERMINISTIC");
            }
        }
        if (StringUtil.isNotBlank(function.getSecurityType())) {
            this.sqlBuilder.append(" \nAUTHID ")
                    .append(function.getSecurityType());
        }
        if (StringUtil.isNotBlank(characteristic)) {
            if (StringUtil.containsIgnoreCase(characteristic, "RESULT_CACHE")) {
                this.sqlBuilder.append(" \nRESULT_CACHE");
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
        return new OracleFunctionAlertSqlGenerator().generateSingle(param);
    }
}
