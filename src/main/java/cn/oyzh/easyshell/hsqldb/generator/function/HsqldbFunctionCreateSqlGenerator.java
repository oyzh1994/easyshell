package cn.oyzh.easyshell.hsqldb.generator.function;

import cn.oyzh.easyshell.hsqldb.generator.routine.HsqldbRoutineSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * Hsqldb 创建函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbFunctionCreateSqlGenerator extends DBFunctionCreateSqlGenerator {

    /**
     * 构造HsqldbFunctionCreateSqlGenerator实例
     */
    public HsqldbFunctionCreateSqlGenerator() {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBFunctionCreateParam<?> param) {
        HsqldbRoutine routine = param == null ? null : (HsqldbRoutine) param.getFunction();
        this.sqlBuilder.append(HsqldbRoutineSqlGenerator.createStatement(routine));
    }
}
