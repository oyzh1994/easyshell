package cn.oyzh.easyshell.db2.generator.function;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.function.Db2Function;
import cn.oyzh.easyshell.db2.routine.Db2RoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.param.ShellFunctionCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Db2创建函数SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2FunctionCreateSqlGenerator extends DBSqlGenerator {

    /**
     * 生成SQL片段
     *
     * @param param 创建函数参数
     */
    private void _generate(ShellFunctionCreateParam<?> param) {
        Db2Function function = (Db2Function) param.getFunction();
        this.sqlBuilder.append(ShellDb2Helper.buildRoutineDdl("FUNCTION", function.getSchema(),
                function.getName(), ShellDb2Helper.buildRoutineParams(function.getParams()),
                function.getReturnParam() == null ? null : function.getReturnParam().getTypeDefinition(),
                function.getCharacteristic(), function.getSecurityType(), function.getDefinition()));
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建函数参数
     * @return SQL语句
     */
    public String generateSingle(ShellFunctionCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建函数参数
     * @return SQL语句
     */
    public static String generateSqlSingle(ShellFunctionCreateParam<?> param) {
        return new Db2FunctionCreateSqlGenerator().generateSingle(param);
    }
}
