package cn.oyzh.easyshell.hsqldb.generator.procedure;

import cn.oyzh.easyshell.hsqldb.generator.routine.HsqldbRoutineSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * Hsqldb 创建过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {

    /**
     * 构造HsqldbProcedureCreateSqlGenerator实例
     */
    public HsqldbProcedureCreateSqlGenerator() {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        HsqldbRoutine routine = param == null ? null : (HsqldbRoutine) param.getProcedure();
        this.sqlBuilder.append(HsqldbRoutineSqlGenerator.createStatement(routine));
    }
}
