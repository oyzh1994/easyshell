package cn.oyzh.easyshell.h2.generator.procedure;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * H2 创建过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2ProcedureCreateSqlGenerator extends H2RoutineSqlGenerator {

    /**
     * 构造H2ProcedureCreateSqlGenerator实例
     */
    public H2ProcedureCreateSqlGenerator() {
        super();
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建过程参数
     */
    private void _generate(DBProcedureCreateParam<?> param) {
        this.appendCreate(param == null ? null : (H2Routine) param.getProcedure());
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建过程参数
     * @return SQL语句
     */
    public String generateSingle(DBProcedureCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBProcedureCreateParam<?> param) {
        return new H2ProcedureCreateSqlGenerator().generateSingle(param);
    }
}
