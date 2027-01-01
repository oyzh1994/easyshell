package cn.oyzh.easyshell.db.routine;

import cn.oyzh.easyshell.iris.generator.procedure.IrisProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.procedure.IrisProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.procedure.FirebirdProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.procedure.FirebirdProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.procedure.DamengProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.procedure.DamengProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.procedure.Db2ProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.procedure.Db2ProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.procedure.GreatsqlProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.procedure.GreatsqlProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.procedure.H2ProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.procedure.DerbyProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.procedure.DerbyProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.procedure.H2ProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.procedure.HsqldbProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.procedure.HsqldbProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.mariadb.generator.procedure.MariadbProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.procedure.DoltProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.generator.procedure.MariadbProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.procedure.DoltProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.procedure.OceanbaseProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.procedure.OceanbaseProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.procedure.PolardbxProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.procedure.PolardbxProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.procedure.MysqlProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.procedure.MysqlProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.procedure.OracleProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.procedure.OracleProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.procedure.PostgresqlProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.procedure.OpenGaussProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.procedure.PostgresqlProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.procedure.OpenGaussProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.procedure.KingbaseProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.procedure.CockroachDBProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.procedure.CockroachDBProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.procedure.KingbaseProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.procedure.SqlServerProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.procedure.SqlServerProcedureCreateSqlGenerator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;

