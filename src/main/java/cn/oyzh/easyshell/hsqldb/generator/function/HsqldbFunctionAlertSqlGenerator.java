package cn.oyzh.easyshell.hsqldb.generator.function;

import cn.oyzh.easyshell.hsqldb.generator.routine.HsqldbRoutineSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;

/**
 * Hsqldb 修改函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbFunctionAlertSqlGenerator extends DBFunctionAlertSqlGenerator {

    /**
     * 构造HsqldbFunctionAlertSqlGenerator实例
     */
    public HsqldbFunctionAlertSqlGenerator() {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBFunctionAlertParam<?> param) {
        this.sqlList.addAll(HsqldbRoutineSqlGenerator.alert(param == null ? null : (HsqldbRoutine) param.getFunction()));
    }
}
