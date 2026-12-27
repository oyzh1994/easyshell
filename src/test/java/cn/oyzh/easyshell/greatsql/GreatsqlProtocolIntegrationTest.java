package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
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
 * GreatSQL 专用协议真实库集成测试。
 *
 * <p>验证 GreatSQL 服务端产品识别与关键系统变量，以及默认开启
 * {@code sql_generate_invisible_primary_key} 时自动补出的不可见主键
 * {@code my_row_id} 不会泄漏到可见字段元数据中。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlProtocolIntegrationTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));
    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");
    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");
    private static final String DATABASE = "easyshell_greatsql_protocol_it";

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
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        client = new ShellGreatsqlClient(connect);
        client.start(5000);
        assertTrue("GreatSQL client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "`");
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
     * 产品识别与关键系统变量。
     */
    @Test
    public void serverIdentityAndSystemVariables() {
        String version = client.queryString(null, null, "SELECT VERSION()");
        String comment = client.queryString(null, null, "SELECT @@version_comment");
        String invisiblePk = client.queryString(null, null, "SELECT @@sql_generate_invisible_primary_key");
        String lowerCaseTableNames = client.queryString(null, null, "SELECT @@lower_case_table_names");
        assertNotNull(version);
        assertTrue("GreatSQL 基于 MySQL 8.x: " + version, version.startsWith("8."));
        assertNotNull(comment);
        assertTrue("产品标识应包含 GreatSQL: " + comment,
                comment.toLowerCase(Locale.ROOT).contains("greatsql"));
        assertTrue("容器默认应开启不可见主键: " + invisiblePk, "1".equals(invisiblePk));
        assertTrue("lower_case_table_names 默认应为 0: " + lowerCaseTableNames, "0".equals(lowerCaseTableNames));
        String selected = client.selectVersion();
        assertNotNull(selected);
        assertTrue("客户端版本读取应返回 8.x 版本号: " + selected, selected.startsWith("8."));
    }

    /**
     * 无主键表自动生成的不可见主键不应出现在可见字段元数据中。
     */
    @Test
    public void invisibleGeneratedPrimaryKeyIsHiddenFromMetadata() {
        String tableName = "it_invisible_pk";
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + tableName + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + tableName + "` ("
                + "`code` VARCHAR(16) NOT NULL, `qty` INT NULL)");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + tableName + "` (`code`, `qty`) VALUES ('a', 1), ('b', 2)");

        // 库端确实自动补出了不可见主键 my_row_id
        String generated = client.queryString(DATABASE, null,
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA='" + DATABASE
                        + "' AND TABLE_NAME='" + tableName
                        + "' AND COLUMN_NAME='my_row_id' AND COLUMN_KEY='PRI' AND EXTRA LIKE '%INVISIBLE%'");
        assertEquals("GreatSQL 应自动生成不可见主键 my_row_id", "1", generated);

        // 客户端元数据只暴露可见字段，避免 SELECT * 取不到 my_row_id 导致记录页失败
        List<GreatsqlColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName));
        assertEquals("可见字段数应为 2: " + columns.stream().map(GreatsqlColumn::getName).toList(),
                2, columns.size());
        assertTrue(columns.stream().anyMatch(c -> "code".equalsIgnoreCase(c.getName())));
        assertTrue(columns.stream().anyMatch(c -> "qty".equalsIgnoreCase(c.getName())));
        assertTrue("my_row_id 不应出现在字段元数据中",
                columns.stream().noneMatch(c -> "my_row_id".equalsIgnoreCase(c.getName())));
        assertTrue("无主键表的元数据不应暴露主键",
                columns.stream().noneMatch(GreatsqlColumn::isPrimaryKey));
        // SELECT * 仍可正常读取全部可见行
        assertEquals("2", client.queryString(DATABASE, null, "SELECT COUNT(*) FROM `" + tableName + "`"));
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + tableName + "`");
    }

    /**
     * 显式主键表不应混入自动生成的主键列。
     */
    @Test
    public void explicitPrimaryKeyTableKeepsOwnColumns() {
        String tableName = "it_explicit_pk";
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + tableName + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + tableName + "` ("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, `name` VARCHAR(32) NOT NULL)");
        List<GreatsqlColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName));
        assertEquals("显式主键表字段数应为 2", 2, columns.size());
        assertTrue(columns.stream().anyMatch(c -> "id".equalsIgnoreCase(c.getName()) && c.isPrimaryKey()));
        assertTrue(columns.stream().noneMatch(c -> "my_row_id".equalsIgnoreCase(c.getName())));
        client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + tableName + "`");
    }

    /**
     * 获取属性
     *
     * @param property     属性
     * @param environment  环境变量
     * @param defaultValue 默认值
     * @return 属性值
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    /**
     * 判断端点是否可达
     *
     * @param host 主机
     * @param port 端口
     * @return 是否可达
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}