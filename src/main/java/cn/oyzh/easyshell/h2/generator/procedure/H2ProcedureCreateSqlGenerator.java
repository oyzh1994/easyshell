package cn.oyzh.easyshell.h2.generator.procedure;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * H2 创建过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2ProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {

    /**
     * 构造H2ProcedureCreateSqlGenerator实例
     */
    public H2ProcedureCreateSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建过程参数
     */
    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        H2Routine routine = param == null ? null : (H2Routine) param.getProcedure();
        this.sqlBuilder.append(H2RoutineSqlGenerator.createStatement(routine));
    }
}
