package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * 达梦把已有列改为自增并新增主键的真实库集成测试。
 *
 * <p>复现用户场景：t_log 的 id 为普通 INT 列，设计页改为自增 + 主键。
 * 修复前生成器先发 ADD COLUMN AUTO_INCREMENT 后发 ADD PRIMARY KEY，
 * 达梦报「AUTO_INCREMENT列必须为主键约束的一部分」。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengAutoIncrementAlterIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_AUTO_INC_IT";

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
     * 已有普通列改为自增 + 主键：ALTER 成功且自增值正确生成
     */
    @Test
    public void alterPlainColumnToPrimaryKeyAutoIncrement() throws Exception {
        String tableName = "t_log";
        // 建普通列 id（无主键、无自增）
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + tableName
                        + "\" (\"id\" INT NOT NULL, \"name\" VARCHAR(50))");

        // 构造 alter：id 原为普通列（非主键、非自增），改为自增 + 主键
        DamengColumn id = new DamengColumn("id");
        id.setType("INT");
        id.setSchema(SCHEMA);
        id.setTableName(tableName);
        id.setNullable(false);
        id.initStatus();
        // 建立原始快照后再修改，才会产生 primaryKeyChanged / autoIncrementChanged
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("AUTO_INCREMENT");

        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table(tableName));
        param.setTable(table(tableName));
        param.setColumns(DBColumns.of(List.of(id)));

        // 关键：这条 ALTER 在修复前会抛「AUTO_INCREMENT列必须为主键约束的一部分」
        client.alertTable(param);

        // 确认主键约束建成（主键由独立查询返回，列元数据不带该标记）
        assertTrue("主键未建成", !client.selectPrimaryKeys(table(tableName)).isEmpty());

        // 省略 id 连续插入两行：若 id 未成为自增，NOT NULL 列会插入失败
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName + "\" (name) VALUES ('a')");
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO \"" + SCHEMA + "\".\"" + tableName + "\" (name) VALUES ('b')");
        assertTrue("ALTER 后表不可用", client.existTable(table(tableName)));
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

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
