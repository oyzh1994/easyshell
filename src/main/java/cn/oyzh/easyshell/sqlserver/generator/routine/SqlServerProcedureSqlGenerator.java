package cn.oyzh.easyshell.sqlserver.generator.routine;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.sqlserver.generator.procedure.SqlServerProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * 存储过程sql生成器
 *
 * @author oyzh
 * @since 2024/08/09
 */
public class SqlServerProcedureSqlGenerator extends DBSqlGenerator {
    public SqlServerProcedureSqlGenerator( ) {
        super(DBDialect.SQLSERVER);
    }


    /**
     * 生成SQL片段
     *
     * @param procedure 存储过程
     */
    private void _generate(SqlServerProcedure procedure) {
        DBProcedureCreateParam<SqlServerProcedure> param = new DBProcedureCreateParam<>(null, procedure.getSchema());
        param.setSchema(procedure.getSchema());
        param.setProcedure(procedure);
        this.sqlBuilder.append(SqlServerProcedureCreateSqlGenerator.generateSqlSingle(param));
    }

    /**
     * 生成单条SQL
     *
     * @param param 存储过程
     * @return SQL语句
     */
    public String generateSingle(SqlServerProcedure param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 存储过程
     * @return SQL语句
     */
    public static String generateSqlSingle(SqlServerProcedure param) {
        return new SqlServerProcedureSqlGenerator().generateSingle(param);
    }
}
