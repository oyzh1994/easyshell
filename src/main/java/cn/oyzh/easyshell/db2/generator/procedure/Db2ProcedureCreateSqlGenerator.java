package cn.oyzh.easyshell.db2.generator.procedure;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * Db2创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class Db2ProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {
    public Db2ProcedureCreateSqlGenerator( ) {
        super(DBDialect.DB2);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建存储过程参数
     */
    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        Db2Procedure procedure = (Db2Procedure) param.getProcedure();
        this.sqlBuilder.append(ShellDb2Helper.buildRoutineDdl("PROCEDURE", procedure.getSchema(),
                procedure.getName(), ShellDb2Helper.buildRoutineParams(procedure.getParams()),
                null, procedure.getCharacteristic(), procedure.getSecurityType(),
                procedure.getDefinition()));
    }
}
