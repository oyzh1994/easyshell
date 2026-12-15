package cn.oyzh.easyshell.postgresql.generator.routine;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.postgresql.generator.procedure.PostgresqlProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * 存储过程sql生成器
 *
 * @author oyzh
 * @since 2024/08/09
 */
public class PostgresqlProcedureSqlGenerator extends DBSqlGenerator {
    public PostgresqlProcedureSqlGenerator( ) {
        super(DBDialect.POSTGRESQL);
    }


    /**
     * 生成SQL片段
     *
     * @param procedure 存储过程
     */
    private void _generate(PostgresqlProcedure procedure) {
        DBProcedureCreateParam<PostgresqlProcedure> param = new DBProcedureCreateParam<>(null, procedure.getSchema());
        param.setSchema(procedure.getSchema());
        param.setProcedure(procedure);
        this.sqlBuilder.append(PostgresqlProcedureCreateSqlGenerator.generateSqlSingle(param));
    }

    /**
     * 生成单条SQL
     *
     * @param param 存储过程
     * @return SQL语句
     */
    public String generateSingle(PostgresqlProcedure param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 存储过程
     * @return SQL语句
     */
    public static String generateSqlSingle(PostgresqlProcedure param) {
        return new PostgresqlProcedureSqlGenerator().generateSingle(param);
    }
}