/**
 * 存储过程设计目标契约。
 * <p>
 * 统一过程设计页通过本接口完成过程查询/创建/修改、方言定义编辑器与 SQL 预览分派，
 * 方言作用域节点实现本接口即可复用统一页面。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface ShellProcedureTarget<C extends ShellBaseClient & DBClient> extends ShellRoutineTarget {

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    C client();

    /**
     * 新建方言过程对象
     *
     * @return 过程对象
     */
    DBProcedure newProcedure();

    /**
     * 新建过程的默认定义模板
     *
     * @return 方言默认过程体
     */
    default String newProcedureDefinition() {
        return switch (this.getDialect()) {
            case MYSQL, MARIADB, GREATSQL, OCEANBASE, POLARDBX, DOLT -> """
                    BEGIN
                        #Routine body goes here...

                    END
                    """;
            case POSTGRESQL, OPENGAUSS, KINGBASE, COCKROACHDB, ORACLE, SQLSERVER, DB2, DAMENG -> """
                    BEGIN
                        -- Routine body goes here...

                        RETURN;
                    END;
                    """;
            case FIREBIRD -> """
                    BEGIN
                        -- Routine body goes here...

                        SUSPEND;
                    END
                    """;
            case IRIS -> "BEGIN\n\tSELECT 1;\nEND\n";
            case H2 -> """
                    void execute(String value) {
                        System.out.println(value);
                    }
                    """;
            case HSQLDB -> """
                    BEGIN ATOMIC
                        -- Routine body goes here...

                        DECLARE dummy INTEGER;
                        SET dummy = 0;
                    END
                    """;
            // Derby 过程只能引用外部 Java 方法，没有内联定义模板
            case DERBY -> "";
            default -> "";
        };
    }

    /**
     * 方言过程高级面板 FXML 路径，{@code null} 表示无高级特性
     *
     * @return FXML 路径
     */
    default String procedureAdvancedFxml() {
        return null;
    }

    /**
     * 获取过程分组树节点（新建成功后挂树用）
     *
     * @return 过程分组节点
     */
    RichTreeItem<?> getProcedureTypeChild();

    /**
     * 把新建成功的过程挂到过程分组节点。
     *
     * @param procedure 已创建的过程
     */
    default void addProcedureNode(DBProcedure procedure) {
        if (procedure == null) {
            return;
        }
        RichTreeItem<?> child = this.getProcedureTypeChild();
        if (child instanceof ShellDBProceduresTreeItem<?> group) {
            group.addProcedure(procedure);
        }
    }

    /**
     * 查询存储过程
     *
     * @param procedureName 过程名称
     * @param <P>           过程类型
     * @return 过程对象
     */
    default <P extends DBProcedure> P designSelectProcedure(String procedureName) {
        return this.designSelectProcedure(procedureName, null);
    }

    /**
     * 查询存储过程（DB2 同名重载按 SPECIFICNAME 精确定位）
     *
     * @param procedureName 过程名称
     * @param specificName  具体名称，允许为 null
     * @param <P>           过程类型
     * @return 过程对象
     */
    @SuppressWarnings("unchecked")
    default <P extends DBProcedure> P designSelectProcedure(String procedureName, String specificName) {
        DBProcedureSelectParam param = this.client().procedureParam(this.dbName(), this.schema(), procedureName);
        if (param != null && StringUtil.isNotBlank(specificName)) {
            param.setSpecificName(specificName);
        }
        return (P) this.client().selectProcedure(param);
    }

    /**
     * 创建存储过程
     *
     * @param procedure 过程对象
     * @param <P>       过程类型
     * @return 方言回写的重载定位标识，不支持时返回 null
     */
    default <P extends DBProcedure> String designCreateProcedure(P procedure) {
        DBProcedureCreateParam<P> param = new DBProcedureCreateParam<>(this.dbName(), this.schema());
        param.setProcedure(procedure);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().createProcedure(param);
        return param.getSpecificName();
    }

    /**
     * 修改存储过程
     *
     * @param procedure 过程对象
     * @param <P>       过程类型
     */
    default <P extends DBProcedure> void designAlertProcedure(P procedure) {
        DBProcedureAlertParam<P> param = new DBProcedureAlertParam<>(this.dbName(), this.schema());
        param.setProcedure(procedure);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().alertProcedure(param);
    }

    /**
     * 生成创建预览 SQL
     *
     * @param param 创建参数
     * @return SQL
     */
    default String createProcedureSql(DBProcedureCreateParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, MysqlProcedureCreateSqlGenerator.class);
            case MARIADB -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, MariadbProcedureCreateSqlGenerator.class);
            case DOLT -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, DoltProcedureCreateSqlGenerator.class);
            case GREATSQL -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, GreatsqlProcedureCreateSqlGenerator.class);
            case OCEANBASE -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, OceanbaseProcedureCreateSqlGenerator.class);
            case POLARDBX -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, PolardbxProcedureCreateSqlGenerator.class);
            case POSTGRESQL -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, PostgresqlProcedureCreateSqlGenerator.class);
            case OPENGAUSS -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, OpenGaussProcedureCreateSqlGenerator.class);
            case KINGBASE -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, KingbaseProcedureCreateSqlGenerator.class);
            case COCKROACHDB -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, CockroachDBProcedureCreateSqlGenerator.class);
            case ORACLE -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, OracleProcedureCreateSqlGenerator.class);
            case SQLSERVER -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, SqlServerProcedureCreateSqlGenerator.class);
            case DB2 -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, Db2ProcedureCreateSqlGenerator.class);
            case DAMENG -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, DamengProcedureCreateSqlGenerator.class);
            case FIREBIRD -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, FirebirdProcedureCreateSqlGenerator.class);
            case IRIS -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, IrisProcedureCreateSqlGenerator.class);
            case H2 -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, H2ProcedureCreateSqlGenerator.class);
            case HSQLDB -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, HsqldbProcedureCreateSqlGenerator.class);
            case DERBY -> DBProcedureCreateSqlGenerator.generateSqlSingle(param, DerbyProcedureCreateSqlGenerator.class);
            default -> throw new UnsupportedOperationException("Procedure create preview is not supported by " + this.getDialect());
        };
    }

    /**
     * 生成修改预览 SQL
     *
     * @param param 修改参数
     * @return SQL
     */
    default String alertProcedureSql(DBProcedureAlertParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, MysqlProcedureAlertSqlGenerator.class);
            case MARIADB -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, MariadbProcedureAlertSqlGenerator.class);
            case DOLT -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, DoltProcedureAlertSqlGenerator.class);
            case GREATSQL -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, GreatsqlProcedureAlertSqlGenerator.class);
            case OCEANBASE -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, OceanbaseProcedureAlertSqlGenerator.class);
            case POLARDBX -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, PolardbxProcedureAlertSqlGenerator.class);
            case POSTGRESQL -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, PostgresqlProcedureAlertSqlGenerator.class);
            case OPENGAUSS -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, OpenGaussProcedureAlertSqlGenerator.class);
            case KINGBASE -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, KingbaseProcedureAlertSqlGenerator.class);
            case COCKROACHDB -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, CockroachDBProcedureAlertSqlGenerator.class);
            case ORACLE -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, OracleProcedureAlertSqlGenerator.class);
            case SQLSERVER -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, SqlServerProcedureAlertSqlGenerator.class);
            case DB2 -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, Db2ProcedureAlertSqlGenerator.class);
            case DAMENG -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, DamengProcedureAlertSqlGenerator.class);
            case FIREBIRD -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, FirebirdProcedureAlertSqlGenerator.class);
            case IRIS -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, IrisProcedureAlertSqlGenerator.class);
            case H2 -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, H2ProcedureAlertSqlGenerator.class);
            case HSQLDB -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, HsqldbProcedureAlertSqlGenerator.class);
            case DERBY -> DBProcedureAlertSqlGenerator.generateSqlSingle(param, DerbyProcedureAlertSqlGenerator.class);
            default -> throw new UnsupportedOperationException("Procedure alert preview is not supported by " + this.getDialect());
        };
    }
}
