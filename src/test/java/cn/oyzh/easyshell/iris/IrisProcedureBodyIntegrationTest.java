package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.generator.procedure.IrisProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS 存储过程设计页新建/修改体格式真库集成测试（Docker 容器 easyshell-iris）。
 * <p>回归默认空 BEGIN...END 块报 -51 An SQL statement expected, END found、纯注释块、无 BEGIN 纯 SQL 体、
 * 含 CASE...END 多语句体切分以及元数据回读空体再次保存的场景。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisProcedureBodyIntegrationTest {

    private static final String NS = "USER";
    private static final String SCH = "IRS_T_RT";
    private static final String LOG_TABLE = "P_RT_LOG";

    private static ShellIrisClient client;

    /**
     * 初始化 JavaFX、驱动并连接本地 Docker IRIS
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUpClass() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setName("iris-proc-body-it");
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost("127.0.0.1:11972");
        connect.setDatabase(NS);
        connect.setUser("_SYSTEM");
        connect.setPassword("Iris#Pass2026");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        client = new ShellIrisClient(connect);
        client.start(30000);
        assertTrue("IRIS real connection must be established", client.isConnected());
        client.executeSqlSimple(NS, SCH, "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE");
        client.executeSqlSimple(NS, NS, "CREATE SCHEMA \"" + SCH + "\"");
        client.executeSqlSimple(NS, SCH, "CREATE TABLE \"" + SCH + "\".\"" + LOG_TABLE + "\" (\"V\" INTEGER)");
    }

    /**
     * 清理测试 schema 并关闭客户端
     */
    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                client.executeSqlList(NS, null, List.of("DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE"));
            } finally {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
                client = null;
            }
        }
    }

    @Test
    public void testEmptyDefaultAndCommentOnlyBodiesCreateAndRun() {
        String[] bodies = {
                "BEGIN\n\t\nEND\n",
                "BEGIN\n\t-- Routine body goes here...\n\nEND",
                "",
                null,
                "-- user only wrote comment",
                ShellIrisHelper.routineBodyFromMetadata("", true)
        };
        for (int i = 0; i < bodies.length; i++) {
            String name = "P_RT_EMPTY_" + i;
            IrisProcedure p = procedure(name, bodies[i], List.of());
            create(NS, SCH, p, name);
            assertNotNull(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, name)));
            client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"" + name + "\"()");
        }
    }

    @Test
    public void testBareSqlAndCaseBodyExecuteAndSurviveBatchSplitting() {
        String insertOnly = "INSERT INTO \"" + SCH + "\".\"" + LOG_TABLE + "\" (\"V\") VALUES (:x)";
        IrisProcedure p1 = procedure("P_RT_BARE", insertOnly, List.of(inParam("x")));
        create(NS, SCH, p1, "P_RT_BARE");
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"P_RT_BARE\"(7)");
        assertEquals(1L, logCount());

        String caseBody = "BEGIN\n"
                + "\tINSERT INTO \"" + SCH + "\".\"" + LOG_TABLE + "\" (\"V\") VALUES (CASE WHEN :x > 0 THEN :x ELSE 0 END);\n"
                + "\tINSERT INTO \"" + SCH + "\".\"" + LOG_TABLE + "\" (\"V\") VALUES (:x + 10);\nEND";
        IrisProcedure p2 = procedure("P_RT_CASE", caseBody, List.of(inParam("x")));
        DBProcedureCreateParam<IrisProcedure> param = new DBProcedureCreateParam<>(NS, SCH);
        param.setDbName(NS);
        param.setSchema(SCH);
        param.setProcedure(p2);
        param.setProcedureName("P_RT_CASE");
        List<String> generated = IrisProcedureCreateSqlGenerator.generateSql(param, IrisProcedureCreateSqlGenerator.class);
        assertEquals(1, generated.size());
        assertEquals(1, ShellIrisUtil.splitSqlBatches(generated.get(0)).size());
        create(NS, SCH, p2, "P_RT_CASE");
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"P_RT_CASE\"(5)");

        List<IrisColumn> cols = client.selectColumns(new DBColumnSelectParam(NS, SCH, LOG_TABLE));
        DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> sel = new DBRecordSelectParam<>(NS, SCH, LOG_TABLE);
        sel.setColumns(cols);
        sel.setStart(0L);
        sel.setLimit(100L);
        List<Integer> values = new ArrayList<>();
        for (IrisRecord row : client.selectRecords(sel)) {
            values.add(((Number) row.getValue("V")).intValue());
        }
        assertEquals(3, values.size());
        assertTrue(values.contains(5));
        assertTrue(values.contains(15));
    }

    @Test
    public void testReloadedProcedureWithBlankMetadataBodyCanBeSavedAgain() {
        IrisProcedure created = procedure("P_RT_RESAVE", "BEGIN\n SELECT 1;\n SELECT 2;\nEND", List.of());
        create(NS, SCH, created, "P_RT_RESAVE");
        IrisProcedure loaded = client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_RT_RESAVE"));
        assertNotNull(loaded);
        assertNotNull(loaded.getDefinition());
        assertTrue(client.showCreateProcedure(loaded).contains("SELECT 1"));
        DBProcedureAlertParam<IrisProcedure> alert = new DBProcedureAlertParam<>(NS, SCH);
        alert.setDbName(NS);
        alert.setSchema(SCH);
        alert.setProcedure(loaded);
        alert.setProcedureName("P_RT_RESAVE");
        client.alertProcedure(alert);
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(NS, SCH, "P_RT_RESAVE")));
    }

    private static IrisProcedure procedure(String name, String body, List<IrisRoutineParam> params) {
        IrisProcedure p = new IrisProcedure();
        p.setDbName(NS);
        p.setSchema(SCH);
        p.setName(name);
        p.setDefinition(body);
        p.setParams(params);
        p.initStatus();
        return p;
    }

    private static IrisRoutineParam inParam(String name) {
        IrisRoutineParam param = new IrisRoutineParam();
        param.setName(name);
        param.setType("INTEGER");
        param.setMode("IN");
        param.setDbClient(client);
        return param;
    }

    private static void create(String ns, String sch, IrisProcedure p, String name) {
        DBProcedureCreateParam<IrisProcedure> cp = new DBProcedureCreateParam<>(ns, sch);
        cp.setDbName(ns);
        cp.setSchema(sch);
        cp.setProcedure(p);
        cp.setProcedureName(name);
        client.createProcedure(cp);
    }

    private static long logCount() {
        List<IrisColumn> cols = client.selectColumns(new DBColumnSelectParam(NS, SCH, LOG_TABLE));
        DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> sel = new DBRecordSelectParam<>(NS, SCH, LOG_TABLE);
        sel.setColumns(cols);
        sel.setStart(0L);
        sel.setLimit(100L);
        return client.selectRecordCount(sel);
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertTrue("iris-jdbc missing in drivers.json", (driver) != null);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
            assertTrue("IRIS JDBC jar not found locally", Files.isRegularFile(jarSource));
            Path versionDir = ShellJdbcDriverContext.REGISTRY.versionDir(driver, JdbcDriverVersion.SOURCE_REMOTE, "3.11.1");
            Files.createDirectories(versionDir);
            Files.copy(jarSource, versionDir.resolve("intersystems-jdbc-3.11.1.jar"), StandardCopyOption.REPLACE_EXISTING);
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion("3.11.1");
            version.setCoordinate("com.intersystems:intersystems-jdbc:3.11.1");
            version.setJarFile("intersystems-jdbc-3.11.1.jar");
            version.setDriverClass("com.intersystems.jdbc.IRISDriver");
            version.setSource(JdbcDriverVersion.SOURCE_REMOTE);
            version.setDepFiles(List.of());
            ShellJdbcDriverContext.REGISTRY.writeMetadata(versionDir, driver, version);
        }
    }
}
