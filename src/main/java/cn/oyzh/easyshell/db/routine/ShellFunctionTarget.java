package cn.oyzh.easyshell.db.routine;

import cn.oyzh.easyshell.iris.generator.function.IrisFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.function.IrisFunctionCreateSqlGenerator;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.generator.function.FirebirdFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.firebird.generator.function.FirebirdFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.function.DamengFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.function.DamengFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.function.GreatsqlFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.function.GreatsqlFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.function.Db2FunctionAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.function.Db2FunctionCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.function.H2FunctionAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.function.DerbyFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.function.DerbyFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.function.H2FunctionCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.function.HsqldbFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.function.HsqldbFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.mariadb.generator.function.MariadbFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.function.DoltFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.generator.function.MariadbFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.function.DoltFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.function.OceanbaseFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.function.OceanbaseFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.function.PolardbxFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.function.PolardbxFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.function.MysqlFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.function.MysqlFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.function.OracleFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.function.OracleFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlHelper;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussHelper;
import cn.oyzh.easyshell.postgresql.generator.function.PostgresqlFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.function.OpenGaussFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.function.PostgresqlFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.generator.function.OpenGaussFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.ShellKingbaseHelper;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBHelper;
import cn.oyzh.easyshell.kingbase.generator.function.KingbaseFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.function.CockroachDBFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.function.CockroachDBFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.function.KingbaseFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRoutine;
import cn.oyzh.easyshell.sqlserver.generator.function.SqlServerFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.function.SqlServerFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBRoutineParam;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;

