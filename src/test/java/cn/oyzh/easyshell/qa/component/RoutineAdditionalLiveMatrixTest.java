package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseFunction;
import cn.oyzh.easyshell.kingbase.object.KingbaseProcedure;
import cn.oyzh.easyshell.kingbase.object.KingbaseRoutineParam;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleProcedure;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlFunction;
import cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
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
 * 组件生命周期矩阵 · 函数与过程真库 lane（PostgreSQL / SQLServer / Oracle / 达梦）。
 *
 * <p>函数通过返回值验证定义内容真实生效，过程通过审计表验证调用真实发生；
 * 创建/编辑/克隆/重命名/删除全部走产品客户端契约。与
 * {@link RoutineLiveMatrixTest} 一样从真实客户端入口出发，补齐剩余四个方言。
 * 所有对象名带随机后缀，保证 Oracle / 达梦这类不重建 schema 的方言也能重复运行。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class RoutineAdditionalLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void postgresqlRoutineScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_component_routine_live";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("pg-live", DBDialect.POSTGRESQL,
                    client, ep.database, schema, "\"");
            Lane lane = new Lane("pg-live", DBDialect.POSTGRESQL, ep.database, schema,
                    RoutineAdditionalLiveMatrixTest::pgFunction,
                    RoutineAdditionalLiveMatrixTest::pgProcedure,
                    (d, sc, name) -> "SELECT \"" + sc + "\".\"" + name + "\"() AS \"V\"",
                    (d, sc, name) -> "CALL \"" + sc + "\".\"" + name + "\"()",
                    (d, sc, audit) -> "\"" + sc + "\".\"" + audit + "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(lane, driver, client, matrix);
            System.out.println(matrix.render());
            assertFalse("PG 函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void kingbaseRoutineScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_component_routine_live";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("kingbase-live", DBDialect.KINGBASE,
                    client, ep.database, schema, "\"");
            Lane lane = new Lane("kingbase-live", DBDialect.KINGBASE, ep.database, schema,
                    RoutineAdditionalLiveMatrixTest::kingbaseFunction,
                    RoutineAdditionalLiveMatrixTest::kingbaseProcedure,
                    (d, sc, name) -> "SELECT \"" + sc + "\".\"" + name + "\"() AS \"V\"",
                    (d, sc, name) -> "CALL \"" + sc + "\".\"" + name + "\"()",
                    (d, sc, audit) -> "\"" + sc + "\".\"" + audit + "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(lane, driver, client, matrix);
            System.out.println(matrix.render());
            assertFalse("Kingbase 函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void sqlServerRoutineScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_component_routine_live";
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema,
                    "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("sqlserver-live", DBDialect.SQLSERVER,
                    client, ep.database, schema, "\"");
            Lane lane = new Lane("sqlserver-live", DBDialect.SQLSERVER, ep.database, schema,
                    RoutineAdditionalLiveMatrixTest::sqlServerFunction,
                    RoutineAdditionalLiveMatrixTest::sqlServerProcedure,
                    (d, sc, name) -> "SELECT [" + sc + "].[" + name + "]() AS V",
                    (d, sc, name) -> "EXEC [" + sc + "].[" + name + "]",
                    (d, sc, audit) -> "[" + sc + "].[" + audit + "]");
            CoverageMatrix matrix = new CoverageMatrix();
            run(lane, driver, client, matrix);
            System.out.println(matrix.render());
            assertFalse("SQLServer 函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema);
        }
    }

    @Test
    public void oracleRoutineScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            DbDriver driver = new SimpleLiveDbDriver("oracle-live", DBDialect.ORACLE,
                    client, ep.database, schema, "\"");
            Lane lane = new Lane("oracle-live", DBDialect.ORACLE, ep.database, schema,
                    RoutineAdditionalLiveMatrixTest::oracleFunction,
                    RoutineAdditionalLiveMatrixTest::oracleProcedure,
                    (d, sc, name) -> "SELECT \"" + sc + "\".\"" + name + "\"() AS \"V\" FROM DUAL",
                    (d, sc, name) -> "CALL \"" + sc + "\".\"" + name + "\"()",
                    (d, sc, audit) -> "\"" + sc + "\".\"" + audit + "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(lane, driver, client, matrix);
            System.out.println(matrix.render());
            assertFalse("Oracle 函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengRoutineScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            DbDriver driver = new SimpleLiveDbDriver("dameng-live", DBDialect.DAMENG,
                    client, ep.database, schema, "\"");
            Lane lane = new Lane("dameng-live", DBDialect.DAMENG, ep.database, schema,
                    RoutineAdditionalLiveMatrixTest::damengFunction,
                    RoutineAdditionalLiveMatrixTest::damengProcedure,
                    (d, sc, name) -> "SELECT \"" + sc + "\".\"" + name + "\"() AS \"V\" FROM DUAL",
                    (d, sc, name) -> "CALL \"" + sc + "\".\"" + name + "\"()",
                    (d, sc, audit) -> "\"" + sc + "\".\"" + audit + "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            run(lane, driver, client, matrix);
            System.out.println(matrix.render());
            assertFalse("达梦函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            close(client, ep.database, null);
        }
    }

    private void run(Lane lane, DbDriver d, DBClient client, CoverageMatrix matrix) {
        int suffixLen = lane.dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String func = "QA_COMP_LIVE_FUNC_" + suffix;
        String funcBig = func + "_BIGINT";
        String funcRenamed = func + "_RENAMED";
        String funcClone = func + "_CLONE";
        String proc = "QA_COMP_LIVE_PROC_" + suffix;
        String procRenamed = proc + "_RENAMED";
        String procClone = proc + "_CLONE";
        String audit = "QA_COMP_ROUTINE_AUDIT_" + suffix;
        String auditTable = lane.auditTable.apply(d, lane.schema, audit);
        d.execute("DROP TABLE IF EXISTS " + auditTable);
        d.execute("CREATE TABLE " + auditTable + " (V VARCHAR(20))");

        ScenarioAssert.check(d, matrix, "function-create-and-call", "新建函数并真实调用返回值", () -> {
            try {
                DBFunctionCreateParam<DBFunction> param = new DBFunctionCreateParam<>(lane.database, lane.schema);
                param.setFunction(lane.function.create(lane.schema, func, 11));
                client.createFunction(param);
                assertNotNull("新建函数未回读", findFunction(client, lane, func));
                ScenarioAssert.equals(11L, callFunction(d, lane, func), "函数调用返回值不正确");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-create-existing-name-replaces", "同名再次新建覆盖原函数并验证返回值变化", () -> {
            try {
                // 设计页「新建函数」保存同名对象时走 create 路径；Oracle 裸 CREATE FUNCTION
                // 会报 ORA-00955，达梦同样拒绝。覆盖保存后必须真实替换函数体。
                DBFunctionCreateParam<DBFunction> replace = new DBFunctionCreateParam<>(lane.database, lane.schema);
                replace.setFunction(lane.function.create(lane.schema, func, 33));
                client.createFunction(replace);
                assertNotNull("覆盖后函数未回读", findFunction(client, lane, func));
                ScenarioAssert.equals(33L, callFunction(d, lane, func), "同名新建未覆盖原函数定义");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        if (lane.dialect == DBDialect.ORACLE) {
            ScenarioAssert.check(d, matrix, "oracle-function-bigint-return-valid", "BIGINT 返回值映射后函数编译有效", () -> {
                try {
                    // 用户实测：返回值选 BIGINT 保存报 PLS-00201。Oracle DDL 能执行，
                    // 但对象编译成 INVALID；create/alert 两条路径都必须映射为无精度 NUMBER。
                    OracleFunction big = (OracleFunction) lane.function.create(lane.schema, funcBig, 44);
                    big.getReturnParam().setType("BIGINT");
                    DBFunctionCreateParam<DBFunction> createParam = new DBFunctionCreateParam<>(lane.database, lane.schema);
                    createParam.setFunction(big);
                    client.createFunction(createParam);
                    assertNotNull("BIGINT 函数未回读", findFunction(client, lane, funcBig));
                    ScenarioAssert.equals(44L, callFunction(d, lane, funcBig), "BIGINT 函数新建后调用失败");

                    OracleFunction bigAlert = (OracleFunction) lane.function.create(lane.schema, funcBig, 55);
                    bigAlert.getReturnParam().setType("BIGINT");
                    DBFunctionAlertParam<DBFunction> alertParam = new DBFunctionAlertParam<>(lane.database, lane.schema);
                    alertParam.setFunction(bigAlert);
                    client.alertFunction(alertParam);
                    ScenarioAssert.equals(55L, callFunction(d, lane, funcBig), "BIGINT 函数修改后调用失败");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
        }

        ScenarioAssert.check(d, matrix, "function-alter-content", "修改函数定义后返回值变化", () -> {
            try {
                assertNotNull("改函数前不存在", findFunction(client, lane, func));
                DBFunctionAlertParam<DBFunction> param = new DBFunctionAlertParam<>(lane.database, lane.schema);
                param.setFunction(lane.function.create(lane.schema, func, 22));
                client.alertFunction(param);
                ScenarioAssert.equals(22L, callFunction(d, lane, func), "改函数后返回值未变化");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-clone", "克隆函数并验证定义", () -> {
            try {
                client.cloneFunction(new DBRenameParam(lane.database, lane.schema, func, funcClone));
                DBFunction cloned = findFunction(client, lane, funcClone);
                assertNotNull("克隆函数未回读", cloned);
                ScenarioAssert.equals(22L, callFunction(d, lane, funcClone), "克隆函数定义不正确");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-rename", "重命名函数后按新名称调用", () -> {
            try {
                client.renameFunction(new DBRenameParam(lane.database, lane.schema, func, funcRenamed));
                assertNull("重命名后旧函数仍存在", findFunction(client, lane, func));
                assertNotNull("重命名后新函数不存在", findFunction(client, lane, funcRenamed));
                ScenarioAssert.equals(22L, callFunction(d, lane, funcRenamed), "重命名后函数调用失败");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-drop", "删除函数后目录不再回读", () -> {
            try {
                client.dropFunction(findFunction(client, lane, funcRenamed));
                assertNull("删除后函数仍存在", findFunction(client, lane, funcRenamed));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-create-and-call", "新建过程并真实写入审计表", () -> {
            try {
                DBProcedureCreateParam<DBProcedure> param = new DBProcedureCreateParam<>(lane.database, lane.schema);
                param.setProcedure(lane.procedure.create(lane.schema, proc, "p1", audit));
                client.createProcedure(param);
                assertNotNull("新建过程未回读", findProcedure(client, lane, proc));
                truncateAudit(d, auditTable);
                d.execute(lane.callProcedure.apply(d, lane.schema, proc));
                assertEquals("过程未写入审计表", "p1", auditValue(d, auditTable));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-alter-content", "修改过程定义后实际动作变化", () -> {
            try {
                assertNotNull("改过程前不存在", findProcedure(client, lane, proc));
                DBProcedureAlertParam<DBProcedure> param = new DBProcedureAlertParam<>(lane.database, lane.schema);
                param.setProcedure(lane.procedure.create(lane.schema, proc, "p2", audit));
                client.alertProcedure(param);
                truncateAudit(d, auditTable);
                d.execute(lane.callProcedure.apply(d, lane.schema, proc));
                assertEquals("改过程后动作内容未生效", "p2", auditValue(d, auditTable));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-clone", "克隆过程并验证定义", () -> {
            try {
                client.cloneProcedure(new DBRenameParam(lane.database, lane.schema, proc, procClone));
                assertNotNull("克隆过程未回读", findProcedure(client, lane, procClone));
                truncateAudit(d, auditTable);
                d.execute(lane.callProcedure.apply(d, lane.schema, procClone));
                assertEquals("克隆过程定义不正确", "p2", auditValue(d, auditTable));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-rename", "重命名过程后按新名称调用", () -> {
            try {
                client.renameProcedure(new DBRenameParam(lane.database, lane.schema, proc, procRenamed));
                assertNull("重命名后旧过程仍存在", findProcedure(client, lane, proc));
                assertNotNull("重命名后新过程不存在", findProcedure(client, lane, procRenamed));
                truncateAudit(d, auditTable);
                d.execute(lane.callProcedure.apply(d, lane.schema, procRenamed));
                assertEquals("重命名后过程调用失败", "p2", auditValue(d, auditTable));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-drop", "删除过程后目录不再回读", () -> {
            try {
                client.dropProcedure(findProcedure(client, lane, procRenamed));
                assertNull("删除后过程仍存在", findProcedure(client, lane, procRenamed));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        try {
            client.dropFunctionIfExists(findFunction(client, lane, funcClone));
            if (lane.dialect == DBDialect.ORACLE) {
                client.dropFunctionIfExists(findFunction(client, lane, funcBig));
            }
            client.dropProcedureIfExists(findProcedure(client, lane, procClone));
            d.execute("DROP TABLE " + auditTable);
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
    }

    private static DBFunction findFunction(DBClient client, Lane lane, String name) {
        return client.selectFunction(new DBFunctionSelectParam(lane.database, lane.schema, name));
    }

    private static DBProcedure findProcedure(DBClient client, Lane lane, String name) {
        return client.selectProcedure(new DBProcedureSelectParam(lane.database, lane.schema, name));
    }

    private static long callFunction(DbDriver d, Lane lane, String name) {
        Object value = scalar(d, lane.callFunction.apply(d, lane.schema, name));
        return ((Number) value).longValue();
    }

    private static void truncateAudit(DbDriver d, String auditTable) {
        d.execute("DELETE FROM " + auditTable);
    }

    private static Object auditValue(DbDriver d, String auditTable) {
        Object value = scalar(d, "SELECT MAX(V) AS \"V\" FROM " + auditTable);
        return value == null ? "" : value.toString();
    }

    // ---------- 各方言对象构造 ----------

    private static DBFunction pgFunction(String schema, String name, int value) {
        PostgresqlFunction function = new PostgresqlFunction();
        function.setDbName(null);
        function.setSchema(schema);
        function.setName(name);
        PostgresqlRoutineParam ret = new PostgresqlRoutineParam();
        ret.setType("integer");
        function.setReturnParam(ret);
        function.setDefinition("BEGIN RETURN " + value + "; END;");
        return function;
    }

    private static DBProcedure pgProcedure(String schema, String name, String value, String audit) {
        PostgresqlProcedure procedure = new PostgresqlProcedure();
        procedure.setDbName(null);
        procedure.setSchema(schema);
        procedure.setName(name);
        procedure.setDefinition("BEGIN INSERT INTO \"" + schema + "\".\"" + audit
                + "\" (V) VALUES ('" + value + "'); END;");
        return procedure;
    }

    private static DBFunction kingbaseFunction(String schema, String name, int value) {
        KingbaseFunction function = new KingbaseFunction();
        function.setSchema(schema);
        function.setName(name);
        KingbaseRoutineParam ret = new KingbaseRoutineParam();
        ret.setType("integer");
        function.setReturnParam(ret);
        function.setDefinition("BEGIN RETURN " + value + "; END;");
        return function;
    }

    private static DBProcedure kingbaseProcedure(String schema, String name, String value, String audit) {
        KingbaseProcedure procedure = new KingbaseProcedure();
        procedure.setSchema(schema);
        procedure.setName(name);
        procedure.setDefinition("BEGIN INSERT INTO \"" + schema + "\".\"" + audit
                + "\" (V) VALUES ('" + value + "'); END;");
        return procedure;
    }

    private static DBFunction sqlServerFunction(String schema, String name, int value) {
        SqlServerFunction function = new SqlServerFunction();
        function.setDbName(null);
        function.setSchema(schema);
        function.setName(name);
        SqlServerRoutineParam ret = new SqlServerRoutineParam();
        ret.setType("INT");
        function.setReturnParam(ret);
        function.setDefinition("RETURN " + value + ";");
        return function;
    }

    private static DBProcedure sqlServerProcedure(String schema, String name, String value, String audit) {
        SqlServerProcedure procedure = new SqlServerProcedure();
        procedure.setDbName(null);
        procedure.setSchema(schema);
        procedure.setName(name);
        procedure.setDefinition("INSERT INTO [" + schema + "].[" + audit + "] ([V]) VALUES ('" + value + "');");
        return procedure;
    }

    private static DBFunction oracleFunction(String schema, String name, int value) {
        OracleFunction function = new OracleFunction();
        function.setSchema(schema);
        function.setName(name);
        OracleRoutineParam ret = new OracleRoutineParam();
        ret.setType("NUMBER");
        function.setReturnParam(ret);
        function.setDefinition("BEGIN RETURN " + value + "; END;");
        return function;
    }

    private static DBProcedure oracleProcedure(String schema, String name, String value, String audit) {
        OracleProcedure procedure = new OracleProcedure();
        procedure.setSchema(schema);
        procedure.setName(name);
        procedure.setDefinition("BEGIN INSERT INTO \"" + schema + "\".\"" + audit
                + "\" (V) VALUES ('" + value + "'); END;");
        return procedure;
    }

    private static DBFunction damengFunction(String schema, String name, int value) {
        DamengFunction function = new DamengFunction();
        function.setSchema(schema);
        function.setName(name);
        DamengRoutineParam ret = new DamengRoutineParam();
        ret.setType("INT");
        function.setReturnParam(ret);
        function.setDefinition("BEGIN RETURN " + value + "; END;");
        return function;
    }

    private static DBProcedure damengProcedure(String schema, String name, String value, String audit) {
        DamengProcedure procedure = new DamengProcedure();
        procedure.setSchema(schema);
        procedure.setName(name);
        procedure.setDefinition("BEGIN INSERT INTO \"" + schema + "\".\"" + audit
                + "\" (\"V\") VALUES ('" + value + "'); END;");
        return procedure;
    }

    // ---------- 函数式接口与设施 ----------

    @FunctionalInterface
    private interface FnFactory {
        DBFunction create(String schema, String name, int value);
    }

    @FunctionalInterface
    private interface ProcFactory {
        DBProcedure create(String schema, String name, String value, String audit);
    }

    @FunctionalInterface
    private interface CallSql {
        String apply(DbDriver d, String schema, String name);
    }

    @FunctionalInterface
    private interface AuditRef {
        String apply(DbDriver d, String schema, String audit);
    }

    private static final class Lane {
        private final String id;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final FnFactory function;
        private final ProcFactory procedure;
        private final CallSql callFunction;
        private final CallSql callProcedure;
        private final AuditRef auditTable;

        private Lane(String id, DBDialect dialect, String database, String schema,
                     FnFactory function, ProcFactory procedure,
                     CallSql callFunction, CallSql callProcedure, AuditRef auditTable) {
            this.id = id;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.function = function;
            this.procedure = procedure;
            this.callFunction = callFunction;
            this.callProcedure = callProcedure;
            this.auditTable = auditTable;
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

    private static <T extends ShellBaseClient & DBClient> void close(T client, String database, String dropSchemaSql) {
        if (client == null) {
            return;
        }
        if (dropSchemaSql != null) {
            try {
                client.executeSql(database, null, dropSchemaSql);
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

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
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
