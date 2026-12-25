package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.mariadb.object.MariadbTrigger;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.mysql.object.MysqlTrigger;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 组件真库矩阵 · MySQL/MariaDB 表设计页保存失败时的触发器保留。
 *
 * <p>MySQL/MariaDB 不支持 CREATE OR REPLACE TRIGGER，变更触发器被拆成 DROP 旧 → CREATE 新，
 * 且 DDL 隐式提交无法 rollback。本矩阵验证：新触发器因定义非法而 CREATE 失败时，
 * 保存在 catch 阶段按批次前快照重建旧触发器，保证旧触发器不丢失。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class TriggerLossMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static ShellMysqlClient mysql;
    private static ShellMariadbClient mariadb;
    private static String mysqlDb;
    private static String mariaDb;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        mysqlDb = "qa_trg_loss_mysql";
        mariaDb = "qa_trg_loss_maria";
        mysql = openMysql();
        mariadb = openMaria();
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("MySQL/MariaDB 触发器丢失防回归矩阵"));
        if (mysql != null) {
            try { mysql.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + mysqlDb + "`"); } catch (Exception ignored) { }
            try { mysql.close(); } catch (Exception ignored) { }
        }
        if (mariadb != null) {
            try { mariadb.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + mariaDb + "`"); } catch (Exception ignored) { }
            try { mariadb.close(); } catch (Exception ignored) { }
        }
        try {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> { });
        } catch (Exception ignored) { }
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    @Test
    public void mysqlTriggerFailureKeepsOld() throws Throwable {
        if (mysql == null || !mysql.isConnected()) {
            org.junit.Assume.assumeTrue("MySQL not reachable", false);
        }
        check("MYSQL", MATRIX, "live.trigger-failure", "改触发器定义非法失败后旧触发器保留", () -> {
            String table = "QA_TRG_T";
            String trg = "QA_TRG_INS";
            ensureDb(mysql, mysqlDb);
            sql(mysql, mysqlDb, "DROP TABLE IF EXISTS `" + table + "`");
            sql(mysql, mysqlDb, "CREATE TABLE `" + table + "` (ID INT, NAME VARCHAR(50))");
            sql(mysql, mysqlDb, "CREATE TRIGGER `" + trg + "` BEFORE INSERT ON `" + table
                    + "` FOR EACH ROW SET NEW.NAME='old'");
            assertTrue("前置：旧触发器应存在", trgNames(mysql, mysqlDb).contains(trg));

            MysqlTrigger t = new MysqlTrigger(trg);
            t.setOriginalName(trg);
            t.setDbName(mysqlDb);
            t.setTableName(table);
            t.setPolicy("BEFORE INSERT");
            t.setDefinition("SET NEW.NAME='old'");
            t.commitCurrentData();
            t.setDefinition("THIS IS INVALID SQL"); // 触发 CREATE 失败
            t.setChanged(true);
            DBTableAlertParam<MysqlTable> param = baseMysqlParam(table, mysqlDb);
            param.setTriggers(DBTriggers.of(List.of(t)));

            boolean threw = false;
            try { mysql.alertTable(param); } catch (Exception ex) { threw = true; }
            assertTrue("期望定义非法导致保存失败", threw);
            assertTrue("DDL 隐式提交下失败后旧触发器必须保留: " + trgNames(mysql, mysqlDb),
                    trgNames(mysql, mysqlDb).contains(trg));
        });
    }

    @Test
    public void mariaTriggerFailureKeepsOld() throws Throwable {
        if (mariadb == null || !mariadb.isConnected()) {
            org.junit.Assume.assumeTrue("MariaDB not reachable", false);
        }
        check("MARIADB", MATRIX, "live.trigger-failure-maria", "改触发器定义非法失败后旧触发器保留", () -> {
            String table = "QA_TRG_T";
            String trg = "QA_TRG_INS";
            ensureDb(mariadb, mariaDb);
            sql(mariadb, mariaDb, "DROP TABLE IF EXISTS `" + table + "`");
            sql(mariadb, mariaDb, "CREATE TABLE `" + table + "` (ID INT, NAME VARCHAR(50))");
            sql(mariadb, mariaDb, "CREATE TRIGGER `" + trg + "` BEFORE INSERT ON `" + table
                    + "` FOR EACH ROW SET NEW.NAME='old'");
            assertTrue("前置：旧触发器应存在", trgNames(mariadb, mariaDb).contains(trg));

            MariadbTrigger t = new MariadbTrigger(trg);
            t.setOriginalName(trg);
            t.setDbName(mariaDb);
            t.setTableName(table);
            t.setPolicy("BEFORE INSERT");
            t.setDefinition("SET NEW.NAME='old'");
            t.commitCurrentData();
            t.setDefinition("THIS IS INVALID SQL");
            t.setChanged(true);
            DBTableAlertParam<MariadbTable> param = baseMariaParam(table, mariaDb);
            param.setTriggers(DBTriggers.of(List.of(t)));

            boolean threw = false;
            try { mariadb.alertTable(param); } catch (Exception ex) { threw = true; }
            assertTrue("期望定义非法导致保存失败", threw);
            assertTrue("DDL 隐式提交下失败后旧触发器必须保留: " + trgNames(mariadb, mariaDb),
                    trgNames(mariadb, mariaDb).contains(trg));
        });
    }

    // ---------- helpers ----------

    private static DBTableAlertParam<MysqlTable> baseMysqlParam(String table, String db) {
        MysqlTable t = new MysqlTable();
        t.setName(table); t.setDbName(db); t.setOriginalName(table);
        DBTableAlertParam<MysqlTable> p = new DBTableAlertParam<>(t);
        p.setTable(t);
        p.setColumns(DBColumns.of(List.of()));
        p.setChecks(DBChecks.of(List.of()));
        p.setIndexes(DBIndexs.of(List.of()));
        p.setForeignKeys(DBForeignKeys.of(List.of()));
        return p;
    }

    private static DBTableAlertParam<MariadbTable> baseMariaParam(String table, String db) {
        MariadbTable t = new MariadbTable();
        t.setName(table); t.setDbName(db); t.setOriginalName(table);
        DBTableAlertParam<MariadbTable> p = new DBTableAlertParam<>(t);
        p.setTable(t);
        p.setColumns(DBColumns.of(List.of()));
        p.setChecks(DBChecks.of(List.of()));
        p.setIndexes(DBIndexs.of(List.of()));
        p.setForeignKeys(DBForeignKeys.of(List.of()));
        return p;
    }

    private static void ensureDb(DBClient c, String db) {
        c.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + db + "`");
    }
    private static void sql(DBClient c, String db, String s) { c.executeSqlSimple(db, null, s); }
    private static List<String> trgNames(DBClient c, String db) {
        return c.selectTriggers(new DBTriggerSelectParam(db, null, null)).stream()
                .map(t -> t.getName()).toList();
    }
    private static boolean reachable(String host, int port) {
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress(host, port), 1000); return true; }
        catch (Exception ignored) { return false; }
    }
    private static ShellConnect conn(String type, String host, int port, String user, String pw, String db) {
        ShellConnect c = new ShellConnect();
        c.setType(type); c.setHost(host + ":" + port); c.setUser(user); c.setPassword(pw);
        c.setDatabase(db); c.setConnectTimeOut(5);
        return c;
    }
    private static ShellMysqlClient openMysql() throws Throwable {
        if (!reachable("127.0.0.1", 33306)) return null;
        String pw = prop("mysql.password", "MYSQL_PASSWORD", "mysql@2026");
        ShellMysqlClient c = new ShellMysqlClient(conn("MySQL", "127.0.0.1", 33306, "root", pw, mysqlDb));
        c.start(10000);
        return c.isConnected() ? c : null;
    }
    private static ShellMariadbClient openMaria() throws Throwable {
        if (!reachable("127.0.0.1", 33307)) return null;
        String pw = prop("mariadb.password", "MARIADB_PASSWORD", "mariadb@2026");
        ShellMariadbClient c = new ShellMariadbClient(conn("MariaDB", "127.0.0.1", 33307, "root", pw, mariaDb));
        c.start(10000);
        return c.isConnected() ? c : null;
    }
    private static String prop(String key, String env, String def) {
        String v = System.getProperty(key, System.getenv(env));
        return v == null ? def : v;
    }
}
