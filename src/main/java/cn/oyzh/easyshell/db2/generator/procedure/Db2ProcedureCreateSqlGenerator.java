package cn.oyzh.easyshell.db2.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.routine.Db2RoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.param.ShellProcedureCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Db2创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2ProcedureCreateSqlGenerator extends DBSqlGenerator {

    /**
     * 生成SQL片段
     *
     * @param param 创建存储过程参数
     */
    private void _generate(ShellProcedureCreateParam<?> param) {
        Db2Procedure procedure = (Db2Procedure) param.getProcedure();
        this.sqlBuilder.append(ShellDb2Helper.buildRoutineDdl("PROCEDURE", procedure.getSchema(),
                procedure.getName(), ShellDb2Helper.buildRoutineParams(procedure.getParams()),
                null, procedure.getCharacteristic(), procedure.getSecurityType(),
                procedure.getDefinition()));
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建存储过程参数
     * @return SQL语句
     */
    public String generateSingle(ShellProcedureCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建存储过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(ShellProcedureCreateParam<?> param) {
        return new Db2ProcedureCreateSqlGenerator().generateSingle(param);
    }
}
