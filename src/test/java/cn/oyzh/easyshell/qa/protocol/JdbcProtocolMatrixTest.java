package cn.oyzh.easyshell.qa.protocol;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;
import java.util.Locale;
import java.util.Properties;
import java.util.UUID;
import java.util.function.Supplier;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * JDBC 协议层交叉矩阵。
 *
 * <p>从数据库协议整体出发，验证各方言的真实驱动在事务边界、保存点、
 * 批量执行、元数据目录与保留字引用上的行为。这里允许直接使用 JDBC：
 * 目的是证明数据库/驱动层语义，而不是产品业务 API（业务 API 已有独立矩阵）。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings("unchecked")
public class JdbcProtocolMatrixTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void localProtocolMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        Path dir = Files.createTempDirectory("easyshell-proto-");
        Conn h2 = new Conn("h2", "jdbc:h2:file:" + dir.resolve("qa.db"),
                new Properties(), "\"");
        Properties sqliteProps = new Properties();
        Conn sqlite = new Conn("sqlite", "jdbc:sqlite:" + dir.resolve("qa.sqlite.db"), sqliteProps, "\"");
        for (Conn c : List.of(h2, sqlite)) {
            run(c, matrix);
        }
        print(matrix);
    }

    @Test
    public void irisProtocol() throws Throwable {
        ensureIrisDriverRegistered();
        live("IRIS", "iris", "jdbc:IRIS://%s:%d/%s", "SQLUser", "\"", "USER");
    }

    @Test
    public void postgresqlProtocol() throws Throwable {
        live("PG", "pg", "jdbc:postgresql://%s:%d/%s", "public", "\"");
    }

    @Test
    public void kingbaseProtocol() throws Throwable {
        live("KINGBASE", "kingbase", "jdbc:kingbase8://%s:%d/%s", "public", "\"");
    }

    @Test
    public void cockroachdbProtocol() throws Throwable {
        live("COCKROACHDB", "cockroachdb", "jdbc:postgresql://%s:%d/%s?sslmode=disable", "public", "\"");
    }

    @Test
    public void mysqlProtocol() throws Throwable {
        live("MYSQL", "mysql", "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true",
                null, "`", "easyshell_mysql_contract_it");
    }

    @Test
    public void mariadbProtocol() throws Throwable {
        live("MARIADB", "mariadb", "jdbc:mariadb://%s:%d/%s",
                null, "`", "easyshell_mariadb_contract_it");
    }

    @Test
    public void tidbProtocol() throws Throwable {
        live("TIDB", "tidb", "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true",
                null, "`", "easyshell_tidb_protocol_it");
    }

    @Test
    public void greatsqlProtocol() throws Throwable {
        live("GREATSQL", "greatsql", "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true",
                null, "`", "easyshell_greatsql_protocol_it");
    }

    @Test
    public void doltProtocol() throws Throwable {
        live("DOLT", "dolt", "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true",
                null, "`", "easyshell_dolt_protocol_it");
    }

    @Test
    public void sqlServerProtocol() throws Throwable {
        live("SQLSERVER", "sqlserver", "jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=false", "dbo", "\"");
    }

    @Test
    public void oracleProtocol() throws Throwable {
        String user = env("ORACLE_USER", "system");
        live("ORACLE", "oracle", "jdbc:oracle:thin:@//%s:%d/%s", user.toUpperCase(Locale.ROOT), "\"");
    }

    @Test
    public void db2Protocol() throws Throwable {
        live("DB2", "db2", "jdbc:db2://%s:%d/%s", "DB2INST1", "\"");
    }

    @Test
    public void damengProtocol() throws Throwable {
        live("DAMENG", "dameng", "jdbc:dm://%s:%d/%s",
                System.getProperty("dameng.schema", env("DAMENG_SCHEMA", "SYSDBA")), "\"");
    }

    @Test
    public void derbyProtocol() throws Throwable {
        // Derby 驱动 jar 由隔离驱动器加载，裸 DriverManager 路径需要把驱动 jar 放进线程上下文类加载器，
        // 供门面驱动 ShellDerbyDriver 反射加载 NetworkClient 实现。
        Path driverDir = Path.of(System.getProperty("user.home"), ".easyshell_dev", "drivers",
                "derby-jdbc-remote-10.17.1.0");
        assertTrue("Derby driver dir missing: " + driverDir, Files.isDirectory(driverDir));
        List<URL> jars = new java.util.ArrayList<>();
        try (java.util.stream.Stream<Path> stream = Files.list(driverDir)) {
            for (Path path : stream.filter(p -> p.toString().endsWith(".jar")).toList()) {
                jars.add(path.toUri().toURL());
            }
        }
        ClassLoader oldLoader = Thread.currentThread().getContextClassLoader();
        Locale oldLocale = Locale.getDefault();
        // Derby 10.17 客户端异常回退会把 Locale.toString() 写入固定长度字段，JDK 27 的脚本扩展（zh_CN_#Hans）会触发 22001 截断异常
        Locale normalized = Locale.forLanguageTag(oldLocale.getLanguage()
                + (oldLocale.getCountry().isEmpty() ? "" : "-" + oldLocale.getCountry()));
        Locale.setDefault(normalized);
        try (URLClassLoader loader = new URLClassLoader(jars.toArray(new URL[0]), oldLoader)) {
            Thread.currentThread().setContextClassLoader(loader);
            live("DERBY", "derby", "jdbc:derby://%s:%d/%s", "APP", "\"");
        } finally {
            Thread.currentThread().setContextClassLoader(oldLoader);
            Locale.setDefault(oldLocale);
        }
    }

    private void live(String prefix, String id, String urlPattern, String schema, String quote) throws Throwable {
        live(prefix, id, urlPattern, schema, quote, "");
    }

    private void live(String prefix, String id, String urlPattern, String schema, String quote,
                      String defaultDatabase) throws Throwable {
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver(prefix);
        String host = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", QaDefaults.host(prefix)));
        int port = Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port", env(prefix + "_PORT", QaDefaults.port(prefix))));
        String user = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", QaDefaults.user(prefix)));
        String password = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix)));
        String database = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database",
                env(prefix + "_DATABASE", defaultDatabase.isBlank() ? QaDefaults.database(prefix) : defaultDatabase));
        Properties props = new Properties();
        props.setProperty("user", user);
        props.setProperty("password", password);
        if (("mysql".equals(id) || "mariadb".equals(id) || "tidb".equals(id) || "greatsql".equals(id) || "dolt".equals(id)) && !database.isBlank()) {
            String rootUrl = String.format(urlPattern, host, port, "");
            try (Connection connection = DriverManager.getConnection(rootUrl, props);
                 Statement st = connection.createStatement()) {
                st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database.replace("`", "``") + "`");
            }
        }
        String url = String.format(urlPattern, host, port, database);
        CoverageMatrix matrix = new CoverageMatrix();
        run(new Conn(id, url, props, quote, schema, user, database), matrix);
        print(matrix);
    }

    private void run(Conn c, CoverageMatrix matrix) {
        String sfx = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        String table = "QA_PROTO_" + sfx;
        String qt = qualify(c, table);
        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-connect-and-metadata", "真实驱动可连接且元数据回读基本能力", () -> {
            try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                DatabaseMetaData meta = connection.getMetaData();
                assertNotNull("驱动元信息不应为 null", meta);
                assertTrue("应能读取产品名", meta.getDatabaseProductName() != null
                        && !meta.getDatabaseProductName().isBlank());
                assertTrue("应能读取主版本", meta.getDatabaseMajorVersion() > 0);
            }
        });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-transaction-rollback-commit", "事务回滚不落库、提交才落库", () -> {
            try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                boolean old = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    createTable(connection, c, qt);
                    insert(connection, c, qt, 1);
                    connection.rollback();
                    assertEquals("回滚后不应有数据", 0L, count(connection, c, qt));

                    insert(connection, c, qt, 2);
                    connection.commit();
                    assertEquals("提交后应有 1 行", 1L, count(connection, c, qt));
                } finally {
                    connection.setAutoCommit(old);
                    dropTable(connection, c, qt);
                }
            }
        });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-savepoint-partial-rollback", "保存点局部回滚不影响前序写入", () -> {
            try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                if (!connection.getMetaData().supportsSavepoints()) {
                    ScenarioAssert.skip(c.id, matrix, "jdbc-savepoint-partial-rollback", "capability",
                            "驱动不支持保存点");
                    return;
                }
                boolean old = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    createTable(connection, c, qt);
                    insert(connection, c, qt, 1);
                    Savepoint sp = connection.setSavepoint("qa_sp");
                    insert(connection, c, qt, 2);
                    connection.rollback(sp);
                    connection.commit();
                    assertEquals("保存点后写入应被回滚，前序写入保留", 1L, count(connection, c, qt));
                } finally {
                    connection.setAutoCommit(old);
                    dropTable(connection, c, qt);
                }
            }
        });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-batch-insert", "批量插入真实落库且行数正确", () -> {
            try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                boolean old = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    createTable(connection, c, qt);
                    String sql = "INSERT INTO " + qt + " (" + c.q("V") + ") VALUES (?)";
                    try (PreparedStatement ps = connection.prepareStatement(sql)) {
                        for (int i = 1; i <= 25; i++) {
                            ps.setInt(1, i);
                            ps.addBatch();
                        }
                        int[] counts = ps.executeBatch();
                        assertTrue("批量执行应返回更新计数", counts != null && counts.length == 25);
                    }
                    connection.commit();
                    assertEquals("批量插入应落库 25 行", 25L, count(connection, c, qt));
                } finally {
                    connection.setAutoCommit(old);
                    dropTable(connection, c, qt);
                }
            }
        });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-catalog-reflects-ddl", "元数据目录反映新建表与字段", () -> {
            try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                createTable(connection, c, qt);
                boolean tableFound = metadataHasTable(connection, c.catalog, c.schema, table);
                if (!tableFound && c.catalog != null) {
                    // DB2 等方言的 catalog 语义与库名不同，回退到 null catalog 再查一次。
                    tableFound = metadataHasTable(connection, null, c.schema, table);
                }
                assertTrue("getTables 应回读新建表", tableFound);

                boolean columnFound = metadataHasColumn(connection, c.catalog, c.schema, table);
                if (!columnFound && c.catalog != null) {
                    columnFound = metadataHasColumn(connection, null, c.schema, table);
                }
                assertTrue("getColumns 应回读字段", columnFound);
                dropTable(connection, c, qt);
                commitIfNeeded(connection);
            }
        });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-reserved-identifier-quoting", "保留字标识符按方言引号可建表读写", () -> {
            String reserved = "ORDER";
            String qr = qualify(c, reserved);
            try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                // Oracle/DB2 不支持 DROP TABLE IF EXISTS，用方言安全的 DROP + 容错清理
                dropTable(connection, c, qr);
                try (Statement st = connection.createStatement()) {
                    st.executeUpdate("CREATE TABLE " + qr + " (" + c.q("SELECT") + " INT)");
                    st.executeUpdate("INSERT INTO " + qr + " (" + c.q("SELECT") + ") VALUES (7)");
                }
                commitIfNeeded(connection);
                try (Statement st = connection.createStatement();
                     ResultSet rs = st.executeQuery("SELECT " + c.q("SELECT") + " FROM " + qr)) {
                    assertTrue("保留字表应能回读数据", rs.next());
                    assertEquals("保留字列值应为 7", 7, rs.getInt(1));
                }
                try (Statement st = connection.createStatement()) {
                    st.executeUpdate("DROP TABLE " + qr);
                }
            }
        });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-isolation-two-connections",
                "两个物理连接验证隔离级别下的未提交可见性", () -> {
                    try (Connection writer = DriverManager.getConnection(c.url, c.props);
                         Connection reader = DriverManager.getConnection(c.url, c.props)) {
                        // 隔离能力检查必须先于 createTable：默认 READ_UNCOMMITTED 的方言（如 IRIS）若在建表后
                        // skip 直接 return，会绕过下方 try/finally 把测试表残留在 schema 中。
                        boolean dirtyRead = "sqlserver".equals(c.id);
                        if (dirtyRead) {
                            reader.setTransactionIsolation(Connection.TRANSACTION_READ_UNCOMMITTED);
                        }
                        if (!dirtyRead && (writer.getTransactionIsolation() == Connection.TRANSACTION_READ_UNCOMMITTED
                                || reader.getTransactionIsolation() == Connection.TRANSACTION_READ_UNCOMMITTED)) {
                            ScenarioAssert.skip(c.id, matrix, "jdbc-isolation-two-connections", "capability",
                                    "READ_UNCOMMITTED 允许脏读，无法验证不可见性");
                            return;
                        }
                        // Derby 使用锁并发控制：未提交的写入会阻塞其他连接的读取（锁等待），而非返回旧快照
                        if ("derby".equals(c.id)) {
                            ScenarioAssert.skip(c.id, matrix, "jdbc-isolation-two-connections", "capability",
                                    "Derby 锁并发控制下未提交写入阻塞其他连接读取，无法验证不可见性");
                            return;
                        }
                        createTable(writer, c, qt);
                        try {
                            writer.setAutoCommit(false);
                            insert(writer, c, qt, 10);
                            if (dirtyRead) {
                                assertEquals("SQLServer READ_UNCOMMITTED 应看到未提交数据",
                                        1L, count(reader, c, qt));
                            } else {
                                assertEquals("另一连接不应看到未提交数据", 0L, count(reader, c, qt));
                            }
                            writer.commit();
                            assertEquals("提交后另一连接应看到数据", 1L, count(reader, c, qt));
                        } finally {
                            writer.setAutoCommit(true);
                            dropTable(writer, c, qt);
                            commitIfNeeded(writer);
                        }
                    }
                });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-unicode-control-roundtrip",
                "中文、引号与换行控制字符经真实驱动往返一致", () -> {
                    String textType;
                    if ("oracle".equals(c.id)) {
                        textType = "VARCHAR2(200)";
                    } else if ("sqlserver".equals(c.id)) {
                        // SQLServer VARCHAR 使用库排序规则，非 Unicode 字符会被替换为 ?。
                        textType = "NVARCHAR(200)";
                    } else {
                        textType = "VARCHAR(200)";
                    }
                    String value = "中文'\"\\\n\t测试";
                    String textTable = qualify(c, "QA_PROTO_TXT_" + sfx);
                    try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                        if (connection.getAutoCommit()) {
                            connection.setAutoCommit(false);
                        }
                        try {
                            try (Statement st = connection.createStatement()) {
                                st.executeUpdate("CREATE TABLE " + textTable + " ("
                                        + c.q("V") + " INT, " + c.q("TXT") + " " + textType + ")");
                            }
                            connection.commit();
                            try (PreparedStatement ps = connection.prepareStatement(
                                    "INSERT INTO " + textTable + " (" + c.q("V") + "," + c.q("TXT") + ") VALUES (?,?)")) {
                                ps.setInt(1, 1);
                                ps.setString(2, value);
                                ps.executeUpdate();
                            }
                            connection.commit();
                            try (Statement st = connection.createStatement();
                                 ResultSet rs = st.executeQuery("SELECT " + c.q("TXT") + " FROM " + textTable)) {
                                assertTrue("Unicode 场景应回读一行", rs.next());
                                org.junit.Assert.assertEquals("字符串应逐字符一致", value, rs.getString(1));
                            }
                        } finally {
                            connection.setAutoCommit(true);
                            dropTable(connection, c, textTable);
                        }
                    }
                });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-large-result-fetch-size",
                "大结果集按 fetchSize 流式读取不丢行、不重复", () -> {
                    int expectedRows = 500;
                    long expectedSum = (long) expectedRows * (expectedRows + 1) / 2;
                    try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                        boolean old = connection.getAutoCommit();
                        connection.setAutoCommit(false);
                        try {
                            createTable(connection, c, qt);
                            try (PreparedStatement ps = connection.prepareStatement(
                                    "INSERT INTO " + qt + " (" + c.q("V") + ") VALUES (?)")) {
                                for (int i = 1; i <= expectedRows; i++) {
                                    ps.setInt(1, i);
                                    ps.addBatch();
                                    if (i % 100 == 0) {
                                        ps.executeBatch();
                                        ps.clearBatch();
                                    }
                                }
                                ps.executeBatch();
                            }
                            connection.commit();
                            int rows = 0;
                            long sum = 0L;
                            try (PreparedStatement ps = connection.prepareStatement(
                                    "SELECT " + c.q("V") + " FROM " + qt + " ORDER BY " + c.q("V"))) {
                                ps.setFetchSize(50);
                                try (ResultSet rs = ps.executeQuery()) {
                                    while (rs.next()) {
                                        rows++;
                                        sum += rs.getInt(1);
                                    }
                                }
                            }
                            assertEquals("大结果集行数应为 " + expectedRows, expectedRows, rows);
                            assertEquals("大结果集求和应正确", expectedSum, sum);
                        } finally {
                            connection.setAutoCommit(old);
                            dropTable(connection, c, qt);
                        }
                    }
                });
    }

    private static boolean metadataHasTable(Connection connection, String catalog, String schema, String table)
            throws SQLException {
        try (ResultSet rs = connection.getMetaData().getTables(catalog, schema, table, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private static boolean metadataHasColumn(Connection connection, String catalog, String schema, String table)
            throws SQLException {
        try (ResultSet rs = connection.getMetaData().getColumns(catalog, schema, table, null)) {
            return rs.next();
        }
    }

    private static void commitIfNeeded(Connection connection) throws SQLException {
        if (!connection.getAutoCommit()) {
            connection.commit();
        }
    }

    private static void createTable(Connection connection, Conn c, String table) throws SQLException {
        if (connection.getAutoCommit()) {
            connection.setAutoCommit(false);
        }
        String sql = "CREATE TABLE " + table + " (" + c.q("V") + " INT)";
        try (Statement st = connection.createStatement()) {
            st.executeUpdate(sql);
        }
        // SQLite 的 DDL 参与事务；先提交建表，后续只验证 DML 事务边界。
        connection.commit();
    }

    private static void insert(Connection connection, Conn c, String table, int value) throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("INSERT INTO " + table + " (" + c.q("V") + ") VALUES (" + value + ")");
        }
    }

    private static long count(Connection connection, Conn c, String table) throws SQLException {
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) AS " + c.q("V") + " FROM " + table)) {
            assertTrue("COUNT 查询应有结果", rs.next());
            return rs.getLong(1);
        }
    }

    private static void dropTable(Connection connection, Conn c, String table) throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("DROP TABLE " + table);
            commitIfNeeded(connection);
        } catch (SQLException ignored) {
            // 事务回滚后表可能不存在
        }
    }

    private static String qualify(Conn c, String name) {
        return c.schema == null || c.schema.isBlank() ? c.q(name) : c.q(c.schema) + "." + c.q(name);
    }

    private static void assertEquals(String message, long expected, long actual) {
        org.junit.Assert.assertEquals(message, expected, actual);
    }

    private static void print(CoverageMatrix matrix) {
        System.out.println(matrix.render());
        assertFalse("JDBC 协议矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static String env(String key, String def) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? def : value;
    }

    private static final class Conn {
        final String id;
        final String url;
        final Properties props;
        final String quote;
        final String schema;
        final String user;
        final String database;
        final String catalog;

        Conn(String id, String url, Properties props, String quote) {
            this(id, url, props, quote, null, null, null);
        }

        Conn(String id, String url, Properties props, String quote, String schema, String user, String database) {
            this.id = id;
            this.url = url;
            this.props = props;
            this.quote = quote;
            this.schema = schema;
            this.user = user;
            this.database = database;
            this.catalog = database;
        }

        String q(String name) {
            if ("`".equals(quote)) {
                return "`" + name + "`";
            }
            return quote + name + quote;
        }
    }

    private static volatile boolean irisDriverRegistered;

    private static synchronized void ensureIrisDriverRegistered() throws Exception {
        if (irisDriverRegistered) {
            return;
        }
        Path jar = Path.of(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
        assertTrue("IRIS JDBC jar missing in local repository: " + jar, Files.exists(jar));
        URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()},
                JdbcProtocolMatrixTest.class.getClassLoader());
        Class<?> cls = Class.forName("com.intersystems.jdbc.IRISDriver", true, loader);
        Driver delegate = (Driver) cls.getDeclaredConstructor().newInstance();
        DriverManager.registerDriver(new Driver() {
            @Override
            public Connection connect(String url, Properties info) throws SQLException {
                return delegate.connect(url, info);
            }

            @Override
            public boolean acceptsURL(String url) throws SQLException {
                return delegate.acceptsURL(url);
            }

            @Override
            public DriverPropertyInfo[] getPropertyInfo(String url, Properties info) throws SQLException {
                return delegate.getPropertyInfo(url, info);
            }

            @Override
            public int getMajorVersion() {
                return delegate.getMajorVersion();
            }

            @Override
            public int getMinorVersion() {
                return delegate.getMinorVersion();
            }

            @Override
            public boolean jdbcCompliant() {
                return delegate.jdbcCompliant();
            }

            @Override
            public Logger getParentLogger() {
                return Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);
            }
        });
        irisDriverRegistered = true;
    }
}
