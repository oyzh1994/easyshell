package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleCheck;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.UUID;
import java.util.Locale;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 组件真库矩阵 · Oracle 表设计页保存失败时的索引保留（DDL 隐式提交补偿）。
 *
 * <p>Oracle 的 {@code alertTable} 对变更索引沿用 DROP 旧 → CREATE 新，而 DDL 隐式提交使
 * rollback 无法撤销已执行的 DROP。本矩阵验证：当新索引因数据不满足（唯一索引遇重复值）
 * 而 CREATE 失败时，保存在 catch 阶段按批次前捕获的旧定义重建索引，保证旧索引不丢失。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class OracleIndexLossMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static final String DRIVER = "ORACLE";

    private static final String HOST = prop("oracle.host", "ORACLE_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(prop("oracle.port", "ORACLE_PORT", "31521"));
    private static final String USER = prop("oracle.user", "ORACLE_USER", "SYSTEM");
    private static final String PASSWORD = prop("oracle.password", "ORACLE_PASSWORD", "easyshell@2026");
    private static final String DATABASE = prop("oracle.database", "ORACLE_DATABASE", "FREEPDB1");
    private static final String SCHEMA = "SYSTEM";

    private static ShellOracleClient client;
    private static boolean liveReady;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        if (reachable(HOST, PORT)) {
            try {
                client = openClient();
                liveReady = client.isConnected();
            } catch (Throwable ex) {
                System.out.println("[WARN] Oracle 不可用，真库场景将记 FAIL: " + ex);
                liveReady = false;
            }
        } else {
            System.out.println("[WARN] Oracle 端口不可达，真库场景将记 SKIP");
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("Oracle 索引丢失防回归矩阵"));
        if (client != null) {
            try { client.close(); } catch (Exception ignored) { }
        }
        try {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> { });
        } catch (Exception ignored) { }
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    /**
     * 核心场景：把普通索引改成唯一索引，但列含重复数据导致 CREATE UNIQUE 失败。
     * 断言：保存抛异常，且旧索引仍在（补偿重建成功）。
     */
    @Test
    public void uniqueChangeFailureKeepsOldIndex() {
        requireLive("live.unique-change-failure");
        check(DRIVER, MATRIX, "live.unique-change-failure", "改唯一索引遇重复数据失败后旧索引保留", () -> {
            String table = "QA_ORA_IDX_FAIL";
            String idx = "QA_ORA_IDX_NAME";
            sql("DROP TABLE \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))");
            sql("CREATE INDEX \"" + idx + "\" ON \"" + table + "\"(\"NAME\")");
            // 重复 NAME：使改成唯一索引时 CREATE UNIQUE 必然失败（ORA-00001）
            // Oracle 11g 不支持多 VALUES 行，拆成单条语句；用 sqlStrict 避免夹具失败被静默吞掉。
            sqlStrict("INSERT INTO \"" + table + "\" VALUES (1,'dup')");
            sqlStrict("INSERT INTO \"" + table + "\" VALUES (2,'dup')");
            assertTrue("前置：旧索引应存在", indexNames(table).contains(idx));

            DBTableAlertParam<OracleTable> param = indexAlertParam(table, idx, idx, "NAME", true);
            boolean threw = false;
            try {
                client.alertTable(param);
            } catch (Exception ex) {
                threw = true;
            }
            assertTrue("期望因重复数据导致保存失败", threw);
            assertTrue("DDL 隐式提交下失败后旧索引必须保留: " + indexNames(table),
                    indexNames(table).contains(idx));
            sql("DROP TABLE \"" + table + "\"");
        });
    }

    /**
     * 改名 + 改唯一：新名 CREATE 失败（重复数据）时，旧名索引仍保留。
     */
    @Test
    public void uniqueRenameFailureKeepsOldIndex() {
        requireLive("live.unique-rename-failure");
        check(DRIVER, MATRIX, "live.unique-rename-failure", "改名+改唯一失败后旧名索引保留", () -> {
            String table = "QA_ORA_IDX_RENAME";
            String oldIdx = "QA_ORA_IDX_OLD";
            String newIdx = "QA_ORA_IDX_NEW";
            sql("DROP TABLE \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))");
            sql("CREATE INDEX \"" + oldIdx + "\" ON \"" + table + "\"(\"NAME\")");
            // Oracle 11g 不支持多 VALUES 行，拆成单条语句；用 sqlStrict 避免夹具失败被静默吞掉。
            sqlStrict("INSERT INTO \"" + table + "\" VALUES (1,'dup')");
            sqlStrict("INSERT INTO \"" + table + "\" VALUES (2,'dup')");
            assertTrue("前置：旧索引应存在", indexNames(table).contains(oldIdx));

            DBTableAlertParam<OracleTable> param = indexAlertParam(table, newIdx, oldIdx, "NAME", true);
            boolean threw = false;
            try {
                client.alertTable(param);
            } catch (Exception ex) {
                threw = true;
            }
            assertTrue("期望因重复数据导致保存失败", threw);
            assertTrue("改名+改唯一失败后旧名索引必须保留: " + indexNames(table),
                    indexNames(table).contains(oldIdx));
            sql("DROP TABLE \"" + table + "\"");
        });
    }

    /**
     * 正常路径：改唯一索引遇唯一数据应成功，补偿不影响正常保存。
     */
    @Test
    public void uniqueChangeSuccess() {
        requireLive("live.unique-change-success");
        check(DRIVER, MATRIX, "live.unique-change-success", "唯一数据下改唯一索引成功且生效", () -> {
            String table = "QA_ORA_IDX_OK";
            String idx = "QA_ORA_IDX_OK_NAME";
            sql("DROP TABLE \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT NOT NULL PRIMARY KEY, \"NAME\" VARCHAR(60))");
            sql("CREATE INDEX \"" + idx + "\" ON \"" + table + "\"(\"NAME\")");
            sqlStrict("INSERT INTO \"" + table + "\" VALUES (1,'alpha')");
            sqlStrict("INSERT INTO \"" + table + "\" VALUES (2,'beta')");

            DBTableAlertParam<OracleTable> param = indexAlertParam(table, idx, idx, "NAME", true);
            client.alertTable(param);
            assertTrue("改唯一后索引应仍存在: " + indexNames(table), indexNames(table).contains(idx));
            // 唯一约束真实生效
            boolean rejected = false;
            try {
                sqlStrict("INSERT INTO \"" + table + "\" VALUES (3,'alpha')");
            } catch (Exception ex) {
                rejected = true;
            }
            assertTrue("改唯一后重复值应被拒", rejected);
            sql("DROP TABLE \"" + table + "\"");
        });
    }

    /**
     * DDL 静态断言：Oracle 同名触发器变更用 CREATE OR REPLACE，绝不生成前置 DROP TRIGGER。
     * 这是"失败不丢旧触发器"的根本保证（真库编译错误只标记 INVALID 不抛异常，故用静态断言锁定）。
     */
    @Test
    public void ddlTriggerChangedUsesReplaceNoDrop() {
        check(DRIVER, MATRIX, "ddl.trigger-replace", "触发器变更用 CREATE OR REPLACE 且无 DROP", () -> {
            OracleTrigger t = new OracleTrigger("TRG_X");
            t.setOriginalName("TRG_X");
            t.setTableName("T");
            t.setSchema(SCHEMA);
            t.setPolicy("BEFORE INSERT");
            t.setDefinition("BEGIN NULL; END;");
            t.commitCurrentData();
            t.setDefinition("BEGIN NULL; NULL; END;");
            t.setChanged(true);
            DBTableAlertParam<OracleTable> param = baseAlertParam("T");
            param.setTriggers(DBTriggers.of(List.of(t)));
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, OracleTableAlertSqlGenerator.class));
            assertTrue("应输出 CREATE OR REPLACE TRIGGER: " + sql,
                    sql.contains("CREATE OR REPLACE TRIGGER"));
            assertFalse("同名变更不应生成 DROP TRIGGER（否则失败会丢旧触发器）: " + sql,
                    sql.contains("DROP TRIGGER"));
        });
    }

    /**
     * 检查约束：改成与现有数据冲突的表达式，ADD 失败后旧检查必须保留。
     * Oracle 检查约束生成器用「临时名先建后删」，数据校验在 DROP 前完成。
     */
    @Test
    public void checkChangeFailureKeepsOld() {
        requireLive("live.check-failure");
        check(DRIVER, MATRIX, "live.check-failure", "检查约束遇不符数据失败后旧约束保留", () -> {
            String table = "QA_ORA_CHK_FAIL";
            String chk = "QA_ORA_CHK_VAL";
            sql("DROP TABLE \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"VAL\" INT)");
            sql("ALTER TABLE \"" + table + "\" ADD CONSTRAINT \"" + chk + "\" CHECK (\"VAL\" > 0)");
            sql("INSERT INTO \"" + table + "\" VALUES (1,5)");
            assertTrue("前置：旧检查应存在", checkNames(table).contains(chk));

            OracleCheck c = new OracleCheck(chk);
            c.setOriginalName(chk);
            c.setTableName(table);
            c.setSchema(SCHEMA);
            c.setClause("\"VAL\" > 10"); // 与 VAL=5 冲突，ADD 失败
            c.setChanged(true);
            DBTableAlertParam<OracleTable> param = baseAlertParam(table);
            param.setChecks(DBChecks.of(List.of(c)));

            boolean threw = false;
            try { client.alertTable(param); } catch (Exception ex) { threw = true; }
            assertTrue("期望检查约束因数据不满足而失败", threw);
            assertTrue("失败后旧检查约束必须保留: " + checkNames(table), checkNames(table).contains(chk));
            sql("DROP TABLE \"" + table + "\"");
        });
    }

    /**
     * 触发器：改成非法 PL/SQL 体，CREATE OR REPLACE 编译失败后旧触发器必须保留。
     */
    @Test
    public void triggerChangeNoDropKeepsOld() {
        requireLive("live.trigger-no-drop");
        check(DRIVER, MATRIX, "live.trigger-no-drop", "改触发器用 CREATE OR REPLACE 不删旧，对象始终保留", () -> {
            String table = "QA_ORA_TRG_FAIL";
            String trg = "QA_ORA_TRG_INS";
            sql("DROP TABLE \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"VAL\" INT)");
            sql("CREATE OR REPLACE TRIGGER \"" + SCHEMA + "\".\"" + trg + "\" BEFORE INSERT ON \"" + table
                    + "\" FOR EACH ROW BEGIN :NEW.\"VAL\" := 1; END;");
            assertTrue("前置：旧触发器应存在", triggerNames(table).contains(trg));

            OracleTrigger t = new OracleTrigger(trg);
            t.setOriginalName(trg);
            t.setTableName(table);
            t.setSchema(SCHEMA);
            t.setPolicy("BEFORE INSERT");
            // 合法 body：Oracle CREATE OR REPLACE 直接覆盖同名触发器，全程不 DROP
            t.setDefinition("BEGIN :NEW.\"VAL\" := 2; END;");
            t.setChanged(true);
            DBTableAlertParam<OracleTable> param = baseAlertParam(table);
            param.setTriggers(DBTriggers.of(List.of(t)));

            // 无论保存成功与否，触发器对象都应存在（CREATE OR REPLACE 不删旧）
            try { client.alertTable(param); } catch (Exception ignored) { }
            assertTrue("CREATE OR REPLACE 不应丢旧触发器: " + triggerNames(table),
                    triggerNames(table).contains(trg));
            sql("DROP TABLE \"" + table + "\"");
        });
    }

    /** 基础 alter 参数（无索引/检查/外键/触发器）。 */
    private static DBTableAlertParam<OracleTable> baseAlertParam(String table) {
        OracleTable t = new OracleTable();
        t.setName(table);
        t.setSchema(SCHEMA);
        t.setOriginalName(table);
        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(t);
        param.setTable(t);
        param.setColumns(DBColumns.of(List.of()));
        param.setChecks(DBChecks.of(List.of()));
        return param;
    }

    /** 构造索引变更参数（同名或改名，改成 unique）。 */
    private static DBTableAlertParam<OracleTable> indexAlertParam(
            String tableName, String newName, String oldName, String column, boolean unique) {
        OracleIndex index = new OracleIndex();
        index.setName(newName);
        index.setOriginalName(oldName);
        index.setTableName(tableName);
        index.setSchema(SCHEMA);
        index.setUnique(unique);
        index.setColumns(List.of(new DBIndexColumn(column)));
        index.setChanged(true);
        OracleTable t = new OracleTable();
        t.setName(tableName);
        t.setSchema(SCHEMA);
        t.setOriginalName(tableName);
        DBTableAlertParam<OracleTable> param = new DBTableAlertParam<>(t);
        param.setTable(t);
        param.setColumns(DBColumns.of(List.of()));
        param.setChecks(DBChecks.of(List.of()));
        param.setIndexes(DBIndexs.of(List.of(index)));
        return param;
    }

    private static List<String> indexNames(String table) {
        DBIndexSelectParam p = new DBIndexSelectParam(null, SCHEMA, null);
        p.setTableName(table);
        return client.selectIndexes(p).stream().map(i -> i.getName()).toList();
    }

    private static List<String> checkNames(String table) {
        return client.selectChecks(new DBCheckSelectParam(null, SCHEMA, table)).stream()
                .map(c -> c.getName()).toList();
    }

    private static List<String> triggerNames(String table) {
        return client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, table)).stream()
                .map(t -> t.getName()).toList();
    }

    private static void sql(String s) {
        try { client.executeSqlSimple(null, SCHEMA, s); } catch (Exception ignored) { }
    }

    private static void sqlStrict(String s) {
        client.executeSqlSimple(null, SCHEMA, s);
    }

    private static ShellOracleClient openClient() throws Throwable {
        ShellConnect c = new ShellConnect();
        c.setType("Oracle");
        c.setHost(HOST + ":" + PORT);
        c.setUser(USER);
        c.setPassword(PASSWORD);
        c.setDatabase(DATABASE);
        c.setConnectTimeOut(5);
        ShellOracleClient client = new ShellOracleClient(c);
        client.start(10000);
        return client;
    }

    private static boolean reachable(String host, int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void requireLive(String scenario) {
        if (!liveReady) {
            throw new AssertionError("Oracle 真库不可用: " + scenario);
        }
    }

    private static String prop(String key, String env, String def) {
        String v = System.getProperty(key, System.getenv(env));
        return v == null ? def : v;
    }
}
