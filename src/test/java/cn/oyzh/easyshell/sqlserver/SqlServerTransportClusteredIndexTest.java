package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerUtil;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.table.DBTableBase;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.ResultSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 数据传输克隆带聚集索引的表失败回归测试。
 *
 * <p>对应用户报告：数据传输（{@code ShellSqlServerDataTransportHandler.transportTable}）
 * 在建目标表时报
 * {@code Cannot create more than one clustered index on table '...'. Drop the existing clustered index 'PK_...' before creating another}。</p>
 *
 * <p>根因：SQLServer 主键默认 CLUSTERED、每张表只允许一个聚集索引。源表合法结构为
 * 主键 NONCLUSTERED + 普通列上的 CLUSTERED 索引；但 {@code showCreateTable} 生成的建表 DDL
 * 把主键写成无修饰的 {@code PRIMARY KEY}（目标库默认 CLUSTERED），紧随其后又
 * {@code CREATE CLUSTERED INDEX}，目标库执行即冲突。设计页的建表/改表生成器已修，
 * 但传输走的是 showCreateTable 这条独立路径，此前遗漏。</p>
 *
 * <p>修复：showCreateTable 读 SYS.INDEXES 中约束实际使用的索引类型，主键为
 * NONCLUSTERED（唯一约束为 CLUSTERED）时显式写出，保证源表结构可被忠实还原。</p>
 *
 * <p>反向验证：去掉 showCreateTable 的 KEY_INDEX_TYPE 处理，主键退回无修饰 PRIMARY KEY，
 * {@link #transportClusteredIndexSucceeds()} 执行导出 DDL 时精确失败
 * 「Cannot create more than one clustered index」。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerTransportClusteredIndexTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_TRANSPORT_CLUSTER";

    /** 源表：主键 NONCLUSTERED + NAME 列 CLUSTERED 索引（合法结构）。 */
    private static final String SRC = "CLUSTER_SRC";
    /** 目标表：由 showCreateTable 导出的 DDL 在目标库重建。 */
    private static final String DST = "CLUSTER_DST";

    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA ' + '" + wrap(SCHEMA) + "')");
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                for (String table : new String[]{SRC, DST}) {
                    client.executeSqlSimple(DATABASE, SCHEMA,
                            "IF OBJECT_ID('" + qualified(table) + "','U') IS NOT NULL DROP TABLE " + qualified(table));
                }
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL EXEC('DROP SCHEMA ' + '" + wrap(SCHEMA) + "')");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 核心守卫：showCreateTable 导出的 DDL 必须显式写主键 NONCLUSTERED。
     * <p>反向验证：去掉索引类型读取后此处断言失败。</p>
     */
    @Test
    public void showCreateTableEmitsNonClusteredPrimaryKey() {
        String ddl = exportDdl();
        assertTrue("主键必须显式 NONCLUSTERED，否则目标库默认 CLUSTERED 与聚集索引冲突:\n" + ddl,
                ddl.toUpperCase().contains("PRIMARY KEY NONCLUSTERED"));
        assertTrue("必须保留 CLUSTERED 索引:\n" + ddl,
                ddl.toUpperCase().contains("CLUSTERED INDEX"));
    }

    /**
     * 端到端：把 showCreateTable 的导出 DDL 在目标表执行（模拟传输建表），必须成功，
     * 且目标表结构与源表一致（主键 NONCLUSTERED + CLUSTERED 索引 + 数据）。
     */
    @Test
    public void transportClusteredIndexSucceeds() throws Exception {
        String ddl = exportDdl();
        // 目标 DDL 中表名换成 DST，其余原样回放（与 transportTable.executeDefinition 一致）。
        // 约束名在 SQLServer 中是库级唯一对象，同库换模式回放需同步换名，否则撞「already an object」，
        // 这与本用例要锁定的聚集索引冲突无关。
        String targetDdl = ddl.replace("[" + SRC + "]", "[" + DST + "]")
                .replace("PK_" + SRC, "PK_" + DST)
                .replace("IX_" + SRC + "_NAME", "IX_" + DST + "_NAME");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "IF OBJECT_ID('" + qualified(DST) + "','U') IS NOT NULL DROP TABLE " + qualified(DST));
        for (String sql : ShellSqlServerUtil.splitSqlServerBatches(targetDdl)) {
            if (sql != null && !sql.isBlank()) {
                client.executeSqlSimple(DATABASE, SCHEMA, sql);
            }
        }
        // 目标表键/索引结构验证
        String keys = queryScalar("SELECT X.TYPE_DESC FROM SYS.INDEXES X "
                + "JOIN SYS.TABLES T ON T.OBJECT_ID=X.OBJECT_ID "
                + "JOIN SYS.SCHEMAS S ON S.SCHEMA_ID=T.SCHEMA_ID "
                + "WHERE S.NAME='" + SCHEMA + "' AND T.NAME='" + DST + "' AND X.IS_PRIMARY_KEY=1");
        assertEquals("目标表主键应为 NONCLUSTERED", "NONCLUSTERED", keys);
        String clustered = queryScalar("SELECT COUNT(*) FROM SYS.INDEXES X "
                + "JOIN SYS.TABLES T ON T.OBJECT_ID=X.OBJECT_ID "
                + "JOIN SYS.SCHEMAS S ON S.SCHEMA_ID=T.SCHEMA_ID "
                + "WHERE S.NAME='" + SCHEMA + "' AND T.NAME='" + DST + "' AND X.TYPE_DESC='CLUSTERED'");
        assertEquals("目标表应有一个 CLUSTERED 索引", "1", clustered);
        // 建表 DDL 只含结构；数据传输的行由 insert 单独复制。这里验证目标表结构可用（能写入并读回）。
        client.executeSqlSimple(DATABASE, SCHEMA,
                "INSERT INTO " + qualified(DST) + "([ID],[NAME]) VALUES (1,'root')");
        assertEquals("目标表结构可用，应能写入并读回数据", "1",
                queryScalar("SELECT COUNT(*) FROM " + qualified(DST)));
    }

    // ===== 辅助方法 =====

    private static String exportDdl() {
        DBTable table = new DBTableBase(client.getDialect());
        table.setDbName(DATABASE);
        table.setSchema(SCHEMA);
        table.setName(SRC);
        String ddl = client.showCreateTable(table);
        assertNotNull("导出定义不应为空", ddl);
        return ddl;
    }

    private static String queryScalar(String sql) {
        try (Connection connection = client.connection(DATABASE, null);
             java.sql.Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue("查询至少返回一行: " + sql, resultSet.next());
            return resultSet.getString(1);
        } catch (Exception ex) {
            throw new RuntimeException("查询失败: " + sql, ex);
        }
    }

    private static void prepareFixture() throws Exception {
        client.executeSqlSimple(DATABASE, SCHEMA,
                "IF OBJECT_ID('" + qualified(SRC) + "','U') IS NOT NULL DROP TABLE " + qualified(SRC));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TABLE " + qualified(SRC) + "([ID] INT NOT NULL, [NAME] NVARCHAR(100) NULL, "
                        + "CONSTRAINT [PK_" + SRC + "] PRIMARY KEY NONCLUSTERED ([ID]))");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE CLUSTERED INDEX [IX_" + SRC + "_NAME] ON " + qualified(SRC) + "([NAME])");
        client.executeSqlSimple(DATABASE, SCHEMA,
                "INSERT INTO " + qualified(SRC) + "([ID],[NAME]) VALUES (1,'root')");
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 不设置 database，模拟默认库连接。 */
    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        ShellSqlServerClient c = new ShellSqlServerClient(connect);
        c.start(10000);
        Assume.assumeTrue("client not connected", c.isConnected());
        return c;
    }

    private static String qualified(String name) {
        return wrap(SCHEMA) + "." + wrap(name);
    }

    private static String wrap(String name) {
        return "[" + name + "]";
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
