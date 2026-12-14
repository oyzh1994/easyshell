package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 转储→运行SQL文件作用域回归测试。
 *
 * <p>对应用户 03:35 日志中两类错误：</p>
 * <ol>
 *   <li>{@code Cannot insert explicit value for identity column ... IDENTITY_INSERT is set to OFF}
 *       （COMPLEX_TYPES）：insertBatch 的 identity 检测用无参 connection() 落默认库 master，
 *       目标库模式下的表查不到 IS_IDENTITY 列 → 误判非 identity → 不写
 *       {@code SET IDENTITY_INSERT ON}。修复为按 insertBatch 传入的 database 切连接。</li>
 *   <li>{@code The INSERT statement conflicted with the FOREIGN KEY SAME TABLE constraint "FK_..."}
 *       （PROBE_E2E）：运行转储 SQL 文件时 INSERT 顺序由转储决定、子行可能先于父行落入，
 *       未禁用自引用外键。修复为首次 INSERT 时 NOCHECK、文件结束后 WITH CHECK CHECK 恢复。</li>
 * </ol>
 *
 * <p>本类用「不指定 database」的连接（默认库 master）读写目标库 EASYSHELL_SQLSRV_UI 的对象，
 * 精确复现 connectByDatabase 方言落错库的问题。</p>
 *
 * <p>反向验证：① hasAlwaysIdentityColumn 改回无参 connection → identityInsert 用例精确失败；
 * ② 去掉运行文件处理器的 disable/restore 包裹 → selfReference 用例精确失败。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerRunSqlScopeIntegrationTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");

    private static final String SCHEMA = "ES_RUNSQL_SCOPE";
    private static final String TARGET_SCHEMA = "ES_RUNSQL_SCOPE_T";
    private static final String TABLE = "OBJECT_TEST";
    private static final String FK_PARENT = "FK_OBJ_PARENT";

    private static ShellSqlServerClient client;
    private static ShellDataAdapter adapter;
    private static Path workDirectory;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        Assume.assumeTrue("SQLServer data adapter is not registered", adapter != null);
        workDirectory = Files.createTempDirectory("easyshell-sqlserver-runscope-");
        dropSchema(SCHEMA);
        dropSchema(TARGET_SCHEMA);
        createSchema(SCHEMA);
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropSchema(SCHEMA);
                dropSchema(TARGET_SCHEMA);
                client.close();
            }
        } catch (Exception ignored) {
        } finally {
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(java.util.Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Bug A：insertBatch 传目标库（非默认连接库），显式 ID 插入 IDENTITY 列必须成功。
     *
     * <p>修复前 identity 检测用无参 connection() 落 master，查不到目标库表的 identity 列，
     * 不写 SET IDENTITY_INSERT ON → 报「Cannot insert explicit value for identity column」。</p>
     */
    @Test
    public void insertBatchDetectsIdentityInTargetDatabase() {
        client.executeSqlSimple(DATABASE, SCHEMA,
                "IF OBJECT_ID(N'" + q(SCHEMA, "IDENTITY_T") + "') IS NOT NULL DROP TABLE " + q(SCHEMA, "IDENTITY_T"));
        client.executeSqlSimple(DATABASE, SCHEMA,
                "CREATE TABLE " + q(SCHEMA, "IDENTITY_T") + " ([ID] bigint IDENTITY(1,1) NOT NULL,"
                        + " [V] nvarchar(50) NULL, CONSTRAINT [PK_IDENTITY_T] PRIMARY KEY ([ID]))");
        try {
            // 关键：默认连接落 master，insertBatch 传目标库 DATABASE
            int result = client.insertBatch(DATABASE, SCHEMA,
                    List.of("INSERT INTO " + q(SCHEMA, "IDENTITY_T") + " ([ID],[V]) VALUES (10,N'x')",
                            "INSERT INTO " + q(SCHEMA, "IDENTITY_T") + " ([ID],[V]) VALUES (20,N'y')"),
                    false);
            assertEquals("两行显式 ID 应插入成功", 2, result);
            assertEquals("显式 ID 应被保留", "10",
                    client.queryString(DATABASE, SCHEMA,
                            "SELECT MIN([ID]) FROM " + q(SCHEMA, "IDENTITY_T")));
        } finally {
            client.executeSqlSimple(DATABASE, SCHEMA, "DROP TABLE " + q(SCHEMA, "IDENTITY_T"));
        }
    }

    /**
     * Bug B：运行手写转储 SQL（子行先于父行 INSERT），自引用外键临时禁用、数据完整、约束恢复。
     *
     * <p>修复前报「The INSERT statement conflicted with the FOREIGN KEY SAME TABLE constraint」。</p>
     */
    @Test
    public void runSqlFileDisablesSelfReferenceConstraint() throws Exception {
        dropSchema(TARGET_SCHEMA);
        createSchema(TARGET_SCHEMA);

        Path dump = workDirectory.resolve("selfref.sql");
        String ddl = "GO\n"
                + "CREATE TABLE " + q(TARGET_SCHEMA, TABLE) + " (\n"
                + "  [ID] int NOT NULL,\n"
                + "  [PARENT] int NULL,\n"
                + "  CONSTRAINT [PK_OBJ] PRIMARY KEY ([ID]),\n"
                + "  CONSTRAINT " + wrap(FK_PARENT) + " FOREIGN KEY ([PARENT]) REFERENCES "
                + q(TARGET_SCHEMA, TABLE) + "([ID])\n"
                + ");\nGO\n"
                // 子行(id=2,parent=1)先于父行(id=1)插入 —— 精确复现日志顺序
                + "INSERT INTO " + q(TARGET_SCHEMA, TABLE) + " ([ID],[PARENT]) VALUES (2,1);\n"
                + "INSERT INTO " + q(TARGET_SCHEMA, TABLE) + " ([ID],[PARENT]) VALUES (1,NULL);\nGO\n";
        Files.writeString(dump, ddl);

        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client,
                SqlServerDataAdapter.scopeName(DATABASE, TARGET_SCHEMA));
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull("表应建成", client.selectTable(client.tableParam(DATABASE, TARGET_SCHEMA, TABLE)));
        assertEquals("两行数据都应插入（子先父后）", "2",
                client.queryString(DATABASE, TARGET_SCHEMA, "SELECT COUNT(*) FROM " + q(TARGET_SCHEMA, TABLE)));
        assertEquals("父行数据应完整", "1",
                client.queryString(DATABASE, TARGET_SCHEMA,
                        "SELECT [ID] FROM " + q(TARGET_SCHEMA, TABLE) + " WHERE [PARENT] IS NULL"));
        assertEquals("自引用外键应恢复为启用（is_disabled=0）", "0", constraintDisabled(TARGET_SCHEMA, FK_PARENT));
    }

    // ===== 辅助方法 =====

    /** 查询外键约束是否被禁用：is_disabled=0 启用、1 禁用。 */
    private static String constraintDisabled(String schema, String name) {
        return client.queryString(DATABASE, null,
                "SELECT CAST(is_disabled AS int) FROM sys.foreign_keys WHERE name = '" + name
                        + "' AND schema_id = SCHEMA_ID('" + schema + "')");
    }

    private static String q(String schema, String name) {
        return "[" + schema + "].[" + name + "]";
    }

    private static String wrap(String name) {
        return "[" + name + "]";
    }

    private static void createSchema(String schema) {
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + schema + "') IS NULL EXEC('CREATE SCHEMA ' + '" + wrap(schema) + "')");
    }

    private static void dropSchema(String schema) {
        try {
            // SQLServer DROP SCHEMA 要求架构为空；架构里残留表时 DROP SCHEMA 会失败，
            // 旧实现吞掉异常后 CREATE SCHEMA 也跳过，导致上一次运行的行残留、
            // 下一次 CREATE TABLE 失败被 continueWithErrors 吞掉，INSERT 撞主键冲突（假阴性）。
            java.util.List<String> tables = new java.util.ArrayList<>();
            try (java.sql.Connection c = client.connection(DATABASE, null);
                 java.sql.PreparedStatement ps = c.prepareStatement(
                         "SELECT T.NAME FROM SYS.TABLES T JOIN SYS.SCHEMAS S ON S.SCHEMA_ID=T.SCHEMA_ID WHERE S.NAME=?")) {
                ps.setString(1, schema);
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        tables.add(rs.getString(1));
                    }
                }
            }
            for (String table : tables) {
                client.executeSqlSimple(DATABASE, null, "DROP TABLE " + q(schema, table));
            }
            client.executeSqlSimple(DATABASE, null,
                    "IF SCHEMA_ID('" + schema + "') IS NOT NULL EXEC('DROP SCHEMA ' + '" + wrap(schema) + "')");
        } catch (Exception ignored) {
        }
    }

    private static ShellSqlServerClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(10);
        // 故意不 setDatabase：默认连接落 master，复现 connectByDatabase 落错库问题
        ShellSqlServerClient c = new ShellSqlServerClient(connect);
        c.start(10000);
        Assume.assumeTrue("client not connected", c.isConnected());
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
}
