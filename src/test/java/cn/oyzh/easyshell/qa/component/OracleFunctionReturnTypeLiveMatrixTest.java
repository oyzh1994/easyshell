package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.routine.DBFunction;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.UUID;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Oracle 函数「各种返回值类型 + 参数类型」真库矩阵（23c / 11g 双 lane）。
 *
 * <p>用户实测 BIGINT 返回值一直编译失败。设计页类型下拉复用表列类型清单，
 * BIGINT/INT/JSON 等能通过 SQL DDL，却在 PL/SQL 例程签名里编译成 INVALID。
 * 当前源码已有 OracleRoutineParam.routineType 归一化，本矩阵逐类型逐版本验证，
 * 并覆盖「BIGINT 带 size」「JSON 返回」「BOOLEAN 参数」等边界。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class OracleFunctionReturnTypeLiveMatrixTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void oracle23cReturnTypes() throws Throwable {
        runLane("oracle23", 31521, "SYSTEM", "FREEPDB1", "easyshell@2026");
    }

    @Test
    public void oracle11gReturnTypes() throws Throwable {
        runLane("oracle11g", 21521, "SYSTEM", "XE", "easyshell@2026");
    }

    private void runLane(String laneId, int port, String user, String database, String defaultPwd) throws Throwable {
        String host = System.getProperty("oracle.host", "127.0.0.1");
        String p = System.getProperty(laneId + ".port", String.valueOf(port));
        String hostProp = System.getProperty(laneId + ".host", host);
        String u = System.getProperty(laneId + ".user", user);
        String password = System.getProperty(laneId + ".password", defaultPwd);
        String db = System.getProperty(laneId + ".database", database);
        int actualPort = Integer.parseInt(p);
        Assume.assumeTrue(laneId + " endpoint is not reachable", isReachable(hostProp, actualPort));

        final ShellOracleClient client = open(hostProp, actualPort, u, password, db);
        final String schema = u.toUpperCase(Locale.ROOT);
        final CoverageMatrix matrix = new CoverageMatrix();
        final DbDriver driver = new SimpleLiveDbDriver(laneId + "-return", DBDialect.ORACLE, client,
                db, schema, "\"");
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        // Oracle 11g 的 SQL 层没有 BOOLEAN 类型，PL/SQL 函数能创建但无法从 SELECT 调用；
        // 23c 起 SQL 层支持 BOOLEAN。按真库版本显式跳过，不伪装成 PASS。
        final boolean sqlBooleanSupported;
        try {
            String version = client.selectVersion();
            int major = -1;
            if (version != null) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d+)").matcher(version);
                if (m.find()) {
                    major = Integer.parseInt(m.group(1));
                }
            }
            sqlBooleanSupported = major >= 23;
        } catch (Exception ex) {
            throw new IllegalStateException("无法探测 Oracle 版本", ex);
        }

        // [type, 是否带size, 函数体返回表达式, 期望JDBC值前缀]
        String[][] cases = {
                {"NUMBER", "", "123", "123"},
                {"BIGINT", "", "123456789012", "123456789012"},
                {"BIGINT", "19", "123456789012", "123456789012"},
                {"INT", "", "456", "456"},
                {"INTEGER", "", "789", "789"},
                {"SMALLINT", "", "12", "12"},
                {"VARCHAR2", "", "'abc'", "abc"},
                {"DATE", "", "DATE '2020-01-02'", "2020-01-02"},
                {"CLOB", "", "'clobval'", "clobval"},
                {"FLOAT", "", "1.5", "1.5"},
                {"BOOLEAN", "", "TRUE", "true"},
                {"JSON", "", "'{\"k\":1}'", "{\"k\":1}"},
        };
        try {
            for (String[] c : cases) {
                final String type = c[0];
                final String size = c[1];
                final String expr = c[2];
                final String expected = c[3];
                final String name = "QA_RT_" + type.replace(" ", "_")
                        + (size.isEmpty() ? "" : "_S" + size) + "_" + suffix;
                if ("BOOLEAN".equals(type) && !sqlBooleanSupported) {
                    ScenarioAssert.skip(driver, matrix, "func-return-BOOLEAN", "BOOLEAN 返回",
                            "Oracle 11g 的 SQL 层不支持 BOOLEAN，PL/SQL 函数无法从 SELECT 调用");
                    continue;
                }
                ScenarioAssert.check(driver, matrix, "func-return-" + type + (size.isEmpty() ? "" : "-size" + size),
                        "函数返回 " + type + (size.isEmpty() ? "" : "(" + size + ")") + " 可创建并调用", () -> {
                    try {
                        DBFunctionCreateParam<OracleFunction> param = new DBFunctionCreateParam<>(db, schema);
                        OracleFunction function = new OracleFunction();
                        function.setSchema(schema);
                        function.setName(name);
                        OracleRoutineParam ret = new OracleRoutineParam();
                        ret.setType(type);
                        if (!size.isEmpty()) {
                            ret.setSize(Integer.parseInt(size));
                        }
                        function.setReturnParam(ret);
                        function.setDefinition("BEGIN RETURN " + expr + "; END;");
                        param.setFunction(function);
                        client.createFunction(param);
                        DBFunction loaded = client.selectFunction(new DBFunctionSelectParam(db, schema, name));
                        assertNotNull("函数创建后未回读", loaded);
                        Object value = scalar(driver, "SELECT \"" + schema + "\".\"" + name + "\"() AS \"V\" FROM DUAL");
                        assertNotNull("函数调用返回 null", value);
                        String actual = String.valueOf(value);
                        assertTrue("返回值不符, 期望=" + expected + " 实际=" + actual, actual.startsWith(expected));
                    } catch (Throwable ex) {
                        throw rethrow(ex);
                    } finally {
                        try {
                            client.dropFunctionIfExists(client.selectFunction(new DBFunctionSelectParam(db, schema, name)));
                        } catch (Exception ignored) {
                            // 清理失败不掩盖测试结论
                        }
                    }
                });
            }

            // 参数类型：BIGINT/JSON/BOOLEAN 作为 IN 参数，函数体回传，验证 PL/SQL 签名映射
            String[][] paramCases = {
                    {"BIGINT", "123456789012", "P_IN", "123456789012"},
                    {"JSON", "'{\"k\":2}'", "P_IN", "{\"k\":2}"},
                    {"BOOLEAN", "TRUE", "P_IN", "true"},
            };
            for (String[] c : paramCases) {
                final String type = c[0];
                final String expr = c[1];
                final String mode = c[2];
                final String expected = c[3];
                final String name = "QA_PA_" + type + "_" + suffix;
                if ("BOOLEAN".equals(type) && !sqlBooleanSupported) {
                    ScenarioAssert.skip(driver, matrix, "func-param-BOOLEAN", "BOOLEAN 参数",
                            "Oracle 11g 的 SQL 层不支持 BOOLEAN 字面量，无法从 SELECT 传参");
                    continue;
                }
                ScenarioAssert.check(driver, matrix, "func-param-" + type,
                        "函数 IN 参数 " + type + " 可创建并回传", () -> {
                    try {
                        DBFunctionCreateParam<OracleFunction> param = new DBFunctionCreateParam<>(db, schema);
                        OracleFunction function = new OracleFunction();
                        function.setSchema(schema);
                        function.setName(name);
                        OracleRoutineParam in = new OracleRoutineParam();
                        in.setName("P_IN");
                        in.setType(type);
                        in.setMode("IN");
                        function.setParams(java.util.List.of(in));
                        OracleRoutineParam ret = new OracleRoutineParam();
                        ret.setType("VARCHAR2");
                        function.setReturnParam(ret);
                        String body = "BEGIN RETURN TO_CHAR(" + ("BOOLEAN".equals(type) ? "CASE WHEN P_IN THEN 'true' ELSE 'false' END" : "P_IN") + "); END;";
                        function.setDefinition(body);
                        param.setFunction(function);
                        client.createFunction(param);
                        DBFunction loaded = client.selectFunction(new DBFunctionSelectParam(db, schema, name));
                        assertNotNull("函数创建后未回读", loaded);
                        Object value = scalar(driver, "SELECT \"" + schema + "\".\"" + name + "\"(" + expr + ") AS \"V\" FROM DUAL");
                        assertNotNull("函数调用返回 null", value);
                        assertTrue("参数回传不符, 期望=" + expected + " 实际=" + value,
                                String.valueOf(value).startsWith(expected));
                    } catch (Throwable ex) {
                        throw rethrow(ex);
                    } finally {
                        try {
                            client.dropFunctionIfExists(client.selectFunction(new DBFunctionSelectParam(db, schema, name)));
                        } catch (Exception ignored) {
                            // 清理失败不掩盖测试结论
                        }
                    }
                });
            }
        } finally {
            try {
                client.close();
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
        System.out.println(matrix.render());
        assertFalse(laneId + " 函数返回值矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static ShellOracleClient open(String host, int port, String user, String password, String database) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ORACLE);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setDatabase(database);
        connect.setConnectTimeOut(5);
        ShellOracleClient client = new ShellOracleClient(connect);
        client.start(5000);
        assertTrue("Oracle 真库连接失败", client.isConnected());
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
}
