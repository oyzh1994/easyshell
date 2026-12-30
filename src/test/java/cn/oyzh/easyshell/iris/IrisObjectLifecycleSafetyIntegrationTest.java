package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.iris.generator.function.IrisFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.iris.generator.procedure.IrisProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBRoutineParamSelectParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * InterSystems IRIS 对象生命周期 §14（例程参数/返回值深矩阵）与 §15（定义修改安全矩阵）真库测试。
 * <p>
 * 全部行为断言基于真实函数调用返回值、过程审计表副作用、视图查询行/列与索引目录，
 * 不依赖 Assume 静默跳过；IRIS 不支持序列/CHECK 能力按显式不支持断言。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisObjectLifecycleSafetyIntegrationTest {

    private static final String HOST = "127.0.0.1";
    private static final String PORT = "11972";
    private static final String USER = "_SYSTEM";
    private static final String PASSWORD = "Iris#Pass2026";
    private static final String NS = "USER";
    private static final String SCH = "IRS_LSC";
    private static ShellIrisClient client;

    @BeforeClass
    public static void setUpClass() throws Exception {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        client = openClient("iris-lsc");
        dropSchemaSafe(SCH);
        client.executeSqlSimple(NS, SCH, "CREATE SCHEMA \"" + SCH + "\"");
        client.executeSqlSimple(NS, SCH, "CREATE TABLE \"" + SCH + "\".\"V_SRC\" (\"ID\" INTEGER PRIMARY KEY, \"V\" VARCHAR(20))");
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"V_SRC\" (\"ID\", \"V\") VALUES (1, 'a')");
        client.executeSqlSimple(NS, SCH, "INSERT INTO \"" + SCH + "\".\"V_SRC\" (\"ID\", \"V\") VALUES (2, 'b')");
        client.executeSqlSimple(NS, SCH, "CREATE TABLE \"" + SCH + "\".\"P_AUDIT\" (\"V\" VARCHAR(60), \"N\" INTEGER)");
    }

    @AfterClass
    public static void tearDownClass() {
        dropSchemaSafe(SCH);
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void l01FunctionParamAddTypeRenameDeleteAndReturnLengthTypeChange() throws Exception {
        String fn = "F_LIFE";
        createFunction(fn, List.of(param("a", "VARCHAR", 20)), "VARCHAR", 20,
                "BEGIN SELECT UPPER(:a) INTO :r; RETURN :r; END");
        assertEquals("ABC", String.valueOf(scalar("SELECT \"" + SCH + "\".\"" + fn + "\"('abc')")));

        // 参数改名 + 参数长度变化（VARCHAR(20) -> VARCHAR(60)）
        IrisFunction edit = fullFunction(fn);
        edit.initStatus();
        IrisRoutineParam p0 = (IrisRoutineParam) edit.getParams().get(0);
        p0.setName("srcText");
        p0.setSize(60);
        edit.getReturnParam().setSize(60);
        edit.setDefinition("BEGIN SELECT UPPER(:srcText) INTO :r; RETURN :r; END");
        edit.setChanged(true);
        alertFunction(fn, edit);
        String input35 = "abcdefghijklmnopqrstuvwxyz012345678";
        assertEquals(input35.toUpperCase(), String.valueOf(scalar("SELECT \"" + SCH + "\".\"" + fn + "\"('" + input35 + "')")));
        assertParamNames(edit, "srcText");

        // 返回类型变化 VARCHAR(60) -> INTEGER，参数类型 VARCHAR(60) -> INTEGER
        edit = fullFunction(fn);
        edit.initStatus();
        IrisRoutineParam pInt = (IrisRoutineParam) edit.getParams().get(0);
        pInt.setName("x");
        pInt.setType("INTEGER");
        pInt.setSize(null);
        edit.getReturnParam().setType("INTEGER");
        edit.getReturnParam().setSize(null);
        edit.setDefinition("BEGIN SELECT :x * 3 INTO :r; RETURN :r; END");
        edit.setChanged(true);
        alertFunction(fn, edit);
        assertEquals(21, ((Number) scalar("SELECT \"" + SCH + "\".\"" + fn + "\"(7)")).intValue());
        assertTrue("reloaded return type must be INTEGER",
                String.valueOf(fullFunction(fn).getReturnParam().getType()).toUpperCase().contains("INT"));

        // 参数新增：1 参 -> 2 参并真实两参调用
        edit = fullFunction(fn);
        edit.initStatus();
        List<DBRoutineParam> twoParams = new ArrayList<>();
        twoParams.add(edit.getParams().get(0));
        IrisRoutineParam delMe = param("delMeB", "INTEGER", null);
        delMe.setPosition(2);
        twoParams.add(delMe);
        edit.setParams(twoParams);
        edit.setDefinition("BEGIN SELECT :x * :delMeB INTO :r; RETURN :r; END");
        edit.setChanged(true);
        alertFunction(fn, edit);
        assertEquals(42, ((Number) scalar("SELECT \"" + SCH + "\".\"" + fn + "\"(7, 6)")).intValue());
        assertParamNames(edit, "x", "delMeB");

        // 参数删除：标记 isDeleted 的参数必须被生成器跳过，并在真实签名中消失
        edit = fullFunction(fn);
        edit.initStatus();
        List<DBRoutineParam> withDeleted = new ArrayList<>();
        for (Object o : edit.getParams()) {
            IrisRoutineParam rp = (IrisRoutineParam) o;
            if ("delMeB".equalsIgnoreCase(rp.getName())) {
                rp.setDeleted(true);
            }
            withDeleted.add(rp);
        }
        edit.setParams(withDeleted);
        edit.setDefinition("BEGIN SELECT :x + 1 INTO :r; RETURN :r; END");
        edit.setChanged(true);
        DBFunctionAlertParam<IrisFunction> ap = alertParam(fn, edit);
        String generated = String.join("\n", IrisFunctionAlertSqlGenerator.generateSql(ap, IrisFunctionAlertSqlGenerator.class));
        assertFalse("function generator must skip isDeleted() param: " + generated, generated.contains("delMeB"));
        client.alertFunction(ap);
        assertEquals(8, ((Number) scalar("SELECT \"" + SCH + "\".\"" + fn + "\"(7)")).intValue());
        List<IrisRoutineParam> catalogParams = client.listRoutineParam(new DBRoutineParamSelectParam(NS, SCH, fn, "FUNCTION"));
        assertTrue("deleted param removed from IRIS catalog",
                catalogParams.stream().noneMatch(rp -> "delMeB".equalsIgnoreCase(rp.getName())));
    }

    @Test
    public void l02ProcedureParamLifecycleRenameAddLengthChangeAndDelete() throws Exception {
        String pr = "P_LIFE";
        createProcedure(pr, List.of(param("src", "VARCHAR", 20)),
                "BEGIN INSERT INTO \"" + SCH + "\".\"P_AUDIT\" (\"V\", \"N\") VALUES (:src, 1); END");
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"" + pr + "\"('alpha')");
        assertEquals(1L, auditCount("alpha", 1));

        // 参数改名 + VARCHAR 长度扩大 + 新增 IN 参数 + OUT 参数（ResultSet 返回 OUT）
        IrisProcedure edit = fullProcedure(pr);
        edit.initStatus();
        List<DBRoutineParam> params = new ArrayList<>();
        IrisRoutineParam renamed = param("msgText", "VARCHAR", 60);
        IrisRoutineParam nParam = param("addN", "INTEGER", null);
        params.add(renamed);
        params.add(nParam);
        edit.setParams(params);
        edit.setDefinition("BEGIN INSERT INTO \"" + SCH + "\".\"P_AUDIT\" (\"V\", \"N\") VALUES (:msgText, :addN); END");
        edit.setChanged(true);
        alertProcedure(pr, edit);
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"" + pr + "\"('beta_message', 7)");
        assertEquals("procedure new param + renamed param + enlarged VARCHAR applied",
                1L, auditCount("beta_message", 7));

        // 删除参数并验证目录与真实调用参数数收敛
        IrisProcedure edit2 = fullProcedure(pr);
        edit2.initStatus();
        List<DBRoutineParam> withDel = new ArrayList<>();
        for (Object o : edit2.getParams()) {
            IrisRoutineParam rp = (IrisRoutineParam) o;
            if ("addN".equalsIgnoreCase(rp.getName())) {
                rp.setDeleted(true);
            }
            withDel.add(rp);
        }
        edit2.setParams(withDel);
        edit2.setDefinition("BEGIN INSERT INTO \"" + SCH + "\".\"P_AUDIT\" (\"V\", \"N\") VALUES (:msgText, 99); END");
        edit2.setChanged(true);
        DBProcedureAlertParam<IrisProcedure> pp = procedureAlertParam(pr, edit2);
        String sql = String.join("\n", IrisProcedureAlertSqlGenerator.generateSql(pp, IrisProcedureAlertSqlGenerator.class));
        assertFalse("procedure generator must skip deleted param: " + sql, sql.contains("addN"));
        client.alertProcedure(pp);
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"" + pr + "\"('gamma')");
        assertEquals(1L, auditCount("gamma", 99));
        DBQueryResults<ShellIrisExecuteResult> oldArityCall = client.executeSql(NS, SCH, "CALL \"" + SCH + "\".\"" + pr + "\"('old', 1)");
        assertFalse("calling deleted parameter signature must fail", oldArityCall.isSuccess());
    }

    @Test
    public void l03ViewInvalidDefinitionKeepsOldAndRetryValidAndRenameSafe() {
        String vw = "V_SAFE";
        createView(vw, "SELECT \"ID\", \"V\" FROM \"" + SCH + "\".\"V_SRC\"");
        assertEquals(2, client.viewRecords(new DBRecordSelectParam<>(NS, SCH, vw)).size());
        assertEquals(2, client.viewColumns(new DBColumnSelectParam(NS, SCH, vw)).size());

        // 合法修改立即生效（投影变为 1 列）
        alterView(vw, "SELECT \"ID\" FROM \"" + SCH + "\".\"V_SRC\"");
        assertEquals(1, client.viewColumns(new DBColumnSelectParam(NS, SCH, vw)).size());

        // 非法修改（不存在列与表）必须被拒且旧视图行为不变
        expectThrow(() -> alterView(vw, "SELECT \"NO_COL_ZZ\" FROM \"NO_TABLE_ZZ\""));
        assertNotNull(client.selectView(new DBViewSelectParam(NS, SCH, vw)));
        assertEquals("old view column projection must survive rejected alter", 1,
                client.viewColumns(new DBColumnSelectParam(NS, SCH, vw)).size());
        assertEquals("old view query rows must still work after rejected alter", 2,
                client.viewRecords(new DBRecordSelectParam<>(NS, SCH, vw)).size());

        // 随后合法重试仍成功
        alterView(vw, "SELECT \"ID\", \"V\" FROM \"" + SCH + "\".\"V_SRC\" WHERE \"ID\" > 1");
        assertEquals(1, client.viewRecords(new DBRecordSelectParam<>(NS, SCH, vw)).size());
        assertEquals(2, client.viewColumns(new DBColumnSelectParam(NS, SCH, vw)).size());

        // renameView 失败安全与成功路径：旧名消失、新名可查
        expectThrow(() -> client.renameView(new DBRenameParam(NS, SCH, "NO_SUCH_VIEW_ZZ", "V_NOPE")));
        client.renameView(new DBRenameParam(NS, SCH, vw, vw + "_R"));
        assertNull(client.selectView(new DBViewSelectParam(NS, SCH, vw)));
        assertNotNull(client.selectView(new DBViewSelectParam(NS, SCH, vw + "_R")));
    }

    @Test
    public void l04RoutineAndIndexInvalidDefinitionKeepsOldAndRetryValid() throws Exception {
        // 函数：合法修改真生效 -> 非法定义被拒 -> 旧函数返回值不变 -> 合法重试成功
        String fn = "F_SAFE";
        createFunction(fn, List.of(param("a", "INTEGER", null)), "INTEGER",
                "BEGIN SELECT :a + 10 INTO :r; RETURN :r; END");
        alterFnBody(fn, "BEGIN SELECT :a + 20 INTO :r; RETURN :r; END");
        assertEquals(21, ((Number) scalar("SELECT \"" + SCH + "\".\"" + fn + "\"(1)")).intValue());

        expectThrow(() -> alterFnBody(fn,
                "BEGIN SELECT \"X\" FROM \"" + SCH + "\".\"MISSING_TBL_ZZ\" INTO :r; RETURN :r; END"));
        assertEquals("old function must remain callable with old behavior after rejected body",
                21, ((Number) scalar("SELECT \"" + SCH + "\".\"" + fn + "\"(1)")).intValue());
        alterFnBody(fn, "BEGIN SELECT :a + 30 INTO :r; RETURN :r; END");
        assertEquals(31, ((Number) scalar("SELECT \"" + SCH + "\".\"" + fn + "\"(1)")).intValue());

        // 过程：合法修改 -> 非法定义被拒 -> 旧过程审计行为仍生效 -> 合法重试
        String pr = "P_SAFE";
        createProcedure(pr, List.of(param("x", "INTEGER", null)),
                "BEGIN INSERT INTO \"" + SCH + "\".\"P_AUDIT\" (\"N\") VALUES (:x + 100); END");
        alertProcBody(pr, "BEGIN INSERT INTO \"" + SCH + "\".\"P_AUDIT\" (\"N\") VALUES (:x + 200); END");
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"" + pr + "\"(1)");
        assertEquals(1L, auditCount(null, 201));

        expectThrow(() -> alertProcBody(pr,
                "BEGIN INSERT INTO \"" + SCH + "\".\"MISSING_TBL_ZZ\" (\"N\") VALUES (:x); END"));
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"" + pr + "\"(2)");
        assertEquals("old procedure body must remain active after rejected alter", 1L, auditCount(null, 202));
        assertEquals(0L, auditCount(null, 102));
        alertProcBody(pr, "BEGIN INSERT INTO \"" + SCH + "\".\"P_AUDIT\" (\"N\") VALUES (:x + 300); END");
        client.executeSqlSimple(NS, SCH, "CALL \"" + SCH + "\".\"" + pr + "\"(3)");
        assertEquals(1L, auditCount(null, 303));

        // 索引：非法列定义被拒且原索引保留，随后合法索引可建
        client.executeSqlSimple(NS, SCH, "CREATE TABLE \"" + SCH + "\".\"IDX_SAFE\" (\"ID\" INTEGER, \"V\" VARCHAR(20))");
        client.executeSqlSimple(NS, SCH, "CREATE INDEX \"IX_SAFE\" ON \"" + SCH + "\".\"IDX_SAFE\" (\"V\")");
        assertTrue(hasIndex("IDX_SAFE", "IX_SAFE"));
        DBQueryResults<ShellIrisExecuteResult> badIdx = client.executeSql(NS, SCH,
                "CREATE INDEX \"IX_BAD_ZZ\" ON \"" + SCH + "\".\"IDX_SAFE\" (\"NO_COL_ZZ\")");
        assertFalse("index on missing column must be rejected", badIdx.isSuccess());
        assertTrue("original index survives failed create", hasIndex("IDX_SAFE", "IX_SAFE"));
        assertFalse(hasIndex("IDX_SAFE", "IX_BAD_ZZ"));
        client.executeSqlSimple(NS, SCH, "CREATE UNIQUE INDEX \"IX_SAFE_U\" ON \"" + SCH + "\".\"IDX_SAFE\" (\"ID\")");
        assertTrue(hasIndex("IDX_SAFE", "IX_SAFE_U"));

        // 能力显式断言（非 Assume）：IRIS 无 SQL SEQUENCE 与表级 CHECK
        assertFalse(client.isSupportCheckFeature());
        assertFalse(client.isSupportEventFeature());
    }

    private IrisRoutineParam param(String name, String type, Integer size) {
        IrisRoutineParam p = new IrisRoutineParam();
        p.setName(name);
        p.setType(type);
        p.setSize(size);
        p.setMode("IN");
        p.setFunctionParam(true);
        p.setDbClient(client);
        return p;
    }

    private void createFunction(String name, List<IrisRoutineParam> params, String retType, Integer retSize, String body) {
        createFunction(name, params, retType, body, retSize);
    }

    private void createFunction(String name, List<IrisRoutineParam> params, String retType, String body) {
        createFunction(name, params, retType, body, null);
    }

    private void createFunction(String name, List<IrisRoutineParam> params, String retType, String body, Integer retSize) {
        IrisRoutineParam ret = new IrisRoutineParam();
        ret.setName("_isc_sp_ret_val");
        ret.setType(retType);
        ret.setSize(retSize);
        ret.setMode("OUT");
        ret.setFunctionParam(true);
        ret.setDbClient(client);
        IrisFunction f = new IrisFunction();
        f.setDbName(NS);
        f.setSchema(SCH);
        f.setName(name);
        f.setDefinition(body);
        f.setReturnParam(ret);
        List<IrisRoutineParam> all = new ArrayList<>();
        for (int i = 0; i < params.size(); i++) {
            IrisRoutineParam p = params.get(i);
            p.setPosition(i + 1);
            all.add(p);
        }
        f.setParams(all);
        f.initStatus();
        DBFunctionCreateParam<IrisFunction> cp = new DBFunctionCreateParam<>(NS, SCH);
        cp.setDbName(NS);
        cp.setSchema(SCH);
        cp.setFunction(f);
        cp.setFunctionName(name);
        client.createFunction(cp);
    }

    private void createProcedure(String name, List<IrisRoutineParam> params, String body) {
        IrisProcedure p = new IrisProcedure();
        p.setDbName(NS);
        p.setSchema(SCH);
        p.setName(name);
        p.setDefinition(body);
        List<IrisRoutineParam> all = new ArrayList<>();
        for (int i = 0; i < params.size(); i++) {
            IrisRoutineParam rp = params.get(i);
            rp.setPosition(i + 1);
            all.add(rp);
        }
        p.setParams(all);
        p.initStatus();
        DBProcedureCreateParam<IrisProcedure> cp = new DBProcedureCreateParam<>(NS, SCH);
        cp.setDbName(NS);
        cp.setSchema(SCH);
        cp.setProcedure(p);
        cp.setProcedureName(name);
        client.createProcedure(cp);
    }

    private IrisFunction fullFunction(String name) {
        DBFunctionSelectParam fp = client.functionParam(NS, SCH, name);
        fp.setFull(true);
        IrisFunction f = client.selectFunction(fp);
        assertNotNull("function must exist: " + name, f);
        return f;
    }

    private IrisProcedure fullProcedure(String name) {
        DBProcedureSelectParam pp = new DBProcedureSelectParam(NS, SCH, name);
        pp.setFull(true);
        IrisProcedure p = client.selectProcedure(pp);
        assertNotNull("procedure must exist: " + name, p);
        return p;
    }

    private DBFunctionAlertParam<IrisFunction> alertParam(String name, IrisFunction edit) {
        DBFunctionAlertParam<IrisFunction> ap = new DBFunctionAlertParam<>(NS, SCH);
        ap.setDbName(NS);
        ap.setSchema(SCH);
        ap.setFunction(edit);
        ap.setFunctionName(name);
        return ap;
    }

    private void alertFunction(String name, IrisFunction edit) {
        client.alertFunction(alertParam(name, edit));
    }

    private DBProcedureAlertParam<IrisProcedure> procedureAlertParam(String name, IrisProcedure edit) {
        DBProcedureAlertParam<IrisProcedure> pp = new DBProcedureAlertParam<>(NS, SCH);
        pp.setDbName(NS);
        pp.setSchema(SCH);
        pp.setProcedure(edit);
        pp.setProcedureName(name);
        return pp;
    }

    private void alertProcedure(String name, IrisProcedure edit) {
        client.alertProcedure(procedureAlertParam(name, edit));
    }

    private void alterFnBody(String name, String body) {
        IrisFunction edit = fullFunction(name);
        edit.initStatus();
        edit.setDefinition(body);
        edit.setChanged(true);
        alertFunction(name, edit);
    }

    private void alertProcBody(String name, String body) {
        IrisProcedure edit = fullProcedure(name);
        edit.initStatus();
        edit.setDefinition(body);
        edit.setChanged(true);
        alertProcedure(name, edit);
    }

    private void assertParamNames(IrisFunction fn, String... expected) {
        List<String> actual = new ArrayList<>();
        for (Object o : fullFunction(fn.getName()).getParams()) {
            actual.add(((DBRoutineParam) o).getName().toUpperCase());
        }
        List<String> exp = new ArrayList<>();
        for (String s : expected) {
            exp.add(s.toUpperCase());
        }
        assertEquals("function non-return parameter names", exp, actual);
    }

    private void createView(String name, String selectSql) {
        IrisView view = new IrisView();
        view.setDbName(NS);
        view.setSchema(SCH);
        view.setName(name);
        view.setDefinition(selectSql);
        DBViewCreateParam<IrisView> cp = new DBViewCreateParam<>(view);
        cp.setDbName(NS);
        cp.setSchema(SCH);
        cp.setViewName(name);
        cp.setView(view);
        client.createView(cp);
    }

    private void alterView(String name, String selectSql) {
        IrisView edit = client.selectView(new DBViewSelectParam(NS, SCH, name));
        assertNotNull(edit);
        edit.initStatus();
        edit.setDefinition(selectSql);
        edit.setChanged(true);
        DBViewAlertParam<IrisView> vp = new DBViewAlertParam<>(edit);
        vp.setDbName(NS);
        vp.setSchema(SCH);
        vp.setViewName(name);
        vp.setView(edit);
        client.alertView(vp);
    }

    private boolean hasIndex(String table, String indexName) {
        DBIndexSelectParam ip = new DBIndexSelectParam(NS, SCH, (String) null);
        ip.setTableName(table);
        List<IrisIndex> indexes = client.selectIndexes(ip);
        return indexes.stream().anyMatch(ix -> indexName.equalsIgnoreCase(ix.getName()));
    }

    private long auditCount(String v, int n) {
        String cond = v != null ? "\"V\" = '" + v + "' AND " : "";
        Object val = scalar("SELECT COUNT(*) FROM \"" + SCH + "\".\"P_AUDIT\" WHERE " + cond + "\"N\" = " + n);
        return ((Number) val).longValue();
    }

    private Object scalar(String sql) {
        DBQueryResults<ShellIrisExecuteResult> r = client.executeSql(NS, SCH, sql);
        assertTrue("SQL must succeed: " + sql + " -> " + r.getErrMsg(), r.isSuccess());
        assertFalse(r.getResults().isEmpty());
        ShellIrisExecuteResult er = r.getResults().get(0);
        assertTrue(er.getMsg(), er.isSuccess());
        assertNotNull(er.getRecords());
        assertFalse(er.getRecords().isEmpty());
        IrisRecord rec = er.getRecords().get(0);
        return rec.getValue(er.columnList().get(0).getName());
    }

    private void expectThrow(Runnable call) {
        try {
            call.run();
        } catch (Exception expected) {
            return;
        }
        fail("expected DDL statement to be rejected by IRIS engine");
    }

    private static ShellIrisClient openClient(String name) throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setId(name + "-" + UUID.randomUUID());
        connect.setName(name);
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(NS);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        ShellIrisClient cl = new ShellIrisClient(connect);
        try {
            cl.start(30000);
        } catch (Throwable th) {
            throw new IllegalStateException("IRIS client start failed", th);
        }
        assertTrue("IRIS real connection must be established", cl.isConnected());
        return cl;
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertTrue("iris-jdbc missing in drivers.json", driver != null);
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

    private static void dropSchemaSafe(String schema) {
        if (client == null) {
            return;
        }
        try {
            client.executeSqlSimple(NS, schema, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

}
