package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseSequence;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSequence;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 序列真库 lane（PG / SQLServer / DB2 / Oracle / 达梦）。
 *
 * <p>覆盖新增、菜单入口、改步长、克隆、重命名、删除；每一步除目录回读外，
 * 还用真实 NEXT VALUE 行为验证定义生效。密码只从环境变量注入。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class SequenceLiveMatrixTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    @Test
    public void postgresqlSequenceScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_sequence_live",
                "DROP SCHEMA IF EXISTS easyshell_component_sequence_live CASCADE",
                "CREATE SCHEMA easyshell_component_sequence_live");
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("pg-live", "pg", DBDialect.POSTGRESQL,
                    ep.database, schema.name, "\"",
                    name -> "SELECT nextval('" + "\"" + schema.name + "\".\"" + name + "\"') AS \"V\"",
                    SequenceLiveMatrixTest::pgSequence,
                    ShellPostgresqlTreeView::new);
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void kingbaseSequenceScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_sequence_live",
                "DROP SCHEMA IF EXISTS easyshell_component_sequence_live CASCADE",
                "CREATE SCHEMA easyshell_component_sequence_live");
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("kingbase-live", "kingbase", DBDialect.KINGBASE,
                    ep.database, schema.name, "\"",
                    name -> "SELECT nextval('" + "\"" + schema.name + "\".\"" + name + "\"') AS \"V\"",
                    SequenceLiveMatrixTest::kingbaseSequence,
                    ShellKingbaseTreeView::new);
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void sqlServerSequenceScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_sequence_live",
                "DROP SCHEMA IF EXISTS easyshell_component_sequence_live",
                "CREATE SCHEMA easyshell_component_sequence_live");
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("sqlserver-live", "sqlserver", DBDialect.SQLSERVER,
                    ep.database, schema.name, "\"",
                    name -> "SELECT NEXT VALUE FOR [" + schema.name + "].[" + name + "] AS V",
                    SequenceLiveMatrixTest::sqlServerSequence,
                    ShellSqlServerTreeView::new);
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void db2SequenceScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("EASYSHELL_COMP_SEQ_LIVE",
                "DROP SCHEMA EASYSHELL_COMP_SEQ_LIVE RESTRICT",
                "CREATE SCHEMA EASYSHELL_COMP_SEQ_LIVE");
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("db2-live", "db2", DBDialect.DB2,
                    ep.database, schema.name, "\"",
                    name -> "SELECT NEXT VALUE FOR \"" + schema.name + "\".\"" + name + "\" AS \"V\" FROM SYSIBM.SYSDUMMY1",
                    SequenceLiveMatrixTest::db2Sequence,
                    ShellDb2TreeView::new);
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void oracleSequenceScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            Lane lane = new Lane("oracle-live", "oracle", DBDialect.ORACLE,
                    ep.database, schema, "\"",
                    name -> "SELECT \"" + schema + "\".\"" + name + "\".NEXTVAL AS \"V\" FROM DUAL",
                    SequenceLiveMatrixTest::oracleSequence,
                    ShellOracleTreeView::new);
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengSequenceScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            Lane lane = new Lane("dameng-live", "dameng", DBDialect.DAMENG,
                    null, schema, "\"",
                    name -> "SELECT \"" + schema + "\".\"" + name + "\".NEXTVAL AS \"V\" FROM DUAL",
                    SequenceLiveMatrixTest::damengSequence,
                    ShellDamengTreeView::new);
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    private static <T extends ShellBaseClient & DBClient> void run(Lane lane, T client) {
        int suffixLen = lane.dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String source = "QA_COMP_SEQ_" + suffix;
        String clone = source + "_CLONE";
        String renamed = source + "_RENAMED";
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = new SimpleLiveDbDriver(lane.driverId, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        try {
            ScenarioAssert.check(driver, matrix, "sequence-create-and-next-value", "新建序列并验证真实取值", () -> {
                try {
                    client.createSequence(createParam(lane, lane.newSequence(source, 101, 2, 2)));
                    DBSequence loaded = select(client, lane, source);
                    assertNotNull("新建序列未回读", loaded);
                    long first = next(driver, lane, source);
                    long second = next(driver, lane, source);
                    ScenarioAssert.equals(101L, first, "序列起始值不正确");
                    ScenarioAssert.equals(2L, second - first, "序列步长未生效");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "sequence-ui-menu-wiring", "真实序列树节点包含设计/重命名/删除/克隆入口", () -> {
                try {
                    DBSequence loaded = select(client, lane, source);
                    assertNotNull("序列不存在，无法构建树节点", loaded);
                    int menuSize = ComponentTestSupport.runOnFx(() -> {
                        ShellDBTreeView view = lane.treeView.get();
                        view.setClient(client);
                        ShellDBSequenceTreeItem item = new ShellDBSequenceTreeItem(loaded, view);
                        return item.getMenuItems().size();
                    });
                    assertTrue("序列节点菜单过少: " + menuSize, menuSize >= 4);
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "sequence-alter-content", "修改序列步长后真实取值生效", () -> {
                try {
                    DBSequence original = select(client, lane, source);
                    assertNotNull("改序列前不存在", original);
                    DBSequence changed = lane.newSequence(source, 500, 5, 2);
                    DBSequenceAlertParam<DBSequence> param = new DBSequenceAlertParam<>(lane.database, lane.schema);
                    param.setSequence(changed);
                    param.setOriginalSequence(original);
                    param.setRestartSupported(true);
                    client.alertSequence(param);
                    long first = next(driver, lane, source);
                    long second = next(driver, lane, source);
                    ScenarioAssert.equals(5L, second - first, "改序列步长后未生效");
                    DBSequence reloaded = select(client, lane, source);
                    assertNotNull("改序列后目录丢失", reloaded);
                    ScenarioAssert.equals(5, reloaded.getIncrementBy().intValue(), "目录回读步长不正确");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "sequence-clone", "克隆序列并验证独立取值", () -> {
                try {
                    client.cloneSequence(new DBCloneParam(lane.database, lane.schema, source, clone, false));
                    DBSequence cloned = select(client, lane, clone);
                    assertNotNull("克隆序列未回读", cloned);
                    ScenarioAssert.equals(5, cloned.getIncrementBy().intValue(), "克隆序列步长不正确");
                    long first = next(driver, lane, clone);
                    long second = next(driver, lane, clone);
                    ScenarioAssert.equals(5L, second - first, "克隆序列步长未生效");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "sequence-rename", "重命名序列后按新名称取值", () -> {
                try {
                    client.renameSequence(new DBRenameParam(lane.database, lane.schema, clone, renamed));
                    assertNull("重命名后旧序列仍存在", select(client, lane, clone));
                    assertNotNull("重命名后新序列不存在", select(client, lane, renamed));
                    long first = next(driver, lane, renamed);
                    long second = next(driver, lane, renamed);
                    ScenarioAssert.equals(5L, second - first, "重命名后序列步长未保持");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "sequence-drop", "删除序列后目录消失且不可取值", () -> {
                try {
                    client.dropSequence(lane.newSequence(renamed));
                    assertNull("删除后序列仍存在", select(client, lane, renamed));
                    assertTrue("删除后仍可取下一值", nextValueRejected(driver, lane, renamed));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
        } finally {
            for (String name : List.of(source, clone, renamed)) {
                try {
                    client.dropSequence(lane.newSequence(name));
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            System.out.println(matrix.render());
            assertFalse("序列真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static DBSequenceCreateParam<DBSequence> createParam(Lane lane, DBSequence sequence) {
        DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(lane.database, lane.schema);
        param.setSequence(sequence);
        return param;
    }

    private static DBSequence select(DBClient client, Lane lane, String name) {
        return client.selectSequence(new DBSequenceSelectParam(lane.database, lane.schema, name));
    }

    private static long next(DbDriver driver, Lane lane, String name) {
        Object value = scalar(driver, lane.nextSql.apply(name));
        assertTrue("序列取值为空: " + name, value instanceof Number);
        return ((Number) value).longValue();
    }

    private static boolean nextValueRejected(DbDriver driver, Lane lane, String name) {
        try {
            DBQueryResults<?> results = driver.executeResult(lane.nextSql.apply(name));
            if (results == null || !results.isSuccess()) {
                return true;
            }
            if (results.getErrMsg() != null && !results.getErrMsg().trim().isEmpty()) {
                return true;
            }
            if (results.getResults() == null || results.getResults().isEmpty()) {
                return true;
            }
            for (DBQueryResult result : results.getResults()) {
                if (!result.isSuccess()
                        || result.getMsg() != null && !result.getMsg().trim().isEmpty()
                        || result.getRecords() == null
                        || result.getRecords().isEmpty()) {
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            return true;
        }
    }

    private static DBSequence configure(DBSequence sequence, Lane lane, String name,
                                        long start, long increment, long cache) {
        sequence.setDbName(lane.database);
        sequence.setSchema(lane.schema);
        sequence.setName(name);
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(1_000_000));
        sequence.setCurrentVal(BigInteger.valueOf(start));
        sequence.setIncrementBy(BigInteger.valueOf(increment));
        sequence.setCacheSize(BigInteger.valueOf(cache));
        sequence.setCycle(false);
        sequence.setOrder(false);
        return sequence;
    }

    private static DBSequence pgSequence(Lane lane, String name) {
        return configure(new PostgresqlSequence(name), lane, name, 0, 1, 1);
    }

    private static DBSequence kingbaseSequence(Lane lane, String name) {
        return configure(new KingbaseSequence(name), lane, name, 0, 1, 1);
    }

    private static DBSequence sqlServerSequence(Lane lane, String name) {
        return configure(new SqlServerSequence(name), lane, name, 0, 1, 1);
    }

    private static DBSequence db2Sequence(Lane lane, String name) {
        return configure(new Db2Sequence(name), lane, name, 0, 1, 0);
    }

    private static DBSequence oracleSequence(Lane lane, String name) {
        return configure(new OracleSequence(name), lane, name, 0, 1, 2);
    }

    private static DBSequence damengSequence(Lane lane, String name) {
        return configure(new DamengSequence(name), lane, name, 0, 1, 2);
    }

    private static void recreateSchema(DBClient client, String database, Schema schema) {
        try {
            client.executeSql(database, null, schema.dropSql);
        } catch (Exception ignored) {
            // 首次执行时 schema 不存在
        }
        client.executeSql(database, null, schema.createSql);
    }

    private static <T extends ShellBaseClient & DBClient> void close(T client, String database, String dropSchemaSql) {
        if (client == null) {
            return;
        }
        if (dropSchemaSql != null) {
            try {
                client.executeSql(database, null, dropSchemaSql);
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
        try {
            client.close();
        } catch (Exception ignored) {
            // 关闭失败不掩盖测试结论
        }
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                  Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        T client = factory.apply(connect);
        client.start(5000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database)));
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static final class Endpoint {
        private final String host;
        private final int port;
        private final String user;
        private final String password;
        private final String database;

        private Endpoint(String host, int port, String user, String password, String database) {
            this.host = host;
            this.port = port;
            this.user = user;
            this.password = password;
            this.database = database;
        }
    }

    private static final class Schema {
        private final String name;
        private final String dropSql;
        private final String createSql;

        private Schema(String name, String dropSql, String createSql) {
            this.name = name;
            this.dropSql = dropSql;
            this.createSql = createSql;
        }
    }

    private static final class Lane {
        private final String driverId;
        private final String dialectId;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final String quote;
        private final Function<String, String> nextSql;
        private final BiFunction<Lane, String, DBSequence> sequenceFactory;
        private final Supplier<ShellDBTreeView> treeView;

        private Lane(String driverId, String dialectId, DBDialect dialect, String database, String schema,
                     String quote, Function<String, String> nextSql,
                     BiFunction<Lane, String, DBSequence> sequenceFactory,
                     Supplier<ShellDBTreeView> treeView) {
            this.driverId = driverId;
            this.dialectId = dialectId;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.quote = quote;
            this.nextSql = nextSql;
            this.sequenceFactory = sequenceFactory;
            this.treeView = treeView;
        }

        private DBSequence newSequence(String name) {
            return this.sequenceFactory.apply(this, name);
        }

        private DBSequence newSequence(String name, long start, long increment, long cache) {
            return configure(this.newSequence(name), this, name, start, increment, cache);
        }
    }
}
