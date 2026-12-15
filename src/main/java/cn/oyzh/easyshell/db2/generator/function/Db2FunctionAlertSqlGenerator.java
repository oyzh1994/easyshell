package cn.oyzh.easyshell.db2.generator.function;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;

/**
 * Db2修改函数SQL生成器
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class Db2FunctionAlertSqlGenerator extends DBSqlGenerator {
    public Db2FunctionAlertSqlGenerator( ) {
        super(DBDialect.DB2);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改函数参数
     */
    private void _generate(DBFunctionAlertParam<?> param) {
        Db2Function function = (Db2Function) param.getFunction();
        String ddl = ShellDb2Helper.buildRoutineDdl("FUNCTION", function.getSchema(),
                function.getName(), ShellDb2Helper.buildRoutineParams(function.getParams()),
                function.getReturnParam() == null ? null : function.getReturnParam().getTypeDefinition(),
                function.getCharacteristic(), function.getSecurityType(), function.getDefinition());
        // DB2 LUW 支持 CREATE OR REPLACE FUNCTION；同名重载时须带 SPECIFIC 精确定位
        ddl = ShellDb2Helper.ensureSpecificClause(ddl, function.getSpecificName());
        this.sqlBuilder.append(ShellDb2Helper.ensureCreateOrReplace(ddl));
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
        return new Db2FunctionAlertSqlGenerator().generateSingle(param);
    }
}
