package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 数据传输两类数据落盘失败的真库回归测试。
 *
 * <p>1) IDENTITY_INSERT：insertBatch 的 identity 检测此前用无参 connection()（落默认库
 * master），目标库下的表查不到 identity 列，误判为非 identity 而不写
 * {@code SET IDENTITY_INSERT ... ON}，显式 ID 的 INSERT 报
 * 「Cannot insert explicit value for identity column ... IDENTITY_INSERT is set to OFF」。</p>
 *
 * <p>2) 自引用外键：SELECT * 无 ORDER BY，子行可能先于父行落入 insertBatch，
 * SQLServer 按行即时校验自引用 FK，报
 * 「The INSERT statement conflicted with the FOREIGN KEY SAME TABLE constraint ...」。
 * 传输处理器改为落盘前 NOCHECK、全部落盘后 WITH CHECK CHECK 恢复。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerTransportIdentitySelfRefTest {

    private static final String HOST = property("sqlserver.host", "SQLSERVER_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("sqlserver.port", "SQLSERVER_PORT", "14333"));
    private static final String USER = property("sqlserver.user", "SQLSERVER_USER", "sa");
    private static final String PASSWORD = property("sqlserver.password", "SQLSERVER_PASSWORD", "easyshell@2026");
    private static final String DATABASE = property("sqlserver.database", "SQLSERVER_DATABASE", "EASYSHELL_SQLSERVER");
    private static final String SCHEMA = "EASYSHELL_TRANSPORT_ID";

    private static final String ID_DST = "IDENTITY_DST";
    private static final String SELF_DST = "SELF_REF_DST";
    private static final String SELF_DST_RAW = "SELF_REF_RAW";

    private static ShellSqlServerClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        // 故意不指定 database：连接落在登录默认库（master），才能暴露「无参 connection() 落错库」的 bug
        client = openClient();
        client.executeSqlSimple(DATABASE, null,
                "IF SCHEMA_ID('" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA ' + '" + wrap(SCHEMA) + "')");
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                for (String table : new String[]{ID_DST, SELF_DST, SELF_DST_RAW}) {
                    String sql = "IF OBJECT_ID('" + qualified(table) + "','U') IS NOT NULL DROP TABLE " + qualified(table);
                    client.executeSqlSimple(DATABASE, null, sql);
                }
                client.executeSqlSimple(DATABASE, null,
                        "IF SCHEMA_ID('" + SCHEMA + "') IS NOT NULL EXEC('DROP SCHEMA ' + '" + wrap(SCHEMA) + "')");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * identity 表显式 ID 插入必须成功（insertBatch 必须按 database 切到目标库检测 identity）。
     * 反向验证：把 hasAlwaysIdentityColumn 的 database 参数去掉、改回无参 connection()，
     * 此处精确报「Cannot insert explicit value for identity column ... IDENTITY_INSERT is set to OFF」。
     */
    @Test
    public void insertBatchWritesIdentityInsertForTargetDatabase() {
        String insert = "INSERT INTO " + qualified(ID_DST) + " ([ID],[NAME]) VALUES (10,N'explicit')";
        int affected = client.insertBatch(DATABASE, SCHEMA, List.of(insert), false);
        assertEquals("显式 ID 应成功落盘", 1, affected);
        assertEquals("ID 必须原样保留", "10", queryScalar("SELECT [ID] FROM " + qualified(ID_DST)));
        assertEquals("NAME 必须原样保留", "explicit", queryScalar("SELECT [NAME] FROM " + qualified(ID_DST)));
    }

    /**
     * 自引用外键：工具必须识别出自引用约束；临时 NOCHECK 后子行可先于父行落盘，
     * 全部落盘后 WITH CHECK CHECK 恢复校验，目标数据完整且约束重新生效。
     */
    @Test
    public void selfReferenceConstraintCanBeDisabledForChildFirstBatch() {
        List<String> names = ShellSqlServerUtil.selectSelfReferenceConstraintNames(
                client, DATABASE, SCHEMA, SELF_DST);
        assertTrue("必须识别自引用外键 FK_SELF_REF_DST，实际=" + names,
                names.contains("FK_SELF_REF_DST"));

        client.executeSqlList(DATABASE, SCHEMA,
                ShellSqlServerUtil.constraintDdl(SCHEMA, SELF_DST, names, false));
        try {
            // 子行 (2 -> 1) 先于父行 (1) 插入；约束禁用时应当成功
            client.insertBatch(DATABASE, SCHEMA, List.of(
                    "INSERT INTO " + qualified(SELF_DST) + " ([ID],[PARENT],[NAME]) VALUES (2,1,N'child')",
                    "INSERT INTO " + qualified(SELF_DST) + " ([ID],[PARENT],[NAME]) VALUES (1,NULL,N'root')"
            ), false);
        } finally {
            // 与传输处理器一致：finally 中恢复，数据完整时 WITH CHECK CHECK 必须通过
            client.executeSqlList(DATABASE, SCHEMA,
                    ShellSqlServerUtil.constraintDdl(SCHEMA, SELF_DST, names, true));
        }

        assertEquals("父子两行都应落盘", "2", queryScalar("SELECT COUNT(*) FROM " + qualified(SELF_DST)));
        String disabled = queryScalar("SELECT IS_DISABLED FROM SYS.FOREIGN_KEYS WHERE NAME='FK_SELF_REF_DST'");
        assertEquals("约束必须恢复为启用", "0", disabled);
        // 约束真正生效的守卫：孤立引用必须被拒绝
        try {
            client.executeSqlSimple(DATABASE, SCHEMA,
                    "INSERT INTO " + qualified(SELF_DST) + " ([ID],[PARENT],[NAME]) VALUES (3,999,N'orphan')");
            throw new AssertionError("恢复后孤立引用应被外键拒绝");
        } catch (Exception expected) {
            assertTrue("应触发 FOREIGN KEY 冲突: " + expected.getMessage(),
                    String.valueOf(expected.getMessage()).toUpperCase().contains("FOREIGN KEY"));
        }
    }

    /**
     * 反向验证锚点：不禁用约束时，子行先于父行的批次精确失败于 FK SAME TABLE 冲突，
     * 证明上面的禁用/恢复流程确实解决了用户日志中的错误，而不是数据本身合法。
     */
    @Test
    public void childFirstBatchFailsWithoutDisablingSelfReferenceConstraint() {
        try {
            client.insertBatch(DATABASE, SCHEMA, List.of(
                    "INSERT INTO " + qualified(SELF_DST_RAW) + " ([ID],[PARENT],[NAME]) VALUES (2,1,N'child')",
                    "INSERT INTO " + qualified(SELF_DST_RAW) + " ([ID],[PARENT],[NAME]) VALUES (1,NULL,N'root')"
            ), false);
            throw new AssertionError("未禁用自引用外键时子行先落盘应当失败");
        } catch (Exception expected) {
            assertTrue("应报 FOREIGN KEY SAME TABLE 冲突: " + expected.getMessage(),
                    String.valueOf(expected.getMessage()).toUpperCase().contains("FOREIGN KEY"));
        }
        assertEquals("失败批次必须整体回滚", "0",
                queryScalar("SELECT COUNT(*) FROM " + qualified(SELF_DST_RAW)));
    }

    // ===== 辅助方法 =====

    private static void prepareFixture() throws Exception {
        exec("IF OBJECT_ID('" + qualified(ID_DST) + "','U') IS NOT NULL DROP TABLE " + qualified(ID_DST));
        exec("CREATE TABLE " + qualified(ID_DST) + "([ID] INT NOT NULL IDENTITY(1,1), [NAME] NVARCHAR(100) NULL, "
                + "CONSTRAINT [PK_IDENTITY_DST] PRIMARY KEY ([ID]))");

        for (String table : new String[]{SELF_DST, SELF_DST_RAW}) {
            exec("IF OBJECT_ID('" + qualified(table) + "','U') IS NOT NULL DROP TABLE " + qualified(table));
            exec("CREATE TABLE " + qualified(table) + "([ID] INT NOT NULL, [PARENT] INT NULL, [NAME] NVARCHAR(100) NULL, "
                    + "CONSTRAINT [PK_" + table + "] PRIMARY KEY ([ID]), "
                    + "CONSTRAINT [FK_" + table + "] FOREIGN KEY ([PARENT]) REFERENCES "
                    + qualified(table) + "([ID]))");
        }
    }

    private static void exec(String sql) {
        client.executeSqlSimple(DATABASE, null, sql);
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

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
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
