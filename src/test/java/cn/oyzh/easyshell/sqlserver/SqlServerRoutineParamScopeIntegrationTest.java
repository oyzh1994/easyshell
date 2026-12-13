package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.generator.function.SqlServerFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 函数参数回显 / 新增参数保存 / 定义完整性回归测试。
 *
 * <p>对应用户报告：SQLServer 新增参数后，回显消失（确认是丢失了还是没添加成功），
 * 另外定义的换行符和注释也没有了。</p>
 *
 * <p>真库探针确认三个事实：</p>
 * <ol>
 *   <li>参数其实<b>已添加成功</b>（SYS.PARAMETERS 有记录），但 {@code listRoutineParamByOid}
 *       用无参 {@code connection()}（落默认库 master）按目标库 oid 查参数，回读为空 → 回显消失。</li>
 *   <li>新增参数触发 {@code signatureChanged}，生成器产出 {@code DROP FUNCTION; CREATE OR ALTER FUNCTION}
 *       两段同批执行，SQLServer 要求 CREATE 必须是批次首句 → 报
 *       {@code 'CREATE FUNCTION' must be the first statement in a query batch}，保存失败。</li>
 *   <li>定义的换行/注释在读取、改写、保存、回读全链路均保留，未发现独立丢失点。</li>
 * </ol>
 *
 * <p>本类刻意用<b>不指定 database 的连接</b>（默认库 master）在目标库操作，精确复现用户场景。</p>
 *
 * <p>反向验证：① 把 {@code listRoutineParamByOid} 改回无参 connection，
 * {@link #selectFunctionReadsParamsFromTargetDatabase()} 精确失败（参数为空）；
 * ② 去掉生成器的 {@code GO} 分隔，{@link #addParamThenSaveAndReadBack()} 精确失败（保存抛
 * 'CREATE FUNCTION' must be first statement）。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerRoutineParamScopeIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_ROUTINE_PARAM_SCOPE";
    private static final String FN = "FN_PARAM_SCOPE";
    private static final String FN_ADD = "FN_PARAM_SCOPE_ADD";
    private static final String PROC = "PROC_PARAM_SCOPE";
    private static final String BODY_COMMENT = "-- 这是函数体注释";

    /** 不指定 database 的连接：模拟用户连到默认库 master 后浏览其他库。 */
    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA ' + '" + wrap(SCHEMA) + "')");
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                for (String fn : new String[]{FN, FN_ADD}) {
                    client.executeSqlSimple(DATABASE, SCHEMA,
                            "IF OBJECT_ID('" + qualified(fn) + "','FN') IS NOT NULL DROP FUNCTION " + qualified(fn));
                }
                client.executeSqlSimple(DATABASE, SCHEMA,
                        "IF OBJECT_ID('" + qualified(PROC) + "','P') IS NOT NULL DROP PROCEDURE " + qualified(PROC));
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL EXEC('DROP SCHEMA ' + '" + wrap(SCHEMA) + "')");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 核心守卫：设计页 selectFunction 必须能从目标库回读到参数。
     * <p>反向验证：listRoutineParamByOid 用回无参 connection（落 master）后，此处参数为空而精确失败。</p>
     */
    @Test
    public void selectFunctionReadsParamsFromTargetDatabase() {
        SqlServerFunction fn = client.selectFunction(client.functionParam(DATABASE, SCHEMA, FN));
        assertNotNull("目标库函数应可查询", fn);
        assertNotNull("参数列表不应为 null", fn.getParams());
        assertEquals("参数必须回读（落 master 会读成 0 个）", 2, fn.getParams().size());
        assertTrue("参数名应回读", fn.getParams().stream().anyMatch(p -> "a".equals(p.getName())));
        assertTrue("参数名应回读", fn.getParams().stream().anyMatch(p -> "b".equals(p.getName())));
    }

    /** 定义读取必须保留函数体内的换行与注释（读取链路守卫）。 */
    @Test
    public void selectFunctionPreservesDefinitionNewlinesAndComments() {
        SqlServerFunction fn = client.selectFunction(client.functionParam(DATABASE, SCHEMA, FN));
        assertNotNull(fn);
        SqlServerFunction readFn = client.selectFunction(client.functionParam(DATABASE, SCHEMA, FN));
        assertNotNull(readFn);
        String def = readFn.getDefinition();
        assertNotNull("定义不应为空", def);
        assertTrue("定义应保留换行", def.contains("\n"));
        assertTrue("定义应保留函数体注释", def.contains(BODY_COMMENT));
    }

    /**
     * 新增参数 → 保存 → 回读闭环：新增 @c 后保存成功，回读参数变为 3 个且定义完整。
     * <p>反向验证：去掉生成器的 GO 分隔，保存抛 'CREATE FUNCTION' must be first statement，
     * 本用例精确失败。</p>
     */
    @Test
    public void addParamThenSaveAndReadBack() throws Exception {
        SqlServerFunction fn = client.selectFunction(client.functionParam(DATABASE, SCHEMA, FN_ADD));
        assertNotNull(fn);
        int originalCount = fn.getParams() == null ? 0 : fn.getParams().size();

        SqlServerFunction temp = new SqlServerFunction();
        temp.setName(FN_ADD);
        temp.setSchema(SCHEMA);
        temp.setDbName(DATABASE);
        temp.setDefinition(fn.getDefinition());
        List<SqlServerRoutineParam> params = new ArrayList<>();
        SqlServerRoutineParam p1 = new SqlServerRoutineParam();
        p1.setName("a"); p1.setType("int"); p1.setMode("IN"); params.add(p1);
        SqlServerRoutineParam p2 = new SqlServerRoutineParam();
        p2.setName("b"); p2.setType("int"); p2.setMode("IN"); params.add(p2);
        SqlServerRoutineParam p3 = new SqlServerRoutineParam();
        p3.setName("c"); p3.setType("int"); p3.setMode("IN"); p3.setCreated(true); params.add(p3);
        temp.setParams(params);
        // 原始签名 = 修改前的两个参数，触发 signatureChanged → DROP + CREATE
        temp.setOriginalParams(List.of(p1, p2));

        DBFunctionAlertParam<SqlServerFunction> alertParam = new DBFunctionAlertParam<>(DATABASE, SCHEMA);
        alertParam.setFunction(temp);
        client.alertFunction(alertParam); // 修复前：'CREATE FUNCTION' must be first statement

        SqlServerFunction after = client.selectFunction(client.functionParam(DATABASE, SCHEMA, FN_ADD));
        assertNotNull(after);
        assertNotNull("回读参数不应为 null", after.getParams());
        assertEquals("新增参数应落库并回读", originalCount + 1, after.getParams().size());
        assertTrue("新参数 @c 应回读", after.getParams().stream().anyMatch(p -> "c".equals(p.getName())));
        assertTrue("保存后定义仍应保留换行", after.getDefinition() != null && after.getDefinition().contains("\n"));
        assertTrue("保存后定义仍应保留注释", after.getDefinition() != null && after.getDefinition().contains(BODY_COMMENT));
    }

    /** 过程路径同样必须按目标库回读参数（listProcedureParam 的 database 修复守卫）。 */
    @Test
    public void selectProcedureReadsParamsFromTargetDatabase() {
        SqlServerProcedure proc = client.selectProcedure(client.procedureParam(DATABASE, SCHEMA, PROC));
        assertNotNull("目标库过程应可查询", proc);
        assertNotNull("参数列表不应为 null", proc.getParams());
        assertTrue("过程参数必须回读（落 master 会读成 0 个）",
                proc.getParams().size() >= 2);
        assertTrue("过程名应回读", proc.getParams().stream().anyMatch(p -> "p1".equals(p.getName())));
    }

    // ===== 辅助方法 =====

    private static void prepareFixture() throws Exception {
        for (String fn : new String[]{FN, FN_ADD}) {
            client.executeSqlSimple(DATABASE, SCHEMA,
                    "IF OBJECT_ID('" + qualified(fn) + "','FN') IS NOT NULL DROP FUNCTION " + qualified(fn));
            String ddl = "CREATE FUNCTION " + qualified(fn) + " (@a INT, @b INT)\n"
                    + "RETURNS INT\n"
                    + "AS\n"
                    + "BEGIN\n"
                    + "    " + BODY_COMMENT + "\n"
                    + "    DECLARE @x INT = @a + @b;\n"
                    + "    RETURN @x;\n"
                    + "END";
            client.executeSqlSimple(DATABASE, SCHEMA, ddl);
        }
        client.executeSqlSimple(DATABASE, SCHEMA,
                "IF OBJECT_ID('" + qualified(PROC) + "','P') IS NOT NULL DROP PROCEDURE " + qualified(PROC));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE PROCEDURE " + qualified(PROC) + " (@p1 INT, @p2 INT)\n"
                        + "AS\n"
                        + "BEGIN\n"
                        + "    SELECT @p1 + @p2;\n"
                        + "END");
    }

    /** 直查底表确认参数确实入库（区分「没添加成功」与「回读丢失」）。 */
    @Test
    public void paramsActuallyExistInTargetDatabase() throws Exception {
        Connection conn = client.connection(DATABASE, null);
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT O.OBJECT_ID FROM SYS.OBJECTS O JOIN SYS.SCHEMAS S ON S.SCHEMA_ID=O.SCHEMA_ID "
                        + "WHERE S.NAME=? AND O.NAME=?")) {
            ps.setString(1, SCHEMA);
            ps.setString(2, FN);
            ResultSet rs = ps.executeQuery();
            assertTrue("函数应存在", rs.next());
            long oid = rs.getLong(1);
            try (PreparedStatement ps2 = conn.prepareStatement(
                    "SELECT COUNT(*) FROM SYS.PARAMETERS P WHERE P.OBJECT_ID=? AND P.PARAMETER_ID>0")) {
                ps2.setLong(1, oid);
                ResultSet rs2 = ps2.executeQuery();
                rs2.next();
                assertEquals("底表应有 2 个入参（确认参数添加成功）", 2, rs2.getInt(1));
            }
        }
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 不设置 database，模拟默认库连接。 */
    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient c = new ShellSqlServerClient(connect);
        c.start(10000);
        Assume.assumeTrue("client not connected", c.isConnected());
        return c;
    }

    private static String qualified(String name) {
        return wrap(SCHEMA) + "." + wrap(name);
    }

    private static String wrap(String name) {
        return "[" + name + "]";
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
