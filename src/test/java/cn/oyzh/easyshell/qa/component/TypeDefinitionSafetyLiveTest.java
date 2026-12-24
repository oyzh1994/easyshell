package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.type.DBTypeBase;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 类型定义安全真库 lane（PG / SQLServer / DB2 / Oracle / 达梦）。
 *
 * <p>重点验证错误定义被拒绝后旧类型不能被删掉：创建成功、改短/长定义生效、
 * 错误定义必须失败且旧约束仍在、失败后仍可继续正常修改。类型值通过真实 SQL CAST
 * 或对象构造验证，不仅回读目录文本。密码只从环境变量注入。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TypeDefinitionSafetyLiveTest {

    private static final String SHORT_VALUE = "abcdefghij";
    private static final String LONG_VALUE = "abcdefghijklmnopqrstuvwxyz0123456789";

    @BeforeClass
    public static void setUp() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    @Test
    public void postgresqlTypeScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_component_type_live";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(new Lane("pg-live", DBDialect.POSTGRESQL, ep.database, schema,
                    TypeDefinitionSafetyLiveTest::dq), client);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void kingbaseTypeScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_component_type_live";
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(new Lane("kingbase-live", DBDialect.KINGBASE, ep.database, schema,
                    TypeDefinitionSafetyLiveTest::dq), client);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void sqlServerTypeScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_component_type_live";
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema,
                    "CREATE SCHEMA " + schema);
            run(new Lane("sqlserver-live", DBDialect.SQLSERVER, ep.database, schema,
                    TypeDefinitionSafetyLiveTest::bq), client);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema);
        }
    }

    @Test
    public void db2TypeScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "EASYSHELL_COMP_TYPE_LIVE";
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            recreateSchema(client, ep.database, "DROP SCHEMA " + schema + " RESTRICT",
                    "CREATE SCHEMA " + schema);
            run(new Lane("db2-live", DBDialect.DB2, ep.database, schema,
                    TypeDefinitionSafetyLiveTest::dq), client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void oracleTypeScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            run(new Lane("oracle-live", DBDialect.ORACLE, ep.database,
                    ep.user.toUpperCase(Locale.ROOT), TypeDefinitionSafetyLiveTest::dq), client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengTypeScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            run(new Lane("dameng-live", DBDialect.DAMENG, ep.database,
                    ep.user.toUpperCase(Locale.ROOT), TypeDefinitionSafetyLiveTest::dq), client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void unsupportedDialectsAreExplicitSkips() {
        CoverageMatrix matrix = new CoverageMatrix();
        List.of(
                new String[]{"h2-local", "H2 无持久化自定义类型设计入口"},
                new String[]{"sqlite-local", "SQLite 无自定义类型对象"},
                new String[]{"mysql-live", "MySQL 无自定义类型设计入口"},
                new String[]{"mariadb-live", "MariaDB 无自定义类型设计入口"}
        ).forEach(item -> ScenarioAssert.skip(
                new SimpleLiveDbDriver(item[0], DBDialect.H2, null, null, null, "\""),
                matrix, "type-definition-safety", "create-alter-invalid-retry", item[1]));
        System.out.println(matrix.render());
        assertFalse("类型矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static <T extends ShellBaseClient & DBClient> void run(Lane lane, T client) {
        int suffixLen = lane.dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String name = "QA_COMP_TYPE_" + suffix;
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, client,
                lane.database, lane.schema, "\"");
        try {
            ScenarioAssert.check(driver, matrix, "type-create-and-use", "新建类型并通过真实 SQL 使用", () -> {
                client.executeSql(lane.database, lane.schema, createSql(lane, name, 20));
                assertNotNull("新建类型未回读", findType(client, lane, name));
                ScenarioAssert.equals(SHORT_VALUE, readValue(driver, client, lane, name, SHORT_VALUE),
                        "短值无法使用新类型");
                assertDefinitionSize(client, lane, name, 20);
                if ("dameng-live".equals(lane.id)) {
                    ScenarioAssert.skip(driver, matrix, "type-length-constraint", "create",
                            "达梦对象类型属性不校验 VARCHAR 长度，长度约束无法通过值行为观测");
                } else {
                    ScenarioAssert.isTrue(!Objects.equals(LONG_VALUE,
                                    readValue(driver, client, lane, name, LONG_VALUE)),
                            "旧类型长度限制未生效");
                }
            });

            ScenarioAssert.check(driver, matrix, "type-invalid-definition-keeps-old", "错误定义被拒绝且旧类型仍生效", () -> {
                DBType before = findType(client, lane, name);
                assertNotNull("改类型前不存在", before);
                boolean rejected = false;
                try {
                    client.rebuildType(before, name, invalidSql(lane, name));
                } catch (Throwable expected) {
                    rejected = true;
                }
                assertNotNull("错误定义后旧类型丢失", findType(client, lane, name));
                assertDefinitionSize(client, lane, name, 20);
                ScenarioAssert.equals(SHORT_VALUE, readValue(driver, client, lane, name, SHORT_VALUE),
                        "错误定义后旧类型不可用");
                if (!"dameng-live".equals(lane.id)) {
                    ScenarioAssert.isTrue(!Objects.equals(LONG_VALUE,
                                    readValue(driver, client, lane, name, LONG_VALUE)),
                            "错误定义后旧类型长度限制丢失");
                }
                assertTrue("错误类型定义不应保存成功", rejected);
            });

            ScenarioAssert.check(driver, matrix, "type-retry-valid-definition", "错误定义后仍可正常修改类型", () -> {
                DBType before = findType(client, lane, name);
                assertNotNull("重试修改前类型不存在", before);
                client.rebuildType(before, name, createSql(lane, name, 60));
                assertNotNull("重试修改后类型丢失", findType(client, lane, name));
                assertDefinitionSize(client, lane, name, 60);
                ScenarioAssert.equals(LONG_VALUE, readValue(driver, client, lane, name, LONG_VALUE),
                        "重试修改后长值无法使用");
            });
        } finally {
            try {
                client.dropTypeIfExists(newType(lane, name));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
            System.out.println(matrix.render());
            assertFalse("类型真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static DBType newType(Lane lane, String name) {
        DBType type = new DBTypeBase(lane.dialect);
        type.setDbName(lane.database);
        type.setSchema(lane.schema);
        type.setName(name);
        type.setObjectType(objectType(lane));
        type.setCascade(true);
        return type;
    }

    private static void assertDefinitionSize(DBClient client, Lane lane, String name, int size) {
        DBType type = findType(client, lane, name);
        assertNotNull("类型不存在，无法校验定义: " + name, type);
        String definition = client.showCreateType(type);
        assertNotNull("类型定义未回读: " + name, definition);
        String token = switch (lane.id) {
            case "pg-live" -> "varying(" + size + ")";
            case "kingbase-live" -> "varchar(" + size + ")";
            case "oracle-live" -> "VARCHAR2(" + size + ")";
            default -> "VARCHAR(" + size + ")";
        };
        assertTrue("类型定义未包含新长度 " + token + ": " + definition,
                definition.toLowerCase(Locale.ROOT).contains(token.toLowerCase(Locale.ROOT)));
    }

    private static DBType findType(DBClient client, Lane lane, String name) {
        return client.selectTypes(new DBTypeSelectParam(lane.database, lane.schema, name)).stream()
                .filter(type -> name.equalsIgnoreCase(type.getName()))
                .findFirst()
                .map(type -> {
                    type.setDbName(lane.database);
                    type.setSchema(lane.schema);
                    type.setObjectType(objectType(lane));
                    type.setCascade(true);
                    return type;
                })
                .orElse(null);
    }

    private static String objectType(Lane lane) {
        return switch (lane.id) {
            case "pg-live", "kingbase-live" -> "DOMAIN";
            case "sqlserver-live" -> "TYPE";
            default -> "OBJECT";
        };
    }

    private static String createSql(Lane lane, String name, int size) {
        String type = lane.q.apply(lane.schema) + "." + lane.q.apply(name);
        return switch (lane.id) {
            case "pg-live", "kingbase-live" -> "CREATE DOMAIN " + type + " AS VARCHAR(" + size + ")";
            case "sqlserver-live" -> "CREATE TYPE " + type + " FROM VARCHAR(" + size + ") NOT NULL";
            case "db2-live" -> "CREATE TYPE " + type + " AS VARCHAR(" + size + ")";
            case "oracle-live" -> "CREATE TYPE " + type + " AS OBJECT (\"C\" VARCHAR2(" + size + "))";
            case "dameng-live" -> "CREATE TYPE " + type + " AS OBJECT (\"C\" VARCHAR(" + size + "))";
            default -> throw new IllegalArgumentException("Unsupported type lane: " + lane.id);
        };
    }

    private static String invalidSql(Lane lane, String name) {
        String type = lane.q.apply(lane.schema) + "." + lane.q.apply(name);
        return switch (lane.id) {
            case "pg-live", "kingbase-live" -> "CREATE DOMAIN " + type + " AS VARCHAR(BAD)";
            case "sqlserver-live" -> "CREATE TYPE " + type + " FROM VARCHAR(BAD) NOT NULL";
            case "db2-live" -> "CREATE TYPE " + type + " AS VARCHAR(BAD)";
            case "oracle-live" -> "CREATE TYPE \"NO_SUCH_SCHEMA_FOR_QA\"." + lane.q.apply(name)
                    + " AS OBJECT (\"C\" VARCHAR2(20))";
            case "dameng-live" -> "CREATE TYPE \"NO_SUCH_SCHEMA_FOR_QA\"." + lane.q.apply(name)
                    + " AS OBJECT (\"C\" VARCHAR(20))";
            default -> throw new IllegalArgumentException("Unsupported type lane: " + lane.id);
        };
    }

    private static String valueSql(Lane lane, String name, String value) {
        String type = lane.q.apply(lane.schema) + "." + lane.q.apply(name);
        String literal = "'" + value + "'";
        return switch (lane.id) {
            case "pg-live", "kingbase-live" -> "SELECT CAST(" + literal + " AS " + type + ") AS \"V\"";
            case "sqlserver-live" -> "SELECT CAST(" + literal + " AS " + type + ") AS [V]";
            case "db2-live" -> "SELECT CAST(" + literal + " AS " + type + ") AS \"V\" FROM SYSIBM.SYSDUMMY1";
            case "oracle-live" -> "SELECT (" + type + "(" + literal + ")).C AS \"V\" FROM DUAL";
            case "dameng-live" -> "SELECT " + type + "(" + literal + ").C AS \"V\" FROM DUAL";
            default -> throw new IllegalArgumentException("Unsupported type lane: " + lane.id);
        };
    }

    private static Object readValue(DbDriver driver, DBClient client, Lane lane, String name, String value) {
        if ("sqlserver-live".equals(lane.id) || "dameng-live".equals(lane.id)) {
            return readProbeValue(driver, client, lane, name, value);
        }
        try {
            return scalar(driver, valueSql(lane, name, value));
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * SQLServer 不接受别名类型作为 CAST 目标，达梦对象构造不校验属性长度；
     * 用真实表列写入并回读，才能同时验证类型可用性和长度约束。
     */
    private static Object readProbeValue(DbDriver driver, DBClient client, Lane lane, String name, String value) {
        String probe = name + "_PROBE";
        String table = lane.q.apply(lane.schema) + "." + lane.q.apply(probe);
        String type = lane.q.apply(lane.schema) + "." + lane.q.apply(name);
        dropProbeTable(client, lane, table);
        try {
            client.executeSql(lane.database, lane.schema, "CREATE TABLE " + table + " (C " + type + ")");
            String valueExpr = "dameng-live".equals(lane.id)
                    ? type + "('" + value + "')" : "'" + value + "'";
            DBQueryResults<?> insert = driver.executeResult(
                    "INSERT INTO " + table + " (C) VALUES (" + valueExpr + ")");
            if (sqlRejected(insert)) {
                return null;
            }
            String columnExpr = "dameng-live".equals(lane.id) ? "C.C" : "C";
            return scalar(driver, "SELECT " + columnExpr + " AS \"V\" FROM " + table);
        } catch (Throwable ignored) {
            return null;
        } finally {
            dropProbeTable(client, lane, table);
        }
    }

    private static void dropProbeTable(DBClient client, Lane lane, String table) {
        try {
            client.executeSql(lane.database, lane.schema, "DROP TABLE " + table);
        } catch (Exception ignored) {
            // 探针表可能尚未创建
        }
    }

    private static boolean sqlRejected(DBQueryResults<?> results) {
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
            if (!result.isSuccess() || result.getMsg() != null && !result.getMsg().trim().isEmpty()) {
                return true;
            }
        }
        return false;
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

    private static void recreateSchema(DBClient client, String database, String dropSql, String createSql) {
        try {
            client.executeSql(database, null, dropSql);
        } catch (Exception ignored) {
            // 首次执行时 schema 不存在
        }
        client.executeSql(database, null, createSql);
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

    private static String dq(String value) {
        return "\"" + value + "\"";
    }

    private static String bq(String value) {
        return "[" + value + "]";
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

    private static final class Lane {
        private final String id;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final Function<String, String> q;

        private Lane(String id, DBDialect dialect, String database, String schema, Function<String, String> q) {
            this.id = id;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.q = q;
        }
    }
}
