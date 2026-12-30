package cn.oyzh.easyshell.iris;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.easyshell.iris.object.IrisForeignKey;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisTrigger;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS 各对象参数入口谓词收窄真库测试（Docker 容器 easyshell-iris）。
 * <p>覆盖表/列/索引/外键/视图/触发器/函数/过程：仅名称精确命中、仅 tableName 收窄、
 * 名称+tableName AND 交叉不匹配返回空（而非返回别的表同名/近名对象）、错误名称返回空/null、
 * 对象入口 existIndex/dropIndex(DBIndex) 与 existAutoIncrement 真实判定。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisParamNarrowingIntegrationTest {

    private static final String NS = "USER";
    private static final String SCH = "IRS_N";
    private static final String SCH_OTHER = "IRS_N_OTHER";

    private static ShellIrisClient client;

    @BeforeClass
    public static void setUpClass() throws Exception {
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        client = openClient();
        recreateSchema(SCH);
        recreateSchema(SCH_OTHER);
        prepareFixture();
    }

    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            dropSchema(SCH_OTHER);
            dropSchema(SCH);
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void n01TableColumnAndViewNarrowing() {
        DBTableSelectParam onlyTable = new DBTableSelectParam(NS, SCH);
        onlyTable.setTableName("N_P1");
        assertEquals(1, client.selectTables(onlyTable).size());
        assertEquals("N_P1", client.selectTables(onlyTable).get(0).getName());
        DBTableSelectParam wrongSch = new DBTableSelectParam(NS, SCH_OTHER);
        wrongSch.setTableName("N_P1");
        assertTrue("tableName existing in another schema must not match under SCH", client.selectTables(wrongSch).isEmpty());

        assertEquals(3, client.selectColumns(new DBColumnSelectParam(NS, SCH, "N_P1")).size());
        assertEquals(2, client.selectColumns(new DBColumnSelectParam(NS, SCH, "N_P2")).size());
        assertTrue(client.selectColumns(new DBColumnSelectParam(NS, SCH, "N_MISSING_T")).isEmpty());

        assertNotNull(client.selectView(new DBViewSelectParam(NS, SCH, "N_V1")));
        assertNull(client.selectView(new DBViewSelectParam(NS, SCH_OTHER, "N_V1")));
        assertNull(client.selectView(new DBViewSelectParam(NS, SCH, "N_V_MISSING")));
        DBViewSelectParam vp = new DBViewSelectParam(NS, SCH, "N_V1");
        assertEquals(1, client.selectViews(vp).size());
        DBViewSelectParam vpWrong = new DBViewSelectParam(NS, SCH_OTHER, "N_V1");
        assertTrue(client.selectViews(vpWrong).isEmpty());
        assertTrue("viewColumns must delegate to real columns for target view",
                client.viewColumns(new DBColumnSelectParam(NS, SCH, "N_V1")).size() >= 2);
    }

    @Test
    public void n02IndexCrossMismatchAndObjectOverloads() throws Exception {
        // indexName only (without tableName)
        DBIndexSelectParam byIndexOnly = new DBIndexSelectParam(NS, SCH, "IX_N1_A");
        List<IrisIndex> byIndexOnlyRes = client.selectIndexes(byIndexOnly);
        assertFalse(byIndexOnlyRes.isEmpty());
        for (IrisIndex idx : byIndexOnlyRes) {
            assertEquals("IX_N1_A", idx.getName());
            assertEquals("N_P1", idx.getTableName());
        }

        // tableName only
        DBIndexSelectParam t1Only = new DBIndexSelectParam(NS, SCH, null);
        t1Only.setTableName("N_P1");
        List<IrisIndex> t1Indexes = client.selectIndexes(t1Only);
        assertEquals("all non-primary indexes on N_P1 belong to N_P1 and exclude PK", 2, t1Indexes.size());
        for (IrisIndex idx : t1Indexes) {
            assertEquals("N_P1", idx.getTableName());
            assertFalse("IDKEY".equals(idx.getName()));
        }

        // indexName + matching tableName -> hit
        DBIndexSelectParam bothMatch = new DBIndexSelectParam(NS, SCH, "IX_N1_A");
        bothMatch.setTableName("N_P1");
        assertEquals(1, client.selectIndexes(bothMatch).size());

        // indexName + mismatched tableName (name exists on another table) -> MUST be empty
        DBIndexSelectParam crossMiss = new DBIndexSelectParam(NS, SCH, "IX_N1_A");
        crossMiss.setTableName("N_P2");
        assertTrue("index name + different table must use AND (empty result)",
                client.selectIndexes(crossMiss).isEmpty());

        // indexName only on non-existing table -> empty
        DBIndexSelectParam idxWithGhostTable = new DBIndexSelectParam(NS, SCH, "IX_N1_A");
        idxWithGhostTable.setTableName("N_NO_TABLE");
        assertTrue(client.selectIndexes(idxWithGhostTable).isEmpty());

        // wrong indexName -> empty
        assertTrue(client.selectIndexes(new DBIndexSelectParam(NS, SCH, "IX_NO_SUCH_ZZ")).isEmpty());

        // Object overload existIndex(DBIndex) and dropIndex(DBIndex)
        IrisIndex existTarget = new IrisIndex("IX_N2_B");
        existTarget.setDbName(NS);
        existTarget.setSchema(SCH);
        existTarget.setTableName("N_P2");
        assertTrue("existIndex(DBIndex) must find real index", client.existIndex(existTarget));
        IrisIndex ghost = new IrisIndex("IX_GHOST_ZZ");
        ghost.setDbName(NS);
        ghost.setSchema(SCH);
        ghost.setTableName("N_P2");
        assertFalse(client.existIndex(ghost));

        IrisIndex toDrop = new IrisIndex("IX_N2_TMP");
        toDrop.setDbName(NS);
        toDrop.setSchema(SCH);
        toDrop.setTableName("N_P2");
        client.dropIndex(toDrop);
        assertFalse("dropIndex(DBIndex) must drop target index and leave others", client.existIndex(toDrop));
        assertTrue(client.existIndex(existTarget));

        // selectIndexes must NOT return primary key index rows
        for (IrisIndex idx : client.selectIndexes(t1Only)) {
            assertFalse("PRIMARY".equals(idx.getType()));
        }
    }

    @Test
    public void n03ForeignKeyAndTriggerCrossNarrowing() {
        // Foreign keys by table (DBForeignKeySelectParam contract is schema + tableName)
        List<IrisForeignKey> fkT1 = client.selectForeignKeys(new DBForeignKeySelectParam(NS, SCH, "N_P1"));
        assertEquals(1, fkT1.size());
        assertEquals("FK_N_P1_REF", fkT1.get(0).getName());
        assertFalse("FK columns populated", fkT1.get(0).getColumns().isEmpty());
        assertEquals("REF_ID", fkT1.get(0).getColumns().get(0));
        assertEquals("N_REF", fkT1.get(0).getReferencedTable());
        List<IrisForeignKey> fkT2 = client.selectForeignKeys(new DBForeignKeySelectParam(NS, SCH, "N_P2"));
        assertTrue(fkT2.isEmpty());
        List<IrisForeignKey> fkMissing = client.selectForeignKeys(new DBForeignKeySelectParam(NS, SCH, "N_NO_TABLE"));
        assertTrue(fkMissing.isEmpty());
        List<IrisForeignKey> fkWrongSch = client.selectForeignKeys(new DBForeignKeySelectParam(NS, SCH_OTHER, "N_P1"));
        assertTrue(fkWrongSch.isEmpty());

        // Triggers: name-only, tableName-only, name+tableName cross mismatch, wrong name
        assertEquals(1, client.selectTriggers(new DBTriggerSelectParam(NS, SCH, "TR_N_ONE")).size());
        DBTriggerSelectParam tOnly = new DBTriggerSelectParam(NS, SCH, null);
        tOnly.setTableName("N_P2");
        List<IrisTrigger> t2Trigs = client.selectTriggers(tOnly);
        assertEquals(1, t2Trigs.size());
        assertEquals("TR_N_TWO", t2Trigs.get(0).getName());

        DBTriggerSelectParam trigBothMatch = new DBTriggerSelectParam(NS, SCH, "TR_N_ONE");
        trigBothMatch.setTableName("N_P1");
        assertEquals(1, client.selectTriggers(trigBothMatch).size());

        DBTriggerSelectParam trigCrossMiss = new DBTriggerSelectParam(NS, SCH, "TR_N_ONE");
        trigCrossMiss.setTableName("N_P2");
        assertTrue("triggerName belonging to another table + wrong tableName must return empty",
                client.selectTriggers(trigCrossMiss).isEmpty());

        DBTriggerSelectParam trigGhostTable = new DBTriggerSelectParam(NS, SCH, "TR_N_ONE");
        trigGhostTable.setTableName("N_GHOST_T");
        assertTrue(client.selectTriggers(trigGhostTable).isEmpty());
        assertTrue(client.selectTriggers(new DBTriggerSelectParam(NS, SCH, "TR_NO_SUCH_ZZ")).isEmpty());
    }

    @Test
    public void n04RoutineFunctionVsProcedureAndParamNarrowing() throws Exception {
        // Function list narrowed by name: must not return same-prefix function or procedure
        List<IrisFunction> fnList = client.selectFunctions(new DBFunctionSelectParam(NS, SCH, "FN_N_A"));
        assertEquals("only exact function name matched, block procedure excluded from functions: " + fnList.size(),
                1, fnList.size());
        assertEquals("FN_N_A", fnList.get(0).getName());
        List<IrisFunction> fnAll = client.selectFunctions(NS, SCH);
        List<String> fnNames = new ArrayList<>();
        for (IrisFunction f : fnAll) {
            fnNames.add(f.getName());
        }
        assertTrue("functions list must contain FN_N_A and FN_N_B: " + fnNames,
                fnNames.contains("FN_N_A") && fnNames.contains("FN_N_B"));
        assertFalse("block-body procedure must NOT be listed as function (DATA_TYPE discriminator)",
                fnNames.contains("PR_N_A"));
        assertFalse("table Extent pseudo routines must not appear as functions",
                fnNames.stream().anyMatch(n -> n.endsWith("_Extent") || n.equals("Extent")));

        List<IrisProcedure> prAll = client.selectProcedures(NS, SCH);
        List<String> prNames = new ArrayList<>();
        for (IrisProcedure p : prAll) {
            prNames.add(p.getName());
        }
        assertTrue("procedures must include block-body PR_N_A and query PR_N_Q: " + prNames,
                prNames.contains("PR_N_A") && prNames.contains("PR_N_Q"));
        assertFalse(prNames.contains("FN_N_A"));
        List<IrisProcedure> prNarrow = client.selectProcedures(new DBProcedureSelectParam(NS, SCH, "PR_N_A"));
        assertEquals(1, prNarrow.size());
        assertEquals("PR_N_A", prNarrow.get(0).getName());
        assertTrue(client.selectProcedures(new DBProcedureSelectParam(NS, SCH, "NO_SUCH_PR_ZZ")).isEmpty());
        assertTrue(client.selectFunctions(new DBFunctionSelectParam(NS, SCH, "NO_SUCH_FN_ZZ")).isEmpty());

        assertNull(client.selectFunction(new DBFunctionSelectParam(NS, SCH_OTHER, "FN_N_A")));
        assertNull(client.selectProcedure(new DBProcedureSelectParam(NS, SCH_OTHER, "PR_N_A")));

        // Routine parameter query narrowing by specific schema + specific name
        List<IrisRoutineParam> paramsFnA = client.listRoutineParam(new DBRoutineParamSelectParam(NS, SCH, "FN_N_A", "FUNCTION"));
        assertFalse("params for FN_N_A must not be empty", paramsFnA.isEmpty());
        List<String> namesFnA = new ArrayList<>();
        for (IrisRoutineParam rp : paramsFnA) {
            namesFnA.add(rp.getName());
        }
        assertTrue("FN_N_A params must include fnOnlyA (or return param) or arg names: " + namesFnA,
                namesFnA.stream().anyMatch(n -> n.equalsIgnoreCase("fnOnlyA") || n.startsWith("_") || n.equalsIgnoreCase("ret")));
        List<IrisRoutineParam> paramsWrongRoutine = client.listRoutineParam(new DBRoutineParamSelectParam(NS, SCH, "FN_NO_SUCH_ZZ", "FUNCTION"));
        assertTrue("params for non-existent routine must be empty, not all routines params", paramsWrongRoutine.isEmpty());
        List<IrisRoutineParam> paramsProcB = client.listRoutineParam(new DBRoutineParamSelectParam(NS, SCH, "PR_N_Q", "PROCEDURE"));
        for (IrisRoutineParam rp : paramsProcB) {
            assertTrue("PR_N_Q params must only be q (and OUT mode flags), got " + rp.getName(),
                    rp.getName() == null || rp.getName().equalsIgnoreCase("q") || rp.isReturnParam());
        }
        assertFalse("proc params must not contain fnOnlyA", paramsProcB.stream().anyMatch(rp -> "fnOnlyA".equalsIgnoreCase(rp.getName())));
    }

    @Test
    public void n05ExistAutoIncrementReflectsRealIdentityColumns() {
        assertTrue("identity table must report existAutoIncrement=true",
                client.existAutoIncrement(client.table(NS, SCH, "N_AUTO_T")));
        assertFalse("regular table must report existAutoIncrement=false",
                client.existAutoIncrement(client.table(NS, SCH, "N_P1")));
        assertFalse(client.existAutoIncrement(client.table(NS, SCH, "N_NO_TABLE")));
        assertFalse(client.existAutoIncrement(null));
        IrisTable crossSch = client.table(NS, SCH_OTHER, "N_AUTO_T");
        assertFalse("identity flag must respect schema context, not match same name in SCH_OTHER", client.existAutoIncrement(crossSch));
    }

    private static void prepareFixture() {
        createTable("N_P1", "\"ID\" INTEGER NOT NULL PRIMARY KEY, \"V\" VARCHAR(20), \"REF_ID\" INTEGER");
        createTable("N_P2", "\"ID\" INTEGER NOT NULL PRIMARY KEY, \"COMMON\" VARCHAR(20)");
        exec("CREATE INDEX \"IX_N1_A\" ON \"" + SCH + "\".\"N_P1\" (\"V\")");
        exec("CREATE INDEX \"IX_N1_B\" ON \"" + SCH + "\".\"N_P1\" (\"REF_ID\")");
        exec("CREATE INDEX \"IX_N2_B\" ON \"" + SCH + "\".\"N_P2\" (\"COMMON\")");
        exec("CREATE INDEX \"IX_N2_TMP\" ON \"" + SCH + "\".\"N_P2\" (\"ID\")");

        exec("CREATE TABLE \"" + SCH + "\".\"N_REF\" (\"ID\" INTEGER NOT NULL PRIMARY KEY)");
        exec("ALTER TABLE \"" + SCH + "\".\"N_P1\" ADD CONSTRAINT \"FK_N_P1_REF\" FOREIGN KEY (\"REF_ID\") REFERENCES \"" + SCH + "\".\"N_REF\" (\"ID\")");

        exec("CREATE TABLE \"" + SCH + "\".\"N_LOG\" (\"ID\" INTEGER)");
        String trig1 = ShellIrisHelper.buildTriggerCreateSql(SCH, "TR_N_ONE", "N_P1", "AFTER", "INSERT",
                "INSERT INTO \"" + SCH + "\".\"N_LOG\" (\"ID\") VALUES (1);");
        String trig2 = ShellIrisHelper.buildTriggerCreateSql(SCH, "TR_N_TWO", "N_P2", "AFTER", "INSERT",
                "INSERT INTO \"" + SCH + "\".\"N_LOG\" (\"ID\") VALUES (2);");
        client.executeTriggerSql(NS, SCH, List.of(ShellTriggerHelper.stripTerminator(trig1), ShellTriggerHelper.stripTerminator(trig2)));

        exec("CREATE VIEW \"" + SCH + "\".\"N_V1\" AS SELECT \"ID\", \"V\" FROM \"" + SCH + "\".\"N_P1\"");
        exec("CREATE VIEW \"" + SCH + "\".\"N_V_SAME\" AS SELECT \"ID\" FROM \"" + SCH + "\".\"N_P1\"");
        exec("CREATE VIEW \"" + SCH_OTHER + "\".\"N_V_SAME\" AS SELECT \"ID\" FROM \"" + SCH + "\".\"N_P2\"");

        exec("CREATE FUNCTION \"" + SCH + "\".\"FN_N_A\"(fnOnlyA INTEGER) RETURNS INTEGER BEGIN SELECT :fnOnlyA + 1 INTO :r; RETURN :r; END");
        exec("CREATE FUNCTION \"" + SCH + "\".\"FN_N_B\"(x INTEGER) RETURNS INTEGER BEGIN SELECT :x * 2 INTO :r; RETURN :r; END");
        exec("CREATE PROCEDURE \"" + SCH + "\".\"PR_N_A\"(IN x INTEGER) BEGIN INSERT INTO \"" + SCH + "\".\"N_LOG\" (\"ID\") VALUES (:x); END");
        exec("CREATE PROCEDURE \"" + SCH + "\".\"PR_N_Q\"(IN q INTEGER) BEGIN SELECT \"SCHEMA_NAME\" FROM \"INFORMATION_SCHEMA\".\"SCHEMATA\" WHERE \"SCHEMA_NAME\" = :q; END");

        exec("CREATE TABLE \"" + SCH + "\".\"N_AUTO_T\" (\"ID\" INTEGER IDENTITY PRIMARY KEY, \"NAME\" VARCHAR(20))");
        exec("CREATE TABLE \"" + SCH_OTHER + "\".\"N_AUTO_T\" (\"ID\" INTEGER NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(20))");
    }

    private static void createTable(String name, String body) {
        exec("CREATE TABLE \"" + SCH + "\".\"" + name + "\" (" + body + ")");
    }

    private static void exec(String sql) {
        client.executeSqlSimple(NS, SCH, sql);
    }

    private static void recreateSchema(String schema) {
        dropSchema(schema);
        IrisSchema model = new IrisSchema();
        model.setName(schema);
        model.setDbName(NS);
        client.createSchema(model);
    }

    private static void dropSchema(String schema) {
        try {
            // 与客户端一致走抛错的 executeSqlList 并落在命名空间连接上，避免 DROP SCHEMA 静默失败残留 schema
            client.executeSqlList(NS, null, List.of("DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE"));
        } catch (Exception ex) {
            JulLog.error("Drop IRIS test schema failed: " + schema, ex);
        }
    }

    private static ShellIrisClient openClient() throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setName("iris-param-it");
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost("127.0.0.1:11972");
        connect.setDatabase(NS);
        connect.setUser("_SYSTEM");
        connect.setPassword("Iris#Pass2026");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        ShellIrisClient cl = new ShellIrisClient(connect);
        try {
            cl.start(30000);
        } catch (Throwable th) {
            throw new IllegalStateException("IRIS client start failed", th);
        }
        assertTrue(cl.isConnected());
        return cl;
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertNotNull(driver);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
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
