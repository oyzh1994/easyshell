package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTrigger;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * GreatSQL 触发器定义查询的真实链路测试。
 *
 * <p>{@code selectTriggers} 只回填名称与所属表时，触发器对象没有库名，查询定义会按空作用域
 * 建立一条没有默认库的连接，再执行不带库名的 {@code SHOW CREATE TRIGGER}，服务端直接报
 * {@code No database selected}。这里验证对象带库名后能取到定义，并验证同名触发器分处两个库时
 * 取到的是各自库里的那一个。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlTriggerDefinitionLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));

    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");

    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");

    private static final String DATABASE = "easyshell_greatsql_trigger_it";

    private static final String DATABASE_B = "easyshell_greatsql_trigger_it_b";

    private static final String TRIGGER = "trg_ins";

    private static ShellGreatsqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellGreatsqlColumnUtil.init();
        client = openClient();
    }

    /**
     * 每个用例前重建两个库与同名触发器（删除用例会改动数据）
     */
    @Before
    public void resetDatabase() {
        // 两个库放同名触发器，用来验证限定名真的指向各自的库
        createDatabase(DATABASE, "t_user");
        createDatabase(DATABASE_B, "t_user_b");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE_B + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 触发器对象要带上库名，否则查询定义会报 No database selected
     */
    @Test
    public void selectTriggersStampsDatabase() {
        GreatsqlTrigger trigger = trigger(DATABASE);
        // 没有库名时连接无从选库，SHOW CREATE TRIGGER 也会缺少限定名
        assertEquals("触发器对象应带上库名", DATABASE, trigger.getDbName());
        assertNull(trigger.getSchema());
        String definition = client.showCreateTrigger(trigger);
        assertTrue("定义应包含触发器名，实际是: " + definition, definition.contains(TRIGGER));
    }

    /**
     * 同名触发器分处两个库时，各自取到本库的定义
     */
    @Test
    public void definitionUsesOwnDatabase() {
        String definition = client.showCreateTrigger(trigger(DATABASE));
        assertTrue("应指向 t_user，实际是: " + definition, definition.contains("t_user"));
        assertFalse("不能取到另一个库的触发器，实际是: " + definition, definition.contains("t_user_b"));

        String otherDefinition = client.showCreateTrigger(trigger(DATABASE_B));
        assertTrue("应指向 t_user_b，实际是: " + otherDefinition, otherDefinition.contains("t_user_b"));
    }

    /**
     * 删除触发器同样依赖对象里的库名
     */
    @Test
    public void dropTriggerUsesTriggerDatabase() {
        GreatsqlTrigger trigger = trigger(DATABASE);
        client.dropTrigger(trigger);
        assertFalse("触发器应已删除",
                client.selectTriggers(new DBTriggerSelectParam(DATABASE, null, null)).iterator().hasNext());
    }

    /**
     * 查询指定库里的触发器
     *
     * @param database 库名称
     * @return 触发器
     */
    private static GreatsqlTrigger trigger(String database) {
        List<GreatsqlTrigger> triggers = client.selectTriggers(new DBTriggerSelectParam(database, null, null));
        assertEquals(1, triggers.size());
        return triggers.get(0);
    }

    /**
     * 建库、建表、建触发器
     *
     * @param database  库名称
     * @param tableName 表名称
     */
    private static void createDatabase(String database, String tableName) {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
        GreatsqlDatabase object = new GreatsqlDatabase();
        object.setName(database);
        object.setCharset("utf8mb4");
        client.createDatabase(object);
        client.executeSqlSimple(database, null,
                "CREATE TABLE " + tableName + " (id INT PRIMARY KEY AUTO_INCREMENT, c1 INT)");
        client.executeSqlSimple(database, null,
                "CREATE TRIGGER " + TRIGGER + " BEFORE INSERT ON " + tableName
                        + " FOR EACH ROW SET NEW.c1 = IFNULL(NEW.c1, 0)");
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellGreatsqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellGreatsqlClient shellClient = new ShellGreatsqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    /**
     * 测试数据库端口是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 结果
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取配置
     *
     * @param key          系统属性名
     * @param env          环境变量名
     * @param defaultValue 默认值
     * @return 配置值
     */
    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
