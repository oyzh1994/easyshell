package cn.oyzh.easyshell.qa.network;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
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
 * 数据库跳板机 / 代理真库矩阵。
 *
 * <p>使用 docker 中的真实基础设施：</p>
 * <ul>
 *     <li>跳板 1：{@code qa-sftp}（127.0.0.1:2222，root/123456）</li>
 *     <li>跳板 2：{@code easyshell-qa-jump2}（从跳板 1 经 {@code host.docker.internal:2223} 访问）</li>
 *     <li>代理：{@code docker/ssh/proxy} 的 http-open(31280) / http-auth(31281) /
 *         socks-open(31282) / socks-auth(31283)，认证用户 proxyuser/proxy-pass</li>
 * </ul>
 *
 * <p>跳板与代理两个目标地址（{@code host.docker.internal}、{@code 172.17.0.1}）在宿主机不可达/不可解析，
 * 因此能成功执行真实 SQL 即证明确实经过了跳板或代理，而不是退化成直连。</p>
 *
 * <p>每个「方言 × 传输」组合都会：连接 → 探针查询 → CREATE TABLE → INSERT → SELECT 回读 → DROP TABLE，
 * 并单独验证：认证代理错误密码必须快速失败、跳板不可达必须快速失败而非挂死。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class DbJumpProxyLiveMatrixTest {

    private static final String JUMP1_HOST = setting("qa.jump1.host", "127.0.0.1");
    private static final int JUMP1_PORT = Integer.parseInt(setting("qa.jump1.port", "2222"));
    private static final String JUMP2_HOST = setting("qa.jump2.host", "host.docker.internal");
    private static final int JUMP2_PORT = Integer.parseInt(setting("qa.jump2.port", "2223"));
    private static final String JUMP_USER = setting("qa.jump.user", "root");
    private static final String JUMP_PASSWORD = setting("qa.jump.password", "123456");
    private static final String PROXY_HOST = setting("qa.proxy.host", "127.0.0.1");
    private static final String PROXY_USER = setting("qa.proxy.user", "proxyuser");
    private static final String PROXY_PASSWORD = setting("qa.proxy.password", "proxy-pass");
    private static final String PROXY_TARGET_HOST = setting("qa.proxy.targetHost", "172.17.0.1");

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    /**
     * 传输方式
     */
    private enum Transport {
        DIRECT("direct", "D", false, false, 0),
        JUMP1("jump-single", "J1", false, true, 0),
        JUMP2("jump-double", "J2", false, true, 0),
        PROXY_HTTP_OPEN("proxy-http-open", "H0", true, false, 31280),
        PROXY_HTTP_AUTH("proxy-http-auth", "H1", true, false, 31281),
        PROXY_SOCKS_OPEN("proxy-socks-open", "S0", true, false, 31282),
        PROXY_SOCKS_AUTH("proxy-socks-auth", "S1", true, false, 31283);

        final String id;
        final String code;
        final boolean proxy;
        final boolean jump;
        final int proxyPort;

        Transport(String id, String code, boolean proxy, boolean jump, int proxyPort) {
            this.id = id;
            this.code = code;
            this.proxy = proxy;
            this.jump = jump;
            this.proxyPort = proxyPort;
        }

        boolean auth() {
            return this.id.endsWith("-auth");
        }

        boolean socks() {
            return this.id.startsWith("proxy-socks");
        }
    }

    /**
     * 方言目标
     */
    private record Target(String id, String code, String prefix, String prototype) {

        String probeSql() {
            return switch (this.id) {
                case "h2", "mysql", "mariadb", "postgresql" -> "SELECT 1";
                case "sqlserver" -> "SELECT 1";
                case "oracle", "dameng" -> "SELECT 1 FROM DUAL";
                case "db2" -> "SELECT 1 FROM SYSIBM.SYSDUMMY1";
                default -> "SELECT 1";
            };
        }

        String varcharType() {
            return "oracle".equals(this.id) ? "VARCHAR2(32)" : "VARCHAR(32)";
        }

        String quote(String identifier) {
            return switch (this.id) {
                case "mysql", "mariadb" -> "`" + identifier.replace("`", "``") + "`";
                default -> "\"" + identifier.replace("\"", "\"\"") + "\"";
            };
        }
    }

    private static final List<Target> TARGETS = List.of(
            new Target("mysql", "MY", "MYSQL", ShellPrototype.MYSQL),
            new Target("mariadb", "MA", "MARIADB", ShellPrototype.MARIADB),
            new Target("postgresql", "PG", "POSTGRESQL", ShellPrototype.POSTGRESQL),
            new Target("kingbase", "KB", "KINGBASE", ShellPrototype.KINGBASE),
            new Target("sqlserver", "SS", "SQLSERVER", ShellPrototype.SQLSERVER),
            new Target("oracle", "OR", "ORACLE", ShellPrototype.ORACLE),
            new Target("db2", "DB", "DB2", ShellPrototype.DB2),
            new Target("dameng", "DM", "DAMENG", ShellPrototype.DAMENG),
            new Target("h2", "H2", "H2", ShellPrototype.H2)
    );

    @Test
    public void jumpAndProxyMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        List<String> failures = new ArrayList<>();
        boolean jumpAvailable = reachable(JUMP1_HOST, JUMP1_PORT);
        boolean jump2Available = jumpAvailable && reachable(JUMP1_HOST, JUMP2_PORT);
        try {
        for (Target target : TARGETS) {
            QaDefaults.Endpoint baseEp = endpoint(target.prefix);
            if (!reachable(baseEp.host(), baseEp.port())) {
                for (Transport transport : Transport.values()) {
                    ScenarioAssert.skip(target.id, matrix, transport.id, "infra",
                            "endpoint is not reachable: " + baseEp.host() + ":" + baseEp.port());
                }
                ScenarioAssert.skip(target.id, matrix, "jump-unreachable", "infra",
                        "endpoint is not reachable: " + baseEp.host() + ":" + baseEp.port());
                continue;
            }
            final QaDefaults.Endpoint ep = prepareDatabase(target, baseEp);
            for (Transport transport : Transport.values()) {
                if ("h2".equals(target.id) && transport != Transport.DIRECT) {
                    ScenarioAssert.skip(target.id, matrix, transport.id, "capability",
                            "ShellH2Client 未接入跳板机/代理能力");
                    continue;
                }
                if (transport == Transport.DIRECT) {
                    cell(matrix, failures, target.id, transport.id, "query+ddl-roundtrip",
                            () -> verifyTransport(target, ep, transport, false));
                } else if (transport.proxy) {
                    if (!reachable(PROXY_HOST, transport.proxyPort)) {
                        ScenarioAssert.skip(target.id, matrix, transport.id, "infra",
                                "proxy container is not reachable: " + PROXY_HOST + ":" + transport.proxyPort);
                        continue;
                    }
                    cell(matrix, failures, target.id, transport.id, "query+ddl-roundtrip",
                            () -> verifyTransport(target, ep, transport, false));
                    if (transport.auth()) {
                        cell(matrix, failures, target.id, transport.id, "reject-wrong-password",
                                () -> assertRejectedFast(target, ep, transport, true));
                    }
                } else if (transport == Transport.JUMP1) {
                    if (!jumpAvailable) {
                        ScenarioAssert.skip(target.id, matrix, transport.id, "infra",
                                "jump container is not reachable: " + JUMP1_HOST + ":" + JUMP1_PORT);
                        continue;
                    }
                    cell(matrix, failures, target.id, transport.id, "query+ddl-roundtrip",
                            () -> verifyTransport(target, ep, transport, false));
                } else if (transport == Transport.JUMP2) {
                    if (!jump2Available) {
                        ScenarioAssert.skip(target.id, matrix, transport.id, "infra",
                                "second jump container is not reachable: " + JUMP1_HOST + ":" + JUMP2_PORT);
                        continue;
                    }
                    cell(matrix, failures, target.id, transport.id, "query+ddl-roundtrip",
                            () -> verifyTransport(target, ep, transport, false));
                }
            }
            if (!"h2".equals(target.id) && jumpAvailable) {
                cell(matrix, failures, target.id, "jump-unreachable", "fails-fast",
                        () -> assertRejectedFast(target, ep, Transport.JUMP1, false));
            } else if (!"h2".equals(target.id)) {
                ScenarioAssert.skip(target.id, matrix, "jump-unreachable", "infra",
                        "jump container is not reachable: " + JUMP1_HOST + ":" + JUMP1_PORT);
            } else {
                ScenarioAssert.skip(target.id, matrix, "jump-unreachable", "capability",
                        "ShellH2Client 未接入跳板机能力");
            }
        }
        } finally {
            dropTestDatabase();
        }
        System.out.println(matrix.render("DB jump/proxy live matrix"));
        assertFalse("跳板/代理矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 压力：多线程反复建连/DDL/查询/销毁，并用不同传输方式交叉施压。
     */
    @Test
    public void stressConcurrentTransports() throws Throwable {
        int iterations = Integer.parseInt(setting("qa.network.stress.iterations", "2"));
        int threads = Integer.parseInt(setting("qa.network.stress.threads", "4"));
        List<Transport> transports = List.of(
                Transport.DIRECT, Transport.JUMP2, Transport.PROXY_HTTP_AUTH, Transport.PROXY_SOCKS_AUTH);
        List<Target> targets = TARGETS.stream().filter(t -> !"h2".equals(t.id)).toList();
        List<String> errors = Collections.synchronizedList(new ArrayList<>());
        AtomicInteger completed = new AtomicInteger();
        long startedAt = System.currentTimeMillis();
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, threads));
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (Target target : targets) {
                QaDefaults.Endpoint baseEp = endpoint(target.prefix);
                if (!reachable(baseEp.host(), baseEp.port())) {
                    continue;
                }
                final QaDefaults.Endpoint ep = prepareDatabase(target, baseEp);
                for (Transport transport : transports) {
                    if (transport == Transport.JUMP2 && !(reachable(JUMP1_HOST, JUMP1_PORT) && reachable(JUMP1_HOST, JUMP2_PORT))) {
                        continue;
                    }
                    if (transport.proxy && !reachable(PROXY_HOST, transport.proxyPort)) {
                        continue;
                    }
                    for (int i = 0; i < iterations; i++) {
                        final int round = i;
                        futures.add(pool.submit(() -> {
                            try {
                                verifyTransport(target, ep, transport, true);
                                completed.incrementAndGet();
                            } catch (Throwable ex) {
                                errors.add(target.id + "/" + transport.id + "#" + round + " -> " + rootMessage(ex));
                            }
                        }));
                    }
                }
            }
            pool.shutdown();
            boolean finished = pool.awaitTermination(10, TimeUnit.MINUTES);
            long cost = System.currentTimeMillis() - startedAt;
            System.out.printf("STRESS jump/proxy: combos=%d iterations=%d threads=%d completed=%d failed=%d cost=%dms%n",
                    targets.size() * transports.size(), iterations, threads, completed.get(), errors.size(), cost);
            assertTrue("并发压力测试未在超时内完成，已完成=" + completed.get(), finished);
            if (!errors.isEmpty()) {
                StringBuilder sb = new StringBuilder("并发压力测试失败 ").append(errors.size()).append(" 项:\n");
                for (String error : errors.subList(0, Math.min(errors.size(), 40))) {
                    sb.append("  ").append(error).append('\n');
                }
                throw new AssertionError(sb.toString());
            }
            assertTrue("压力测试没有执行任何组合", completed.get() > 0);
        } finally {
            pool.shutdownNow();
            dropTestDatabase();
        }
    }

    private static final String MYSQL_TEST_DATABASE = "easyshell_net_matrix";

    /**
     * MySQL/MariaDB 使用专用测试库（避免依赖可能不存在或不一致的契约库），并返回替换后的端点。
     */
    private static QaDefaults.Endpoint prepareDatabase(Target target, QaDefaults.Endpoint ep) throws Throwable {
        if (!"mysql".equals(target.id) && !"mariadb".equals(target.id)) {
            return ep;
        }
        runAdminSql(target, ep, "mysql", "CREATE DATABASE IF NOT EXISTS `" + MYSQL_TEST_DATABASE + "`");
        return new QaDefaults.Endpoint(ep.host(), ep.port(), ep.user(), ep.password(), MYSQL_TEST_DATABASE);
    }

    private static void dropTestDatabase() {
        for (Target target : TARGETS) {
            if (!"mysql".equals(target.id) && !"mariadb".equals(target.id)) {
                continue;
            }
            QaDefaults.Endpoint ep = endpoint(target.prefix);
            if (!reachable(ep.host(), ep.port())) {
                continue;
            }
            try {
                runAdminSql(target, ep, "mysql", "DROP DATABASE IF EXISTS `" + MYSQL_TEST_DATABASE + "`");
            } catch (Throwable ignored) {
            }
        }
    }

    private static void runAdminSql(Target target, QaDefaults.Endpoint ep,
                                    String database, String sql) throws Throwable {
        ShellConnect connect = baseConnect(target, ep);
        connect.setHost(ep.host() + ":" + ep.port());
        connect.setDatabase(database);
        ShellBaseClient admin = createClient(target, connect);
        try {
            admin.start(10000);
            ((DBClient) admin).executeSqlSimple(null, null, sql);
        } finally {
            closeQuietly(admin);
        }
    }

    /**
     * 连接并验证探针查询 + 建表/写入/回读/删表。
     */
    private static void verifyTransport(Target target, QaDefaults.Endpoint ep,
                                        Transport transport, boolean stress) throws Throwable {
        long startMs = System.currentTimeMillis();
        ShellConnect connect = buildConnect(target, ep, transport, false);
        ShellBaseClient client = createClient(target, connect);
        String table = tableName(target, transport);
        String q = target.quote(table);
        String dbArg = "mysql".equals(target.id) || "mariadb".equals(target.id) ? ep.database() : null;
        try {
            client.start(stress ? 20000 : 15000);
            assertTrue("连接未建立: " + transport.id, client.isConnected());
            DBClient db = (DBClient) client;
            // 探针查询
            DBQueryResults<?> probe = db.executeSql(dbArg, null, target.probeSql());
            assertTrue(target.id + "/" + transport.id + " 探针查询失败: "
                    + (probe == null ? "null" : probe.getErrMsg()), probe != null && probe.isSuccess());
            // DDL/写入/回读/删表全链路
            try {
                db.executeSqlSimple(dbArg, null,
                        "CREATE TABLE " + q + " (qa_id INT NOT NULL PRIMARY KEY, qa_val " + target.varcharType() + ")");
                db.executeSqlSimple(dbArg, null,
                        "INSERT INTO " + q + " (qa_id, qa_val) VALUES (1, 'ok')");
                DBQueryResults<?> result = db.executeSql(dbArg, null,
                        "SELECT qa_val FROM " + q + " WHERE qa_id = 1");
                assertTrue("回读查询失败: " + (result == null ? "null" : result.getErrMsg()),
                        result != null && result.isSuccess());
                assertTrue("回读结果不含写入值 'ok'", containsValue(result, "ok"));
            } finally {
                try {
                    db.executeSqlSimple(dbArg, null, "DROP TABLE " + q);
                } catch (Throwable ignored) {
                }
            }
            long cost = System.currentTimeMillis() - startMs;
            if (!stress) {
                System.out.printf("OK %s/%s (%dms)%n", target.id, transport.id, cost);
            }
        } finally {
            closeQuietly(client);
        }
    }

    /**
     * 断言连接失败且不挂死（错误代理密码 / 不可达跳板）。
     */
    private static void assertRejectedFast(Target target, QaDefaults.Endpoint ep,
                                          Transport transport, boolean wrongPassword) throws Throwable {
        long startedAt = System.currentTimeMillis();
        ShellConnect connect;
        if (transport == Transport.JUMP1 && !wrongPassword) {
            // 跳板不可达：指向本机关闭端口，期望快速失败
            connect = baseConnect(target, ep);
            connect.setHost("host.docker.internal:" + ep.port());
            connect.setJumpConfigs(List.of(jumpConfig(JUMP1_HOST, 1, 2000)));
        } else {
            connect = buildConnect(target, ep, transport, true);
        }
        ShellBaseClient client = createClient(target, connect);
        Throwable failure = null;
        try {
            client.start(8000);
            // 连接可能异步成功（例如本地隧道随后断开），补一次查询确认是否真的可用
            DBQueryResults<?> probe = ((DBClient) client).executeSql(null, null, target.probeSql());
            if (probe == null || !probe.isSuccess()) {
                failure = new AssertionError("查询失败: " + (probe == null ? "null" : probe.getErrMsg()));
            }
        } catch (Throwable ex) {
            failure = ex;
        } finally {
            closeQuietly(client);
        }
        long cost = System.currentTimeMillis() - startedAt;
        String label = transport == Transport.JUMP1 ? "跳板不可达" : "错误代理凭据";
        assertTrue(label + " 竟然连接成功（说明跳板/代理未真正参与）: " + target.id + "/" + transport.id,
                failure != null);
        assertTrue(label + " 失败耗时过长（疑似挂死）: " + cost + "ms", cost < 25000);
    }

    private static ShellConnect buildConnect(Target target, QaDefaults.Endpoint ep,
                                             Transport transport, boolean wrongPassword) {
        ShellConnect connect = baseConnect(target, ep);
        switch (transport) {
            case DIRECT -> connect.setHost(ep.host() + ":" + ep.port());
            case JUMP1, JUMP2 -> {
                connect.setHost("host.docker.internal:" + ep.port());
                List<ShellJumpConfig> jumps = new ArrayList<>();
                jumps.add(jumpConfig(JUMP1_HOST, JUMP1_PORT, 15000));
                if (transport == Transport.JUMP2) {
                    jumps.add(jumpConfig(JUMP2_HOST, JUMP2_PORT, 15000));
                }
                connect.setJumpConfigs(jumps);
            }
            default -> {
                if (!transport.proxy) {
                    throw new IllegalArgumentException("Unknown transport: " + transport.id);
                }
                connect.setHost(PROXY_TARGET_HOST + ":" + ep.port());
                ShellProxyConfig proxyConfig = new ShellProxyConfig();
                proxyConfig.setProtocol(transport.socks() ? "socks" : "http");
                proxyConfig.setHost(PROXY_HOST);
                proxyConfig.setPort(transport.proxyPort);
                if (transport.auth()) {
                    proxyConfig.setAuthType("password");
                    proxyConfig.setUser(PROXY_USER);
                    proxyConfig.setPassword(wrongPassword ? PROXY_PASSWORD + "_wrong" : PROXY_PASSWORD);
                }
                connect.setEnableProxy(true);
                connect.setProxyConfig(proxyConfig);
            }
        }
        return connect;
    }

    private static ShellConnect baseConnect(Target target, QaDefaults.Endpoint ep) {
        ShellConnect connect = new ShellConnect();
        connect.setType(target.prototype);
        connect.setConnectTimeOut(5);
        connect.setSSLMode(false);
        connect.setUser(ep.user());
        connect.setPassword(ep.password());
        if ("h2".equals(target.id)) {
            connect.setOsType(ShellPrototype.H2);
            connect.setEnvironment("urlMode=tcp\n");
            connect.setDatabase(ep.database());
        } else if (!"dameng".equals(target.id)) {
            connect.setDatabase(ep.database());
        }
        return connect;
    }

    private static ShellJumpConfig jumpConfig(String host, int port, int timeout) {
        ShellJumpConfig jump = new ShellJumpConfig();
        jump.setHost(host);
        jump.setPort(port);
        jump.setUser(JUMP_USER);
        jump.setPassword(JUMP_PASSWORD);
        jump.setAuthMethod("password");
        jump.setTimeout(timeout);
        return jump;
    }

    private static ShellBaseClient createClient(Target target, ShellConnect connect) {
        return switch (target.id) {
            case "mysql" -> new ShellMysqlClient(connect);
            case "mariadb" -> new ShellMariadbClient(connect);
            case "postgresql" -> new ShellPostgresqlClient(connect);
            case "kingbase" -> new cn.oyzh.easyshell.kingbase.ShellKingbaseClient(connect);
            case "sqlserver" -> new ShellSqlServerClient(connect);
            case "oracle" -> new ShellOracleClient(connect);
            case "db2" -> new ShellDb2Client(connect);
            case "dameng" -> new ShellDamengClient(connect);
            case "h2" -> new ShellH2Client(connect);
            default -> throw new IllegalArgumentException("Unknown dialect: " + target.id);
        };
    }

    private static String tableName(Target target, Transport transport) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
        // Oracle 11g 标识符上限 30 字节，这里总长 13：QA_MY_J1_AB12
        return "QA_" + target.code + "_" + transport.code + "_" + suffix;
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

    private static void cell(CoverageMatrix matrix, List<String> failures, String driverId,
                             String scenario, String step, ScenarioAssert.ThrowingRunnable body) {
        try {
            ScenarioAssert.checkThrows(driverId, matrix, scenario, step, body);
        } catch (AssertionError ex) {
            failures.add(driverId + "/" + scenario + " -> " + rootMessage(ex));
        } catch (Throwable ex) {
            failures.add(driverId + "/" + scenario + " -> " + rootMessage(ex));
        }
    }

    private static String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        String message = String.valueOf(throwable);
        int depth = 0;
        while (current != null && depth++ < 12) {
            message = current.getClass().getSimpleName() + ": " + current.getMessage();
            if (current.getCause() == current) {
                break;
            }
            current = current.getCause();
        }
        return message;
    }

    private static QaDefaults.Endpoint endpoint(String prefix) {
        QaDefaults.Endpoint def;
        if ("H2".equalsIgnoreCase(prefix)) {
            // QaDefaults 未内置 H2 容器端点，这里给出一致默认值（docker easyshell-h2，127.0.0.1:19092）
            def = new QaDefaults.Endpoint("127.0.0.1", 19092, "sa", "easyshell@2026", "easyshell");
        } else {
            def = QaDefaults.endpoint(prefix);
        }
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

    private static void closeQuietly(ShellBaseClient client) {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }
}
