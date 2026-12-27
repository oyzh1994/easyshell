package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlCheck;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * GreatSQL 克隆表（含记录）遇到生成列时的真实链路测试。
 *
 * <p>`CREATE TABLE ... LIKE` 会连同生成列（VIRTUAL/STORED）一起复制，
 * 再用 `INSERT INTO clone SELECT * FROM source` 复制数据时，
 * GreatSQL 报 "The value specified for generated column ... is not allowed"，
 * 因此数据复制必须按列清单进行并跳过生成列。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlCloneTableGeneratedColumnLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));

    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");

    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");

    private static final String DATABASE = "easyshell_greatsql_clone_it";

    private static final String SOURCE = "t_src";

    private static final String CLONE = "t_src_clone";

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
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        GreatsqlDatabase database = new GreatsqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        client.executeSqlSimple(DATABASE, null, """
                CREATE TABLE `t_src` (
                    `id` INT NOT NULL AUTO_INCREMENT,
                    `price` DECIMAL(10,2) NOT NULL,
                    `qty` INT NOT NULL,
                    `total` DECIMAL(14,2) GENERATED ALWAYS AS (`price` * `qty`) STORED,
                    `label` VARCHAR(32) NOT NULL,
                    `label_upper` VARCHAR(32) GENERATED ALWAYS AS (UPPER(`label`)) VIRTUAL,
                    PRIMARY KEY (`id`)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `t_src` (`price`, `qty`, `label`) VALUES (2.50, 4, 'abc'), (10.00, 3, 'def'), (1.25, 8, 'ghi')");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 含生成列的表带记录克隆：不能把生成列写进 INSERT，克隆表数据与生成值必须正确
     */
    @Test
    public void cloneWithRecordsSkipsGeneratedColumns() {
        List<GreatsqlColumn> sourceColumns = client.selectColumns(
                new DBColumnSelectParam(DATABASE, null, SOURCE));
        assertTrue("source table must expose generated columns",
                sourceColumns.stream().anyMatch(GreatsqlColumn::isGenerated));

        client.cloneTable(new DBCloneParam(DATABASE, null, SOURCE, CLONE, true));

        assertEquals("3", queryValue("SELECT COUNT(*) FROM `" + CLONE + "`"));
        // 生成列在克隆表里仍是生成列，且值是算出来的
        List<GreatsqlColumn> cloneColumns = client.selectColumns(
                new DBColumnSelectParam(DATABASE, null, CLONE));
        assertEquals(2, cloneColumns.stream().filter(GreatsqlColumn::isGenerated).count());
        assertEquals("10.00", queryValue("SELECT `total` FROM `" + CLONE + "` WHERE `label` = 'abc'"));
        assertEquals("ABC", queryValue("SELECT `label_upper` FROM `" + CLONE + "` WHERE `label` = 'abc'"));
        // 克隆表仍可正常写入，生成列继续按表达式计算
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + CLONE + "` (`price`, `qty`, `label`) VALUES (3.00, 2, 'xyz')");
        assertEquals("6.00", queryValue("SELECT `total` FROM `" + CLONE + "` WHERE `label` = 'xyz'"));
    }

    /**
     * 含检查约束的表带记录克隆：CHECK_CLAUSE 需还原转义，且 LIKE 已复制约束不能重复添加
     */
    @Test
    public void cloneWithRecordsKeepsCheckConstraintsWithoutDuplicates() {
        String source = "t_check_src";
        String clone = "t_check_clone";
        client.executeSqlSimple(DATABASE, null, """
                CREATE TABLE `t_check_src` (
                    `id` INT NOT NULL AUTO_INCREMENT,
                    `status` VARCHAR(16) NOT NULL,
                    `amount` DECIMAL(10,2) NOT NULL,
                    PRIMARY KEY (`id`),
                    CONSTRAINT `ck_t_check_src_status`
                        CHECK (`status` IN (_utf8mb4'NEW', _utf8mb4'ACTIVE', _utf8mb4'CLOSED')),
                    CONSTRAINT `ck_t_check_src_amount` CHECK (`amount` >= 0)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4""");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `t_check_src` (`status`, `amount`) VALUES ('NEW', 12.50)");

        List<GreatsqlCheck> sourceChecks = client.selectChecks(
                new DBCheckSelectParam(DATABASE, null, source));
        assertEquals(2, sourceChecks.size());
        for (GreatsqlCheck check : sourceChecks) {
            assertFalse(check.getClause(), check.getClause().contains("\\'"));
        }

        client.cloneTable(new DBCloneParam(DATABASE, null, source, clone, true));

        List<GreatsqlCheck> cloneChecks = client.selectChecks(
                new DBCheckSelectParam(DATABASE, null, clone));
        assertEquals("LIKE 已复制检查约束，克隆不能重复添加", 2, cloneChecks.size());
        for (GreatsqlCheck check : cloneChecks) {
            assertFalse(check.getClause(), check.getClause().contains("\\'"));
        }
        assertEquals("1", queryValue("SELECT COUNT(*) FROM `" + clone + "`"));

        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO `" + clone + "` (`status`, `amount`) VALUES ('ACTIVE', 8.00)");
        assertEquals("2", queryValue("SELECT COUNT(*) FROM `" + clone + "`"));
        var rejectedStatus = client.executeSql(DATABASE, null,
                "INSERT INTO `" + clone + "` (`status`, `amount`) VALUES ('BAD', 1.00)");
        assertFalse("非法状态应被克隆表的检查约束拒绝",
                rejectedStatus.getResults().stream().allMatch(item -> item.isSuccess()));
        var rejectedAmount = client.executeSql(DATABASE, null,
                "INSERT INTO `" + clone + "` (`status`, `amount`) VALUES ('NEW', -1.00)");
        assertFalse("负数金额应被克隆表的检查约束拒绝",
                rejectedAmount.getResults().stream().allMatch(item -> item.isSuccess()));
    }

    /**
     * 查询单值
     *
     * @param sql SQL
     * @return 值
     */
    private static String queryValue(String sql) {
        try (Statement statement = client.connection(DATABASE, null).createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            assertTrue("no row returned: " + sql, resultSet.next());
            return resultSet.getString(1);
        } catch (Exception ex) {
            throw new AssertionError("query failed: " + sql, ex);
        }
    }

    /**
     * 目标表已存在导致克隆失败时，不能把已存在的表清掉
     */
    @Test
    public void failedCloneKeepsExistingTarget() {
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE IF NOT EXISTS `t_existing` (`id` INT)");
        try {
            client.cloneTable(new DBCloneParam(DATABASE, null, SOURCE, "t_existing", true));
            fail("clone onto an existing table must fail");
        } catch (Exception ignored) {
        }
        assertEquals("1", queryValue("SELECT COUNT(*) FROM information_schema.TABLES"
                + " WHERE TABLE_SCHEMA = '" + DATABASE + "' AND TABLE_NAME = 't_existing'"));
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
            socket.connect(new InetSocketAddress(host, port), 1500);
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
