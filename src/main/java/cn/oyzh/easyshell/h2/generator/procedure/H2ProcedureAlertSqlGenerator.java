package cn.oyzh.easyshell.h2.generator.procedure;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;

import java.util.List;

/**
 * H2 修改过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2ProcedureAlertSqlGenerator extends H2RoutineSqlGenerator {

    /**
     * 构造H2ProcedureAlertSqlGenerator实例
     */
    public H2ProcedureAlertSqlGenerator() {
        super();
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改过程参数
     */
    private void _generate(DBProcedureAlertParam<?> param) {
        this.appendAlert(param == null ? null : (H2Routine) param.getProcedure());
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改过程参数
     * @return SQL列表
     */
    public List<String> generate(DBProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改过程参数
     * @return SQL语句
     */
    public String generateSingle(DBProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改过程参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBProcedureAlertParam<?> param) {
        return new H2ProcedureAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBProcedureAlertParam<?> param) {
        return new H2ProcedureAlertSqlGenerator().generateSingle(param);
    }
}