/**
 * 函数设计目标契约。
 * <p>
 * 统一函数设计页通过本接口完成函数查询/创建/修改、方言定义编辑器与 SQL 预览分派，
 * 方言作用域节点实现本接口即可复用统一页面。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public interface ShellFunctionTarget<C extends ShellBaseClient & DBClient> extends ShellRoutineTarget {

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    C client();

    /**
     * 新建方言函数对象
     *
     * @return 函数对象
     */
    DBFunction newFunction();

    /**
     * 新建函数的默认定义模板
     *
     * @return 方言默认函数体
     */
    default String newFunctionDefinition() {
        return switch (this.getDialect()) {
            case MYSQL, MARIADB, GREATSQL, OCEANBASE, POLARDBX, DOLT -> """
                    BEGIN
                        #Routine body goes here...

                        RETURN 0;
                    END
                    """;
            case POSTGRESQL, OPENGAUSS, KINGBASE, COCKROACHDB, ORACLE, SQLSERVER, DB2, DAMENG -> """
                    BEGIN
                        -- Routine body goes here...

                        RETURN 0;
                    END;
                    """;
            case FIREBIRD -> """
                    BEGIN
                        -- Routine body goes here...

                        RETURN 0;
                    END
                    """;
            case IRIS -> "BEGIN\n\tSELECT 0 INTO :r;\n\tRETURN :r;\nEND\n";
            case H2 -> """
                    int evaluate(int value) {
                        return value;
                    }
                    """;
            case HSQLDB -> """
                    BEGIN ATOMIC
                        -- Routine body goes here...

                        RETURN NULL;
                    END
                    """;
            // Derby 例程只能引用外部 Java 方法，没有内联定义模板
            case DERBY -> "";
            default -> "";
        };
    }

    /**
     * 方言函数高级面板 FXML 路径，{@code null} 表示无高级特性
     *
     * @return FXML 路径
     */
    default String functionAdvancedFxml() {
        return null;
    }

    /**
     * 获取函数分组树节点（新建成功后挂树用）
     *
     * @return 函数分组节点
     */
    ShellDBFunctionsTreeItem<?> getFunctionTypeChild();

    /**
     * 读取函数返回值参数
     *
     * @param function 函数对象
     * @return 返回值参数，可能为 null
     */
    default DBRoutineParam getReturnParam(DBFunction function) {
        return function.getReturnParam();
    }

    /**
     * 写入函数返回值参数
     *
     * @param function    函数对象
     * @param returnParam 返回值参数
     */
    default void setReturnParam(DBFunction function, DBRoutineParam returnParam) {
        function.setReturnParam(returnParam);
    }

    /**
     * 查询函数
     *
     * @param functionName 函数名称
     * @param <F>          函数类型
     * @return 函数对象
     */
    default <F extends DBFunction> F designSelectFunction(String functionName) {
        return this.designSelectFunction(functionName, null);
    }

    /**
     * 查询函数（DB2 同名重载按 specificName 精确定位）
     *
     * @param functionName 函数名称
     * @param specificName 具体名称，允许为 null
     * @param <F>          函数类型
     * @return 函数对象
     */
    @SuppressWarnings("unchecked")
    default <F extends DBFunction> F designSelectFunction(String functionName, String specificName) {
        DBFunctionSelectParam param = this.client().functionParam(this.dbName(), this.schema(), functionName);
        if (param != null && StringUtil.isNotBlank(specificName)) {
            param.setSpecificName(specificName);
        }
        return (F) this.client().selectFunction(param);
    }

    /**
     * 复制修改前的函数签名快照，供 PG/SQLServer 判断是否需要重建函数
     *
     * @param function 待保存函数
     * @param original 原始函数
     */
    default void applyOriginalFunctionParams(DBFunction function, DBFunction original) {
        if (function == null || original == null || !this.supportRoutineParams()) {
            return;
        }
        // 不能把原始参数对象直接挂到快照上：设计页删除参数时会在同一对象上写 isDeleted，
        // 快照随之被改写，PG/SQLServer 会误判签名没变，最终用旧签名 CREATE OR REPLACE，
        // 删除的参数保存后再次回显。这里复制参数对象和 originalData，隔离编辑态。
        List<DBRoutineParam> snapshots = new ArrayList<>();
        List<DBRoutineParam> params = original.getParams();
        for (DBRoutineParam param : params) {
            DBRoutineParam snapshot = this.newRoutineParam(true);
            snapshot.copyParam(param);
            snapshot.setName(param.getName());
            snapshot.setOriginalName(param.originalName());
            snapshot.originalData().putAll(param.originalData());
            snapshots.add(snapshot);
        }
        function.setOriginalParams(snapshots);
        // openGauss 修改函数需沿用目录中的实现语言（如 sql/plpgsql），
        // 否则 SQL 语言函数体会被按 plpgsql 重建而报语法错误
        if (this.getDialect() == DBDialect.OPENGAUSS
                && function instanceof OpenGaussRoutine temp
                && original instanceof OpenGaussRoutine source) {
            temp.setLanguage(source.getLanguage());
        }
        DBRoutineParam originalReturn = original.getReturnParam();
        if (originalReturn == null) {
            function.setOriginalReturnParam(null);
        } else {
            DBRoutineParam returnSnapshot = this.newReturnParam();
            returnSnapshot.copyParam(originalReturn);
            returnSnapshot.setName(originalReturn.getName());
            returnSnapshot.originalData().putAll(originalReturn.originalData());
            function.setOriginalReturnParam(returnSnapshot);
        }
    }

    /**
     * 保存前校验函数公共字段（如返回类型）。
     * <p>
     * 校验发生在任何 DDL 执行之前，避免「先 DROP 再 CREATE」的修改链路因
     * 缺少 RETURNS 等语法错误把原函数删除后无法重建。
     *
     * @param function 待保存函数
     * @return 错误提示文案，{@code null} 表示通过
     */
    default String validateFunction(DBFunction function) {
        return validateRequiredReturn(this.getDialect(), function);
    }

    /**
     * MySQL 系与 Firebird 函数必须声明返回类型：缺少 RETURNS 时 MySQL 系解析器会直接报错
     * （PolarDB-X 为 PXC-4500 ERR_PARSER，expect RETURNS），Firebird 语法同样缺少返回类型。
     * <p>
     * PostgreSQL 等方言允许仅用 OUT 参数或 RETURNS TABLE 表达返回结构，不在此校验内。
     *
     * @param dialect  方言
     * @param function 待保存函数
     * @return 错误提示文案，{@code null} 表示通过
     */
    static String validateRequiredReturn(DBDialect dialect, DBFunction function) {
        if (dialect != DBDialect.MYSQL
                && dialect != DBDialect.MARIADB
                && dialect != DBDialect.POLARDBX
                && dialect != DBDialect.DOLT
                && dialect != DBDialect.FIREBIRD
                && dialect != DBDialect.IRIS) {
            return null;
        }
        DBRoutineParam returnParam = function == null ? null : function.getReturnParam();
        if (returnParam == null || StringUtil.isBlank(returnParam.getType())) {
            return ShellI18nHelper.functionReturnTypeRequired();
        }
        return null;
    }

    /**
     * 保存前规范化函数定义，承载方言特有修正
     *
     * @param function   待保存函数（参数列表需已写入）
     * @param definition 编辑器定义
     * @return 规范化后的定义
     */
    default String normalizeFunctionDefinition(DBFunction function, String definition) {
        if (this.getDialect() != DBDialect.POSTGRESQL && this.getDialect() != DBDialect.OPENGAUSS
                && this.getDialect() != DBDialect.KINGBASE && this.getDialect() != DBDialect.COCKROACHDB) {
            return definition;
        }
        List<DBRoutineParam> params = function.getParams();
        boolean hasOutputParam = params != null && params.stream()
                .anyMatch(param -> !param.isDeleted() && StringUtil.containsIgnoreCase(param.getMode(), "OUT"));
        if (this.getDialect() == DBDialect.OPENGAUSS) {
            return ShellOpenGaussHelper.normalizeFunctionBody(definition, hasOutputParam);
        }
        if (this.getDialect() == DBDialect.KINGBASE) {
            return ShellKingbaseHelper.normalizeFunctionBody(definition, hasOutputParam);
        }
        if (this.getDialect() == DBDialect.COCKROACHDB) {
            return ShellCockroachDBHelper.normalizeFunctionBody(definition, hasOutputParam);
        }
        return ShellPostgresqlHelper.normalizeFunctionBody(definition, hasOutputParam);
    }

    /**
     * 创建函数
     *
     * @param function 函数对象
     * @param <F>      函数类型
     * @return 方言回写的重载定位标识，不支持时返回 null
     */
    default <F extends DBFunction> String designCreateFunction(F function) {
        DBFunctionCreateParam<F> param = new DBFunctionCreateParam<>(this.dbName(), this.schema());
        param.setFunction(function);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().createFunction(param);
        return param.getSpecificName();
    }

    /**
     * 修改函数
     *
     * @param function 函数对象
     * @param <F>      函数类型
     */
    default <F extends DBFunction> void designAlertFunction(F function) {
        DBFunctionAlertParam<F> param = new DBFunctionAlertParam<>(this.dbName(), this.schema());
        param.setFunction(function);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().alertFunction(param);
    }

    /**
     * 生成创建预览 SQL
     *
     * @param param 创建参数
     * @return SQL
     */
    default String createFunctionSql(DBFunctionCreateParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, MysqlFunctionCreateSqlGenerator.class);
            case MARIADB -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, MariadbFunctionCreateSqlGenerator.class);
            case DOLT -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, DoltFunctionCreateSqlGenerator.class);
            case GREATSQL -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, GreatsqlFunctionCreateSqlGenerator.class);
            case OCEANBASE -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, OceanbaseFunctionCreateSqlGenerator.class);
            case POLARDBX -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, PolardbxFunctionCreateSqlGenerator.class);
            case POSTGRESQL -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, PostgresqlFunctionCreateSqlGenerator.class);
            case OPENGAUSS -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, OpenGaussFunctionCreateSqlGenerator.class);
            case KINGBASE -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, KingbaseFunctionCreateSqlGenerator.class);
            case COCKROACHDB -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, CockroachDBFunctionCreateSqlGenerator.class);
            case ORACLE -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, OracleFunctionCreateSqlGenerator.class);
            case SQLSERVER -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, SqlServerFunctionCreateSqlGenerator.class);
            case DB2 -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, Db2FunctionCreateSqlGenerator.class);
            case DAMENG -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, DamengFunctionCreateSqlGenerator.class);
            case FIREBIRD -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, FirebirdFunctionCreateSqlGenerator.class);
            case IRIS -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, IrisFunctionCreateSqlGenerator.class);
            case H2 -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, H2FunctionCreateSqlGenerator.class);
            case HSQLDB -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, HsqldbFunctionCreateSqlGenerator.class);
            case DERBY -> DBFunctionCreateSqlGenerator.generateSqlSingle(param, DerbyFunctionCreateSqlGenerator.class);
            default ->
                    throw new UnsupportedOperationException("Function create preview is not supported by " + this.getDialect());
        };
    }

    /**
     * 生成修改预览 SQL
     *
     * @param param 修改参数
     * @return SQL
     */
    default String alertFunctionSql(DBFunctionAlertParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, MysqlFunctionAlertSqlGenerator.class);
            case MARIADB -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, MariadbFunctionAlertSqlGenerator.class);
            case DOLT -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, DoltFunctionAlertSqlGenerator.class);
            case GREATSQL -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, GreatsqlFunctionAlertSqlGenerator.class);
            case OCEANBASE -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, OceanbaseFunctionAlertSqlGenerator.class);
            case POLARDBX -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, PolardbxFunctionAlertSqlGenerator.class);
            case POSTGRESQL -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, PostgresqlFunctionAlertSqlGenerator.class);
            case OPENGAUSS -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, OpenGaussFunctionAlertSqlGenerator.class);
            case KINGBASE -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, KingbaseFunctionAlertSqlGenerator.class);
            case COCKROACHDB -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, CockroachDBFunctionAlertSqlGenerator.class);
            case ORACLE -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, OracleFunctionAlertSqlGenerator.class);
            case SQLSERVER -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, SqlServerFunctionAlertSqlGenerator.class);
            case DB2 -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, Db2FunctionAlertSqlGenerator.class);
            case DAMENG -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, DamengFunctionAlertSqlGenerator.class);
            case FIREBIRD -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, FirebirdFunctionAlertSqlGenerator.class);
            case IRIS -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, IrisFunctionAlertSqlGenerator.class);
            case H2 -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, H2FunctionAlertSqlGenerator.class);
            case HSQLDB -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, HsqldbFunctionAlertSqlGenerator.class);
            case DERBY -> DBFunctionAlertSqlGenerator.generateSqlSingle(param, DerbyFunctionAlertSqlGenerator.class);
            default ->
                    throw new UnsupportedOperationException("Function alert preview is not supported by " + this.getDialect());
        };
    }
}
