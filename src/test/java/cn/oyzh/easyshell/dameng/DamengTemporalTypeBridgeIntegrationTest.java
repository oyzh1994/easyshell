package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦数值↔日期时间类型转换的真实库集成测试。
 *
 * <p>复现用户日志场景：{@code DEMO.t1.aa1} 为 DECIMAL(22)，设计页改成 DATE 后保存，
 * 达梦报 {@code [-6119] Invalid data type}。根因是达梦在「表中有数据行」时不允许直接
 * MODIFY 数值↔日期时间（即使该列数据全为 NULL，空表则可以），也不允许 CAST。修复为
 * 先 MODIFY 成 VARCHAR 中转，再 MODIFY 成目标类型。本测试通过真实客户端
 * {@code alertTable} 入口验证端到端成功，并回读列类型确认落地。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengTemporalTypeBridgeIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_TEMP_BRIDGE_IT";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        if (client.existSchema(SCHEMA)) {
            client.dropSchema(null, SCHEMA);
        }
        DamengSchema schema = new DamengSchema();
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(SCHEMA)) {
                client.dropSchema(null, SCHEMA);
            }
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 表中有数据行时，DECIMAL(22) 改成 DATE 必须成功（用户日志场景，列值全为 NULL）
     */
    @Test
    public void decimalToDateWithRowsSucceeds() {
        String tableName = "T_BRIDGE_NULL";
        // 建表并插入 5 行（aa1 全为 NULL，与用户日志一致）
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                        + "\" (\"id\" INT, \"aa1\" DECIMAL(22))");
        for (int i = 1; i <= 5; i++) {
            client.executeSqlSimple(null, SCHEMA,
                    "INSERT INTO \"" + SCHEMA + "\".\"" + tableName + "\" (\"id\") VALUES (" + i + ")");
        }

        // 读取现有列，构造 alter：aa1 从 DECIMAL 改为 DATE
        DamengColumn aa1 = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).stream()
                .filter(c -> "aa1".equalsIgnoreCase(c.getName()))
                .findFirst().orElseThrow();
        assertEquals("DECIMAL", aa1.getType().trim().toUpperCase(Locale.ROOT));
        aa1.setType("DATE");

        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table(tableName));
        param.setTable(table(tableName));
        param.setColumns(DBColumns.of(List.of(aa1)));

        // 修复前这里抛 DamengException [-6119] Invalid data type
        client.alertTable(param);

        DamengColumn reloaded = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).stream()
                .filter(c -> "aa1".equalsIgnoreCase(c.getName()))
                .findFirst().orElseThrow();
        assertEquals("列类型应落地为 DATE，实际: " + reloaded.getType(),
                "DATE", reloaded.getType().trim().toUpperCase(Locale.ROOT));
        assertEquals("ALTER 不应改变行数", "5",
                client.queryString(null, SCHEMA,
                        "SELECT COUNT(*) FROM \"" + SCHEMA + "\".\"" + tableName + "\""));
    }

    /**
     * 反向：DATE 改回 DECIMAL 也必须成功（同样需要 VARCHAR 中转）
     */
    @Test
    public void dateToDecimalWithRowsSucceeds() {
        String tableName = "T_BRIDGE_BACK";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                        + "\" (\"id\" INT, \"c\" DATE)");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName + "\" (\"id\") VALUES (1)");

        DamengColumn c = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).stream()
                .filter(col -> "c".equalsIgnoreCase(col.getName()))
                .findFirst().orElseThrow();
        c.setType("DECIMAL");
        c.setSize(22);

        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table(tableName));
        param.setTable(table(tableName));
        param.setColumns(DBColumns.of(List.of(c)));

        client.alertTable(param);

        DamengColumn reloaded = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).stream()
                .filter(col -> "c".equalsIgnoreCase(col.getName()))
                .findFirst().orElseThrow();
        assertTrue("列类型应落地为 DECIMAL，实际: " + reloaded.getType(),
                reloaded.getType().trim().toUpperCase(Locale.ROOT).contains("DECIMAL"));
        assertNotNull(client.selectTable(client.tableParam(null, SCHEMA, tableName)));
    }

    /**
     * 整数→日期：达梦原生支持，无需中转，确保修复未误伤
     */
    @Test
    public void integerToDateStillSucceeds() {
        String tableName = "T_BRIDGE_INT";
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                        + "\" (\"id\" INT, \"c\" INT)");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName + "\" (\"id\") VALUES (1)");

        DamengColumn c = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).stream()
                .filter(col -> "c".equalsIgnoreCase(col.getName()))
                .findFirst().orElseThrow();
        c.setType("DATE");

        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table(tableName));
        param.setTable(table(tableName));
        param.setColumns(DBColumns.of(List.of(c)));

        client.alertTable(param);

        DamengColumn reloaded = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).stream()
                .filter(col -> "c".equalsIgnoreCase(col.getName()))
                .findFirst().orElseThrow();
        assertEquals("列类型应落地为 DATE，实际: " + reloaded.getType(),
                "DATE", reloaded.getType().trim().toUpperCase(Locale.ROOT));
    }

    private static DamengTable table(String name) {
        DamengTable table = new DamengTable();
        table.setSchema(SCHEMA);
        table.setName(name);
        return table;
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
