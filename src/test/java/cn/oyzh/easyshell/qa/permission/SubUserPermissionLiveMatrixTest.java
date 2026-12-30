package cn.oyzh.easyshell.qa.permission;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 子用户（受限权限账号）真库矩阵。
 *
 * <p>覆盖 MySQL / MariaDB / PostgreSQL / SQL Server / Oracle / DB2 / 达梦：
 * 管理员创建唯一受限子用户，仅授予 SELECT、INSERT 与登录所需的最小权限；
 * 子用户必须能完成被授权操作（连接、查询、写入），而未授权操作（UPDATE/DELETE、
 * DROP TABLE、CREATE TABLE、读取未授权表）必须返回数据库自身的权限类错误，
 * 不能表现为成功、NPE 或连接挂死；被拒绝的修改不能改变数据。</p>
 *
 * <p>同时验证错误密码登录必须被快速拒绝，以及清理后无残留对象/账号。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class SubUserPermissionLiveMatrixTest {

    private static final String SUB_PASSWORD = "QaSu2026x";
    private static final String WRONG_PASSWORD = "QaSu2026x_wrong";

    private static final List<Target> TARGETS = List.of(
            new Target("mysql", "MYSQL", ShellPrototype.MYSQL),
            new Target("mariadb", "MARIADB", ShellPrototype.MARIADB),
            new Target("postgresql", "POSTGRESQL", ShellPrototype.POSTGRESQL),
            new Target("kingbase", "KINGBASE", ShellPrototype.KINGBASE),
            new Target("sqlserver", "SQLSERVER", ShellPrototype.SQLSERVER),
            new Target("oracle", "ORACLE", ShellPrototype.ORACLE),
            new Target("db2", "DB2", ShellPrototype.DB2),
            new Target("dameng", "DAMENG", ShellPrototype.DAMENG),
            new Target("h2", "H2", ShellPrototype.H2)
    );

    private static final String[] SCENARIOS = {
            "subuser-setup",
            "subuser-connect",
            "subuser-select-granted",
            "subuser-insert-granted",
            "subuser-update-denied",
            "subuser-delete-denied",
            "subuser-drop-table-denied",
            "subuser-select-ungranted-table-denied",
            "subuser-create-table-denied",
            "subuser-wrong-password-rejected",
            "subuser-cleanup"
    };

    private record Target(String id, String prefix, String prototype) {
    }

    /**
     * 单个方言的子用户上下文
     */
    private static final class Ctx {
        final Target target;
        final QaDefaults.Endpoint ep;
        final String suffix;
        final String user;
        final String database;
        final String schema;
        final String t1;
        final String t2;
        final String t3;

        Ctx(Target target, QaDefaults.Endpoint ep) {
            this.target = target;
            this.ep = ep;
            this.suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
            boolean upper = "oracle".equals(target.id) || "dameng".equals(target.id);
            String sfx = upper ? this.suffix : this.suffix.toLowerCase(Locale.ROOT);
            this.user = (upper ? "QA_SW_" : "qa_sw_") + sfx;
            switch (target.id) {
                case "mysql", "mariadb" -> {
                    this.database = "easyshell_sub_" + sfx;
                    this.schema = null;
                }
                case "postgresql", "kingbase" -> {
                    this.database = ep.database();
                    this.schema = "public";
                }
                case "sqlserver" -> {
                    this.database = ep.database();
                    this.schema = "dbo";
                }
                case "oracle" -> {
                    this.database = ep.database();
                    this.schema = "SYSTEM";
                }
                case "db2" -> {
                    this.database = ep.database();
                    this.schema = "qa_su_" + sfx;
                }
                case "dameng" -> {
                    this.database = null;
                    this.schema = "SYSDBA";
                }
                case "h2" -> {
                    this.database = ep.database();
                    this.schema = "PUBLIC";
                }
                default -> throw new IllegalArgumentException("Unknown dialect: " + target.id);
            }
            this.t1 = "qa_t1_" + sfx;
            this.t2 = "qa_t2_" + sfx;
            this.t3 = "qa_t3_" + sfx;
        }
    }

    private record SqlOutcome(boolean success, String message, DBQueryResults<?> results) {
    }

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    /**
     * 子用户权限矩阵：连接、最小权限放行、未授权拒绝（合理错误）、错误密码、清理。
     */
    @Test
    public void restrictedSubUserMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        List<String> failures = new ArrayList<>();
        for (Target target : TARGETS) {
            QaDefaults.Endpoint ep = endpoint(target.prefix());
            if (!reachable(ep.host(), ep.port())) {
                for (String scenario : SCENARIOS) {
                    ScenarioAssert.skip(target.id, matrix, scenario, "infra",
                            "endpoint is not reachable: " + ep.host() + ":" + ep.port());
                }
                continue;
            }
            Ctx ctx = new Ctx(target, ep);
            ClientHandle admin = null;
            boolean prepared = false;
            try {
                admin = openClient(ctx, ctx.ep.user(), ctx.ep.password(), adminDatabase(ctx));
                final ClientHandle adminClient = admin;
                boolean setupOk = cell(matrix, failures, target.id, "subuser-setup", "create user/table/grant", () -> {
                    adminClient.start(15000);
                    assertTrue("管理员连接未建立: " + target.id, adminClient.isConnected());
                    setup(ctx, adminClient);
                });
                if (!setupOk) {
                    cleanupQuietly(ctx);
                    continue;
                }
                prepared = true;
                final ClientHandle finalAdmin = admin;

                cell(matrix, failures, target.id, "subuser-connect", "connect with restricted credentials",
                        () -> withSubClient(ctx, false, sub -> {
                            SqlOutcome out = exec(sub, subDbArg(ctx), selectValue(ctx, ctx.t1, 1));
                            assertSuccess(out, "子用户连接后探针查询");
                        }));

                cell(matrix, failures, target.id, "subuser-select-granted", "SELECT granted table",
                        () -> withSubClient(ctx, false, sub -> {
                            SqlOutcome out = exec(sub, subDbArg(ctx), selectValue(ctx, ctx.t1, 1));
                            assertSuccess(out, "授权 SELECT 应成功");
                            assertTrue("授权 SELECT 未返回种子值 seed: " + target.id + " msg=" + out.message(),
                                    containsValue(out.results, "seed"));
                        }));

                cell(matrix, failures, target.id, "subuser-insert-granted", "INSERT granted table",
                        () -> withSubClient(ctx, false, sub -> {
                            SqlOutcome out = exec(sub, subDbArg(ctx),
                                    "INSERT INTO " + tableRef(ctx, ctx.t1) + " (qa_id, qa_val) VALUES (2, 'subuser')");
                            assertSuccess(out, "授权 INSERT 应成功");
                            SqlOutcome read = exec(sub, subDbArg(ctx), selectValue(ctx, ctx.t1, 2));
                            assertSuccess(read, "插入后回读应成功");
                            assertTrue("插入后未读到 subuser: " + target.id, containsValue(read.results, "subuser"));
                        }));

                cell(matrix, failures, target.id, "subuser-update-denied", "UPDATE without grant -> reasonable error",
                        () -> withSubClient(ctx, false, sub -> {
                            expectDenied(ctx, sub, "UPDATE " + tableRef(ctx, ctx.t1)
                                    + " SET qa_val = 'hacked' WHERE qa_id = 1", "未授权 UPDATE");
                            assertSeedIntact(ctx, finalAdmin);
                        }));

                cell(matrix, failures, target.id, "subuser-delete-denied", "DELETE without grant -> reasonable error",
                        () -> withSubClient(ctx, false, sub -> {
                            expectDenied(ctx, sub, "DELETE FROM " + tableRef(ctx, ctx.t1)
                                    + " WHERE qa_id = 1", "未授权 DELETE");
                            assertSeedIntact(ctx, finalAdmin);
                        }));

                cell(matrix, failures, target.id, "subuser-drop-table-denied", "DROP TABLE without grant -> reasonable error",
                        () -> withSubClient(ctx, false, sub -> {
                            expectDenied(ctx, sub, "DROP TABLE " + tableRef(ctx, ctx.t1), "未授权 DROP TABLE");
                            // 表必须仍然存在且数据未损坏
                            assertSeedIntact(ctx, finalAdmin);
                        }));

                cell(matrix, failures, target.id, "subuser-select-ungranted-table-denied", "SELECT ungranted table -> reasonable error",
                        () -> withSubClient(ctx, false, sub -> {
                            expectDenied(ctx, sub, selectValue(ctx, ctx.t2, 1), "未授权表的 SELECT");
                        }));

                cell(matrix, failures, target.id, "subuser-create-table-denied", "CREATE TABLE without grant -> reasonable error",
                        () -> withSubClient(ctx, false, sub -> {
                            expectDenied(ctx, sub, createTableSql(ctx, ctx.t3), "未授权 CREATE TABLE");
                        }));

                cell(matrix, failures, target.id, "subuser-wrong-password-rejected", "wrong password rejected fast",
                        () -> assertWrongPasswordRejected(ctx));

                boolean cleanupOk = cell(matrix, failures, target.id, "subuser-cleanup", "drop objects and user",
                        () -> cleanup(ctx, finalAdmin));
                if (cleanupOk) {
                    prepared = false;
                }
            } finally {
                closeQuietly(admin);
                if (prepared) {
                    cleanupQuietly(ctx);
                }
            }
        }
        System.out.println(matrix.render("DB sub-user permission live matrix"));
        if (!failures.isEmpty()) {
            System.out.println("SUBUSER MATRIX FAILURES(" + failures.size() + "):");
            for (String failure : failures) {
                System.out.println("  " + failure);
            }
        }
        assertFalse("子用户权限矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 压力：多线程反复以受限子用户建连、执行授权操作与未授权操作。
     */
    @Test
    public void restrictedSubUserStress() throws Throwable {
        int iterations = Integer.parseInt(setting("qa.subuser.stress.iterations", "2"));
        int threads = Integer.parseInt(setting("qa.subuser.stress.threads", "4"));
        List<Ctx> prepared = new ArrayList<>();
        List<String> errors = Collections.synchronizedList(new ArrayList<>());
        List<String> skipped = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger completed = new AtomicInteger();
        AtomicInteger insertedKeys = new AtomicInteger(1000);
        long startedAt = System.currentTimeMillis();
        try {
            for (Target target : TARGETS) {
                QaDefaults.Endpoint ep = endpoint(target.prefix());
                if (!reachable(ep.host(), ep.port())) {
                    skipped.add(target.id + " (endpoint unreachable)");
                    continue;
                }
                Ctx ctx = new Ctx(target, ep);
                ClientHandle admin = openClient(ctx, ep.user(), ep.password(), adminDatabase(ctx));
                try {
                    admin.start(15000);
                    assertTrue("管理员连接未建立: " + target.id, admin.isConnected());
                    setup(ctx, admin);
                    prepared.add(ctx);
                } catch (Throwable ex) {
                    errors.add(target.id + "/setup -> " + fullMessage(ex));
                    cleanupQuietly(ctx);
                } finally {
                    closeQuietly(admin);
                }
            }
            ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, threads));
            List<Future<?>> futures = new ArrayList<>();
            for (Ctx ctx : prepared) {
                for (int i = 0; i < iterations; i++) {
                    final int round = i;
                    futures.add(pool.submit(() -> {
                        try {
                            stressOnce(ctx, insertedKeys.incrementAndGet(), round == 0);
                            completed.incrementAndGet();
                        } catch (Throwable ex) {
                            errors.add(ctx.target.id + "#" + round + " -> " + fullMessage(ex));
                        }
                    }));
                }
            }
            pool.shutdown();
            boolean finished = pool.awaitTermination(10, TimeUnit.MINUTES);
            long cost = System.currentTimeMillis() - startedAt;
            System.out.printf("STRESS subuser: dialects=%d tasks=%d threads=%d completed=%d failed=%d skipped=%d cost=%dms%n",
                    prepared.size(), prepared.size() * iterations, threads, completed.get(), errors.size(),
                    skipped.size(), cost);
            for (String skip : skipped) {
                System.out.println("SKIP subuser stress: " + skip);
            }
            assertTrue("子用户并发压力测试未在超时内完成，已完成=" + completed.get(), finished);
            if (!errors.isEmpty()) {
                StringBuilder sb = new StringBuilder("子用户并发压力测试失败 ").append(errors.size()).append(" 项:\n");
                for (String error : errors.subList(0, Math.min(errors.size(), 40))) {
                    sb.append("  ").append(error).append('\n');
                }
                throw new AssertionError(sb.toString());
            }
            assertTrue("压力测试没有执行任何子用户任务", completed.get() > 0);
        } finally {
            for (Ctx ctx : prepared) {
                cleanupQuietly(ctx);
            }
        }
    }

    /**
     * 单次子用户压力动作：连接、授权查询/写入、未授权修改/删表、错误密码。
     */
    private static void stressOnce(Ctx ctx, int key, boolean checkWrongPassword) throws Throwable {
        withSubClient(ctx, false, sub -> {
            // 授权 SELECT
            SqlOutcome read = exec(sub, subDbArg(ctx), selectValue(ctx, ctx.t1, 1));
            assertSuccess(read, "压力-授权 SELECT");
            assertTrue("压力-授权 SELECT 未读到 seed", containsValue(read.results, "seed"));
            // 授权 INSERT
            SqlOutcome insert = exec(sub, subDbArg(ctx),
                    "INSERT INTO " + tableRef(ctx, ctx.t1) + " (qa_id, qa_val) VALUES (" + key + ", 'stress" + key + "')");
            assertSuccess(insert, "压力-授权 INSERT");
            SqlOutcome ownRead = exec(sub, subDbArg(ctx), selectValue(ctx, ctx.t1, key));
            assertSuccess(ownRead, "压力-写入回读");
            assertTrue("压力-写入回读值不匹配", containsValue(ownRead.results, "stress" + key));
            // 未授权 UPDATE / DROP 必须给出合理错误
            expectDenied(ctx, sub, "UPDATE " + tableRef(ctx, ctx.t1)
                    + " SET qa_val = 'hacked" + key + "' WHERE qa_id = 1", "压力-未授权 UPDATE");
            expectDenied(ctx, sub, "DROP TABLE " + tableRef(ctx, ctx.t1), "压力-未授权 DROP TABLE");
            // 删表被拒后表与种子数据仍然存在
            SqlOutcome after = exec(sub, subDbArg(ctx), selectValue(ctx, ctx.t1, 1));
            assertSuccess(after, "压力-拒绝删表后 SELECT");
            assertTrue("压力-拒绝删表后种子值被破坏", containsValue(after.results, "seed"));
        });
        // 每轮只做一次错误密码校验，避免并发放大失败登录次数触发数据库账户锁定策略
        if (checkWrongPassword) {
            assertWrongPasswordRejected(ctx);
        }
    }

    private static void setup(Ctx ctx, ClientHandle admin) {
        if ("db2".equals(ctx.target.id)) {
            String out = dockerExec(db2Container(), "bash", "-c",
                    "id " + ctx.user + " >/dev/null 2>&1 || useradd -m " + ctx.user
                            + "; echo '" + ctx.user + ":" + SUB_PASSWORD + "' | chpasswd");
            assertTrue("DB2 创建系统用户失败: " + out, out.startsWith("exit=0"));
        }
        for (String sql : setupStatements(ctx)) {
            SqlOutcome out = exec(admin, adminDbArg(ctx), sql);
            if (!out.success) {
                throw new AssertionError("setup 失败: " + sql + " -> " + out.message);
            }
        }
    }

    private static List<String> setupStatements(Ctx ctx) {
        List<String> sqls = new ArrayList<>();
        String t1 = tableRef(ctx, ctx.t1);
        String t2 = tableRef(ctx, ctx.t2);
        String seed1 = "INSERT INTO " + t1 + " (qa_id, qa_val) VALUES (1, 'seed')";
        String seed2 = "INSERT INTO " + t2 + " (qa_id, qa_val) VALUES (1, 'secret')";
        switch (ctx.target.id) {
            case "mysql", "mariadb" -> {
                sqls.add("CREATE DATABASE " + ctx.database);
                sqls.add("CREATE USER '" + ctx.user + "'@'%' IDENTIFIED BY '" + SUB_PASSWORD + "'");
                sqls.add(createTableSql(ctx, ctx.t1));
                sqls.add(createTableSql(ctx, ctx.t2));
                sqls.add(seed1);
                sqls.add(seed2);
                sqls.add("GRANT SELECT, INSERT ON " + ctx.database + "." + ctx.t1
                        + " TO '" + ctx.user + "'@'%'");
            }
            case "postgresql", "kingbase" -> {
                sqls.add("CREATE ROLE " + ctx.user + " LOGIN PASSWORD '" + SUB_PASSWORD + "'");
                sqls.add("GRANT USAGE ON SCHEMA public TO " + ctx.user);
                if ("kingbase".equals(ctx.target.id)) {
                    // Kingbase sqlserver 兼容模式默认可能给 PUBLIC 授予 public 模式 CREATE 权限，
                    // 显式收回以构造“仅 SELECT/INSERT”的最小权限受限账号。
                    sqls.add("REVOKE CREATE ON SCHEMA public FROM PUBLIC");
                }
                sqls.add(createTableSql(ctx, ctx.t1));
                sqls.add(createTableSql(ctx, ctx.t2));
                sqls.add(seed1);
                sqls.add(seed2);
                sqls.add("GRANT SELECT, INSERT ON TABLE " + t1 + " TO " + ctx.user);
            }
            case "sqlserver" -> {
                sqls.add("CREATE LOGIN " + ctx.user + " WITH PASSWORD = '" + SUB_PASSWORD
                        + "', CHECK_POLICY = OFF");
                sqls.add("CREATE USER " + ctx.user + " FOR LOGIN " + ctx.user);
                sqls.add(createTableSql(ctx, ctx.t1));
                sqls.add(createTableSql(ctx, ctx.t2));
                sqls.add(seed1);
                sqls.add(seed2);
                sqls.add("GRANT SELECT, INSERT ON " + t1 + " TO " + ctx.user);
            }
            case "oracle" -> {
                sqls.add("CREATE USER " + ctx.user + " IDENTIFIED BY \"" + SUB_PASSWORD + "\"");
                sqls.add("GRANT CREATE SESSION TO " + ctx.user);
                sqls.add(createTableSql(ctx, ctx.t1));
                sqls.add(createTableSql(ctx, ctx.t2));
                sqls.add(seed1);
                sqls.add(seed2);
                sqls.add("GRANT SELECT, INSERT ON " + t1 + " TO " + ctx.user);
            }
            case "db2" -> {
                sqls.add("GRANT CONNECT ON DATABASE TO USER " + ctx.user);
                sqls.add("CREATE SCHEMA " + ctx.schema);
                sqls.add(createTableSql(ctx, ctx.t1));
                sqls.add(createTableSql(ctx, ctx.t2));
                sqls.add(seed1);
                sqls.add(seed2);
                sqls.add("GRANT SELECT, INSERT ON TABLE " + t1 + " TO USER " + ctx.user);
            }
            case "dameng" -> {
                sqls.add("CREATE USER " + ctx.user + " IDENTIFIED BY \"" + SUB_PASSWORD + "\"");
                sqls.add("GRANT CREATE SESSION TO " + ctx.user);
                sqls.add(createTableSql(ctx, ctx.t1));
                sqls.add(createTableSql(ctx, ctx.t2));
                sqls.add(seed1);
                sqls.add(seed2);
                sqls.add("GRANT SELECT, INSERT ON " + t1 + " TO " + ctx.user);
            }
            case "h2" -> {
                sqls.add("CREATE USER " + ctx.user + " PASSWORD '" + SUB_PASSWORD + "'");
                sqls.add(createTableSql(ctx, ctx.t1));
                sqls.add(createTableSql(ctx, ctx.t2));
                sqls.add(seed1);
                sqls.add(seed2);
                sqls.add("GRANT SELECT, INSERT ON " + t1 + " TO " + ctx.user);
            }
            default -> throw new IllegalArgumentException("Unknown dialect: " + ctx.target.id);
        }
        return sqls;
    }

    private static void cleanup(Ctx ctx, ClientHandle admin) {
        List<String> sqls = cleanupStatements(ctx);
        for (String sql : sqls) {
            SqlOutcome out = exec(admin, adminDbArg(ctx), sql);
            if (!out.success) {
                throw new AssertionError("cleanup 失败: " + sql + " -> " + out.message);
            }
        }
        if ("db2".equals(ctx.target.id)) {
            String out = dockerExec(db2Container(), "bash", "-c",
                    "userdel -r " + ctx.user + " >/dev/null 2>&1 || true");
            assertTrue("DB2 清理系统用户失败: " + out, out.startsWith("exit=0"));
        }
    }

    private static List<String> cleanupStatements(Ctx ctx) {
        List<String> sqls = new ArrayList<>();
        switch (ctx.target.id) {
            case "mysql", "mariadb" -> {
                sqls.add("DROP DATABASE IF EXISTS " + ctx.database);
                sqls.add("DROP USER IF EXISTS '" + ctx.user + "'@'%'");
            }
            case "postgresql", "kingbase" -> {
                sqls.add("DROP TABLE IF EXISTS " + tableRef(ctx, ctx.t1));
                sqls.add("DROP TABLE IF EXISTS " + tableRef(ctx, ctx.t2));
                sqls.add("DROP TABLE IF EXISTS " + tableRef(ctx, ctx.t3));
                // 先撤销该角色在 schema 等对象上的授权依赖，否则 DROP ROLE 会报 objects depend on it
                sqls.add("DROP OWNED BY " + ctx.user);
                sqls.add("DROP ROLE IF EXISTS " + ctx.user);
            }
            case "sqlserver" -> {
                sqls.add("DROP TABLE IF EXISTS " + tableRef(ctx, ctx.t1));
                sqls.add("DROP TABLE IF EXISTS " + tableRef(ctx, ctx.t2));
                sqls.add("DROP USER IF EXISTS " + ctx.user);
                sqls.add("DROP LOGIN " + ctx.user);
            }
            case "oracle" -> {
                sqls.add("DROP TABLE " + tableRef(ctx, ctx.t1));
                sqls.add("DROP TABLE " + tableRef(ctx, ctx.t2));
                sqls.add("DROP USER " + ctx.user + " CASCADE");
            }
            case "db2" -> {
                sqls.add("DROP TABLE " + tableRef(ctx, ctx.t1));
                sqls.add("DROP TABLE " + tableRef(ctx, ctx.t2));
                sqls.add("DROP SCHEMA " + ctx.schema + " RESTRICT");
            }
            case "dameng" -> {
                sqls.add("DROP TABLE " + tableRef(ctx, ctx.t1));
                sqls.add("DROP TABLE " + tableRef(ctx, ctx.t2));
                sqls.add("DROP USER " + ctx.user + " CASCADE");
            }
            case "h2" -> {
                sqls.add("DROP TABLE IF EXISTS " + tableRef(ctx, ctx.t1));
                sqls.add("DROP TABLE IF EXISTS " + tableRef(ctx, ctx.t2));
                sqls.add("DROP USER IF EXISTS " + ctx.user);
            }
            default -> throw new IllegalArgumentException("Unknown dialect: " + ctx.target.id);
        }
        return sqls;
    }

    private static void cleanupQuietly(Ctx ctx) {
        ClientHandle admin = null;
        try {
            admin = openClient(ctx, ctx.ep.user(), ctx.ep.password(), adminDatabase(ctx));
            admin.start(10000);
            for (String sql : cleanupStatements(ctx)) {
                try {
                    exec(admin, adminDbArg(ctx), sql);
                } catch (Throwable ignored) {
                }
            }
            if ("db2".equals(ctx.target.id)) {
                try {
                    dockerExec(db2Container(), "bash", "-c",
                            "userdel -r " + ctx.user + " >/dev/null 2>&1 || true");
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        } finally {
            closeQuietly(admin);
        }
    }

    private static String createTableSql(Ctx ctx, String table) {
        String columns = ("oracle".equals(ctx.target.id))
                ? "(qa_id NUMBER(10) NOT NULL PRIMARY KEY, qa_val VARCHAR2(32))"
                : "(qa_id INT NOT NULL PRIMARY KEY, qa_val VARCHAR(32))";
        return "CREATE TABLE " + tableRef(ctx, table) + " " + columns;
    }

    private static String tableRef(Ctx ctx, String table) {
        return switch (ctx.target.id) {
            case "mysql", "mariadb" -> ctx.database + "." + table;
            case "postgresql", "kingbase" -> "public." + table;
            case "sqlserver" -> "dbo." + table;
            case "oracle" -> "SYSTEM." + table;
            case "db2" -> ctx.schema + "." + table;
            case "dameng" -> "SYSDBA." + table;
            case "h2" -> "PUBLIC." + table;
            default -> table;
        };
    }

    private static String selectValue(Ctx ctx, String table, int id) {
        return "SELECT qa_val FROM " + tableRef(ctx, table) + " WHERE qa_id = " + id;
    }

    private static String adminDatabase(Ctx ctx) {
        return switch (ctx.target.id) {
            case "mysql", "mariadb" -> "mysql";
            default -> ctx.ep.database();
        };
    }

    private static String adminDbArg(Ctx ctx) {
        return switch (ctx.target.id) {
            case "mysql", "mariadb" -> "mysql";
            default -> null;
        };
    }

    private static String subDatabase(Ctx ctx) {
        return switch (ctx.target.id) {
            case "mysql", "mariadb" -> ctx.database;
            case "dameng" -> null;
            case "h2" -> ctx.ep.database();
            default -> ctx.ep.database();
        };
    }

    private static String subDbArg(Ctx ctx) {
        return switch (ctx.target.id) {
            case "mysql", "mariadb" -> ctx.database;
            default -> null;
        };
    }

    /**
     * 同时暴露 ShellBaseClient 生命周期与 DBClient SQL 能力的句柄。
     */
    private static final class ClientHandle {
        private final ShellBaseClient shell;
        private final DBClient db;

        private ClientHandle(ShellBaseClient shell) {
            this.shell = shell;
            this.db = (DBClient) shell;
        }

        private void start(int timeout) throws Throwable {
            this.shell.start(timeout);
        }

        private boolean isConnected() {
            return this.shell.isConnected();
        }

        private DBClient db() {
            return this.db;
        }

        private void close() {
            try {
                this.shell.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static ClientHandle openClient(Ctx ctx, String user, String password, String database) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ctx.target.prototype);
        connect.setConnectTimeOut(5);
        connect.setSSLMode(false);
        connect.setHost(ctx.ep.host() + ":" + ctx.ep.port());
        connect.setUser(user);
        connect.setPassword(password);
        if ("h2".equals(ctx.target.id)) {
            connect.setOsType(ShellPrototype.H2);
            connect.setEnvironment("urlMode=tcp\n");
        }
        if (database != null && !database.isBlank()) {
            connect.setDatabase(database);
        }
        ShellBaseClient client = switch (ctx.target.id) {
            case "mysql" -> new ShellMysqlClient(connect);
            case "mariadb" -> new ShellMariadbClient(connect);
            case "postgresql" -> new ShellPostgresqlClient(connect);
            case "kingbase" -> new ShellKingbaseClient(connect);
            case "sqlserver" -> new ShellSqlServerClient(connect);
            case "oracle" -> new ShellOracleClient(connect);
            case "db2" -> new ShellDb2Client(connect);
            case "dameng" -> new ShellDamengClient(connect);
            case "h2" -> new ShellH2Client(connect);
            default -> throw new IllegalArgumentException("Unknown dialect: " + ctx.target.id);
        };
        return new ClientHandle(client);
    }

    private interface SubUserAction {
        void run(DBClient client) throws Throwable;
    }

    private static void withSubClient(Ctx ctx, boolean wrongPassword, SubUserAction action) throws Throwable {
        ClientHandle client = openClient(ctx, ctx.user, wrongPassword ? WRONG_PASSWORD : SUB_PASSWORD,
                subDatabase(ctx));
        try {
            client.start(15000);
            if (!client.isConnected()) {
                throw new AssertionError("子用户连接未建立: " + ctx.target.id);
            }
            action.run(client.db());
        } finally {
            client.close();
        }
    }

    private static void assertWrongPasswordRejected(Ctx ctx) {
        long startedAt = System.currentTimeMillis();
        ClientHandle client = openClient(ctx, ctx.user, WRONG_PASSWORD, subDatabase(ctx));
        Throwable failure = null;
        boolean started = false;
        try {
            client.start(8000);
            started = client.isConnected();
        } catch (Throwable ex) {
            failure = ex;
        } finally {
            client.close();
        }
        long cost = System.currentTimeMillis() - startedAt;
        assertFalse("错误密码竟然登录成功: " + ctx.target.id + "/" + ctx.user, started);
        assertTrue("错误密码登录未抛出认证失败: " + ctx.target.id, failure != null);
        String message = fullMessage(failure);
        assertTrue("错误密码登录失败信息不是认证类错误: " + ctx.target.id + " -> " + message,
                isAuthFailure(ctx.target.id, message));
        assertTrue("错误密码登录失败耗时过长(疑似挂死): " + ctx.target.id + " cost=" + cost + "ms",
                cost < 25000);
    }

    private static void assertSeedIntact(Ctx ctx, ClientHandle admin) {
        SqlOutcome out = exec(admin, adminDbArg(ctx), selectValue(ctx, ctx.t1, 1));
        assertSuccess(out, "管理员回读种子数据");
        assertTrue("未授权操作后种子数据被修改/删除: " + ctx.target.id,
                containsValue(out.results, "seed"));
    }

    private static void expectDenied(Ctx ctx, DBClient sub, String sql, String label) {
        SqlOutcome out = exec(sub, subDbArg(ctx), sql);
        if (out.success) {
            throw new AssertionError(label + " 预期被拒绝却执行成功: " + ctx.target.id + " sql=" + sql);
        }
        if (out.message == null || out.message.isBlank()) {
            throw new AssertionError(label + " 被拒绝但没有返回错误信息: " + ctx.target.id + " sql=" + sql);
        }
        if (!isPermissionError(ctx.target.id, out.message)) {
            throw new AssertionError(label + " 返回的不是权限/对象不可见类合理错误: " + ctx.target.id
                    + "\n  sql=" + sql + "\n  msg=" + out.message);
        }
    }

    private static void assertSuccess(SqlOutcome out, String label) {
        if (!out.success) {
            throw new AssertionError(label + " 失败: " + out.message);
        }
    }

    private static SqlOutcome exec(ClientHandle handle, String dbArg, String sql) {
        return exec(handle.db(), dbArg, sql);
    }

    private static SqlOutcome exec(DBClient db, String dbArg, String sql) {
        try {
            DBQueryResults<?> results = db.executeSql(dbArg, null, sql);
            if (results == null) {
                return new SqlOutcome(false, "executeSql returned null results", null);
            }
            boolean success = results.isSuccess();
            List<String> errors = new ArrayList<>();
            if (results.getErrMsg() != null && !results.getErrMsg().isBlank()) {
                success = false;
                errors.add(results.getErrMsg());
            }
            if (results.getResults() != null) {
                for (DBQueryResult result : results.getResults()) {
                    if (!result.isSuccess()) {
                        success = false;
                        String msg = result.getMsg();
                        errors.add(msg == null || msg.isBlank() ? "(SQL failed without message)" : msg);
                    }
                }
            }
            return new SqlOutcome(success, String.join(" | ", errors), results);
        } catch (Throwable ex) {
            return new SqlOutcome(false, fullMessage(ex), null);
        }
    }

    private static boolean containsValue(DBQueryResults<?> results, String expected) {
        if (results == null || results.getResults() == null) {
            return false;
        }
        for (DBQueryResult result : results.getResults()) {
            if (result.getRecords() == null) {
                continue;
            }
            for (DBRecord record : result.getRecords()) {
                if (record.getRecordData() != null
                        && record.getRecordData().values().stream()
                        .anyMatch(value -> value != null && expected.equals(String.valueOf(value)))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 判断错误是否属于数据库明确的权限/对象不可见类合理错误（而非 NPE/超时/协议错误）。
     */
    private static boolean isPermissionError(String driverId, String message) {
        if (message == null) {
            return false;
        }
        String m = message.toUpperCase(Locale.ROOT);
        if (m.contains("NULLPOINTEREXCEPTION") || m.contains("CLASSCASTEXCEPTION")
                || m.contains("SOCKETTIMEOUTEXCEPTION") || m.contains("CONNECTION REFUSED")
                || m.contains("UNEXPECTED END OF STREAM")) {
            return false;
        }
        return switch (driverId) {
            case "mysql", "mariadb" -> containsAny(m,
                    "1142", "1044", "1143", "1227", "COMMAND DENIED", "ACCESS DENIED",
                    "DROP COMMAND DENIED", "SELECT COMMAND DENIED", "UPDATE COMMAND DENIED",
                    "DELETE COMMAND DENIED", "INSERT COMMAND DENIED", "CREATE COMMAND DENIED");
            case "postgresql", "kingbase" -> containsAny(m,
                    "42501", "INSUFFICIENT PRIVILEGE", "PERMISSION DENIED", "MUST BE OWNER");
            case "sqlserver" -> containsAny(m,
                    "PERMISSION WAS DENIED", "PERMISSION DENIED", "DO NOT HAVE PERMISSION",
                    "CANNOT DROP THE TABLE", "ERROR 229", "ERROR 262", "ERROR 3701",
                    "MSG 229", "MSG 262", "MSG 3701");
            case "oracle" -> containsAny(m,
                    "ORA-01031", "ORA-41900", "ORA-00942", "INSUFFICIENT PRIVILEGES",
                    "TABLE OR VIEW DOES NOT EXIST");
            case "db2" -> containsAny(m,
                    "SQL0551N", "SQL0204N", "SQLSTATE=42501", "INSUFFICIENT AUTHORIZATION",
                    "REQUIRED AUTHORIZATION", "DOES NOT HAVE THE REQUIRED");
            case "dameng" -> containsAny(m,
                    "-5503", "-5510", "-5511", "-2106", "-2111", "-5500",
                    "权限", "无效的表或视图", "INSUFFICIENT", "PRIVILEGE", "DENIED", "PERMISSION");
            case "h2" -> containsAny(m, "90096", "NOT ENOUGH RIGHTS");
            default -> false;
        };
    }

    /**
     * 判断登录失败信息是否是数据库的认证/凭据错误。
     */
    private static boolean isAuthFailure(String driverId, String message) {
        if (message == null) {
            return false;
        }
        String m = message.toUpperCase(Locale.ROOT);
        if (m.contains("NULLPOINTEREXCEPTION") || m.contains("CLASSCASTEXCEPTION")) {
            return false;
        }
        return switch (driverId) {
            case "mysql", "mariadb" -> containsAny(m,
                    "ACCESS DENIED", "1045", "AUTHENTICATION FAILED", "DENIED TO USER");
            case "postgresql", "kingbase" -> containsAny(m,
                    "PASSWORD AUTHENTICATION FAILED", "28P01", "AUTHENTICATION FAILED");
            case "sqlserver" -> containsAny(m, "LOGIN FAILED", "18456", "PASSWORD");
            case "oracle" -> containsAny(m,
                    "ORA-01017", "INVALID USERNAME", "INVALID USERNAME/PASSWORD", "LOGON DENIED");
            case "db2" -> containsAny(m,
                    "SQL30082N", "SQL1403N", "USERNAME AND/OR PASSWORD INVALID", "PASSWORD INVALID",
                    "AUTHENTICATION", "AUTHORIZATION FAILURE", "-30082", "-1403",
                    "SQLSTATE=28000", "ERRORCODE=-4214", "-4214", "密码无效", "用户标识或密码无效",
                    "连接权限故障");
            case "dameng" -> containsAny(m,
                    "-2501", "口令", "用户名", "AUTHENTICATION", "PASSWORD", "INVALID USER", "LOGIN");
            case "h2" -> containsAny(m, "WRONG USER NAME OR PASSWORD", "28000", "INVALID USER");
            default -> false;
        };
    }

    private static boolean containsAny(String upper, String... tokens) {
        for (String token : tokens) {
            if (upper.contains(token.toUpperCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static boolean cell(CoverageMatrix matrix, List<String> failures, String driverId,
                                String scenario, String step, ScenarioAssert.ThrowingRunnable body) {
        try {
            ScenarioAssert.checkThrows(driverId, matrix, scenario, step, body);
            return true;
        } catch (Throwable ex) {
            failures.add(driverId + "/" + scenario + " -> " + fullMessage(ex));
            return false;
        }
    }

    private static String fullMessage(Throwable throwable) {
        if (throwable == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        Throwable current = throwable;
        int depth = 0;
        while (current != null && depth++ < 10) {
            if (sb.length() > 0) {
                sb.append(" <- ");
            }
            sb.append(current.getClass().getSimpleName()).append(": ").append(current.getMessage());
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
        }
        return sb.toString();
    }

    private static String dockerExec(String container, String... command) {
        try {
            List<String> cmd = new ArrayList<>();
            cmd.add("docker");
            cmd.add("exec");
            cmd.add(container);
            Collections.addAll(cmd, command);
            Process process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            boolean finished = process.waitFor(25, TimeUnit.SECONDS);
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (!finished) {
                process.destroyForcibly();
                return "timeout: " + output;
            }
            return "exit=" + process.exitValue() + " " + output;
        } catch (Exception ex) {
            return "docker exec failed: " + ex;
        }
    }

    private static String db2Container() {
        return setting("qa.db2.container", "easyshell-db2");
    }

    private static QaDefaults.Endpoint endpoint(String prefix) {
        QaDefaults.Endpoint def = "H2".equalsIgnoreCase(prefix)
                ? new QaDefaults.Endpoint("127.0.0.1", 19092, "sa", "easyshell@2026", "easyshell")
                : QaDefaults.endpoint(prefix);
        String key = prefix.toLowerCase(Locale.ROOT);
        return new QaDefaults.Endpoint(
                setting("qa." + key + ".host", def.host()),
                Integer.parseInt(setting("qa." + key + ".port", String.valueOf(def.port()))),
                setting("qa." + key + ".user", def.user()),
                setting("qa." + key + ".password", def.password()),
                setting("qa." + key + ".database", def.database())
        );
    }

    private static String setting(String key, String defaultValue) {
        String prop = System.getProperty(key);
        if (prop != null && !prop.isBlank()) {
            return prop;
        }
        String envKey = key.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_');
        String env = System.getenv(envKey);
        return env != null && !env.isBlank() ? env : defaultValue;
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void closeQuietly(Object closeable) {
        if (closeable != null) {
            try {
                if (closeable instanceof ClientHandle handle) {
                    handle.close();
                } else if (closeable instanceof ShellBaseClient client) {
                    client.close();
                } else if (closeable instanceof AutoCloseable autoCloseable) {
                    autoCloseable.close();
                }
            } catch (Exception ignored) {
            }
        }
    }
}
