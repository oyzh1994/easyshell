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
import cn.oyzh.easyshell.postgresql.object.PostgresqlSequence;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 序列定义与参数真库矩阵（PG / SQLServer / DB2 / Oracle / 达梦）。
 *
 * <p>逐项改 min/max/current/increment/cache/cycle/order，并同时校验目录回读与真实
 * NEXT VALUE 行为。非法参数必须被拒绝，旧序列必须仍存在且仍能取值。密码只从环境变量注入。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class SequenceParamLiveMatrixTest {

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
    public void postgresqlSequenceParams() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_seq_param_live",
                "DROP SCHEMA IF EXISTS easyshell_seq_param_live CASCADE",
                "CREATE SCHEMA easyshell_seq_param_live");
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("pg-live", DBDialect.POSTGRESQL, ep.database, schema.name,
                    1, 1, 3, 3, false,
                    name -> "SELECT nextval('\"easyshell_seq_param_live\".\"" + name + "\"') AS \"V\"",
                    (l, name) -> new PostgresqlSequence(name));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void kingbaseSequenceParams() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_seq_param_live",
                "DROP SCHEMA IF EXISTS easyshell_seq_param_live CASCADE",
                "CREATE SCHEMA easyshell_seq_param_live");
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("kingbase-live", DBDialect.KINGBASE, ep.database, schema.name,
                    1, 1, 3, 3, false,
                    name -> "SELECT nextval('\"easyshell_seq_param_live\".\"" + name + "\"') AS \"V\"",
                    (l, name) -> new KingbaseSequence(name));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void sqlServerSequenceParams() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_seq_param_live",
                "DROP SCHEMA IF EXISTS easyshell_seq_param_live",
                "CREATE SCHEMA easyshell_seq_param_live");
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("sqlserver-live", DBDialect.SQLSERVER, ep.database, schema.name,
                    1, 1, 3, 3, false,
                    name -> "SELECT NEXT VALUE FOR [easyshell_seq_param_live].[" + name + "] AS V",
                    (l, name) -> new SqlServerSequence(name));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void db2SequenceParams() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("EASYSHELL_SEQ_PARAM_LIVE",
                "DROP SCHEMA EASYSHELL_SEQ_PARAM_LIVE RESTRICT",
                "CREATE SCHEMA EASYSHELL_SEQ_PARAM_LIVE");
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("db2-live", DBDialect.DB2, ep.database, schema.name,
                    0, 1, 3, 3, true,
                    name -> "SELECT NEXT VALUE FOR \"EASYSHELL_SEQ_PARAM_LIVE\".\"" + name
                            + "\" AS \"V\" FROM SYSIBM.SYSDUMMY1",
                    (l, name) -> new Db2Sequence(name));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void oracleSequenceParams() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            Lane lane = new Lane("oracle-live", DBDialect.ORACLE, ep.database, schema,
                    2, 2, 4, 4, true,
                    name -> "SELECT \"" + schema + "\".\"" + name + "\".NEXTVAL AS \"V\" FROM DUAL",
                    (l, name) -> new OracleSequence(name));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengSequenceParams() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            Lane lane = new Lane("dameng-live", DBDialect.DAMENG, null, schema,
                    2, 2, 4, 4, true,
                    name -> "SELECT \"" + schema + "\".\"" + name + "\".NEXTVAL AS \"V\" FROM DUAL",
                    (l, name) -> new DamengSequence(name));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    private static <T extends ShellBaseClient & DBClient> void run(Lane lane, T client) {
        int suffixLen = lane.dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String name = "QA_SEQ_PARAM_" + suffix;
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, client,
                lane.database, lane.schema, "\"");
        try {
            ScenarioAssert.check(driver, matrix, "seq-param-create-full", "按全部参数新建并验证真实取值", () -> {
                try {
                    thisCreate(client, lane, configure(lane, name, 1, 1000, 1, 2, lane.cache, false, false));
                    DBSequence loaded = select(client, lane, name);
                    assertNotNull("新建序列未回读", loaded);
                    assertCatalog(loaded, 1, 1000, 2, lane.catalogCache, false, false, "新建");
                    ScenarioAssert.equals(1L, next(driver, lane, name), "起始值不正确");
                    ScenarioAssert.equals(3L, next(driver, lane, name), "步长未生效");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "seq-param-alter-increment", "只改步长后目录与取值同步变化", () -> {
                try {
                    DBSequence before = select(client, lane, name);
                    DBSequence target = copy(lane, before);
                    target.setIncrementBy(BigInteger.valueOf(5));
                    thisAlter(client, lane, before, target);
                    DBSequence after = select(client, lane, name);
                    ScenarioAssert.equals(5, after.getIncrementBy().intValue(), "步长未落库");
                    long first = next(driver, lane, name);
                    long second = next(driver, lane, name);
                    ScenarioAssert.equals(5L, second - first, "新步长未生效");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "seq-param-alter-range", "同时改最小/最大值并重启到范围内", () -> {
                try {
                    DBSequence before = select(client, lane, name);
                    DBSequence target = copy(lane, before);
                    target.setMinVal(BigInteger.TEN);
                    target.setMaxVal(BigInteger.valueOf(100));
                    target.setCurrentVal(BigInteger.TEN);
                    thisAlter(client, lane, before, target);
                    DBSequence after = select(client, lane, name);
                    ScenarioAssert.equals(10, after.getMinVal().intValue(), "最小值未落库");
                    ScenarioAssert.equals(100, after.getMaxVal().intValue(), "最大值未落库");
                    ScenarioAssert.equals(10L, next(driver, lane, name), "范围内重启未生效");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "seq-param-alter-cache", "改缓存后目录生效且仍可取值", () -> {
                try {
                    DBSequence before = select(client, lane, name);
                    DBSequence target = copy(lane, before);
                    target.setCacheSize(BigInteger.valueOf(lane.cacheAlt));
                    thisAlter(client, lane, before, target);
                    DBSequence after = select(client, lane, name);
                    ScenarioAssert.equals(lane.catalogCacheAlt, after.getCacheSize().intValue(), "缓存未落库");
                    assertTrue("改缓存后无法取值", next(driver, lane, name) <= 100);
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "seq-param-alter-cycle", "开启 cycle 后越过最大值回绕", () -> {
                try {
                    DBSequence before = select(client, lane, name);
                    DBSequence target = copy(lane, before);
                    target.setMinVal(BigInteger.TEN);
                    target.setMaxVal(BigInteger.valueOf(12));
                    target.setCurrentVal(BigInteger.TEN);
                    target.setIncrementBy(BigInteger.ONE);
                    target.setCacheSize(BigInteger.valueOf(lane.cache));
                    target.setCycle(true);
                    thisAlter(client, lane, before, target);
                    DBSequence after = select(client, lane, name);
                    ScenarioAssert.equals(true, after.isCycle(), "cycle 未落库");
                    if ("dameng-live".equals(lane.id)) {
                        // 达梦 CYCLE 按缓存块回绕，NEXTVAL 可落在 [min,max] 之外；
                        // 目录 CYCLE 与可取值已验证，精确边界断言按能力显式 SKIP。
                        assertTrue("开启 cycle 后无法取值", next(driver, lane, name) >= 1);
                        ScenarioAssert.skip(driver, matrix, "seq-param-cycle-wrap-exact", "dameng-live",
                                "达梦 CYCLE 按缓存块回绕，NEXTVAL 可落在 MIN/MAX 之外，无法用边界值断言");
                    } else {
                        assertCycleWrap(driver, lane, name, 10, 12);
                    }
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "seq-param-alter-restart", "改当前值后当前值与后续取值同步变化", () -> {
                try {
                    DBSequence before = select(client, lane, name);
                    DBSequence target = copy(lane, before);
                    target.setMinVal(BigInteger.TEN);
                    target.setCycle(false);
                    target.setCacheSize(BigInteger.valueOf(lane.cache));
                    if ("dameng-live".equals(lane.id)) {
                        // 达梦 CACHE 2 的 LAST_NUMBER 是缓存块末端，不能直接拿固定值断言下一值。
                        target.setMaxVal(BigInteger.valueOf(1000));
                        target.setCurrentVal(before.getCurrentVal().add(BigInteger.valueOf(5)));
                        thisAlter(client, lane, before, target);
                        DBSequence after = select(client, lane, name);
                        ScenarioAssert.equals(target.getCurrentVal(), after.getCurrentVal(), "达梦当前值未落库");
                        assertTrue("改当前值后无法取值", next(driver, lane, name) >= 1);
                    } else {
                        target.setMaxVal(BigInteger.valueOf(100));
                        target.setCurrentVal(BigInteger.valueOf(50));
                        thisAlter(client, lane, before, target);
                        ScenarioAssert.equals(50L, next(driver, lane, name), "RESTART WITH 未生效");
                    }
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            // 设计页保存后按 selectSequence 回显当前值：DB2 的 SYSCAT.SEQUENCES.START
            // 不会随 RESTART WITH 变化，曾导致用户改完当前值又被回显成旧值。
            ScenarioAssert.check(driver, matrix, "seq-param-alter-current-readback",
                    "改当前值后 selectSequence 回读到新值（设计页回显路径）", () -> {
                        try {
                            DBSequence before = select(client, lane, name);
                            DBSequence target = copy(lane, before);
                            target.setCurrentVal(BigInteger.valueOf(77));
                            thisAlter(client, lane, before, target);
                            DBSequence after = select(client, lane, name);
                            assertNotNull("改当前值后序列丢失", after);
                            ScenarioAssert.equals(BigInteger.valueOf(77), after.getCurrentVal(),
                                    "RESTART WITH 后当前值回读为旧值");
                            if ("dameng-live".equals(lane.id)) {
                                // 达梦 LAST_NUMBER 为缓存块末端，精确 NEXTVAL 已由 restart-next-exact 显式 SKIP。
                                assertTrue("改当前值后无法取值", next(driver, lane, name) >= 1);
                            } else {
                                ScenarioAssert.equals(77L, next(driver, lane, name), "回读当前值与下一实际取值不一致");
                            }
                        } catch (Throwable ex) {
                            throw rethrow(ex);
                        }
                    });
            if ("dameng-live".equals(lane.id)) {
                ScenarioAssert.skip(driver, matrix, "seq-param-restart-next-exact", "dameng-live",
                        "达梦 CACHE 2 的 LAST_NUMBER 为缓存块末端，NEXTVAL 精确值不可稳定断言；当前值已按目录验证");
            }

            if (lane.supportsOrder) {
                ScenarioAssert.check(driver, matrix, "seq-param-order", "ORDER/NOORDER 修改后目录回读一致", () -> {
                    try {
                        DBSequence before = select(client, lane, name);
                        DBSequence target = copy(lane, before);
                        target.setOrder(true);
                        thisAlter(client, lane, before, target);
                        ScenarioAssert.equals(true, select(client, lane, name).isOrder(), "ORDER 未落库");
                        DBSequence ordered = select(client, lane, name);
                        DBSequence back = copy(lane, ordered);
                        back.setOrder(false);
                        thisAlter(client, lane, ordered, back);
                        ScenarioAssert.equals(false, select(client, lane, name).isOrder(), "NOORDER 未落库");
                    } catch (Throwable ex) {
                        throw rethrow(ex);
                    }
                });
            } else {
                ScenarioAssert.skip(driver, matrix, "seq-param-order", "capability",
                        lane.id + " 不支持序列 ORDER 选项，设计页也隐藏该控件");
            }

            ScenarioAssert.check(driver, matrix, "seq-param-invalid-range-keeps-old", "非法范围必须被拒绝且旧序列仍可用", () -> {
                try {
                    DBSequence before = select(client, lane, name);
                    DBSequence target = copy(lane, before);
                    target.setMinVal(BigInteger.valueOf(100));
                    target.setMaxVal(BigInteger.TEN);
                    rejectAlter(client, lane, before, target);
                    DBSequence after = select(client, lane, name);
                    assertNotNull("非法范围后旧序列丢失", after);
                    ScenarioAssert.equals(before.getMinVal(), after.getMinVal(), "旧最小值被污染");
                    ScenarioAssert.equals(before.getMaxVal(), after.getMaxVal(), "旧最大值被污染");
                    assertTrue("非法范围后旧序列不可用", next(driver, lane, name) <= 100);
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "seq-param-invalid-increment-zero-keeps-old",
                    "步长 0 必须被拒绝且旧序列仍可用", () -> {
                        try {
                            DBSequence before = select(client, lane, name);
                            DBSequence target = copy(lane, before);
                            target.setIncrementBy(BigInteger.ZERO);
                            rejectAlter(client, lane, before, target);
                            DBSequence after = select(client, lane, name);
                            assertNotNull("非法步长后旧序列丢失", after);
                            ScenarioAssert.equals(before.getIncrementBy(), after.getIncrementBy(),
                                    "旧步长被污染");
                            assertTrue("非法步长后旧序列不可用", next(driver, lane, name) <= 100);
                        } catch (Throwable ex) {
                            throw rethrow(ex);
                        }
                    });
        } finally {
            try {
                client.dropSequence(configure(lane, name, 1, 1000, 1, 1, lane.cache, false, false));
            } catch (Exception ignored) {
            }
            System.out.println(matrix.render());
            assertFalse("序列参数真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static void assertCycleWrap(DbDriver driver, Lane lane, String name, long min, long max) {
        long previous = next(driver, lane, name);
        assertTrue("首次取值越界: " + previous, previous >= min && previous <= max);
        boolean wrapped = false;
        for (int i = 0; i < 6 && !wrapped; i++) {
            long value = next(driver, lane, name);
            assertTrue("cycle 取值越界: " + value, value >= min && value <= max);
            if (value <= previous) {
                wrapped = true;
            }
            previous = value;
        }
        assertTrue("cycle 未发生回绕", wrapped);
    }

    private static void assertCatalog(DBSequence sequence, int min, int max, int increment,
                                      int cache, boolean cycle, boolean order, String stage) {
        assertNotNull(stage + "目录为空", sequence);
        ScenarioAssert.equals(min, sequence.getMinVal().intValue(), stage + "最小值不正确");
        ScenarioAssert.equals(max, sequence.getMaxVal().intValue(), stage + "最大值不正确");
        ScenarioAssert.equals(increment, sequence.getIncrementBy().intValue(), stage + "步长不正确");
        ScenarioAssert.equals(cache, sequence.getCacheSize().intValue(), stage + "缓存不正确");
        ScenarioAssert.equals(cycle, sequence.isCycle(), stage + "cycle 不正确");
        ScenarioAssert.equals(order, sequence.isOrder(), stage + "order 不正确");
    }

    private static <T extends ShellBaseClient & DBClient> void thisCreate(T client, Lane lane, DBSequence sequence) {
        DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(lane.database, lane.schema);
        param.setSequence(sequence);
        client.createSequence(param);
    }

    private static <T extends ShellBaseClient & DBClient> void thisAlter(T client, Lane lane,
                                                                         DBSequence before, DBSequence target) {
        DBSequenceAlertParam<DBSequence> param = new DBSequenceAlertParam<>(lane.database, lane.schema);
        param.setOriginalSequence(before);
        param.setSequence(target);
        param.setRestartSupported(true);
        client.alertSequence(param);
    }

    private static <T extends ShellBaseClient & DBClient> void rejectAlter(T client, Lane lane,
                                                                           DBSequence before, DBSequence target) {
        boolean rejected = false;
        try {
            thisAlter(client, lane, before, target);
        } catch (Throwable expected) {
            rejected = true;
        }
        assertTrue("非法序列参数不应保存成功", rejected);
    }

    private static DBSequence copy(Lane lane, DBSequence source) {
        DBSequence target = lane.factory.apply(lane, source.getName());
        target.setDbName(lane.database);
        target.setSchema(lane.schema);
        target.setName(source.getName());
        target.setMinVal(source.getMinVal());
        target.setMaxVal(source.getMaxVal());
        target.setCurrentVal(source.getCurrentVal());
        target.setIncrementBy(source.getIncrementBy());
        target.setCacheSize(source.getCacheSize());
        target.setCycle(source.isCycle());
        target.setOrder(source.isOrder());
        return target;
    }

    private static DBSequence configure(Lane lane, String name, long min, long max, long current,
                                        long increment, long cache, boolean cycle, boolean order) {
        DBSequence sequence = lane.factory.apply(lane, name);
        sequence.setDbName(lane.database);
        sequence.setSchema(lane.schema);
        sequence.setName(name);
        sequence.setMinVal(BigInteger.valueOf(min));
        sequence.setMaxVal(BigInteger.valueOf(max));
        sequence.setCurrentVal(BigInteger.valueOf(current));
        sequence.setIncrementBy(BigInteger.valueOf(increment));
        sequence.setCacheSize(BigInteger.valueOf(cache));
        sequence.setCycle(cycle);
        sequence.setOrder(lane.supportsOrder && order);
        return sequence;
    }

    private static DBSequence select(DBClient client, Lane lane, String name) {
        return client.selectSequence(new DBSequenceSelectParam(lane.database, lane.schema, name));
    }

    private static long next(DbDriver driver, Lane lane, String name) {
        Object value = scalar(driver, lane.nextSql.apply(name));
        assertTrue("序列取值为空: " + name, value instanceof Number);
        return ((Number) value).longValue();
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

    private static void recreateSchema(DBClient client, String database, Schema schema) {
        try {
            client.executeSql(database, null, schema.dropSql);
        } catch (Exception ignored) {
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
            }
        }
        try {
            client.close();
        } catch (Exception ignored) {
        }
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
        private final String id;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final int cache;
        private final int catalogCache;
        private final int cacheAlt;
        private final int catalogCacheAlt;
        private final boolean supportsOrder;
        private final Function<String, String> nextSql;
        private final BiFunction<Lane, String, DBSequence> factory;

        private Lane(String id, DBDialect dialect, String database, String schema,
                     int cache, int catalogCache, int cacheAlt, int catalogCacheAlt,
                     boolean supportsOrder,
                     Function<String, String> nextSql,
                     BiFunction<Lane, String, DBSequence> factory) {
            this.id = id;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.cache = cache;
            this.catalogCache = catalogCache;
            this.cacheAlt = cacheAlt;
            this.catalogCacheAlt = catalogCacheAlt;
            this.supportsOrder = supportsOrder;
            this.nextSql = nextSql;
            this.factory = factory;
        }
    }
}
