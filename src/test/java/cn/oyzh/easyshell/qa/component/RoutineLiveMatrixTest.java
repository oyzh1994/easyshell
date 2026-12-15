package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.generator.function.Db2FunctionAlertSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.object.MariadbFunction;
import cn.oyzh.easyshell.mariadb.object.MariadbProcedure;
import cn.oyzh.easyshell.mariadb.object.MariadbRoutineParam;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlFunction;
import cn.oyzh.easyshell.mysql.object.MysqlProcedure;
import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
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
import java.util.List;
import java.util.UUID;
import cn.oyzh.fx.db.DBClient;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;

/**
 * 组件生命周期矩阵 · 函数与过程真库 lane（MySQL / MariaDB）。
 *
 * <p>函数通过返回值验证定义内容真实生效，过程通过审计表验证调用真实发生；
 * 创建/编辑/克隆/重命名/删除全部走产品客户端契约。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class RoutineLiveMatrixTest {

    private static final String FUNC = "QA_COMP_LIVE_FUNC";
    private static final String FUNC_RENAMED = "QA_COMP_LIVE_FUNC_RENAMED";
    private static final String FUNC_CLONE = "QA_COMP_LIVE_FUNC_CLONE";
    private static final String PROC = "QA_COMP_LIVE_PROC";
    private static final String PROC_RENAMED = "QA_COMP_LIVE_PROC_RENAMED";
    private static final String PROC_CLONE = "QA_COMP_LIVE_PROC_CLONE";
    private static final String AUDIT = "QA_COMP_ROUTINE_AUDIT";

    private static final String MYSQL_HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");
    private static final int MYSQL_PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "13306"));
    private static final String MYSQL_USER = property("mysql.user", "MYSQL_USER", "root");
    private static final String MYSQL_PASSWORD = property("mysql.password", "MYSQL_PASSWORD", QaDefaults.password("MYSQL"));
    private static final String MARIA_HOST = property("mariadb.host", "MARIADB_HOST", "127.0.0.1");
    private static final int MARIA_PORT = Integer.parseInt(property("mariadb.port", "MARIADB_PORT", "33306"));
    private static final String MARIA_USER = property("mariadb.user", "MARIADB_USER", "root");
    private static final String MARIA_PASSWORD = property("mariadb.password", "MARIADB_PASSWORD", QaDefaults.password("MARIADB"));
    private static final String DB2_HOST = property("db2.host", "DB2_HOST", "127.0.0.1");
    private static final int DB2_PORT = Integer.parseInt(property("db2.port", "DB2_PORT", QaDefaults.port("DB2")));
    private static final String DB2_USER = property("db2.user", "DB2_USER", "db2inst1");
    private static final String DB2_PASSWORD = property("db2.password", "DB2_PASSWORD", QaDefaults.password("DB2"));
    private static final String DB2_DATABASE = property("db2.database", "DB2_DATABASE", "TESTDB");
    private static final String DB2_SCHEMA = property("db2.schema", "DB2_SCHEMA", DB2_USER).toUpperCase(java.util.Locale.ROOT);

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void mysqlRoutineScenarios() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(MYSQL_HOST, MYSQL_PORT));
        ShellMysqlClient client = null;
        String database = "easyshell_component_routine_live";
        try {
            client = openMysql();
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            DbDriver driver = new SimpleLiveDbDriver("mysql-live", DBDialect.MYSQL,
                    client, database, null, "`");
            CoverageMatrix matrix = new CoverageMatrix();
            run(driver, client, database, true, matrix);
            System.out.println(matrix.render());
            assertFalse("函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
                client.close();
            }
        }
    }

    @Test
    public void mariadbRoutineScenarios() throws Throwable {
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(MARIA_HOST, MARIA_PORT));
        ShellMariadbClient client = null;
        String database = "easyshell_component_routine_live";
        try {
            client = openMariadb();
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            DbDriver driver = new SimpleLiveDbDriver("mariadb-live", DBDialect.MARIADB,
                    client, database, null, "`");
            CoverageMatrix matrix = new CoverageMatrix();
            run(driver, client, database, false, matrix);
            System.out.println(matrix.render());
            assertFalse("函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
                client.close();
            }
        }
    }

    @Test
    public void db2RoutineScenarios() throws Throwable {
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(DB2_HOST, DB2_PORT));
        ShellDb2Client client = null;
        String schema = "QA_COMP_ROUTINE_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(java.util.Locale.ROOT);
        try {
            client = openDb2();
            try {
                client.executeSqlSimple(DB2_DATABASE, null, "DROP SCHEMA " + schema + " RESTRICT");
            } catch (Exception ignored) {
                // 首次执行时 schema 不存在
            }
            client.executeSqlSimple(DB2_DATABASE, null, "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("db2-live", DBDialect.DB2,
                    client, DB2_DATABASE, schema, "\"");
            CoverageMatrix matrix = new CoverageMatrix();
            runDb2(driver, client, DB2_DATABASE, schema, matrix);
            System.out.println(matrix.render());
            assertFalse("DB2 函数过程矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                for (String sql : List.of(
                        "DROP FUNCTION IF EXISTS " + schema + "." + FUNC_RENAMED,
                        "DROP FUNCTION IF EXISTS " + schema + "." + FUNC_CLONE,
                        "DROP FUNCTION IF EXISTS " + schema + "." + FUNC,
                        "DROP PROCEDURE IF EXISTS " + schema + "." + PROC_RENAMED,
                        "DROP PROCEDURE IF EXISTS " + schema + "." + PROC_CLONE,
                        "DROP PROCEDURE IF EXISTS " + schema + "." + PROC)) {
                    try {
                        client.executeSqlSimple(DB2_DATABASE, null, sql);
                    } catch (Exception ignored) {
                        // 清理失败不掩盖测试结论
                    }
                }
                try {
                    client.executeSqlSimple(DB2_DATABASE, null, "DROP SCHEMA " + schema + " RESTRICT");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
                client.close();
            }
        }
    }

    private void run(DbDriver d, DBClient client, String database,
                     boolean mysql, CoverageMatrix matrix) {
        d.execute("DROP TABLE IF EXISTS `" + AUDIT + "`");
        d.execute("CREATE TABLE `" + AUDIT + "` (`V` VARCHAR(20))");

        ScenarioAssert.check(d, matrix, "function-create-and-call", "新建函数并真实调用返回值", () -> {
            try {
                client.createFunction(createParam(database, newFunction(mysql, database, FUNC, 11)));
                assertNotNull("新建函数未回读", findFunction(client, database, FUNC));
                ScenarioAssert.equals(11L, callFunction(d, database, FUNC), "函数调用返回值不正确");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-alter-content", "修改函数定义后返回值变化", () -> {
            try {
                assertNotNull("改函数前不存在", findFunction(client, database, FUNC));
                DBFunctionAlertParam<DBFunction> param = new DBFunctionAlertParam<>(database, null);
                param.setFunction(newFunction(mysql, database, FUNC, 22));
                client.alertFunction(param);
                ScenarioAssert.equals(22L, callFunction(d, database, FUNC), "改函数后返回值未变化");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-clone", "克隆函数并验证定义", () -> {
            try {
                client.cloneFunction(new DBRenameParam(database, null, FUNC, FUNC_CLONE));
                assertNotNull("克隆函数未回读", findFunction(client, database, FUNC_CLONE));
                ScenarioAssert.equals(22L, callFunction(d, database, FUNC_CLONE), "克隆函数定义不正确");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-rename", "重命名函数后按新名称调用", () -> {
            try {
                client.renameFunction(new DBRenameParam(database, null, FUNC, FUNC_RENAMED));
                assertNull("重命名后旧函数仍存在", findFunction(client, database, FUNC));
                assertNotNull("重命名后新函数不存在", findFunction(client, database, FUNC_RENAMED));
                ScenarioAssert.equals(22L, callFunction(d, database, FUNC_RENAMED), "重命名后函数调用失败");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-drop", "删除函数后目录不再回读", () -> {
            try {
                client.dropFunction(findFunction(client, database, FUNC_RENAMED));
                assertNull("删除后函数仍存在", findFunction(client, database, FUNC_RENAMED));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-create-and-call", "新建过程并真实写入审计表", () -> {
            try {
                client.createProcedure(createProcParam(database, newProcedure(mysql, database, PROC, "p1")));
                assertNotNull("新建过程未回读", findProcedure(client, database, PROC));
                d.execute("TRUNCATE TABLE `" + AUDIT + "`");
                d.execute("CALL `" + database + "`.`" + PROC + "`()");
                assertEquals("过程未写入审计表", "p1", auditValue(d));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-alter-content", "修改过程定义后实际动作变化", () -> {
            try {
                assertNotNull("改过程前不存在", findProcedure(client, database, PROC));
                DBProcedureAlertParam<DBProcedure> param = new DBProcedureAlertParam<>(database, null);
                param.setProcedure(newProcedure(mysql, database, PROC, "p2"));
                client.alertProcedure(param);
                d.execute("TRUNCATE TABLE `" + AUDIT + "`");
                d.execute("CALL `" + database + "`.`" + PROC + "`()");
                assertEquals("改过程后动作内容未生效", "p2", auditValue(d));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-clone", "克隆过程并验证定义", () -> {
            try {
                client.cloneProcedure(new DBRenameParam(database, null, PROC, PROC_CLONE));
                assertNotNull("克隆过程未回读", findProcedure(client, database, PROC_CLONE));
                d.execute("TRUNCATE TABLE `" + AUDIT + "`");
                d.execute("CALL `" + database + "`.`" + PROC_CLONE + "`()");
                assertEquals("克隆过程定义不正确", "p2", auditValue(d));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-rename", "重命名过程后按新名称调用", () -> {
            try {
                client.renameProcedure(new DBRenameParam(database, null, PROC, PROC_RENAMED));
                assertNull("重命名后旧过程仍存在", findProcedure(client, database, PROC));
                assertNotNull("重命名后新过程不存在", findProcedure(client, database, PROC_RENAMED));
                d.execute("TRUNCATE TABLE `" + AUDIT + "`");
                d.execute("CALL `" + database + "`.`" + PROC_RENAMED + "`()");
                assertEquals("重命名后过程调用失败", "p2", auditValue(d));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-drop", "删除过程后目录不再回读", () -> {
            try {
                client.dropProcedure(findProcedure(client, database, PROC_RENAMED));
                assertNull("删除后过程仍存在", findProcedure(client, database, PROC_RENAMED));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        // 清理克隆体，避免影响同一 database 的后续 lane
        try {
            client.dropFunctionIfExists(findFunction(client, database, FUNC_CLONE));
            client.dropProcedureIfExists(findProcedure(client, database, PROC_CLONE));
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
        d.execute("DROP TABLE IF EXISTS `" + AUDIT + "`");
    }

    private void runDb2(DbDriver d, DBClient client, String database,
                        String schema, CoverageMatrix matrix) {
        d.execute("CREATE TABLE " + schema + "." + AUDIT + " (V VARCHAR(20))");

        ScenarioAssert.check(d, matrix, "function-create-and-call", "DB2 限定名新建函数并真实调用", () -> {
            try {
                DBFunctionCreateParam<DBFunction> param = new DBFunctionCreateParam<>(database, schema);
                param.setFunction(newDb2Function(database, schema, FUNC, 11));
                client.createFunction(param);
                assertNotNull("DB2 新建函数未回读", findFunction(client, database, schema, FUNC));
                ScenarioAssert.equals(11L, callDb2Function(d, schema, FUNC), "DB2 函数调用返回值不正确");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-return-readback", "DB2 重载函数列表后回读返回值类型", () -> {
            try {
                // 设计页走 client.functionParam(...)，该入口固定 setFull(true)，会重新读取例程参数。
                DBFunction loaded = client.selectFunction(client.functionParam(database, schema, FUNC));
                assertNotNull("DB2 函数重载后未回读", loaded);
                Db2RoutineParam returnParam = ((Db2Function) loaded).getReturnParam();
                assertNotNull("DB2 函数重载后返回值丢失", returnParam);
                ScenarioAssert.equals("INTEGER", returnParam.getType().toUpperCase(java.util.Locale.ROOT),
                        "DB2 函数返回值类型回读不正确");
                // 用回读对象直接生成修改 SQL，证明保存路径不再因缺返回值报错。
                DBFunctionAlertParam<DBFunction> alert = new DBFunctionAlertParam<>(database, schema);
                alert.setFunction(loaded);
                String sql = DBFunctionAlertSqlGenerator.generateSqlSingle(alert, Db2FunctionAlertSqlGenerator.class);
                assertTrue("回读函数生成的修改SQL缺少 RETURNS INTEGER: " + sql,
                        sql.toUpperCase(java.util.Locale.ROOT).contains("RETURNS INTEGER"));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-alter-content", "DB2 修改函数定义后返回值变化", () -> {
            try {
                DBFunctionAlertParam<DBFunction> param = new DBFunctionAlertParam<>(database, schema);
                param.setFunction(newDb2Function(database, schema, FUNC, 22));
                client.alertFunction(param);
                ScenarioAssert.equals(22L, callDb2Function(d, schema, FUNC), "DB2 改函数后返回值未变化");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-clone", "DB2 限定名克隆函数", () -> {
            try {
                client.cloneFunction(new DBRenameParam(database, schema, FUNC, FUNC_CLONE));
                assertNotNull("DB2 克隆函数未回读", findFunction(client, database, schema, FUNC_CLONE));
                ScenarioAssert.equals(22L, callDb2Function(d, schema, FUNC_CLONE), "DB2 克隆函数定义不正确");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-rename", "DB2 限定名重命名函数", () -> {
            try {
                client.renameFunction(new DBRenameParam(database, schema, FUNC, FUNC_RENAMED));
                assertNull("DB2 重命名后旧函数仍存在", findFunction(client, database, schema, FUNC));
                assertNotNull("DB2 重命名后新函数不存在", findFunction(client, database, schema, FUNC_RENAMED));
                ScenarioAssert.equals(22L, callDb2Function(d, schema, FUNC_RENAMED), "DB2 重命名后函数调用失败");
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "function-drop", "DB2 限定名删除函数", () -> {
            try {
                client.dropFunction(findFunction(client, database, schema, FUNC_RENAMED));
                assertNull("DB2 删除后函数仍存在", findFunction(client, database, schema, FUNC_RENAMED));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-create-and-call", "DB2 限定名新建过程并写入审计表", () -> {
            try {
                DBProcedureCreateParam<DBProcedure> param = new DBProcedureCreateParam<>(database, schema);
                param.setProcedure(newDb2Procedure(database, schema, PROC, "p1"));
                client.createProcedure(param);
                assertNotNull("DB2 新建过程未回读", findProcedure(client, database, schema, PROC));
                d.execute("TRUNCATE TABLE " + schema + "." + AUDIT + " IMMEDIATE");
                d.execute("CALL " + schema + "." + PROC + "()");
                assertEquals("DB2 过程未写入审计表", "p1", db2AuditValue(d, schema));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-alter-content", "DB2 修改过程定义后动作变化", () -> {
            try {
                DBProcedureAlertParam<DBProcedure> param = new DBProcedureAlertParam<>(database, schema);
                param.setProcedure(newDb2Procedure(database, schema, PROC, "p2"));
                client.alertProcedure(param);
                d.execute("TRUNCATE TABLE " + schema + "." + AUDIT + " IMMEDIATE");
                d.execute("CALL " + schema + "." + PROC + "()");
                assertEquals("DB2 改过程后动作未生效", "p2", db2AuditValue(d, schema));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-clone", "DB2 限定名克隆过程", () -> {
            try {
                client.cloneProcedure(new DBRenameParam(database, schema, PROC, PROC_CLONE));
                assertNotNull("DB2 克隆过程未回读", findProcedure(client, database, schema, PROC_CLONE));
                d.execute("TRUNCATE TABLE " + schema + "." + AUDIT + " IMMEDIATE");
                d.execute("CALL " + schema + "." + PROC_CLONE + "()");
                assertEquals("DB2 克隆过程定义不正确", "p2", db2AuditValue(d, schema));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-rename", "DB2 限定名重命名过程", () -> {
            try {
                client.renameProcedure(new DBRenameParam(database, schema, PROC, PROC_RENAMED));
                assertNull("DB2 重命名后旧过程仍存在", findProcedure(client, database, schema, PROC));
                assertNotNull("DB2 重命名后新过程不存在", findProcedure(client, database, schema, PROC_RENAMED));
                d.execute("TRUNCATE TABLE " + schema + "." + AUDIT + " IMMEDIATE");
                d.execute("CALL " + schema + "." + PROC_RENAMED + "()");
                assertEquals("DB2 重命名后过程调用失败", "p2", db2AuditValue(d, schema));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "procedure-drop", "DB2 限定名删除过程", () -> {
            try {
                client.dropProcedure(findProcedure(client, database, schema, PROC_RENAMED));
                assertNull("DB2 删除后过程仍存在", findProcedure(client, database, schema, PROC_RENAMED));
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        try {
            client.dropFunctionIfExists(findFunction(client, database, schema, FUNC_CLONE));
            client.dropProcedureIfExists(findProcedure(client, database, schema, PROC_CLONE));
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
    }

    private static DBFunction newDb2Function(String database, String schema, String name, int value) {
        Db2Function function = new Db2Function();
        function.setDbName(database);
        function.setSchema(schema);
        function.setName(name);
        Db2RoutineParam returnParam = new Db2RoutineParam();
        returnParam.setType("INTEGER");
        function.setReturnParam(returnParam);
        function.setCharacteristic("DETERMINISTIC");
        function.setDefinition("RETURN " + value);
        return function;
    }

    private static DBProcedure newDb2Procedure(String database, String schema, String name, String value) {
        Db2Procedure procedure = new Db2Procedure();
        procedure.setDbName(database);
        procedure.setSchema(schema);
        procedure.setName(name);
        procedure.setDefinition("INSERT INTO " + schema + "." + AUDIT + " (V) VALUES ('" + value + "')");
        return procedure;
    }

    private static DBFunction findFunction(DBClient client, String database,
                                           String schema, String name) {
        return client.selectFunction(new DBFunctionSelectParam(database, schema, name));
    }

    private static DBProcedure findProcedure(DBClient client, String database,
                                             String schema, String name) {
        return client.selectProcedure(new DBProcedureSelectParam(database, schema, name));
    }

    private static long callDb2Function(DbDriver d, String schema, String name) {
        Object value = scalar(d, "SELECT " + schema + "." + name + "() AS V FROM SYSIBM.SYSDUMMY1");
        return ((Number) value).longValue();
    }

    private static Object db2AuditValue(DbDriver d, String schema) {
        Object value = scalar(d, "SELECT V AS V FROM " + schema + "." + AUDIT + " FETCH FIRST 1 ROW ONLY");
        return value == null ? "" : value.toString();
    }

    private static ShellDb2Client openDb2() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DB2);
        connect.setHost(DB2_HOST + ":" + DB2_PORT);
        connect.setUser(DB2_USER);
        connect.setPassword(DB2_PASSWORD);
        connect.setDatabase(DB2_DATABASE);
        connect.setConnectTimeOut(5);
        ShellDb2Client client = new ShellDb2Client(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static DBFunction newFunction(boolean mysql, String database, String name, int value) {
        DBFunction function;
        Object returnParam;
        if (mysql) {
            MysqlFunction mysqlFunction = new MysqlFunction();
            MysqlRoutineParam mysqlParam = new MysqlRoutineParam();
            mysqlParam.setType("INT");
            mysqlFunction.setReturnParam(mysqlParam);
            function = mysqlFunction;
            returnParam = mysqlParam;
        } else {
            MariadbFunction mariadbFunction = new MariadbFunction();
            MariadbRoutineParam mariadbParam = new MariadbRoutineParam();
            mariadbParam.setType("INT");
            mariadbFunction.setReturnParam(mariadbParam);
            function = mariadbFunction;
            returnParam = mariadbParam;
        }
        function.setName(name);
        function.setDbName(database);
        if (mysql) {
            MysqlFunction mysqlFunction = (MysqlFunction) function;
            mysqlFunction.setCharacteristic("DETERMINISTIC");
            mysqlFunction.setDefinition("RETURN " + value);
        } else {
            MariadbFunction mariadbFunction = (MariadbFunction) function;
            mariadbFunction.setCharacteristic("DETERMINISTIC");
            mariadbFunction.setDefinition("RETURN " + value);
        }
        assertTrue("函数返回参数构造失败", returnParam != null);
        return function;
    }

    private static DBProcedure newProcedure(boolean mysql, String database, String name, String value) {
        DBProcedure procedure = mysql ? new MysqlProcedure() : new MariadbProcedure();
        procedure.setName(name);
        procedure.setDbName(database);
        String definition = "BEGIN INSERT INTO `" + AUDIT + "` (`V`) VALUES ('" + value + "'); END";
        if (mysql) {
            ((MysqlProcedure) procedure).setDefinition(definition);
        } else {
            ((MariadbProcedure) procedure).setDefinition(definition);
        }
        return procedure;
    }

    private static DBFunctionCreateParam<DBFunction> createParam(String database, DBFunction function) {
        DBFunctionCreateParam<DBFunction> param = new DBFunctionCreateParam<>(database, null);
        param.setFunction(function);
        return param;
    }

    private static DBProcedureCreateParam<DBProcedure> createProcParam(String database, DBProcedure procedure) {
        DBProcedureCreateParam<DBProcedure> param = new DBProcedureCreateParam<>(database, null);
        param.setProcedure(procedure);
        return param;
    }

    private static DBFunction findFunction(DBClient client, String database, String name) {
        return client.selectFunction(new DBFunctionSelectParam(database, null, name));
    }

    private static DBProcedure findProcedure(DBClient client, String database, String name) {
        return client.selectProcedure(new DBProcedureSelectParam(database, null, name));
    }

    private static long callFunction(DbDriver d, String database, String name) {
        Object value = scalar(d, "SELECT `" + database + "`.`" + name + "`() AS V");
        return ((Number) value).longValue();
    }

    private static Object auditValue(DbDriver d) {
        Object value = scalar(d, "SELECT `V` AS V FROM `" + AUDIT + "` LIMIT 1");
        return value == null ? "" : value.toString();
    }

    private static ShellMysqlClient openMysql() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MYSQL);
        connect.setHost(MYSQL_HOST + ":" + MYSQL_PORT);
        connect.setUser(MYSQL_USER);
        connect.setPassword(MYSQL_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(5);
        ShellMysqlClient client = new ShellMysqlClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static ShellMariadbClient openMariadb() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MARIADB);
        connect.setHost(MARIA_HOST + ":" + MARIA_PORT);
        connect.setUser(MARIA_USER);
        connect.setPassword(MARIA_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(5);
        ShellMariadbClient client = new ShellMariadbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }
}
