package cn.oyzh.easyshell.db2.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.routine.Db2RoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.param.ShellProcedureAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Db2修改存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2ProcedureAlertSqlGenerator extends DBSqlGenerator {

    /**
     * 生成SQL片段
     *
     * @param param 修改存储过程参数
     */
    private void _generate(ShellProcedureAlertParam<?> param) {
        Db2Procedure procedure = (Db2Procedure) param.getProcedure();
        String ddl = ShellDb2Helper.buildRoutineDdl("PROCEDURE", procedure.getSchema(),
                procedure.getName(), ShellDb2Helper.buildRoutineParams(procedure.getParams()),
                null, procedure.getCharacteristic(), procedure.getSecurityType(),
                procedure.getDefinition());
        // DB2 LUW 支持 CREATE OR REPLACE PROCEDURE
        this.sqlBuilder.append(ddl.replaceFirst("(?i)^CREATE\\s+", "CREATE OR REPLACE "));
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改存储过程参数
     * @return SQL列表
     */
    public List<String> generate(ShellProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改存储过程参数
     * @return SQL语句
     */
    public String generateSingle(ShellProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改存储过程参数
     * @return SQL列表
     */
    public static List<String> generateSql(ShellProcedureAlertParam<?> param) {
        return new Db2ProcedureAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改存储过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(ShellProcedureAlertParam<?> param) {
        return new Db2ProcedureAlertSqlGenerator().generateSingle(param);
    }
}
