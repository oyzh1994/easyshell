package cn.oyzh.easyshell.db2.generator.procedure;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;

import java.util.List;

/**
 * Db2修改存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class Db2ProcedureAlertSqlGenerator extends DBSqlGenerator {
    public Db2ProcedureAlertSqlGenerator( ) {
        super(DBDialect.DB2);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改存储过程参数
     */
    private void _generate(DBProcedureAlertParam<?> param) {
        Db2Procedure procedure = (Db2Procedure) param.getProcedure();
        String ddl = ShellDb2Helper.buildRoutineDdl("PROCEDURE", procedure.getSchema(),
                procedure.getName(), ShellDb2Helper.buildRoutineParams(procedure.getParams()),
                null, procedure.getCharacteristic(), procedure.getSecurityType(),
                procedure.getDefinition());
        // DB2 LUW 支持 CREATE OR REPLACE PROCEDURE；同名重载时须带 SPECIFIC 精确定位
        ddl = ShellDb2Helper.ensureSpecificClause(ddl, procedure.getSpecificName());
        this.sqlBuilder.append(ShellDb2Helper.ensureCreateOrReplace(ddl));
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改存储过程参数
     * @return SQL列表
     */
    public List<String> generate(DBProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改存储过程参数
     * @return SQL语句
     */
    public String generateSingle(DBProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改存储过程参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBProcedureAlertParam<?> param) {
        return new Db2ProcedureAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改存储过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBProcedureAlertParam<?> param) {
        return new Db2ProcedureAlertSqlGenerator().generateSingle(param);
    }
}
