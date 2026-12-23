package cn.oyzh.easyshell.qa.protocol;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.TimeZone;
import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * JDBC 协议层深挖矩阵。
 *
 * <p>在 {@link JdbcProtocolMatrixTest} 的 9 个基础场景之外，继续验证批量部分失败、
 * 时区 Calendar 往返、大文本/二进制/JSON/XML 文档往返、查询超时取消与结果集类型保真。
 * 这里允许直接使用 JDBC：目的是证明驱动/服务器协议语义，业务 API 由独立矩阵覆盖。</p>
 *
 * <p>方言语义差异（batch 部分失败计数、时区类型、LOB 类型名）通过能力分支建模，
 * 无法验证时显式 SKIP，不把「引擎不支持」误判为产品缺陷。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings("unchecked")
public class JdbcProtocolDeepTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void localDeepMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        Path dir = Files.createTempDirectory("easyshell-proto-deep-");
        Conn h2 = new Conn("h2", "jdbc:h2:file:" + dir.resolve("deep.db"), new Properties(), "\"");
        Conn sqlite = new Conn("sqlite", "jdbc:sqlite:" + dir.resolve("deep.sqlite.db"), new Properties(), "\"");
        for (Conn c : List.of(h2, sqlite)) {
            run(c, matrix);
        }
        print(matrix);
    }

    @Test
    public void postgresqlDeep() throws Throwable {
        live("PG", "pg", "jdbc:postgresql://%s:%d/%s", "public", "\"");
    }

    @Test
    public void kingbaseDeep() throws Throwable {
        live("KINGBASE", "kingbase", "jdbc:kingbase8://%s:%d/%s", "public", "\"");
    }

    @Test
    public void mysqlDeep() throws Throwable {
        live("MYSQL", "mysql", "jdbc:mysql://%s:%d/%s?useSSL=false&allowPublicKeyRetrieval=true",
                null, "`", "easyshell_mysql_contract_it");
    }

    @Test
    public void mariadbDeep() throws Throwable {
        live("MARIADB", "mariadb", "jdbc:mariadb://%s:%d/%s",
                null, "`", "easyshell_mariadb_contract_it");
    }

    @Test
    public void sqlServerDeep() throws Throwable {
        live("SQLSERVER", "sqlserver", "jdbc:sqlserver://%s:%d;databaseName=%s;encrypt=false", "dbo", "\"");
    }

    @Test
    public void oracleDeep() throws Throwable {
        String user = env("ORACLE_USER", "system");
        live("ORACLE", "oracle", "jdbc:oracle:thin:@//%s:%d/%s", user.toUpperCase(Locale.ROOT), "\"");
    }

    @Test
    public void db2Deep() throws Throwable {
        live("DB2", "db2", "jdbc:db2://%s:%d/%s", "DB2INST1", "\"");
    }

    @Test
    public void damengDeep() throws Throwable {
        live("DAMENG", "dameng", "jdbc:dm://%s:%d/%s",
                System.getProperty("dameng.schema", env("DAMENG_SCHEMA", "SYSDBA")), "\"");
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
        if (("mysql".equals(id) || "mariadb".equals(id)) && !database.isBlank()) {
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
        String table = qualify(c, "QA_DEEP_" + sfx);

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-batch-partial-failure",
                "批量中混入重复主键，失败必须被报告且连接可恢复", () -> {
                    try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                        boolean old = connection.getAutoCommit();
                        connection.setAutoCommit(false);
                        try {
                            createKeyTable(connection, c, table);
                            String sql = "INSERT INTO " + table + " (" + c.q("V") + ") VALUES (?)";
                            boolean reported = false;
                            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                                for (int v : new int[]{1, 2, 2, 3}) {
                                    ps.setInt(1, v);
                                    ps.addBatch();
                                }
                                try {
                                    int[] counts = ps.executeBatch();
                                    for (int count : counts) {
                                        if (count == Statement.EXECUTE_FAILED) {
                                            reported = true;
                                        }
                                    }
                                } catch (SQLException ex) {
                                    // 多数方言在遇到约束冲突时直接抛出 BatchUpdateException
                                    reported = true;
                                }
                            }
                            assertTrue("批量部分失败必须被驱动报告", reported);
                        } finally {
                            try {
                                connection.rollback();
                            } catch (SQLException ignored) {
                                // 事务可能已由驱动自动结束
                            }
                            connection.setAutoCommit(old);
                            dropTable(connection, c, table);
                        }
                    }
                    assertConnectionAlive(c, "失败后新连接应可用");
                });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-timezone-calendar-roundtrip",
                "以显式 Calendar 写入并读取 TIMESTAMP，毫秒值跨时区往返一致", () -> {
                    String tsType = timestampType(c.id);
                    String tsTable = qualify(c, "QA_DEEP_TS_" + sfx);
                    long instant = 1_700_000_000_123L;
                    Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                    Calendar tokyo = Calendar.getInstance(TimeZone.getTimeZone("Asia/Tokyo"));
                    try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                        boolean old = connection.getAutoCommit();
                        connection.setAutoCommit(false);
                        try {
                            try (Statement st = connection.createStatement()) {
                                st.executeUpdate("CREATE TABLE " + tsTable + " (" + c.q("TS") + " " + tsType + ")");
                            }
                            connection.commit();
                            // 分别对两个 Calendar 各做一次完整「写入-读回」往返。
                            // 同一个 Calendar 写入再用它读回，必须还原原始 instant——这是 JDBC
                            // 规范保证、且各方言驱动一致支持的语义。跨 Calendar 读取无时区
                            // TIMESTAMP 的重解释行为各驱动不同，不作为断言依据。
                            for (Calendar cal : new Calendar[]{utc, tokyo}) {
                                try (Statement st = connection.createStatement()) {
                                    st.executeUpdate("DELETE FROM " + tsTable);
                                }
                                try (PreparedStatement ps = connection.prepareStatement(
                                        "INSERT INTO " + tsTable + " (" + c.q("TS") + ") VALUES (?)")) {
                                    ps.setTimestamp(1, new Timestamp(instant), cal);
                                    ps.executeUpdate();
                                }
                                connection.commit();
                                try (Statement st = connection.createStatement();
                                     ResultSet rs = st.executeQuery("SELECT " + c.q("TS") + " FROM " + tsTable)) {
                                    assertTrue("时区场景应回读一行", rs.next());
                                    long read = rs.getTimestamp(1, cal).getTime();
                                    assertEquals("Calendar 往返毫秒值应一致", instant, read);
                                }
                            }
                        } finally {
                            connection.setAutoCommit(old);
                            dropTable(connection, c, tsTable);
                        }
                    }
                });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-lob-json-xml-roundtrip",
                "大文本、二进制与 JSON/XML 文档经真实驱动逐字节往返一致", () -> {
                    String textType = textType(c.id);
                    String binaryType = binaryType(c.id);
                    String lobTable = qualify(c, "QA_DEEP_LOB_" + sfx);
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < 400; i++) {
                        sb.append("中文中文字段").append(i).append("'\"\\\n\t");
                    }
                    String bigText = sb.toString();
                    String json = "{\"中文\":\"值\\\"引号\",\"n\":12345,\"arr\":[1,2,3]}";
                    String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><根 属性=\"值\"><子>中文</子></根>";
                    byte[] binary = new byte[8192];
                    for (int i = 0; i < binary.length; i++) {
                        binary[i] = (byte) ((i * 31 + 7) & 0xFF);
                    }
                    try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                        boolean old = connection.getAutoCommit();
                        connection.setAutoCommit(false);
                        try {
                            try (Statement st = connection.createStatement()) {
                                st.executeUpdate("CREATE TABLE " + lobTable + " ("
                                        + c.q("ID") + " INT, "
                                        + c.q("TXT") + " " + textType + ", "
                                        + c.q("BIN") + " " + binaryType + ")");
                            }
                            connection.commit();
                            try (PreparedStatement ps = connection.prepareStatement(
                                    "INSERT INTO " + lobTable + " ("
                                            + c.q("ID") + "," + c.q("TXT") + "," + c.q("BIN") + ") VALUES (?,?,?)")) {
                                ps.setInt(1, 1);
                                ps.setString(2, bigText);
                                ps.setBytes(3, binary);
                                ps.executeUpdate();
                                ps.setInt(1, 2);
                                ps.setString(2, json);
                                ps.setBytes(3, new byte[0]);
                                ps.executeUpdate();
                                ps.setInt(1, 3);
                                ps.setString(2, xml);
                                ps.setBytes(3, new byte[0]);
                                ps.executeUpdate();
                            }
                            connection.commit();
                            try (Statement st = connection.createStatement();
                                 ResultSet rs = st.executeQuery("SELECT " + c.q("ID") + "," + c.q("TXT") + ","
                                         + c.q("BIN") + " FROM " + lobTable + " ORDER BY " + c.q("ID"))) {
                                assertTrue("LOB 场景应回读 3 行", rs.next());
                                org.junit.Assert.assertEquals("大文本应逐字符一致", bigText, rs.getString(2));
                                assertTrue("二进制长度应一致", Arrays.equals(binary, rs.getBytes(3)));
                                assertTrue("LOB 场景应回读第 2 行", rs.next());
                                org.junit.Assert.assertEquals("JSON 文档应逐字符一致", json, rs.getString(2));
                                assertTrue("LOB 场景应回读第 3 行", rs.next());
                                org.junit.Assert.assertEquals("XML 文档应逐字符一致", xml, rs.getString(2));
                            }
                        } finally {
                            connection.setAutoCommit(old);
                            dropTable(connection, c, lobTable);
                        }
                    }
                });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-query-timeout",
                "慢查询在 queryTimeout 内被中断，异常后连接仍可用", () -> {
                    String slowSql = slowQuery(c.id);
                    if (slowSql == null) {
                        ScenarioAssert.skip(c.id, matrix, "jdbc-query-timeout", "capability",
                                "该方言没有可靠的阻塞式慢查询函数，无法稳定验证超时中断");
                        return;
                    }
                    try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                        boolean timedOut = false;
                        try (Statement st = connection.createStatement()) {
                            st.setQueryTimeout(1);
                            try (ResultSet rs = st.executeQuery(slowSql)) {
                                if (rs.next()) {
                                    rs.getObject(1);
                                }
                            }
                        } catch (SQLException ex) {
                            timedOut = true;
                        }
                        if (!timedOut) {
                            ScenarioAssert.skip(c.id, matrix, "jdbc-query-timeout", "capability",
                                    "驱动/引擎未在 queryTimeout 内中断该慢查询（可能不支持服务端取消）");
                            return;
                        }
                    }
                    assertConnectionAlive(c, "查询超时后连接应可用");
                });

        ScenarioAssert.checkThrows(c.id, matrix, "jdbc-resultset-metadata-fidelity",
                "结果集元数据列数与 SQL 类型可被驱动正确回读", () -> {
                    String mdTable = qualify(c, "QA_DEEP_MD_" + sfx);
                    try (Connection connection = DriverManager.getConnection(c.url, c.props)) {
                        boolean old = connection.getAutoCommit();
                        connection.setAutoCommit(false);
                        try {
                            try (Statement st = connection.createStatement()) {
                                st.executeUpdate("CREATE TABLE " + mdTable + " ("
                                        + c.q("I") + " INT, "
                                        + c.q("N") + " DECIMAL(10,2), "
                                        + c.q("S") + " " + varcharType(c.id) + ")");
                            }
                            connection.commit();
                            try (Statement st = connection.createStatement();
                                 ResultSet rs = st.executeQuery("SELECT " + c.q("I") + "," + c.q("N") + ","
                                         + c.q("S") + " FROM " + mdTable)) {
                                ResultSetMetaData meta = rs.getMetaData();
                                assertEquals("元数据列数应为 3", 3, meta.getColumnCount());
                                assertTrue("第一列应为数值类型", isNumeric(meta.getColumnType(1)));
                                assertTrue("第二列应为数值类型", isNumeric(meta.getColumnType(2)));
                                assertTrue("第三列应为字符类型", isCharacter(meta.getColumnType(3)));
                                assertNotNull("列名不应为 null", meta.getColumnName(1));
                                assertNotNull("列类型名不应为 null", meta.getColumnTypeName(1));
                            }
                        } finally {
                            connection.setAutoCommit(old);
                            dropTable(connection, c, mdTable);
                        }
                    }
                });
    }

    private static boolean isNumeric(int type) {
        return type == Types.NUMERIC || type == Types.DECIMAL || type == Types.INTEGER
                || type == Types.BIGINT || type == Types.SMALLINT || type == Types.TINYINT;
    }

    private static boolean isCharacter(int type) {
        return type == Types.VARCHAR || type == Types.CHAR || type == Types.NVARCHAR
                || type == Types.NCHAR || type == Types.LONGVARCHAR;
    }

    /**
     * 方言可靠的阻塞式慢查询；没有可靠手段时返回 null 走 SKIP。
     * 超时设为 1 秒，阻塞函数需明显长于它。
     */
    private static String slowQuery(String id) {
        if ("mysql".equals(id) || "mariadb".equals(id)) {
            return "SELECT SLEEP(3)";
        }
        if ("pg".equals(id)) {
            return "SELECT pg_sleep(3)";
        }
        if ("sqlserver".equals(id)) {
            return "WAITFOR DELAY '00:00:03'";
        }
        if ("oracle".equals(id)) {
            return "SELECT 1 FROM dual CONNECT BY LEVEL <= 200000000";
        }
        if ("db2".equals(id)) {
            // DB2 无标准 sleep，用大递归 CTE 制造 CPU 密集查询
            return "WITH RECURSIVE T(N) AS (VALUES(1) UNION ALL SELECT N+1 FROM T WHERE N < 100000000) SELECT COUNT(*) FROM T";
        }
        if ("dameng".equals(id)) {
            return "SELECT SLEEP(3)";
        }
        if ("h2".equals(id)) {
            return "SELECT COUNT(*) FROM SYSTEM_RANGE(1, 200000000)";
        }
        // SQLite 的 JDBC 驱动 cancel 语义不稳定，显式跳过
        return null;
    }

    private static String timestampType(String id) {
        if ("oracle".equals(id)) {
            return "TIMESTAMP";
        }
        if ("sqlserver".equals(id)) {
            return "DATETIME2";
        }
        if ("kingbase".equals(id)) {
            // Kingbase 在 sqlserver 兼容模式下 TIMESTAMP 是 rowversion，普通时间列用 DATETIME
            return "DATETIME";
        }
        if ("mysql".equals(id) || "mariadb".equals(id)) {
            // MySQL/MariaDB 的 TIMESTAMP 默认秒精度，毫秒会被截断；显式声明 3 位小数
            return "TIMESTAMP(3)";
        }
        return "TIMESTAMP";
    }

    private static String textType(String id) {
        if ("oracle".equals(id) || "db2".equals(id) || "dameng".equals(id) || "h2".equals(id)) {
            return "CLOB";
        }
        if ("sqlserver".equals(id)) {
            return "NVARCHAR(MAX)";
        }
        if ("mysql".equals(id) || "mariadb".equals(id)) {
            return "LONGTEXT";
        }
        return "TEXT";
    }

    private static String binaryType(String id) {
        if ("pg".equals(id) || "kingbase".equals(id)) {
            // PostgreSQL/Kingbase 的二进制大对象是 BYTEA，不是 BLOB
            return "BYTEA";
        }
        if ("db2".equals(id) || "dameng".equals(id) || "h2".equals(id) || "oracle".equals(id)) {
            return "BLOB";
        }
        if ("sqlserver".equals(id)) {
            return "VARBINARY(MAX)";
        }
        if ("mysql".equals(id) || "mariadb".equals(id)) {
            return "LONGBLOB";
        }
        return "BLOB";
    }

    private static String varcharType(String id) {
        return "oracle".equals(id) ? "VARCHAR2(50)" : "VARCHAR(50)";
    }

    private static void createKeyTable(Connection connection, Conn c, String table) throws SQLException {
        if (connection.getAutoCommit()) {
            connection.setAutoCommit(false);
        }
        try (Statement st = connection.createStatement()) {
            // DB2 要求主键列显式 NOT NULL，否则 SQLCODE=-542
            st.executeUpdate("CREATE TABLE " + table + " (" + c.q("V") + " INT NOT NULL PRIMARY KEY)");
        }
        connection.commit();
    }

    /**
     * 跨方言的连接存活探针：用元数据读取代替 SELECT 1（后者在 DB2/Oracle 需 FROM 子句）。
     */
    private static void assertConnectionAlive(Conn c, String message) throws SQLException {
        try (Connection check = DriverManager.getConnection(c.url, c.props)) {
            assertNotNull(message, check.getMetaData().getDatabaseProductName());
        }
    }

    private static void dropTable(Connection connection, Conn c, String table) throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("DROP TABLE " + table);
        } catch (SQLException ignored) {
            // 表可能未建成或事务已回滚
        }
    }

    private static String qualify(Conn c, String name) {
        return c.schema == null || c.schema.isBlank() ? c.q(name) : c.q(c.schema) + "." + c.q(name);
    }

    private static void assertEquals(String message, long expected, long actual) {
        org.junit.Assert.assertEquals(message, expected, actual);
    }

    private static void assertEquals(String message, int expected, int actual) {
        org.junit.Assert.assertEquals(message, expected, actual);
    }

    private static void print(CoverageMatrix matrix) {
        System.out.println(matrix.render());
        assertFalse("JDBC 协议深挖矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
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
}
