package cn.oyzh.easyshell.qa.routine;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.object.MariadbFunction;
import cn.oyzh.easyshell.mariadb.object.MariadbProcedure;
import cn.oyzh.easyshell.mariadb.object.MariadbRoutineParam;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseFunction;
import cn.oyzh.easyshell.kingbase.object.KingbaseProcedure;
import cn.oyzh.easyshell.kingbase.object.KingbaseRoutineParam;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlFunction;
import cn.oyzh.easyshell.mysql.object.MysqlProcedure;
import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleProcedure;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlFunction;
import cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseColumnUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 函数/过程参数与返回值深入矩阵 · 真库。
 *
 * <p>覆盖参数新增、类型/长度/名称变更、删除、设计页删除共享参数快照、返回值类型/长度/名称变更、定义变更、
 * 过程参数生命周期、MySQL/MariaDB 字符串参数「带字符集/排序规则但不填长度」的默认长度回退，
 * 以及 DB2 同名重载的 SPECIFIC NAME 精确定位。各方言按能力分流，
 * 不支持的场景显式 SKIP 并给出原因。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class RoutineParamLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        ShellKingbaseColumnUtil.init();
        ShellPostgresqlColumnUtil.init();
        ShellMysqlColumnUtil.init();
        ShellMariadbColumnUtil.init();
        ShellSqlServerColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellOracleColumnUtil.init();
        ShellDamengColumnUtil.init();
    }

    @Test
    public void postgresqlParamScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres@2026", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_routine_param_live";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("pg-param", DBDialect.POSTGRESQL,
                    client, ep.database, schema, "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, ep.database, schema), matrix);
            System.out.println(matrix.render());
            assertFalse("PG 函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void kingbaseParamScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "Kingbase@2026", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_routine_param_live";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("kingbase-param", DBDialect.KINGBASE,
                    client, ep.database, schema, "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, ep.database, schema), matrix);
            System.out.println(matrix.render());
            assertFalse("Kingbase 函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void mysqlParamScenarios() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql@2026", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_routine_param_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            DbDriver driver = new SimpleLiveDbDriver("mysql-param", DBDialect.MYSQL,
                    client, database, null, "`");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, database, null), matrix);
            System.out.println(matrix.render());
            assertFalse("MySQL 函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void mariadbParamScenarios() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mariadb@2026", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_routine_param_live";
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            DbDriver driver = new SimpleLiveDbDriver("mariadb-param", DBDialect.MARIADB,
                    client, database, null, "`");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, database, null), matrix);
            System.out.println(matrix.render());
            assertFalse("MariaDB 函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void sqlServerParamScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "easyshell@2026", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_routine_param_live";
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema,
                    "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("sqlserver-param", DBDialect.SQLSERVER,
                    client, ep.database, schema, "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, ep.database, schema), matrix);
            System.out.println(matrix.render());
            assertFalse("SQLServer 函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema);
        }
    }

    @Test
    public void db2ParamScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "easyshell", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "QA_ROUTINE_PARAM_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("db2-param", DBDialect.DB2,
                    client, ep.database, schema, "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, ep.database, schema), matrix);
            System.out.println(matrix.render());
            assertFalse("DB2 函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null, "DROP SCHEMA " + schema + " RESTRICT");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            close(client, ep.database, null);
        }
    }

    @Test
    public void oracleParamScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "easyshell@2026", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            DbDriver driver = new SimpleLiveDbDriver("oracle-param", DBDialect.ORACLE,
                    client, ep.database, ep.user.toUpperCase(Locale.ROOT), "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, ep.database, ep.user.toUpperCase(Locale.ROOT)), matrix);
            System.out.println(matrix.render());
            assertFalse("Oracle 函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengParamScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", "SYSDBA001", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            DbDriver driver = new SimpleLiveDbDriver("dameng-param", DBDialect.DAMENG,
                    client, ep.database, ep.user.toUpperCase(Locale.ROOT), "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(new Lane(driver, client, ep.database, ep.user.toUpperCase(Locale.ROOT)), matrix);
            System.out.println(matrix.render());
            assertFalse("达梦函数过程参数矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, null);
        }
    }

    // ---------- 场景 ----------

    private void run(Lane l, CoverageMatrix matrix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        String fn = "QA_PAR_FN_" + suffix;
        String strFn = "QA_PAR_STR_" + suffix;
        String charFn = "QA_PAR_CHAR_" + suffix;
        String retFn = "QA_PAR_RET_" + suffix;
        String retLenFn = "QA_PAR_RETLEN_" + suffix;
        String outFn = "QA_PAR_OUT_" + suffix;
        String uiFn = "QA_PAR_UI_" + suffix;
        String proc = "QA_PAR_PROC_" + suffix;
        String audit = "QA_PAR_AUDIT_" + suffix;
        String a = name(l, "A");
        String b = name(l, "B");
        String renamed = name(l, "RENAMED");
        String longText = "0123456789012345678901234567890123456789";

        final RunState st = new RunState();
        st.fnParams = new ArrayList<>(List.of(param(l, a, intType(l), null)));
        st.fnRet = ret(l, intType(l), null);
        st.strParams = new ArrayList<>(List.of(param(l, a, strType(l), 10)));
        st.strRet = ret(l, strType(l), 60);
        st.procParams = new ArrayList<>(List.of(procedureParam(l, a, intType(l), null)));

        l.execute("CREATE TABLE " + auditRef(l, audit) + " (V INT)");

        check(l, matrix, "function-create-in-param", "创建单参数函数并真实调用", () -> {
            createFunction(l, fn, st.fnParams, st.fnRet, functionBody(l, a + " + 1"), null);
            assertNotNull("新建函数未回读", findFunction(l, fn));
            ScenarioAssert.equals(6L, callFunction(l, fn, "5"), "单参数函数调用结果不正确");
        });

        check(l, matrix, "function-add-param", "新增第二参数后调用新签名", () -> {
            List<DBRoutineParam> next = new ArrayList<>(st.fnParams);
            DBRoutineParam added = param(l, b, intType(l), null);
            added.setCreated(true);
            next.add(added);
            DBRoutineParam nextRet = ret(l, intType(l), null);
            alterFunction(l, fn, next, nextRet, functionBody(l, a + " + " + b), st.fnParams, st.fnRet, null);
            next.get(next.size() - 1).setCreated(false);
            st.fnParams = next;
            st.fnRet = nextRet;
            ScenarioAssert.equals(12L, callFunction(l, fn, "5,7"), "新增参数后函数调用结果不正确");
        });

        check(l, matrix, "function-change-param-type", "参数与返回类型改为大整数", () -> {
            List<DBRoutineParam> next = copyParams(l, st.fnParams);
            for (DBRoutineParam p : next) {
                if (!p.isDeleted()) {
                    p.setType(bigType(l));
                    p.setSize(null);
                }
            }
            DBRoutineParam nextRet = ret(l, bigType(l), null);
            alterFunction(l, fn, next, nextRet, functionBody(l, a + " + " + b), st.fnParams, st.fnRet, null);
            st.fnParams = next;
            st.fnRet = nextRet;
            ScenarioAssert.equals(5000000007L, callFunction(l, fn, "5000000000,7"), "参数/返回值类型变更未生效");
        });

        check(l, matrix, "function-rename-param", "参数改名后函数体按新名字生效", () -> {
            List<DBRoutineParam> next = copyParams(l, st.fnParams);
            next.get(0).setName(renamed);
            DBRoutineParam nextRet = ret(l, bigType(l), null);
            alterFunction(l, fn, next, nextRet, functionBody(l, renamed + " + " + b), st.fnParams, st.fnRet, null);
            st.fnParams = next;
            st.fnRet = nextRet;
            ScenarioAssert.equals(16L, callFunction(l, fn, "9,7"), "参数改名未生效");
        });

        check(l, matrix, "function-delete-param", "删除参数后按旧签名调用失败、新签名成功", () -> {
            List<DBRoutineParam> next = copyParams(l, st.fnParams);
            next.get(1).setDeleted(true);
            DBRoutineParam nextRet = ret(l, bigType(l), null);
            alterFunction(l, fn, next, nextRet, functionBody(l, renamed + " + 1"), st.fnParams, st.fnRet, null);
            st.fnParams = next;
            st.fnRet = nextRet;
            ScenarioAssert.equals(10L, callFunction(l, fn, "9"), "参数删除后函数调用结果不正确");
            assertFalse("旧的两参数签名仍可调用", canCall(l, fn, "9,7"));
        });

        check(l, matrix, "function-definition-change", "定义变更后返回值按新表达式计算", () -> {
            List<DBRoutineParam> next = copyParams(l, st.fnParams);
            DBRoutineParam nextRet = ret(l, bigType(l), null);
            alterFunction(l, fn, next, nextRet, functionBody(l, renamed + " * 2"), st.fnParams, st.fnRet, null);
            st.fnParams = next;
            st.fnRet = nextRet;
            ScenarioAssert.equals(18L, callFunction(l, fn, "9"), "函数定义变更未生效");
        });

        if (l.dialect == DBDialect.POSTGRESQL || l.dialect == DBDialect.KINGBASE) {
            check(l, matrix, "function-delete-param-design-snapshot",
                    "设计页删除参数对象后保存不会回显", () -> {
                        createFunction(l, uiFn,
                                List.of(param(l, a, bigType(l), null), param(l, b, intType(l), null)),
                                ret(l, bigType(l), null), functionBody(l, a + " + " + b), null);
                        DBFunctionSelectParam select = new DBFunctionSelectParam(l.database, l.schema, uiFn);
                        select.setFull(true);
                        DBFunction original = l.client.selectFunctions(select).get(0);
                        List<DBRoutineParam> params = mutableParams(l, original);
                        DBFunction temp = newFunction(l, uiFn, params, ret(l, bigType(l), null),
                                functionBody(l, a + " + 1"), null);
                        // 模拟设计页：编辑参数与原函数共享对象，删除标记直接写在共享对象上
                        original.setParams(params);
                        params.get(1).setDeleted(true);
                        ShellFunctionTarget snapshotTarget = (ShellFunctionTarget) Proxy.newProxyInstance(
                                ShellFunctionTarget.class.getClassLoader(),
                                new Class<?>[]{ShellFunctionTarget.class},
                                (proxy, method, args) -> switch (method.getName()) {
                                    case "newRoutineParam" -> l.dialect == DBDialect.KINGBASE
                                            ? new KingbaseRoutineParam() : new PostgresqlRoutineParam();
                                    case "newReturnParam" -> l.dialect == DBDialect.KINGBASE
                                            ? new KingbaseRoutineParam() : new PostgresqlRoutineParam();
                                    case "supportRoutineParams" -> true;
                                    case "getDialect" -> l.dialect;
                                    case "applyOriginalFunctionParams" ->
                                            InvocationHandler.invokeDefault(proxy, method, args);
                                    default -> method.isDefault()
                                            ? InvocationHandler.invokeDefault(proxy, method, args)
                                            : null;
                                });
                        snapshotTarget.applyOriginalFunctionParams(temp, original);

                        DBFunctionAlertParam alert = new DBFunctionAlertParam<>(l.database, l.schema);
                        alert.setFunction(temp);
                        l.client.alertFunction(alert);

                        List<DBRoutineParam> reloaded = mutableParams(l, l.client.selectFunctions(select).get(0));
                        ScenarioAssert.equals(1, reloaded.size(), "删除的参数保存后又回显");
                        ScenarioAssert.equals(10L, callFunction(l, uiFn, "9"), "删除后函数结果不正确");
                    });
        } else {
            ScenarioAssert.skip(l.driver, matrix, "function-delete-param-design-snapshot", "capability",
                    "该方言不存在 PostgreSQL 重建函数签名场景");
        }

        if (l.dialect == DBDialect.ORACLE) {
            ScenarioAssert.skip(l.driver, matrix, "function-change-param-length", "capability",
                    "Oracle PL/SQL 例程形参不允许长度约束");
        } else {
            check(l, matrix, "function-change-param-length", "参数长度由 10 扩到 60 后长字符串可传入", () -> {
                createFunction(l, strFn, st.strParams, st.strRet, functionBody(l, a), null);
                ScenarioAssert.equals("abc", callFunction(l, strFn, "'abc'"), "短字符串函数调用失败");
                List<DBRoutineParam> next = copyParams(l, st.strParams);
                next.get(0).setType(strType(l));
                next.get(0).setSize(60);
                DBRoutineParam nextRet = ret(l, strType(l), 60);
                alterFunction(l, strFn, next, nextRet, functionBody(l, a), st.strParams, st.strRet, null);
                st.strParams = next;
                st.strRet = nextRet;
                ScenarioAssert.equals(longText, callFunction(l, strFn, "'" + longText + "'"), "参数长度扩展未生效");
            });
        }

        if (l.dialect == DBDialect.MYSQL || l.dialect == DBDialect.MARIADB) {
            check(l, matrix, "function-param-charset-default-size", "字符串参数带字符集/排序规则但未填长度时可创建并调用", () -> {
                DBRoutineParam charParam = param(l, a, strType(l), null);
                charParam.setCharset("UTF8MB4");
                charParam.setCollation("UTF8MB4_GENERAL_CI");
                charParam.initStatus();
                createFunction(l, charFn, List.of(charParam), ret(l, strType(l), 60), functionBody(l, a), null);
                ScenarioAssert.equals("abc", callFunction(l, charFn, "'abc'"), "带字符集参数的字符串函数调用失败");
            });
        } else {
            ScenarioAssert.skip(l.driver, matrix, "function-param-charset-default-size", "capability",
                    "该方言不使用 MySQL/MariaDB 的字符集/排序规则例程参数语法");
        }

        check(l, matrix, "function-return-type-change", "返回值类型由整型改为大整数", () -> {
            List<DBRoutineParam> none = List.of();
            DBRoutineParam first = ret(l, intType(l), null);
            createFunction(l, retFn, none, first, functionBody(l, "1"), null);
            ScenarioAssert.equals(1L, callFunction(l, retFn, ""), "初始函数调用失败");
            DBRoutineParam next = ret(l, bigType(l), null);
            alterFunction(l, retFn, List.of(), next, functionBody(l, "5000000000"), List.of(), first, null);
            ScenarioAssert.equals(5000000000L, callFunction(l, retFn, ""), "返回值类型变更未生效");
        });

        if (l.dialect == DBDialect.ORACLE) {
            ScenarioAssert.skip(l.driver, matrix, "function-return-length-change", "capability",
                    "Oracle PL/SQL 函数返回类型不允许长度约束");
        } else {
            check(l, matrix, "function-return-length-change", "返回值长度由 10 扩到 60 后长字符串可返回", () -> {
                DBRoutineParam first = ret(l, strType(l), 10);
                createFunction(l, retLenFn, List.of(), first, functionBody(l, "'abc'"), null);
                ScenarioAssert.equals("abc", callFunction(l, retLenFn, ""), "初始字符串返回失败");
                DBRoutineParam next = ret(l, strType(l), 60);
                alterFunction(l, retLenFn, List.of(), next, functionBody(l, "'" + longText + "'"), List.of(), first, null);
                ScenarioAssert.equals(longText, callFunction(l, retLenFn, ""), "返回值长度变更未生效");
            });
        }

        if (l.dialect == DBDialect.POSTGRESQL || l.dialect == DBDialect.KINGBASE) {
            st.outParams = new ArrayList<>(List.of(param(l, a, intType(l), null)));
            st.outRet = ret(l, intType(l), null);
            check(l, matrix, "function-param-mode-change", "PG 输入参数改为 OUT 参数后无参调用", () -> {
                createFunction(l, outFn, st.outParams, st.outRet, functionBody(l, a + " + 1"), null);
                ScenarioAssert.equals(6L, callFunction(l, outFn, "5"), "OUT 变更前函数调用失败");
                List<DBRoutineParam> next = copyParams(l, st.outParams);
                next.get(0).setMode("OUT");
                next.get(0).setName(name(l, "RESULT"));
                DBRoutineParam nextRet = ret(l, intType(l), null);
                alterFunction(l, outFn, next, nextRet, "BEGIN " + name(l, "RESULT") + " := 7; END;", st.outParams, st.outRet, null);
                st.outParams = next;
                st.outRet = nextRet;
                ScenarioAssert.equals(7L, callFunction(l, outFn, ""), "IN 改 OUT 后调用结果不正确");
            });
            check(l, matrix, "function-return-param-name-change", "PG OUT 参数改名后仍可调用", () -> {
                List<DBRoutineParam> next = copyParams(l, st.outParams);
                next.get(0).setName(name(l, "VALUE2"));
                DBRoutineParam nextRet = ret(l, intType(l), null);
                alterFunction(l, outFn, next, nextRet, "BEGIN " + name(l, "VALUE2") + " := 9; END;", st.outParams, st.outRet, null);
                st.outParams = next;
                st.outRet = nextRet;
                ScenarioAssert.equals(9L, callFunction(l, outFn, ""), "OUT 参数改名后调用结果不正确");
            });
        } else {
            for (String scenario : List.of("function-param-mode-change", "function-return-param-name-change")) {
                ScenarioAssert.skip(l.driver, matrix, scenario, "capability",
                        "该函数方言不支持在 SQL 调用中直接改写参数模式/OUT 参数名");
            }
        }

        check(l, matrix, "procedure-param-lifecycle", "过程参数新增/改名/删除均真实写入审计表", () -> {
            createProcedure(l, proc, st.procParams, a, audit);
            truncate(l, audit);
            callProcedure(l, proc, "5");
            ScenarioAssert.equals(5L, auditValue(l, audit), "单参数过程写入不正确");

            List<DBRoutineParam> next = copyParams(l, st.procParams);
            DBRoutineParam added = procedureParam(l, b, intType(l), null);
            added.setCreated(true);
            next.add(added);
            alterProcedure(l, proc, next, a + " + " + b, st.procParams, audit);
            next.get(next.size() - 1).setCreated(false);
            st.procParams = next;
            truncate(l, audit);
            callProcedure(l, proc, "5,7");
            ScenarioAssert.equals(12L, auditValue(l, audit), "过程新增参数后写入不正确");

            next = copyParams(l, st.procParams);
            next.get(0).setName(renamed);
            alterProcedure(l, proc, next, renamed + " + " + b, st.procParams, audit);
            st.procParams = next;
            truncate(l, audit);
            callProcedure(l, proc, "9,7");
            ScenarioAssert.equals(16L, auditValue(l, audit), "过程参数改名后写入不正确");

            next = copyParams(l, st.procParams);
            next.get(1).setDeleted(true);
            alterProcedure(l, proc, next, renamed, st.procParams, audit);
            st.procParams = next;
            truncate(l, audit);
            callProcedure(l, proc, "9");
            ScenarioAssert.equals(9L, auditValue(l, audit), "过程删除参数后写入不正确");
        });

        boolean pgFamily = l.dialect == DBDialect.POSTGRESQL || l.dialect == DBDialect.KINGBASE;
        boolean overloadFunctionSupported = l.dialect == DBDialect.DB2 || pgFamily;
        String functionOverloadScene = pgFamily
                ? "pg-overload-identity-oid" : "db2-overload-specific-name";
        if (overloadFunctionSupported) {
            check(l, matrix, functionOverloadScene, "同名函数重载按定位标识精确定位/修改/删除", () -> {
                String over = "QA_PAR_OVL_" + suffix;
                List<DBRoutineParam> intParams = List.of(param(l, a, intType(l), null));
                List<DBRoutineParam> bigParams = List.of(param(l, a, bigType(l), null));
                createFunction(l, over, intParams, ret(l, intType(l), null), functionBody(l, a + " + 1"), null);
                createFunction(l, over, bigParams, ret(l, intType(l), null), functionBody(l, a + " + 2"), null);
                DBFunctionSelectParam select = new DBFunctionSelectParam(l.database, l.schema, over);
                // 必须走 full 回读，否则目录列表只有名字/定位标识，没有参数和定义
                select.setFull(true);
                List<DBFunction> overloads = l.client.selectFunctions(select);
                assertEquals("同名重载数量不正确", 2, overloads.size());
                DBFunction target = null;
                for (DBFunction f : overloads) {
                    if (f instanceof DBRoutine rs && rs.getDefinition() != null
                            && rs.getDefinition().contains(" + 1")) {
                        target = f;
                        break;
                    }
                }
                assertNotNull("未找到整型重载", target);
                String specific = ((DBRoutine) target).getSpecificName();
                assertNotNull("重载未回读定位标识", specific);

                DBFunctionAlertParam<DBFunction> alert = new DBFunctionAlertParam<>(l.database, l.schema);
                alert.setFunction(newFunction(l, over,
                        List.of(param(l, a, intType(l), null)), ret(l, intType(l), null),
                        functionBody(l, a + " + 10"), specific));
                l.client.alertFunction(alert);
                ScenarioAssert.equals(15L, callFunction(l, over, "5"), "定位标识修改未命中整型重载");

                // 重建后 OID 会变化，重新按定义定位整型重载
                DBFunction reloaded = null;
                for (DBFunction f : l.client.selectFunctions(select)) {
                    if (f instanceof DBRoutine rs && rs.getDefinition() != null
                            && rs.getDefinition().contains(" + 10")) {
                        reloaded = f;
                        break;
                    }
                }
                assertNotNull("重建后未找到整型重载", reloaded);
                String newSpecific = ((DBRoutine) reloaded).getSpecificName();
                l.client.dropFunction(newFunction(l, over, List.of(),
                        ret(l, intType(l), null), "RETURN 0", newSpecific));
                assertNull("按定位标识删除后重载仍存在", findBySpecific(l, over, newSpecific));
                ScenarioAssert.equals(7L, callFunction(l, over, "CAST(5 AS BIGINT)"), "删除整型重载影响了 BIGINT 重载");
            });
        } else {
            ScenarioAssert.skip(l.driver, matrix, "db2-overload-specific-name", "capability",
                    "该方言没有 DB2 SPECIFIC NAME 重载定位契约");
        }
        if (!pgFamily) {
            ScenarioAssert.skip(l.driver, matrix, "pg-overload-identity-oid", "capability",
                    "该方言没有 PostgreSQL OID 重载定位契约");
        }

        if (pgFamily) {
            check(l, matrix, "pg-procedure-overload-identity-oid", "同名过程重载按定位标识精确定位/修改/删除", () -> {
                String over = "QA_PRO_OVL_" + suffix;
                List<DBRoutineParam> intParams = List.of(procedureParam(l, a, intType(l), null));
                List<DBRoutineParam> bigParams = List.of(procedureParam(l, a, bigType(l), null));
                createProcedure(l, over, intParams, a + " + 1", audit);
                createProcedure(l, over, bigParams, a + " + 2", audit);
                DBProcedureSelectParam select = new DBProcedureSelectParam(l.database, l.schema, over);
                select.setFull(true);
                List<DBProcedure> overloads = l.client.selectProcedures(select);
                assertEquals("同名过程重载数量不正确", 2, overloads.size());
                DBProcedure target = null;
                for (DBProcedure p : overloads) {
                    if (p instanceof DBRoutine rs && rs.getDefinition() != null
                            && rs.getDefinition().contains(" + 1")) {
                        target = p;
                        break;
                    }
                }
                assertNotNull("未找到整型过程重载", target);
                String specific = ((DBRoutine) target).getSpecificName();
                assertNotNull("过程重载未回读定位标识", specific);

                DBProcedureAlertParam<DBProcedure> alert = new DBProcedureAlertParam<>(l.database, l.schema);
                DBProcedure temp = newProcedure(l, over,
                        List.of(procedureParam(l, a, intType(l), null)), procedureBody(l, a + " + 10", audit));
                ((DBRoutine) temp).setSpecificName(specific);
                alert.setProcedure(temp);
                l.client.alertProcedure(alert);
                truncate(l, audit);
                callProcedure(l, over, "5");
                ScenarioAssert.equals(15L, auditValue(l, audit), "定位标识修改未命中整型过程重载");

                // 重建后 OID 会变化，重新按定义定位整型过程重载
                DBProcedure reloaded = null;
                for (DBProcedure p : l.client.selectProcedures(select)) {
                    if (p instanceof DBRoutine rs && rs.getDefinition() != null
                            && rs.getDefinition().contains(" + 10")) {
                        reloaded = p;
                        break;
                    }
                }
                assertNotNull("重建后未找到整型过程重载", reloaded);
                String newSpecific = ((DBRoutine) reloaded).getSpecificName();
                DBProcedure drop = newProcedure(l, over, List.of(), procedureBody(l, "0", audit));
                ((DBRoutine) drop).setSpecificName(newSpecific);
                l.client.dropProcedure(drop);
                assertNull("按定位标识删除后过程重载仍存在", findProcedureBySpecific(l, over, newSpecific));
                truncate(l, audit);
                callProcedure(l, over, "CAST(5 AS BIGINT)");
                ScenarioAssert.equals(7L, auditValue(l, audit), "删除整型重载影响了 BIGINT 重载");
            });
        } else {
            ScenarioAssert.skip(l.driver, matrix, "pg-procedure-overload-identity-oid", "capability",
                    "该方言没有 PostgreSQL OID 重载定位契约");
        }

        if (pgFamily) {
            check(l, matrix, "pg-create-overload-identity-oid", "新建重载后回读标识精确命中新对象", () -> {
                String over = "QA_PAR_NEW_OVL_" + suffix;
                String first = createFunction(l, over, List.of(param(l, a, intType(l), null)),
                        ret(l, intType(l), null), functionBody(l, a + " + 1"), null);
                String second = createFunction(l, over, List.of(param(l, a, bigType(l), null)),
                        ret(l, intType(l), null), functionBody(l, a + " + 2"), null);
                assertNotNull("新建函数未回写 OID", first);
                assertNotNull("新建重载函数未回写 OID", second);
                assertFalse("两个重载回写了相同标识", first.equalsIgnoreCase(second));

                DBFunctionSelectParam select = new DBFunctionSelectParam(l.database, l.schema, over);
                select.setSpecificName(second);
                select.setFull(true);
                DBFunction created = l.client.selectFunction(select);
                assertNotNull("按回写 OID 未找到新函数", created);
                assertEquals("回写 OID 指向了错误重载", second, ((DBRoutine) created).getSpecificName());
                assertTrue("回写 OID 未命中刚创建的重载",
                        ((DBRoutine) created).getDefinition().contains(" + 2"));

                String procOver = "QA_PRO_NEW_OVL_" + suffix;
                String procFirst = createProcedure(l, procOver,
                        List.of(procedureParam(l, a, intType(l), null)), a + " + 1", audit);
                String procSecond = createProcedure(l, procOver,
                        List.of(procedureParam(l, a, bigType(l), null)), a + " + 2", audit);
                assertNotNull("新建过程未回写 OID", procFirst);
                assertNotNull("新建重载过程未回写 OID", procSecond);
                assertFalse("两个过程重载回写了相同标识", procFirst.equalsIgnoreCase(procSecond));

                DBProcedureSelectParam procSelect = new DBProcedureSelectParam(l.database, l.schema, procOver);
                procSelect.setSpecificName(procSecond);
                procSelect.setFull(true);
                DBProcedure procCreated = l.client.selectProcedure(procSelect);
                assertNotNull("按回写 OID 未找到新过程", procCreated);
                assertEquals("过程回写 OID 指向了错误重载", procSecond, ((DBRoutine) procCreated).getSpecificName());
                assertTrue("过程回写 OID 未命中刚创建的重载",
                        ((DBRoutine) procCreated).getDefinition().contains(" + 2"));
            });
        } else {
            ScenarioAssert.skip(l.driver, matrix, "pg-create-overload-identity-oid", "capability",
                    "该方言没有 PostgreSQL OID 重载定位契约");
        }

        for (String fnName : List.of(fn, strFn, charFn, retFn, retLenFn, outFn, uiFn,
                "QA_PAR_OVL_" + suffix, "QA_PAR_NEW_OVL_" + suffix)) {
            for (DBFunction f : l.client.selectFunctions(new DBFunctionSelectParam(l.database, l.schema, fnName))) {
                try {
                    l.client.dropFunction(f);
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
        }
        for (String procName : List.of(proc, "QA_PRO_OVL_" + suffix, "QA_PRO_NEW_OVL_" + suffix)) {
            for (DBProcedure procedure : l.client.selectProcedures(new DBProcedureSelectParam(l.database, l.schema, procName))) {
                try {
                    l.client.dropProcedure(procedure);
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
        }
        l.execute("DROP TABLE IF EXISTS " + auditRef(l, audit));
    }

    // ---------- 方言构造与调用 ----------

    private static DBFunction newFunction(Lane l, String name, List<DBRoutineParam> params,
                                          DBRoutineParam ret, String body, String specific) {
        DBFunction function = switch (l.dialect) {
            case POSTGRESQL -> new PostgresqlFunction();
            case KINGBASE -> new KingbaseFunction();
            case MYSQL -> new MysqlFunction();
            case MARIADB -> new MariadbFunction();
            case SQLSERVER -> new SqlServerFunction();
            case DB2 -> new Db2Function();
            case ORACLE -> new OracleFunction();
            case DAMENG -> new DamengFunction();
            default -> throw new IllegalStateException("未支持的函数方言: " + l.dialect);
        };
        function.setName(name);
        function.setDbName(l.database);
        function.setSchema(l.schema);
        function.setParams(params);
        function.setReturnParam(ret);
        DBRoutine schema = (DBRoutine) function;
        schema.setDefinition(body);
        if (specific != null) {
            schema.setSpecificName(specific);
        }
        if (l.dialect == DBDialect.MYSQL || l.dialect == DBDialect.MARIADB) {
            schema.setCharacteristic("DETERMINISTIC");
        }
        return function;
    }

    private static DBProcedure newProcedure(Lane l, String name, List<DBRoutineParam> params,
                                            String body) {
        DBProcedure procedure = switch (l.dialect) {
            case POSTGRESQL -> new PostgresqlProcedure();
            case KINGBASE -> new KingbaseProcedure();
            case MYSQL -> new MysqlProcedure();
            case MARIADB -> new MariadbProcedure();
            case SQLSERVER -> new SqlServerProcedure();
            case DB2 -> new Db2Procedure();
            case ORACLE -> new OracleProcedure();
            case DAMENG -> new DamengProcedure();
            default -> throw new IllegalStateException("未支持的过程方言: " + l.dialect);
        };
        procedure.setName(name);
        procedure.setDbName(l.database);
        procedure.setSchema(l.schema);
        procedure.setParams(params);
        ((DBRoutine) procedure).setDefinition(body);
        return procedure;
    }

    private static DBRoutineParam newParam(Lane l, boolean functionParam) {
        DBRoutineParam param = switch (l.dialect) {
            case POSTGRESQL -> new PostgresqlRoutineParam();
            case KINGBASE -> new KingbaseRoutineParam();
            case MYSQL -> new MysqlRoutineParam();
            case MARIADB -> new MariadbRoutineParam();
            case SQLSERVER -> new SqlServerRoutineParam();
            case DB2 -> new Db2RoutineParam();
            case ORACLE -> new OracleRoutineParam();
            case DAMENG -> new DamengRoutineParam();
            default -> throw new IllegalStateException("未支持的参数方言: " + l.dialect);
        };
        if (l.dialect == DBDialect.DB2 && param instanceof Db2RoutineParam db2) {
            db2.setFunctionParam(functionParam);
        }
        return param;
    }

    private static DBRoutineParam param(Lane l, String name, String type, Integer size) {
        DBRoutineParam param = newParam(l, true);
        param.setName(name);
        param.setType(type);
        param.setSize(size);
        param.setMode("IN");
        param.initStatus();
        return param;
    }

    private static DBRoutineParam procedureParam(Lane l, String name, String type, Integer size) {
        DBRoutineParam param = newParam(l, false);
        param.setName(name);
        param.setType(type);
        param.setSize(size);
        param.setMode("IN");
        param.initStatus();
        return param;
    }

    private static DBRoutineParam ret(Lane l, String type, Integer size) {
        DBRoutineParam param = newParam(l, true);
        param.setType(type);
        param.setSize(size);
        param.initStatus();
        return param;
    }

    private static String createFunction(Lane l, String name, List<DBRoutineParam> params,
                                         DBRoutineParam ret, String body, String specific) {
        DBFunctionCreateParam<DBFunction> param = new DBFunctionCreateParam<>(l.database, l.schema);
        param.setFunction(newFunction(l, name, params, ret, body, specific));
        l.client.createFunction(param);
        return param.getSpecificName();
    }

    private static void alterFunction(Lane l, String name, List<DBRoutineParam> params,
                                      DBRoutineParam ret, String body,
                                      List<DBRoutineParam> originalParams, DBRoutineParam originalRet,
                                      String specific) {
        DBFunctionAlertParam<DBFunction> param = new DBFunctionAlertParam<>(l.database, l.schema);
        DBFunction function = newFunction(l, name, params, ret, body, specific);
        applyOriginal(l, function, originalParams, originalRet);
        param.setFunction(function);
        l.client.alertFunction(param);
    }

    private static String createProcedure(Lane l, String name, List<DBRoutineParam> params,
                                          String body, String audit) {
        DBProcedureCreateParam<DBProcedure> param = new DBProcedureCreateParam<>(l.database, l.schema);
        param.setProcedure(newProcedure(l, name, params, procedureBody(l, body, audit)));
        l.client.createProcedure(param);
        return param.getSpecificName();
    }

    private static void alterProcedure(Lane l, String name, List<DBRoutineParam> params,
                                       String body, List<DBRoutineParam> originalParams, String audit) {
        DBProcedureAlertParam<DBProcedure> param = new DBProcedureAlertParam<>(l.database, l.schema);
        DBProcedure procedure = newProcedure(l, name, params, procedureBody(l, body, audit));
        procedure.setOriginalParams(snapshotParams(l, originalParams));
        param.setProcedure(procedure);
        l.client.alertProcedure(param);
    }

    private static List<DBRoutineParam> copyParams(Lane l, List<DBRoutineParam> source) {
        List<DBRoutineParam> result = new ArrayList<>();
        for (DBRoutineParam p : source) {
            DBRoutineParam copy = newParam(l, true);
            copy.copyParam(p);
            copy.setName(p.getName());
            copy.setMode(p.getMode());
            copy.setDeleted(p.isDeleted());
            copy.initStatus();
            result.add(copy);
        }
        return result;
    }

    private static List<DBRoutineParam> snapshotParams(Lane l, List<DBRoutineParam> source) {
        List<DBRoutineParam> result = new ArrayList<>();
        for (DBRoutineParam p : source) {
            if (p.isDeleted() || p.isCreated()) {
                continue;
            }
            DBRoutineParam copy = newParam(l, true);
            copy.copyParam(p);
            copy.setName(p.getName());
            copy.setMode(p.getMode());
            copy.setDeleted(false);
            copy.setCreated(false);
            copy.initStatus();
            result.add(copy);
        }
        return result;
    }

    private static void applyOriginal(Lane l, DBFunction target,
                                      List<DBRoutineParam> originalParams, DBRoutineParam originalRet) {
        target.setOriginalParams(snapshotParams(l, originalParams));
        if (originalRet != null) {
            DBRoutineParam copy = newParam(l, true);
            copy.copyParam(originalRet);
            copy.initStatus();
            target.setOriginalReturnParam(copy);
        }
    }

    private static List<DBRoutineParam> mutableParams(Lane l, DBRoutine routine) {
        List<DBRoutineParam> value = routine.getParams();
        List<DBRoutineParam> result = new ArrayList<>();
        for (Object item : value) {
            if (item instanceof DBRoutineParam param) {
                result.add(param);
            }
        }
        return result;
    }

    private static DBFunction findFunction(Lane l, String name) {
        return l.client.selectFunction(new DBFunctionSelectParam(l.database, l.schema, name));
    }

    private static DBFunction findBySpecific(Lane l, String name, String specific) {
        for (DBFunction function : l.client.selectFunctions(new DBFunctionSelectParam(l.database, l.schema, name))) {
            if (function instanceof DBRoutine rs && specific.equalsIgnoreCase(rs.getSpecificName())) {
                return function;
            }
        }
        return null;
    }

    private static DBProcedure findProcedure(Lane l, String name) {
        return l.client.selectProcedure(new DBProcedureSelectParam(l.database, l.schema, name));
    }

    private static DBProcedure findProcedureBySpecific(Lane l, String name, String specific) {
        for (DBProcedure procedure : l.client.selectProcedures(new DBProcedureSelectParam(l.database, l.schema, name))) {
            if (procedure instanceof DBRoutine rs && specific.equalsIgnoreCase(rs.getSpecificName())) {
                return procedure;
            }
        }
        return null;
    }

    private static Object callFunction(Lane l, String name, String args) {
        String sql = switch (l.dialect) {
            case POSTGRESQL, KINGBASE -> "SELECT \"" + l.schema + "\".\"" + name + "\"(" + args + ") AS \"V\"";
            case SQLSERVER -> "SELECT [" + l.schema + "].[" + name + "](" + args + ") AS V";
            case MYSQL, MARIADB -> "SELECT `" + l.database + "`.`" + name + "`(" + args + ") AS V";
            case ORACLE, DAMENG -> "SELECT \"" + l.schema + "\".\"" + name + "\"(" + args + ") AS \"V\" FROM DUAL";
            case DB2 -> "SELECT " + l.schema + "." + name + "(" + args + ") AS \"V\" FROM SYSIBM.SYSDUMMY1";
            default -> throw new IllegalStateException("未支持的调用方言: " + l.dialect);
        };
        return scalar(l.driver, sql);
    }

    private static boolean canCall(Lane l, String name, String args) {
        try {
            callFunction(l, name, args);
            return true;
        } catch (Throwable ex) {
            return false;
        }
    }

    private static void callProcedure(Lane l, String name, String args) {
        String sql = switch (l.dialect) {
            case POSTGRESQL, KINGBASE -> "CALL \"" + l.schema + "\".\"" + name + "\"(" + args + ")";
            case SQLSERVER -> "EXEC [" + l.schema + "].[" + name + "]" + (args.isBlank() ? "" : " " + args);
            case MYSQL, MARIADB -> "CALL `" + l.database + "`.`" + name + "`(" + args + ")";
            case ORACLE, DAMENG -> "CALL \"" + l.schema + "\".\"" + name + "\"(" + args + ")";
            case DB2 -> "CALL " + l.schema + "." + name + "(" + args + ")";
            default -> throw new IllegalStateException("未支持的过程调用方言: " + l.dialect);
        };
        l.execute(sql);
    }

    private static String functionBody(Lane l, String expression) {
        return switch (l.dialect) {
            case POSTGRESQL, KINGBASE, ORACLE, DAMENG -> "BEGIN\n RETURN " + expression + ";\nEND;";
            case MYSQL, MARIADB, SQLSERVER -> "RETURN " + expression + ";";
            case DB2 -> "RETURN " + expression;
            default -> throw new IllegalStateException("未支持的函数体方言: " + l.dialect);
        };
    }

    private static String procedureBody(Lane l, String expression, String audit) {
        String ref = auditRef(l, audit);
        return switch (l.dialect) {
            case POSTGRESQL, KINGBASE, ORACLE, DAMENG -> "BEGIN INSERT INTO " + ref + " (V) VALUES (" + expression + "); END;";
            case MYSQL, MARIADB, SQLSERVER -> "INSERT INTO " + ref + " (V) VALUES (" + expression + ");";
            case DB2 -> "INSERT INTO " + ref + " (V) VALUES (" + expression + ")";
            default -> throw new IllegalStateException("未支持的过程体方言: " + l.dialect);
        };
    }

    private static String auditRef(Lane l, String audit) {
        return switch (l.dialect) {
            case POSTGRESQL, KINGBASE, SQLSERVER -> l.quote + l.schema + l.quote + "." + l.quote + audit + l.quote;
            case MYSQL, MARIADB -> "`" + l.database + "`.`" + audit + "`";
            case ORACLE, DAMENG -> "\"" + l.schema + "\".\"" + audit.toUpperCase(Locale.ROOT) + "\"";
            case DB2 -> l.schema + "." + audit;
            default -> throw new IllegalStateException("未支持的审计表方言: " + l.dialect);
        };
    }

    private static void truncate(Lane l, String audit) {
        l.execute("DELETE FROM " + auditRef(l, audit));
    }

    private static Object auditValue(Lane l, String audit) {
        return scalar(l.driver, "SELECT MAX(V) AS \"V\" FROM " + auditRef(l, audit));
    }

    private static String name(Lane l, String base) {
        if (l.dialect == DBDialect.SQLSERVER) {
            return "@" + base.toLowerCase(Locale.ROOT);
        }
        return l.dialect == DBDialect.POSTGRESQL || l.dialect == DBDialect.KINGBASE || l.dialect == DBDialect.MYSQL
                || l.dialect == DBDialect.MARIADB
                ? base.toLowerCase(Locale.ROOT) : base.toUpperCase(Locale.ROOT);
    }

    private static String intType(Lane l) {
        return switch (l.dialect) {
            case POSTGRESQL, KINGBASE -> "integer";
            case ORACLE -> "INTEGER";
            case DAMENG -> "INT";
            default -> "INT";
        };
    }

    private static String bigType(Lane l) {
        return switch (l.dialect) {
            case POSTGRESQL, KINGBASE -> "bigint";
            case ORACLE -> "NUMBER";
            default -> "BIGINT";
        };
    }

    private static String strType(Lane l) {
        return switch (l.dialect) {
            case POSTGRESQL, KINGBASE -> "varchar";
            case ORACLE -> "VARCHAR2";
            case DAMENG -> "VARCHAR";
            default -> "VARCHAR";
        };
    }

    private static void check(Lane l, CoverageMatrix matrix, String scenario, String step, ThrowingRunnable body) {
        ScenarioAssert.check(l.driver, matrix, scenario, step, () -> {
            try {
                body.run();
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    // ---------- 设施 ----------

    private static final class RunState {
        private List<DBRoutineParam> fnParams;
        private DBRoutineParam fnRet;
        private List<DBRoutineParam> strParams;
        private DBRoutineParam strRet;
        private List<DBRoutineParam> procParams;
        private List<DBRoutineParam> outParams;
        private DBRoutineParam outRet;
    }

    private static final class Lane {
        private final DbDriver driver;
        private final DBClient client;
        private final String database;
        private final String schema;
        private final String quote;
        private final DBDialect dialect;

        private Lane(DbDriver driver, DBClient client, String database, String schema) {
            this.driver = driver;
            this.client = client;
            this.database = database;
            this.schema = schema;
            this.quote = "\"";
            this.dialect = driver.dialect();
        }

        private void execute(String sql) {
            this.client.executeSqlSimple(this.database, this.schema, sql);
        }
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                 java.util.function.Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        T client = factory.apply(connect);
        client.start(5000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void recreateSchema(DBClient client, String database, String dropSql, String createSql) {
        try {
            client.executeSql(database, null, dropSql);
        } catch (Exception ignored) {
            // 首次执行时 schema 不存在
        }
        client.executeSql(database, null, createSql);
    }

    private static <T extends ShellBaseClient & DBClient> void close(T client, String database, String dropSql) {
        if (client == null) {
            return;
        }
        if (dropSql != null) {
            try {
                client.executeSql(database, null, dropSql);
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
        try {
            client.close();
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String password, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", password)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database)));
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static final class Endpoint {
        private final String host;
        private final int port;
        private final String user;
        private final String password;
        private final String database;

        private Endpoint(String host, int port, String user, String password, String database) {
            this.host = host;
            this.port = port;
            this.user = user;
            this.password = password;
            this.database = database;
        }
    }
}
