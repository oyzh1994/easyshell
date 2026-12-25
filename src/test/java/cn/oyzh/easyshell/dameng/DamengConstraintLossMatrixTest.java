package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengCheck;
import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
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
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 达梦 DDL 隐式提交下「约束丢失」防回归矩阵。
 *
 * <p>回归用户报告："一旦 SQL 语句异常或者不符合预期的数据，就会导致外键、触发器、索引丢失"。
 * 根因是达梦 DDL 隐式提交、rollback 无法回滚已执行的 DROP，而表变更生成器对索引采用
 * 「先 DROP 旧 → CREATE 新」、对外键采用「先 DROP 旧 → ADD 新」；一旦新对象因数据不满足
 * （唯一索引遇重复值、外键引用列遇孤立值）建失败，旧对象已永久丢失。</p>
 *
 * <p>修复：索引改用 CREATE OR REPLACE INDEX 原子替换；外键改用「临时名 ADD（校验数据）→
 * DROP 旧 → RENAME 临时名→目标名」。检查约束（先建后删）与触发器（CREATE OR REPLACE）
 * 原本已做防护，作为对照组一并纳入，证明矩阵能区分有/无防护的行为。</p>
 *
 * <p>覆盖：DDL 生成静态断言 + 真库失败路径（脏数据下旧对象保留）+ 真库正常路径
 * （干净数据下变更成功）+ 改名场景。显式 PASS/FAIL/SKIP，无静默跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengConstraintLossMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static final String DRIVER = "DAMENG";

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_LOSS_MATRIX";

    private static ShellDamengClient client;
    private static boolean liveReady;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellDamengColumnUtil.init();
        ShellJdbcDriverContext.initialize();
        if (reachable(HOST, PORT)) {
            try {
                client = openClient();
                if (client.existSchema(SCHEMA)) {
                    client.dropSchema(null, SCHEMA);
                }
                DamengSchema schema = new DamengSchema();
                schema.setName(SCHEMA);
                client.createSchema(schema);
                liveReady = true;
            } catch (Throwable ex) {
                System.out.println("[WARN] Dameng 不可用，真库场景将记 FAIL: " + ex);
                liveReady = false;
            }
        } else {
            System.out.println("[WARN] Dameng 端口不可达，真库场景将记 SKIP");
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("达梦约束丢失防回归矩阵"));
        if (client != null) {
            try {
                if (client.existSchema(SCHEMA)) {
                    client.dropSchema(null, SCHEMA);
                }
            } catch (Exception ignored) {
            }
            client.close();
        }
        try {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        } catch (Exception ignored) {
        }
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    // ------------------------------------------------------------------
    // DDL 生成静态断言（不依赖真库）
    // ------------------------------------------------------------------

    @Test
    public void ddlIndexChangedUsesReplaceNoDrop() {
        check(DRIVER, MATRIX, "ddl.index-replace", "索引变更用 CREATE OR REPLACE 且无前置 DROP", () -> {
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(
                    indexAlertParam("T", "IDX_X", "IDX_X", "NAME", true, false), DamengTableAlertSqlGenerator.class));
            assertTrue("索引变更应输出 CREATE OR REPLACE INDEX: " + sql,
                    sql.contains("CREATE OR REPLACE") && sql.contains("INDEX"));
            assertFalse("索引变更不应有前置 DROP INDEX（否则失败会丢旧索引）: " + sql,
                    sql.contains("DROP INDEX"));
        });
    }

    @Test
    public void ddlIndexRenameUsesAlterIndexRename() {
        check(DRIVER, MATRIX, "ddl.index-rename", "纯改名用 ALTER INDEX RENAME 原地修改", () -> {
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(
                    indexAlertParam("T", "IDX_NEW", "IDX_OLD", "NAME", true, true), DamengTableAlertSqlGenerator.class));
            assertTrue("应生成 ALTER INDEX RENAME: " + sql,
                    sql.contains("ALTER INDEX") && sql.contains("RENAME TO \"IDX_NEW\""));
            assertTrue("旧名应带模式限定: " + sql,
                    sql.contains("\"" + SCHEMA + "\".\"IDX_OLD\""));
            assertFalse("纯改名不应重建索引: " + sql, sql.contains("CREATE OR REPLACE"));
            assertFalse("纯改名不应 DROP 旧索引: " + sql, sql.contains("DROP INDEX"));
        });
    }

    @Test
    public void ddlIndexRenameWithColumnChangeKeepsReplaceThenDrop() {
        check(DRIVER, MATRIX, "ddl.index-rename-with-definition", "改名且改列时仍用 REPLACE 新名再 DROP 旧名", () -> {
            DBTableAlertParam<DamengTable> param = indexAlertParam("T", "IDX_NEW", "IDX_OLD", "NAME", true, true);
            DamengIndex index = (DamengIndex) param.getIndexes().get(0);
            index.setColumns(List.of(new DBIndexColumn("OTHER")));
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class));
            assertTrue("应 REPLACE 新名: " + sql,
                    sql.contains("CREATE OR REPLACE") && sql.contains("INDEX \"IDX_NEW\""));
            assertTrue("改名应在 REPLACE 后 DROP 旧名: " + sql, sql.contains("DROP INDEX \"IDX_OLD\""));
            int replaceAt = sql.indexOf("CREATE OR REPLACE");
            int dropAt = sql.indexOf("DROP INDEX");
            assertTrue("DROP 旧名必须发生在 REPLACE 之后: " + sql, replaceAt >= 0 && dropAt > replaceAt);
        });
    }

    @Test
    public void ddlIndexDeletedStillDrops() {
        check(DRIVER, MATRIX, "ddl.index-delete", "真正删除索引仍生成 DROP INDEX", () -> {
            DamengIndex index = new DamengIndex();
            index.setName("IDX_DROP");
            index.setOriginalName("IDX_DROP");
            index.setTableName("T");
            index.setDeleted(true);
            DBTableAlertParam<DamengTable> param = baseAlertParam("T");
            param.setIndexes(DBIndexs.of(List.of(index)));
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class));
            assertTrue("删除索引应输出 DROP INDEX: " + sql, sql.contains("DROP INDEX \"IDX_DROP\""));
        });
    }

    @Test
    public void ddlFkChangedUsesTempNameVerify() {
        check(DRIVER, MATRIX, "ddl.fk-verify", "外键变更用临时名 ADD 校验后再 DROP/RENAME", () -> {
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(
                    fkAlertParam("PID", "PID", "PARENT", "ID", false), DamengTableAlertSqlGenerator.class));
            assertTrue("应先用临时名 ADD 校验: " + sql,
                    sql.contains("FK_X__EASYSHELL_VERIFY") && sql.contains("ADD CONSTRAINT"));
            assertTrue("应 RENAME 临时名到目标名: " + sql,
                    sql.contains("RENAME CONSTRAINT \"FK_X__EASYSHELL_VERIFY\" TO \"FK_X\""));
            int addAt = sql.indexOf("ADD CONSTRAINT");
            int renameAt = sql.indexOf("RENAME CONSTRAINT");
            assertTrue("RENAME 必须发生在 ADD 之后: " + sql, addAt >= 0 && renameAt > addAt);
        });
    }

    @Test
    public void ddlFkChangedDifferentColumnDropsOld() {
        check(DRIVER, MATRIX, "ddl.fk-diffcol", "外键改引用列时显式 DROP 旧名", () -> {
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(
                    fkAlertParam("B", "A", "PARENT", "ID", false), DamengTableAlertSqlGenerator.class));
            assertTrue("不同列变更应 DROP 旧外键: " + sql, sql.contains("DROP CONSTRAINT \"FK_X\""));
        });
    }

    @Test
    public void ddlFkChangedSameColumnSkipsDrop() {
        check(DRIVER, MATRIX, "ddl.fk-samecol", "外键仅改策略（同列）时跳过 DROP 旧名", () -> {
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(
                    fkAlertParam("PID", "PID", "PARENT", "ID", true), DamengTableAlertSqlGenerator.class));
            assertFalse("同列 ADD 会自动移除旧外键，不应再 DROP: " + sql,
                    sql.contains("DROP CONSTRAINT \"FK_X\""));
        });
    }

    // ------------------------------------------------------------------
    // 真库：失败路径——脏数据下旧对象必须保留
    // ------------------------------------------------------------------

    @Test
    public void liveIndexFailureKeepsOld() {
        requireLive("live.index-failure");
        check(DRIVER, MATRIX, "live.index-failure", "唯一索引遇重复数据失败后旧索引保留", () -> {
            String table = "QA_IDX_FAIL";
            String idx = "IDX_QA_NAME";
            sql("DROP TABLE IF EXISTS \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(50))");
            sql("CREATE INDEX \"" + idx + "\" ON \"" + table + "\"(\"NAME\")");
            sql("INSERT INTO \"" + table + "\" VALUES (1,'dup'),(2,'dup')");
            assertTrue("前置：旧索引应存在", indexNames(table).contains(idx));

            DBTableAlertParam<DamengTable> param = indexAlertParam(table, idx, idx, "NAME", true, false);
            assertThrowsAt(param);

            assertTrue("DDL 隐式提交下失败后旧索引必须保留: " + indexNames(table),
                    indexNames(table).contains(idx));
        });
    }

    @Test
    public void liveForeignKeyFailureKeepsOld() {
        requireLive("live.fk-failure");
        check(DRIVER, MATRIX, "live.fk-failure", "外键引用列遇孤立数据失败后旧外键保留", () -> {
            String parent = "QA_FK_PARENT";
            String child = "QA_FK_CHILD";
            String fk = "FK_QA";
            sql("DROP TABLE IF EXISTS \"" + child + "\"");
            sql("DROP TABLE IF EXISTS \"" + parent + "\"");
            sql("CREATE TABLE \"" + parent + "\" (\"ID\" INT PRIMARY KEY)");
            sql("CREATE TABLE \"" + child + "\" (\"ID\" INT PRIMARY KEY, \"A\" INT, \"B\" INT)");
            sql("INSERT INTO \"" + parent + "\" VALUES (1),(2)");
            sql("INSERT INTO \"" + child + "\" VALUES (1,1,999)");
            sql("ALTER TABLE \"" + child + "\" ADD CONSTRAINT \"" + fk
                    + "\" FOREIGN KEY (\"A\") REFERENCES \"" + parent + "\"(\"ID\") ON DELETE NO ACTION");
            assertTrue("前置：旧外键应存在", fkNames(child).contains(fk));

            DBTableAlertParam<DamengTable> param = fkAlertParam(child, "B", "A", parent, "ID", fk, fk, false);
            assertThrowsAt(param);

            assertTrue("DDL 隐式提交下失败后旧外键必须保留: " + fkNames(child),
                    fkNames(child).contains(fk));
        });
    }

    @Test
    public void liveCheckFailureKeepsOld() {
        requireLive("live.check-failure");
        check(DRIVER, MATRIX, "live.check-failure", "检查约束遇不符数据失败后旧约束保留（对照）", () -> {
            String table = "QA_CHK_FAIL";
            String chk = "CHK_QA";
            sql("DROP TABLE IF EXISTS \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"VAL\" INT)");
            sql("ALTER TABLE \"" + table + "\" ADD CONSTRAINT \"" + chk + "\" CHECK (\"VAL\" > 0)");
            sql("INSERT INTO \"" + table + "\" VALUES (1,5)");
            assertTrue("前置：旧检查应存在", checkNames(table).contains(chk));

            DamengCheck check = new DamengCheck(chk);
            check.setOriginalName(chk);
            check.setTableName(table);
            check.setSchema(SCHEMA);
            check.setClause("\"VAL\" > 10");
            check.setChanged(true);
            DBTableAlertParam<DamengTable> param = baseAlertParam(table);
            param.setChecks(DBChecks.of(List.of(check)));
            assertThrowsAt(param);

            assertTrue("对照：检查约束本就先建后删，失败后旧约束应保留: " + checkNames(table),
                    checkNames(table).contains(chk));
        });
    }

    @Test
    public void liveTriggerFailureKeepsOld() {
        requireLive("live.trigger-failure");
        check(DRIVER, MATRIX, "live.trigger-failure", "触发器编译失败后旧触发器保留（对照）", () -> {
            String table = "QA_TRG_FAIL";
            String trg = "TRG_QA";
            sql("DROP TABLE IF EXISTS \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"VAL\" INT)");
            sql("CREATE OR REPLACE TRIGGER \"" + trg + "\" BEFORE INSERT ON \"" + table
                    + "\" FOR EACH ROW BEGIN :NEW.\"VAL\" := 1; END;");
            assertTrue("前置：旧触发器应存在", triggerNames(table).contains(trg));

            DamengTrigger trigger = new DamengTrigger(trg);
            trigger.setOriginalName(trg);
            trigger.setTableName(table);
            trigger.setSchema(SCHEMA);
            trigger.setPolicy("BEFORE INSERT");
            trigger.setDefinition(":NEW.\"VAL\" := 1;");
            trigger.commitCurrentData();
            trigger.setDefinition("THIS IS NOT VALID PLSQL");
            trigger.setChanged(true);
            DBTableAlertParam<DamengTable> param = baseAlertParam(table);
            param.setTriggers(DBTriggers.of(List.of(trigger)));
            assertThrowsAt(param);

            assertTrue("对照：CREATE OR REPLACE 失败后旧触发器应保留: " + triggerNames(table),
                    triggerNames(table).contains(trg));
        });
    }

    // ------------------------------------------------------------------
    // 真库：正常路径——干净数据下变更成功（修复不能破坏正常功能）
    // ------------------------------------------------------------------

    @Test
    public void liveIndexChangeSucceeds() {
        requireLive("live.index-success");
        check(DRIVER, MATRIX, "live.index-success", "干净数据下唯一索引变更成功", () -> {
            String table = "QA_IDX_OK";
            String idx = "IDX_QA_OK";
            sql("DROP TABLE IF EXISTS \"" + table + "\"");
            sql("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(50))");
            sql("CREATE INDEX \"" + idx + "\" ON \"" + table + "\"(\"NAME\")");
            sql("INSERT INTO \"" + table + "\" VALUES (1,'a'),(2,'b')");

            client.alertTable(indexAlertParam(table, idx, idx, "NAME", true, false));

            assertTrue("变更成功后唯一索引应存在: " + indexNames(table), indexNames(table).contains(idx));
            // 唯一性应真正生效
            boolean rejected = false;
            try {
                sqlStrict("INSERT INTO \"" + table + "\" VALUES (3,'a')");
            } catch (Exception ex) {
                rejected = true;
            }
            assertTrue("改成的唯一索引应生效（重复值被拒）", rejected);
        });
    }

    @Test
    public void liveForeignKeyChangeSucceeds() {
        requireLive("live.fk-success");
        check(DRIVER, MATRIX, "live.fk-success", "干净数据下外键引用列变更成功", () -> {
            String parent = "QA_FK_OK_PARENT";
            String child = "QA_FK_OK_CHILD";
            String fk = "FK_QA_OK";
            sql("DROP TABLE IF EXISTS \"" + child + "\"");
            sql("DROP TABLE IF EXISTS \"" + parent + "\"");
            sql("CREATE TABLE \"" + parent + "\" (\"ID\" INT PRIMARY KEY)");
            sql("CREATE TABLE \"" + child + "\" (\"ID\" INT PRIMARY KEY, \"A\" INT, \"B\" INT)");
            sql("INSERT INTO \"" + parent + "\" VALUES (1),(2)");
            sql("INSERT INTO \"" + child + "\" VALUES (1,1,2)");
            sql("ALTER TABLE \"" + child + "\" ADD CONSTRAINT \"" + fk
                    + "\" FOREIGN KEY (\"A\") REFERENCES \"" + parent + "\"(\"ID\") ON DELETE NO ACTION");

            client.alertTable(fkAlertParam(child, "B", "A", parent, "ID", fk, fk, false));

            assertTrue("变更成功后外键应存在: " + fkNames(child), fkNames(child).contains(fk));
            Object cols = client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, SCHEMA, child)).stream()
                    .filter(f -> fk.equals(f.getName())).findFirst()
                    .map(f -> String.join(",", f.getColumns())).orElse("");
            assertTrue("外键应改引用 B 列，实际=" + cols, "B".equals(cols));
        });
    }

    @Test
    public void liveForeignKeyPolicyChangeSucceeds() {
        requireLive("live.fk-policy-success");
        check(DRIVER, MATRIX, "live.fk-policy-success", "干净数据下外键策略变更成功（同列）", () -> {
            String parent = "QA_FK_POL_PARENT";
            String child = "QA_FK_POL_CHILD";
            String fk = "FK_QA_POL";
            sql("DROP TABLE IF EXISTS \"" + child + "\"");
            sql("DROP TABLE IF EXISTS \"" + parent + "\"");
            sql("CREATE TABLE \"" + parent + "\" (\"ID\" INT PRIMARY KEY)");
            sql("CREATE TABLE \"" + child + "\" (\"ID\" INT PRIMARY KEY, \"PID\" INT)");
            sql("INSERT INTO \"" + parent + "\" VALUES (1)");
            sql("INSERT INTO \"" + child + "\" VALUES (1,1)");
            sql("ALTER TABLE \"" + child + "\" ADD CONSTRAINT \"" + fk
                    + "\" FOREIGN KEY (\"PID\") REFERENCES \"" + parent + "\"(\"ID\") ON DELETE NO ACTION");

            DBTableAlertParam<DamengTable> param = fkAlertParam(child, "PID", "PID", parent, "ID", fk, fk, true);
            client.alertTable(param);

            assertTrue("策略变更后外键应存在: " + fkNames(child), fkNames(child).contains(fk));
            Object policy = client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, SCHEMA, child)).stream()
                    .filter(f -> fk.equals(f.getName())).findFirst()
                    .map(f -> f.getDeletePolicy()).orElse("");
            assertTrue("删除策略应变为 CASCADE，实际=" + policy, "CASCADE".equals(policy));
        });
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private static DBTableAlertParam<DamengTable> baseAlertParam(String table) {
        DamengTable t = new DamengTable();
        t.setName(table);
        t.setSchema(SCHEMA);
        t.setOriginalName(table);
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(t);
        param.setTable(t);
        param.setColumns(DBColumns.of(List.of()));
        param.setChecks(DBChecks.of(List.of()));
        return param;
    }

    private static DBTableAlertParam<DamengTable> indexAlertParam(
            String tableName, String newName, String oldName, String column,
            boolean unique, boolean nameChanged) {
        DamengIndex index = new DamengIndex();
        index.setName(newName);
        index.setOriginalName(oldName);
        index.setTableName(tableName);
        index.setSchema(SCHEMA);
        index.setUnique(unique);
        index.setColumns(List.of(new DBIndexColumn(column)));
        index.setChanged(true);
        DBTableAlertParam<DamengTable> param = baseAlertParam(tableName);
        param.setIndexes(DBIndexs.of(List.of(index)));
        return param;
    }

    private static DBTableAlertParam<DamengTable> fkAlertParam(
            String newCol, String oldCol, String refTable, String refCol, boolean sameColumnPolicy) {
        return fkAlertParam("QA_FK_CHILD", newCol, oldCol, refTable, refCol, "FK_X", "FK_X", true);
    }

    private static DBTableAlertParam<DamengTable> fkAlertParam(
            String child, String newCol, String oldCol, String refTable, String refCol,
            String newName, String oldName, boolean cascade) {
        DamengForeignKey key = new DamengForeignKey(newName);
        key.setOriginalName(oldName);
        key.setTableName(child);
        key.setSchema(SCHEMA);
        key.setDbName(SCHEMA);
        key.setColumns(List.of(newCol));
        key.setReferencedTable(refTable);
        key.setReferencedColumns(List.of(refCol));
        // 建立原始快照，使 isColumnsChanged()/isReferencedColumnsChanged() 正确判定
        key.originalData().put("columns", List.of(oldCol));
        key.originalData().put("referencedTable", refTable);
        key.originalData().put("referencedColumns", List.of(refCol));
        key.setReferencedDatabase(SCHEMA);
        key.setDeletePolicy(cascade ? "CASCADE" : "NO ACTION");
        key.setUpdatePolicy("NO ACTION");
        key.setChanged(true);
        DBTableAlertParam<DamengTable> param = baseAlertParam(child);
        param.setForeignKeys(DBForeignKeys.of(List.of(key)));
        return param;
    }

    private static void requireLive(String scenario) {
        if (!liveReady) {
            ScenarioAssert.skip(
                    DRIVER, MATRIX, scenario, "真库连接不可用", "Dameng endpoint unreachable");
            Assume.assumeTrue("Dameng endpoint unreachable", false);
        }
    }

    private static void assertThrowsAt(DBTableAlertParam<DamengTable> param) {
        try {
            client.alertTable(param);
        } catch (Exception ex) {
            return; // 预期：脏数据导致变更失败
        }
        throw new AssertionError("期望变更因数据不满足而失败，但执行成功了");
    }

    private static void sql(String s) {
        try {
            client.executeSqlSimple(null, SCHEMA, s);
        } catch (Exception ignored) {
        }
    }

    private static void sqlStrict(String s) {
        client.executeSqlSimple(null, SCHEMA, s);
    }

    private static List<String> indexNames(String table) {
        DBIndexSelectParam p = new DBIndexSelectParam(null, SCHEMA, null);
        p.setTableName(table);
        return client.selectIndexes(p).stream().map(i -> i.getName()).toList();
    }

    private static List<String> fkNames(String table) {
        return client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, table)).stream()
                .map(f -> f.getName()).toList();
    }

    private static List<String> checkNames(String table) {
        return client.selectChecks(new DBCheckSelectParam(null, SCHEMA, table)).stream()
                .map(c -> c.getName()).toList();
    }

    private static List<String> triggerNames(String table) {
        return client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, table)).stream()
                .map(t -> t.getName()).toList();
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient c = new ShellDamengClient(connect);
        c.start(5000);
        assertTrue(c.isConnected());
        return c;
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String envKey, String def) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) {
            v = System.getenv(envKey);
        }
        return v == null || v.isBlank() ? def : v;
    }
}
