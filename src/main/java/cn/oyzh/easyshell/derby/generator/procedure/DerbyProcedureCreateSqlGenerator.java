package cn.oyzh.easyshell.derby.generator.procedure;

import cn.oyzh.easyshell.derby.generator.routine.DerbyRoutineSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * Derby 创建过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DerbyProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {

    /**
     * 构造DerbyProcedureCreateSqlGenerator实例
     */
    public DerbyProcedureCreateSqlGenerator() {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        DerbyRoutine routine = param == null ? null : (DerbyRoutine) param.getProcedure();
        this.sqlBuilder.append(DerbyRoutineSqlGenerator.createStatement(routine));
    }
}
