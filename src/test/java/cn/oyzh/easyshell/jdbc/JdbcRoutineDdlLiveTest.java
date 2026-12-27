package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 例程（函数、过程）信息页 DDL 实库回归测试。
 * <p>
 * 覆盖 MySQL（SHOW CREATE）、PostgreSQL/KingbaseES/openGauss（pg_get_functiondef）：
 * 列表查询不生成 DDL，信息页 full 查询回填 createDefinition。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcRoutineDdlLiveTest {

    private static final String FUNCTION = "jdbc_routine_ddl_fn";

    private static final String PROCEDURE = "jdbc_routine_ddl_proc";

    /**
     * 判断端口是否可达
     *
     * @param port 端口
     * @return 是否可达
     */
    private static boolean reachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 打开通用 JDBC 客户端
     *
     * @param driverId 驱动 ID
     * @param version  驱动版本
     * @param url      JDBC URL
     * @param user     用户
     * @param password 密码
     * @param database 默认库（可空）
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open(String driverId, String version, String url,
                                        String user, String password, String database) throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("routine-ddl-it-" + driverId);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        if (database != null) {
            connect.setDatabase(database);
        }
        ShellJdbcHelper.setUrl(connect, url);
        ShellDBProviderConfig.select(connect, driverId, version, "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * PostgreSQL：函数与过程信息页 DDL 回填。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlRoutineDdl() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String database = "postgres";
        String schema = "public";
        try (ShellJdbcClient client = open("postgresql-42", "42.7.15",
                "jdbc:postgresql://127.0.0.1:15432/postgres", "postgres", "postgres@2026", null)) {
            try {
                client.executeSqlSimple(database, null,
                        "DROP PROCEDURE IF EXISTS " + schema + "." + PROCEDURE + "(integer)");
                client.executeSqlSimple(database, null,
                        "DROP FUNCTION IF EXISTS " + schema + "." + FUNCTION + "(integer)");
                client.executeSqlSimple(database, null, "CREATE FUNCTION " + schema + "." + FUNCTION
                        + "(a integer) RETURNS integer LANGUAGE sql AS $$ SELECT a + 1 $$");
                client.executeSqlSimple(database, null, "CREATE PROCEDURE " + schema + "." + PROCEDURE
                        + "(IN p integer) LANGUAGE sql AS $$ SELECT p $$");
                this.assertRoutineDdl(client, database, schema, "CREATE OR REPLACE FUNCTION", "a + 1",
                        "CREATE OR REPLACE PROCEDURE", "SELECT p");
            } finally {
                try {
                    client.executeSqlSimple(database, null,
                            "DROP PROCEDURE IF EXISTS " + schema + "." + PROCEDURE + "(integer)");
                } catch (Exception ignored) {
                }
                try {
                    client.executeSqlSimple(database, null,
                            "DROP FUNCTION IF EXISTS " + schema + "." + FUNCTION + "(integer)");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * KingbaseES：函数与过程信息页 DDL 回填。
     *
     * @throws Throwable 异常
     */
    @Test
    public void kingbaseRoutineDdl() throws Throwable {
        Assume.assumeTrue("KingbaseES not reachable", reachable(15433));
        String database = "kingbase";
        String schema = "public";
        try (ShellJdbcClient client = open("kingbase8-jdbc", "9.0.1",
                "jdbc:kingbase8://127.0.0.1:15433/kingbase", "system", "Kingbase@2026", null)) {
            try {
                client.executeSqlSimple(database, null,
                        "DROP PROCEDURE IF EXISTS " + schema + "." + PROCEDURE + "(integer)");
                client.executeSqlSimple(database, null,
                        "DROP FUNCTION IF EXISTS " + schema + "." + FUNCTION + "(integer)");
                client.executeSqlSimple(database, null, "CREATE FUNCTION " + schema + "." + FUNCTION
                        + "(a integer) RETURNS integer LANGUAGE sql AS $$ SELECT a + 1 $$");
                client.executeSqlSimple(database, null, "CREATE PROCEDURE " + schema + "." + PROCEDURE
                        + "(IN p integer) LANGUAGE sql AS $$ SELECT p $$");
                this.assertRoutineDdl(client, database, schema, "CREATE OR REPLACE FUNCTION", "a + 1",
                        "CREATE OR REPLACE PROCEDURE", "SELECT p");
            } finally {
                try {
                    client.executeSqlSimple(database, null,
                            "DROP PROCEDURE IF EXISTS " + schema + "." + PROCEDURE + "(integer)");
                } catch (Exception ignored) {
                }
                try {
                    client.executeSqlSimple(database, null,
                            "DROP FUNCTION IF EXISTS " + schema + "." + FUNCTION + "(integer)");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * openGauss：函数信息页 DDL 回填。
     *
     * @throws Throwable 异常
     */
    @Test
    public void openGaussRoutineDdl() throws Throwable {
        Assume.assumeTrue("openGauss not reachable", reachable(15434));
        String database = "gaussdb";
        String schema = "public";
        try (ShellJdbcClient client = open("opengauss-jdbc", "7.0.0-og",
                "jdbc:opengauss://127.0.0.1:15434/gaussdb", "gaussdb", "OpenGauss@2026", null)) {
            try {
                client.executeSqlSimple(database, null,
                        "DROP FUNCTION IF EXISTS " + schema + "." + FUNCTION + "(integer)");
                client.executeSqlSimple(database, null, "CREATE OR REPLACE FUNCTION " + schema + "." + FUNCTION
                        + "(a integer) RETURNS integer LANGUAGE sql AS $$ SELECT a + 1 $$");
                DBFunction function = client.selectFunction(client.functionParam(database, schema, FUNCTION));
                assertNotNull("函数未查询到", function);
                String ddl = function.getCreateDefinition();
                assertNotNull("函数 DDL 为空", ddl);
                assertTrue(ddl, ddl.contains("FUNCTION"));
                assertTrue(ddl, ddl.contains(FUNCTION));
                assertTrue(ddl, ddl.contains("a + 1"));
            } finally {
                try {
                    client.executeSqlSimple(database, null,
                            "DROP FUNCTION IF EXISTS " + schema + "." + FUNCTION + "(integer)");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * MySQL：函数与过程信息页 DDL 回填（SHOW CREATE）。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mysqlRoutineDdl() throws Throwable {
        Assume.assumeTrue("MySQL not reachable", reachable(33306));
        String database = "easyshell_jdbc_routine_it";
        try (ShellJdbcClient client = open("mysql-6-or-later", "26.10.0",
                "jdbc:mysql://127.0.0.1:33306/?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8",
                "root", "mysql@2026", database)) {
            try {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                client.executeSqlSimple(null, null, "CREATE DATABASE `" + database
                        + "` CHARACTER SET utf8mb4");
                client.executeSqlSimple(database, null, "CREATE FUNCTION `" + FUNCTION
                        + "`(a INT) RETURNS INT DETERMINISTIC RETURN a + 1");
                client.executeSqlSimple(database, null, "CREATE PROCEDURE `" + PROCEDURE
                        + "`(IN x INT) SET @jdbc_routine_ddl = x + 1");
                this.assertRoutineDdl(client, database, null, "FUNCTION", "RETURN a + 1",
                        "PROCEDURE", "SET @jdbc_routine_ddl = x + 1");
            } finally {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * HSQLDB：标准 SQL INFORMATION_SCHEMA.ROUTINES 中 ROUTINE_DEFINITION 已是完整 CREATE 语句。
     *
     * @throws Throwable 异常
     */
    @Test
    public void hsqldbStandardSqlRoutineDdl() throws Throwable {
        String upper = FUNCTION.toUpperCase(Locale.ROOT);
        try (ShellJdbcClient client = open("hsqldb-jdbc", "2.7.4",
                "jdbc:hsqldb:mem:jdbc_routine_ddl_it", "SA", "", null)) {
            client.executeSqlSimple(null, null, "CREATE FUNCTION PUBLIC." + upper
                    + "(a INTEGER) RETURNS INTEGER RETURN a + 1");
            DBFunction function = client.selectFunction(client.functionParam(null, "PUBLIC", upper));
            assertNotNull("HSQLDB 函数未查询到", function);
            String ddl = function.getCreateDefinition();
            assertNotNull("HSQLDB 函数 DDL 为空", ddl);
            String upperDdl = ddl.toUpperCase(Locale.ROOT);
            assertTrue(ddl, upperDdl.contains("CREATE FUNCTION"));
            assertTrue(ddl, upperDdl.contains(upper));
            assertTrue(ddl, upperDdl.contains("RETURN A+1"));
        }
    }

    /**
     * 断言列表查询不强制生成 DDL，信息页 full 查询回填 DDL。
     *
     * @param client         客户端
     * @param database       库
     * @param schema         模式（可空）
     * @param functionHeader 函数 DDL 头
     * @param functionBody   函数体片段
     * @param procedureHead  过程 DDL 头
     * @param procedureBody  过程体片段
     */
    private void assertRoutineDdl(ShellJdbcClient client, String database, String schema,
                                  String functionHeader, String functionBody,
                                  String procedureHead, String procedureBody) {
        // 列表查询（full=false）不强制生成 DDL
        DBFunctionSelectParam simpleFunction = new DBFunctionSelectParam(database, schema, FUNCTION);
        DBFunction simple = client.selectFunction(simpleFunction);
        assertNotNull("函数不存在: " + FUNCTION, simple);
        assertNull("列表查询不应生成函数 DDL", simple.getCreateDefinition());

        DBFunction function = client.selectFunction(client.functionParam(database, schema, FUNCTION));
        assertNotNull("函数未查询到", function);
        String functionDdl = function.getCreateDefinition();
        assertNotNull("函数 DDL 为空", functionDdl);
        assertTrue(functionDdl, functionDdl.toUpperCase(Locale.ROOT).startsWith("CREATE "));
        assertTrue(functionDdl, functionDdl.contains(functionHeader));
        assertTrue(functionDdl, functionDdl.contains(FUNCTION));
        assertTrue(functionDdl, functionDdl.contains(functionBody));

        DBProcedureSelectParam simpleProcedure = new DBProcedureSelectParam(database, schema, PROCEDURE);
        DBProcedure simpleProc = client.selectProcedure(simpleProcedure);
        assertNotNull("过程不存在: " + PROCEDURE, simpleProc);
        assertNull("列表查询不应生成过程 DDL", simpleProc.getCreateDefinition());

        DBProcedure procedure = client.selectProcedure(client.procedureParam(database, schema, PROCEDURE));
        assertNotNull("过程未查询到", procedure);
        String procedureDdl = procedure.getCreateDefinition();
        assertNotNull("过程 DDL 为空", procedureDdl);
        assertTrue(procedureDdl, procedureDdl.toUpperCase(Locale.ROOT).startsWith("CREATE "));
        assertTrue(procedureDdl, procedureDdl.contains(procedureHead));
        assertTrue(procedureDdl, procedureDdl.contains(PROCEDURE));
        assertTrue(procedureDdl, procedureDdl.contains(procedureBody));
    }
}
