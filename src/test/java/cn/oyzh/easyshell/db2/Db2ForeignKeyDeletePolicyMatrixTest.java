package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.generator.table.Db2TableCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2ForeignKey;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import javafx.application.Platform;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Record;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * DB2 外键删除/更新策略能力矩阵。
 *
 * <p>回归用户报告："外键删除策略改为 RESTRICT 后，回显变成 NO ACTION"。
 * 根因是 DB2 的三条 DDL 生成路径把 {@code RESTRICT} 与默认的 {@code NO ACTION}
 * 一起吞掉，不输出 {@code ON DELETE/UPDATE} 子句，DB2 于是按默认建成 NO ACTION，
 * catalog 回读为 A，界面自然回显 NO ACTION。真库探针确认 DB2 LUW 明确区分
 * 两者（catalog DELETERULE / UPDATERULE：R=RESTRICT、A=NO ACTION），因此这是产品缺陷。</p>
 *
 * <p>覆盖：建表、改表、重命名重建外键三条生成路径，以及 catalog 回读、真实
 * 删除行为；同时验证 UI 下拉确实向用户暴露 RESTRICT。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class Db2ForeignKeyDeletePolicyMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String HOST = property("db2.host", "DB2_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("db2.port", "DB2_PORT", "15000"));
    private static final String DATABASE = property("db2.database", "DB2_DATABASE", "TESTDB");
    private static final String USER = property("db2.user", "DB2_USER", "db2inst1");
    private static final String PASSWORD = property("db2.password", "DB2_PASSWORD", "easyshell");
    private static final String SCHEMA = "ESDB2FKPOLICY";

    private static ShellDb2Client client;
    private static boolean liveReady;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellDb2ColumnUtil.init();
        ShellJdbcDriverContext.initialize();
        if (isReachable(HOST, PORT)) {
            try {
                client = openClient();
                if (!client.existSchema(SCHEMA)) {
                    Db2Schema schema = new Db2Schema();
                    schema.setName(SCHEMA);
                    client.createSchema(schema);
                }
                liveReady = true;
            } catch (Throwable ex) {
                System.out.println("[WARN] DB2 不可用，真库场景将记 FAIL: " + ex);
            }
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("DB2 外键策略能力矩阵"));
        if (client != null) {
            try {
                for (String table : new String[]{"QA_FK_CHILD", "QA_FK_PARENT"}) {
                    try {
                        client.executeSqlSimple(null, SCHEMA, "DROP TABLE " + quoted(table));
                    } catch (Exception ignored) {
                    }
                }
                client.dropSchema(null, SCHEMA);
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
    // DDL 生成路径（静态，不依赖真库）
    // ------------------------------------------------------------------

    @Test
    public void ddlCreateRestrict() {
        check("DB2", MATRIX, "ddl.create-restrict", "建表生成 ON DELETE/UPDATE RESTRICT", () -> {
            String sql = String.join("\n", DBTableCreateSqlGenerator.generateSql(createParam(
                    fk("FK_CREATE_R", "PID", "QA_FK_PARENT", "ID", "RESTRICT", "RESTRICT")), Db2TableCreateSqlGenerator.class));
            assertTrue("建表应输出 ON DELETE RESTRICT: " + sql,
                    sql.contains(" ON DELETE RESTRICT"));
            assertTrue("建表应输出 ON UPDATE RESTRICT: " + sql,
                    sql.contains(" ON UPDATE RESTRICT"));
        });
    }

    @Test
    public void ddlAlertRestrict() {
        check("DB2", MATRIX, "ddl.alert-restrict", "改表生成 ON DELETE/UPDATE RESTRICT", () -> {
            DBTableAlertParam<Db2Table> param = new DBTableAlertParam<>(table("QA_FK_CHILD"));
            Db2ForeignKey fk = fk("FK_ALERT_R", "PID", "QA_FK_PARENT", "ID", "RESTRICT", "RESTRICT");
            fk.setCreated(true);
            param.setForeignKeys(DBForeignKeys.of(List.of(fk)));
            String sql = String.join("\n", DBTableAlertSqlGenerator.generateSql(param, Db2TableAlertSqlGenerator.class));
            assertTrue("改表应输出 ON DELETE RESTRICT: " + sql,
                    sql.contains(" ON DELETE RESTRICT"));
            assertTrue("改表应输出 ON UPDATE RESTRICT: " + sql,
                    sql.contains(" ON UPDATE RESTRICT"));
        });
    }

    @Test
    public void ddlNoActionOmitted() {
        check("DB2", MATRIX, "ddl.noaction-omitted", "NO ACTION 为默认，省略子句", () -> {
            String sql = String.join("\n", DBTableCreateSqlGenerator.generateSql(createParam(
                    fk("FK_NOACT", "PID", "QA_FK_PARENT", "ID", "NO ACTION", "NO ACTION")), Db2TableCreateSqlGenerator.class));
            assertFalse("NO ACTION 不应生成 ON DELETE 子句: " + sql,
                    sql.contains(" ON DELETE"));
            assertFalse("NO ACTION 不应生成 ON UPDATE 子句: " + sql,
                    sql.contains(" ON UPDATE"));
        });
    }

    @Test
    public void ddlCascadeSetNullKept() {
        check("DB2", MATRIX, "ddl.cascade-setnull", "CASCADE/SET NULL 仍正确输出", () -> {
            String sql = String.join("\n", DBTableCreateSqlGenerator.generateSql(createParam(
                    fk("FK_CASCADE", "PID", "QA_FK_PARENT", "ID", "CASCADE", "NO ACTION")), Db2TableCreateSqlGenerator.class));
            assertTrue("应输出 ON DELETE CASCADE: " + sql, sql.contains(" ON DELETE CASCADE"));
            String sqlNull = String.join("\n", DBTableCreateSqlGenerator.generateSql(createParam(
                    fk("FK_SETNULL", "PID", "QA_FK_PARENT", "ID", "SET NULL", "NO ACTION")), Db2TableCreateSqlGenerator.class));
            assertTrue("应输出 ON DELETE SET NULL: " + sqlNull, sqlNull.contains(" ON DELETE SET NULL"));
        });
    }

    @Test
    public void ddlRenameRebuildKeepsRestrict() throws Throwable {
        checkThrows("DB2", MATRIX, "ddl.rename-rebuild", "重命名重建外键保留 RESTRICT", () -> {
            // buildRenameForeignKeySql 是私有方法，通过反射驱动真实实现
            Method method = ShellDb2Client.class.getDeclaredMethod("buildRenameForeignKeySql",
                    String.class, String.class, Db2ForeignKey.class, String.class);
            method.setAccessible(true);
            String sql = (String) method.invoke(newClientOnly(), SCHEMA, "QA_FK_CHILD",
                    fk("FK_RENAME_R", "PID", "QA_FK_PARENT", "ID", "RESTRICT", "RESTRICT"),
                    "QA_FK_PARENT");
            assertTrue("重命名重建应保留 ON DELETE RESTRICT: " + sql,
                    sql.contains(" ON DELETE RESTRICT"));
            assertTrue("重命名重建应保留 ON UPDATE RESTRICT: " + sql,
                    sql.contains(" ON UPDATE RESTRICT"));
        });
    }

    // ------------------------------------------------------------------
    // UI 下拉（确认向用户暴露 RESTRICT）
    // ------------------------------------------------------------------

    @Test
    public void uiDeleteOptions() throws Throwable {
        checkThrows("DB2", MATRIX, "ui.delete-options", "删除策略下拉含 RESTRICT", () -> {
            @SuppressWarnings("unchecked")
            javafx.scene.control.ComboBox<String> box = runFx(() ->
                    (javafx.scene.control.ComboBox<String>) new Db2ForeignKey().getDeletePolicyControl());
            List<String> items = runFx(() -> List.copyOf(box.getItems()));
            assertTrue("DB2 删除下拉应含 RESTRICT: " + items, items.contains("RESTRICT"));
            assertFalse("DB2 不支持 SET DEFAULT", items.contains("SET DEFAULT"));
        });
    }

    @Test
    public void uiUpdateOptions() throws Throwable {
        checkThrows("DB2", MATRIX, "ui.update-options", "更新策略下拉含 RESTRICT", () -> {
            @SuppressWarnings("unchecked")
            javafx.scene.control.ComboBox<String> box = runFx(() ->
                    (javafx.scene.control.ComboBox<String>) new Db2ForeignKey().getUpdatePolicyControl());
            List<String> items = runFx(() -> List.copyOf(box.getItems()));
            assertTrue("DB2 更新下拉应含 RESTRICT: " + items, items.contains("RESTRICT"));
            assertFalse("DB2 更新不支持 CASCADE", items.contains("CASCADE"));
        });
    }

    // ------------------------------------------------------------------
    // 真库：catalog 回读 + 实际行为
    // ------------------------------------------------------------------

    @Test
    public void liveCatalogRoundtrip() throws Throwable {
        checkThrows("DB2", MATRIX, "live.catalog-roundtrip", "真库建 RESTRICT 外键，catalog 为 R 且回读 RESTRICT", () -> {
            if (!liveReady) {
                throw new AssertionError("DB2 端点不可达: " + HOST + ":" + PORT);
            }
            String child = "QA_FK_CHILD";
            String parent = "QA_FK_PARENT";
            drop(child);
            drop(parent);
            try {
                createIdentityKeyTable(parent);
                long parentId = insertIdentityKeyRow(parent);

                Db2ForeignKey fk = fk("FK_LIVE_R", "PID", parent, "ID", "RESTRICT", "RESTRICT");
                Db2Table childTable = table(child);
                Db2Column id = identityColumn("ID", true);
                Db2Column pid = column("PID", "INTEGER", 4, true, null);
                DBTableCreateParam<Db2Table> param = createParam(childTable, List.of(id, pid));
                param.setForeignKeys(DBForeignKeys.of(List.of(fk)));
                client.createTable(param);

                // catalog 原始码：R=RESTRICT、A=NO ACTION
                String rule = ruleValue("DELETERULE", "FK_LIVE_R");
                assertEquals("catalog DELETERULE 应为 R", "R", rule);
                String urule = ruleValue("UPDATERULE", "FK_LIVE_R");
                assertEquals("catalog UPDATERULE 应为 R", "R", urule);

                List<Db2ForeignKey> loaded = client.selectForeignKeys(
                        new DBForeignKeySelectParam(null, SCHEMA, child));
                Db2ForeignKey got = loaded.stream()
                        .filter(item -> "FK_LIVE_R".equalsIgnoreCase(item.getName()))
                        .findFirst().orElse(null);
                assertNotNull("应回读到外键", got);
                assertEquals("回读删除策略应为 RESTRICT", "RESTRICT",
                        got.getDeletePolicy().toUpperCase(Locale.ROOT));
                assertEquals("回读更新策略应为 RESTRICT", "RESTRICT",
                        got.getUpdatePolicy().toUpperCase(Locale.ROOT));

                // 真实行为：存在子行引用时删除父行应被拒绝（RESTRICT 生效）
                execute("INSERT INTO " + quoted(child) + "(\"PID\") VALUES (" + parentId + ")");
                DBQueryResults<ShellDb2ExecuteResult> del = client.executeSql(null, SCHEMA,
                        "DELETE FROM " + quoted(parent) + " WHERE \"ID\" = " + parentId);
                assertFalse("RESTRICT 应拒绝删除被引用的父行: " + del.getErrMsg(), del.isSuccess());
            } finally {
                drop(child);
                drop(parent);
            }
        });
    }

    @Test
    public void liveNoActionRoundtrip() throws Throwable {
        checkThrows("DB2", MATRIX, "live.noaction-roundtrip", "NO ACTION 回读仍为 NO ACTION", () -> {
            if (!liveReady) {
                throw new AssertionError("DB2 端点不可达: " + HOST + ":" + PORT);
            }
            String child = "QA_FK_CHILD";
            String parent = "QA_FK_PARENT";
            drop(child);
            drop(parent);
            try {
                createIdentityKeyTable(parent);
                Db2Table childTable = table(child);
                Db2Column id = identityColumn("ID", true);
                Db2Column pid = column("PID", "INTEGER", 4, true, null);
                DBTableCreateParam<Db2Table> param = createParam(childTable, List.of(id, pid));
                param.setForeignKeys(DBForeignKeys.of(List.of(
                        fk("FK_LIVE_A", "PID", parent, "ID", "NO ACTION", "NO ACTION"))));
                client.createTable(param);

                assertEquals("catalog DELETERULE 应为 A", "A", ruleValue("DELETERULE", "FK_LIVE_A"));
                List<Db2ForeignKey> loaded = client.selectForeignKeys(
                        new DBForeignKeySelectParam(null, SCHEMA, child));
                Db2ForeignKey got = loaded.stream()
                        .filter(item -> "FK_LIVE_A".equalsIgnoreCase(item.getName()))
                        .findFirst().orElse(null);
                assertNotNull(got);
                assertEquals("回读删除策略应为 NO ACTION", "NO ACTION",
                        got.getDeletePolicy().toUpperCase(Locale.ROOT));
            } finally {
                drop(child);
                drop(parent);
            }
        });
    }

    // ------------------------------------------------------------------
    // 辅助
    // ------------------------------------------------------------------

    private static Db2ForeignKey fk(String name, String column, String refTable, String refColumn,
                                    String deletePolicy, String updatePolicy) {
        Db2ForeignKey foreignKey = new Db2ForeignKey();
        foreignKey.setCreated(true);
        foreignKey.setName(name);
        foreignKey.setColumns(List.of(column));
        foreignKey.setReferencedDatabase(SCHEMA);
        foreignKey.setReferencedTable(refTable);
        foreignKey.setReferencedColumns(List.of(refColumn));
        foreignKey.setDeletePolicy(deletePolicy);
        foreignKey.setUpdatePolicy(updatePolicy);
        return foreignKey;
    }

    private static DBTableCreateParam<Db2Table> createParam(Db2Table table, List<Db2Column> columns) {
        for (Db2Column column : columns) {
            column.setSchema(table.getSchema());
            column.setTableName(table.getName());
        }
        DBTableCreateParam<Db2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    private static DBTableCreateParam<Db2Table> createParam(Db2ForeignKey fk) {
        Db2Table table = table("QA_FK_CHILD");
        Db2Column id = identityColumn("ID", true);
        Db2Column pid = column("PID", "INTEGER", 4, true, null);
        DBTableCreateParam<Db2Table> param = createParam(table, List.of(id, pid));
        param.setForeignKeys(DBForeignKeys.of(List.of(fk)));
        return param;
    }

    private static Db2Table table(String name) {
        Db2Table table = new Db2Table();
        table.setSchema(SCHEMA);
        table.setName(name);
        return table;
    }

    private static Db2Column identityColumn(String name, boolean pk) {
        Db2Column column = new Db2Column(name);
        column.setType("INTEGER");
        column.setSize(4);
        column.setPrimaryKey(pk);
        column.setAutoIncrement(true);
        column.setAutoIncrementType("IDENTITY");
        column.setNullable(false);
        return column;
    }

    private static Db2Column column(String name, String type, int length, boolean nullable, String comment) {
        Db2Column column = new Db2Column(name);
        column.setType(type);
        column.setSize(length);
        column.setNullable(nullable);
        column.setComment(comment);
        return column;
    }

    private static String ruleValue(String column, String constraint) {
        DBQueryResults<ShellDb2ExecuteResult> rs = client.executeSql(null, SCHEMA,
                "SELECT " + column + " AS \"value\" FROM SYSCAT.REFERENCES "
                        + "WHERE TABSCHEMA = '" + SCHEMA + "' AND CONSTNAME = '" + constraint + "'");
        for (ShellDb2ExecuteResult result : rs.getResults()) {
            for (Db2Record record : result.getRecords()) {
                Object value = record.getValue("value");
                if (value != null) {
                    return Objects.toString(value, "").trim();
                }
            }
        }
        return null;
    }

    private static void createIdentityKeyTable(String tableName) {
        client.createTable(createParam(table(tableName), List.of(
                identityColumn("ID", true), column("NAME", "VARCHAR", 20, false, null))));
    }

    private static long insertIdentityKeyRow(String tableName) {
        execute("INSERT INTO " + quoted(tableName) + "(\"NAME\") VALUES ('parent')");
        DBQueryResults<ShellDb2ExecuteResult> rs = client.executeSql(null, SCHEMA,
                "SELECT \"ID\" AS \"value\" FROM " + quoted(tableName)
                        + " ORDER BY \"ID\" DESC FETCH FIRST 1 ROW ONLY");
        for (ShellDb2ExecuteResult result : rs.getResults()) {
            for (Db2Record record : result.getRecords()) {
                return ((Number) record.getValue("value")).longValue();
            }
        }
        throw new AssertionError("无法读取主键");
    }

    private static void execute(String sql) {
        client.executeSqlSimple(null, SCHEMA, sql);
    }

    private static void drop(String table) {
        try {
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE " + quoted(table));
        } catch (Exception ignored) {
        }
    }

    private static String quoted(String table) {
        return "\"" + SCHEMA + "\".\"" + table + "\"";
    }

    private static ShellDb2Client newClientOnly() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DB2);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        return new ShellDb2Client(connect);
    }

    private static ShellDb2Client openClient() throws Throwable {
        ShellDb2Client c = newClientOnly();
        c.start(10_000);
        assertTrue(c.isConnected());
        return c;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static <T> T runFx(java.util.concurrent.Callable<T> task) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("FX 任务超时", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
