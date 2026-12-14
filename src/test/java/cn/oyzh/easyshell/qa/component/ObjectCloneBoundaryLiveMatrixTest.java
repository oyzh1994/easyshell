package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 组件真库矩阵 · 用户实测反复命中的对象生命周期边界。
 *
 * <p>当前覆盖两类此前被“普通短名用例”掩盖的问题：</p>
 * <ol>
 *     <li>Oracle 自定义类型删除：对象类型、集合类型、引号小写名、带依赖 FORCE 删除。</li>
 *     <li>Oracle 触发器克隆：源名较长时 UI 生成的 name + cloneSuffix 超过 11g 的 30 字符限制。</li>
 * </ol>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ObjectCloneBoundaryLiveMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String SCHEMA = "SYSTEM";

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellOracleColumnUtil.init();
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("对象克隆/删除边界真库矩阵"));
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    @Test
    public void oracle11gTypeDropScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE11G", 21521, "SYSTEM", "sid:XE", "easyshell@2026");
        Assume.assumeTrue("Oracle 11g 端口不可达", reachable(ep.host, ep.port));
        ShellOracleClient client = open(ep);
        try {
            check("ORACLE11G", MATRIX, "type-drop-object", "DROP TYPE 删除对象类型", () -> {
                String name = "QA_ORA_TYPE_OBJ";
                dropTypeQuiet(client, name);
                sql(client, "CREATE TYPE \"" + name + "\" AS OBJECT (\"V\" NUMBER)");
                assertTrue("前置：对象类型应存在", existType(client, name));
                client.dropType(client.type(null, SCHEMA, name));
                assertFalse("对象类型删除失败", existType(client, name));
            });

            check("ORACLE11G", MATRIX, "type-drop-with-body", "DROP TYPE 删除带 TYPE BODY 的对象类型", () -> {
                String name = "QA_ORA_TYPE_BODY";
                dropTypeQuiet(client, name);
                sql(client, "CREATE TYPE \"" + name + "\" AS OBJECT (\"V\" NUMBER, MEMBER FUNCTION GETV RETURN NUMBER)");
                sql(client, "CREATE TYPE BODY \"" + name + "\" AS MEMBER FUNCTION GETV RETURN NUMBER IS BEGIN RETURN \"V\"; END; END;");
                assertTrue("前置：带 body 的类型应存在", existType(client, name));
                client.dropType(client.type(null, SCHEMA, name));
                assertFalse("带 body 的类型删除失败", existType(client, name));
                org.junit.Assert.assertEquals("TYPE BODY 未随类型删除", "0",
                        client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM ALL_OBJECTS WHERE OWNER='"
                                + SCHEMA + "' AND OBJECT_NAME='" + name + "' AND OBJECT_TYPE='TYPE BODY'"));
            });

            check("ORACLE11G", MATRIX, "type-drop-collection", "DROP TYPE 删除集合类型", () -> {
                String name = "QA_ORA_TYPE_COLL";
                dropTypeQuiet(client, name);
                sql(client, "CREATE TYPE \"" + name + "\" AS TABLE OF NUMBER");
                assertTrue("前置：集合类型应存在", existType(client, name));
                client.dropType(client.type(null, SCHEMA, name));
                assertFalse("集合类型删除失败", existType(client, name));
            });

            check("ORACLE11G", MATRIX, "type-drop-quoted-mixed", "DROP TYPE 删除引号小写类型名", () -> {
                String name = "qa_ora_type_mixed";
                dropTypeQuiet(client, name);
                sql(client, "CREATE TYPE \"" + name + "\" AS OBJECT (\"V\" NUMBER)");
                assertTrue("前置：小写类型应存在", existType(client, name));
                client.dropType(client.type(null, SCHEMA, name));
                assertFalse("小写类型删除失败", existType(client, name));
            });

            check("ORACLE11G", MATRIX, "type-clone-then-drop", "长类型名克隆后创建并可删除", () -> {
                String source = "QA_ORA_TYPE_CLONE_SOURCE";
                String cloneName = ShellDdlHelper.cloneObjectName(
                        source, DBUtil.genCloneName(), DBDialect.ORACLE);
                assertTrue("类型克隆名必须不超过 30: " + cloneName, cloneName.length() <= 30);
                dropTypeQuiet(client, cloneName);
                sql(client, "CREATE TYPE \"" + cloneName + "\" AS OBJECT (\"V\" NUMBER)");
                assertTrue("前置：克隆类型应创建成功", existType(client, cloneName));
                client.dropType(client.type(null, SCHEMA, cloneName));
                assertFalse("克隆类型删除失败", existType(client, cloneName));
            });

            check("ORACLE11G", MATRIX, "type-drop-force-dependency", "DROP TYPE FORCE 删除被过程依赖的类型", () -> {
                String type = "QA_ORA_TYPE_FORCE";
                String proc = "QA_ORA_USE_TYPE";
                dropTypeQuiet(client, type);
                quiet(client, "DROP PROCEDURE \"" + proc + "\"");
                sql(client, "CREATE TYPE \"" + type + "\" AS OBJECT (\"V\" NUMBER)");
                sql(client, "CREATE PROCEDURE \"" + proc + "\" AS V \"" + type + "\"; BEGIN V := \""
                        + type + "\"(1); END;");
                assertTrue("前置：被依赖类型应存在", existType(client, type));
                client.dropType(client.type(null, SCHEMA, type));
                assertFalse("FORCE 删除被依赖类型失败", existType(client, type));
                quiet(client, "DROP PROCEDURE \"" + proc + "\"");
            });
        } finally {
            close(client);
        }
    }

    @Test
    public void oracle11gTriggerCloneNameBoundary() throws Throwable {
        Endpoint ep = endpoint("ORACLE11G", 21521, "SYSTEM", "sid:XE", "easyshell@2026");
        Assume.assumeTrue("Oracle 11g 端口不可达", reachable(ep.host, ep.port));
        ShellOracleClient client = open(ep);
        try {
            check("ORACLE11G", MATRIX, "trigger-clone-name-length", "长触发器名克隆后不超过 30 字符", () -> {
                String table = "QA_ORA_TRG_CLONE_T";
                String source = "QA_TRIGGER_CLONE_SOURCE"; // 23 字符 + 12 字符后缀 = 越界
                String currentCloneName = source + DBUtil.genCloneName();
                assertTrue("测试前置：旧命名规则应构造出超长名称，实际=" + currentCloneName,
                        currentCloneName.length() > 30);

                quiet(client, "DROP TABLE \"" + table + "\"");
                sql(client, "CREATE TABLE \"" + table + "\" (\"ID\" NUMBER)");
                sql(client, "CREATE OR REPLACE TRIGGER \"" + SCHEMA + "\".\"" + source
                        + "\" BEFORE INSERT ON \"" + table + "\" FOR EACH ROW BEGIN :NEW.\"ID\" := 1; END;");

                String definition = client.showCreateTrigger(client.trigger(null, SCHEMA, source));
                assertTrue("前置：触发器定义应可回读", definition != null && !definition.isBlank());
                // 修复后 UI 走方言安全命名，真库断言 30 字符内可实际创建。
                String cloneName = ShellDdlHelper.cloneObjectName(
                        source, DBUtil.genCloneName(), DBDialect.ORACLE);
                assertTrue("方言安全克隆名必须不超过 30: " + cloneName, cloneName.length() <= 30);
                assertFalse("克隆名不能与原名相同", cloneName.equalsIgnoreCase(source));
                String newDefinition = ShellTriggerHelper.ensureTerminator(
                        ShellTriggerHelper.renameDefinition(definition, cloneName),
                        DBDialect.ORACLE);
                client.executeTriggerSql(null, SCHEMA,
                        ShellIndexHelper.parseSqlList(newDefinition, DBDialect.ORACLE));

                assertTrue("克隆触发器应真实创建: " + cloneName,
                        client.existTrigger(client.trigger(null, SCHEMA, cloneName)));
                quiet(client, "DROP TABLE \"" + table + "\"");
            });
        } finally {
            close(client);
        }
    }

    private static void sql(ShellOracleClient client, String sql) {
        client.executeSqlSimple(null, SCHEMA, sql);
    }

    private static void quiet(ShellOracleClient client, String sql) {
        try { client.executeSqlSimple(null, SCHEMA, sql); } catch (Exception ignored) { }
    }

    private static boolean existType(ShellOracleClient client, String name) {
        return !client.selectTypes(new DBTypeSelectParam(null, SCHEMA, name)).stream()
                .filter(t -> name.equalsIgnoreCase(t.getName()))
                .toList().isEmpty();
    }

    private static void dropTypeQuiet(ShellOracleClient client, String name) {
        DBType type = client.type(null, SCHEMA, name);
        type.setCascade(true);
        try { client.dropTypeIfExists(type); } catch (Exception ignored) { }
    }

    private static ShellOracleClient open(Endpoint ep) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType("Oracle");
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        ShellOracleClient client = new ShellOracleClient(connect);
        client.start(10000);
        assertTrue("Oracle 真库连接失败", client.isConnected());
        return client;
    }

    private static void close(ShellOracleClient client) {
        if (client != null) {
            try { client.close(); } catch (Exception ignored) { }
        }
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static Endpoint endpoint(String prefix, int port, String user, String database, String password) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", "127.0.0.1")),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", password)));
    }

    private static String env(String key, String def) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? def : value;
    }

    private record Endpoint(String host, int port, String user, String database, String password) { }
}
