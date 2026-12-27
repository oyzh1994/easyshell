package cn.oyzh.easyshell.mysql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * MySQL 视图主键识别的真实链路测试。
 *
 * <p>视图列在 information_schema.COLUMNS 里没有 COLUMN_KEY，记录页会一直提示
 * 「缺少主键」。可更新视图实际写回基表，这里验证单表简单投影视图能补回基表主键，
 * 而多表、表达式、复合主键视图保持不标记。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class MysqlViewPrimaryKeyLiveTest {

    private static final String HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "33306"));

    private static final String USER = property("mysql.user", "MYSQL_USER", "root");

    private static final String PASSWORD = property("mysql.password", "MYSQL_PASSWORD", "mysql@2026");

    private static final String DATABASE = "easyshell_mysql_view_pk_it";

    private static ShellMysqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellMysqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        MysqlDatabase database = new MysqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        // 单列主键表
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE t_simple (id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(20), c_int INT)");
        // 复合主键表
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE t_composite (a INT, b INT, name VARCHAR(20), PRIMARY KEY (a, b))");
        // 无主键表
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE t_no_pk (a INT, b INT)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW v_simple AS SELECT id, name FROM t_simple");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW v_join AS SELECT s.id, s.name, o.b AS other_b "
                        + "FROM t_simple s JOIN t_no_pk o ON o.a = s.id");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW v_expression AS SELECT id + 1 AS id, name FROM t_simple");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW v_composite AS SELECT a, b, name FROM t_composite");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW v_no_pk AS SELECT a, b FROM t_no_pk");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW v_literal AS SELECT CONCAT(name, ',') AS id FROM t_simple");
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
     * 单表简单投影视图：主键应随基表补回
     */
    @Test
    public void simpleViewKeepsBaseTablePrimaryKey() {
        List<MysqlColumn> columns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, "v_simple"));
        MysqlColumn id = column(columns, "id");
        assertNotNull(id);
        assertTrue("单表视图的主键列应被标记", id.isPrimaryKey());
        MysqlColumn name = column(columns, "name");
        assertNotNull(name);
        assertFalse("非主键列不应被标记", name.isPrimaryKey());
    }

    /**
     * 多表关联视图：无法确定基表主键，不应标记
     */
    @Test
    public void joinViewDoesNotMarkPrimaryKey() {
        List<MysqlColumn> columns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, "v_join"));
        assertFalse(columns.stream().anyMatch(MysqlColumn::isPrimaryKey));
    }

    /**
     * 主键列是表达式：视图值不等于基表主键，不应标记
     */
    @Test
    public void expressionViewDoesNotMarkPrimaryKey() {
        List<MysqlColumn> columns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, "v_expression"));
        assertFalse(columns.stream().anyMatch(MysqlColumn::isPrimaryKey));
    }

    /**
     * 主键列混入字符串常量（逗号）：只认简单字段投影，不应误判
     */
    @Test
    public void literalViewDoesNotMarkPrimaryKey() {
        List<MysqlColumn> columns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, "v_literal"));
        assertFalse(columns.stream().anyMatch(MysqlColumn::isPrimaryKey));
    }

    /**
     * 复合主键视图：记录页只支持单主键定位，不应标记
     */
    @Test
    public void compositePrimaryKeyViewDoesNotMarkPrimaryKey() {
        List<MysqlColumn> columns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, "v_composite"));
        assertFalse(columns.stream().anyMatch(MysqlColumn::isPrimaryKey));
    }

    /**
     * 无主键基表视图：不应标记
     */
    @Test
    public void noPrimaryKeyViewDoesNotMarkPrimaryKey() {
        List<MysqlColumn> columns = client.viewColumns(new DBColumnSelectParam(DATABASE, null, "v_no_pk"));
        assertFalse(columns.stream().anyMatch(MysqlColumn::isPrimaryKey));
    }

    /**
     * 查找字段
     *
     * @param columns 字段列表
     * @param name    字段名
     * @return 字段
     */
    private static MysqlColumn column(List<MysqlColumn> columns, String name) {
        return columns.stream()
                .filter(column -> name.equalsIgnoreCase(column.getName()))
                .findFirst().orElse(null);
    }

    /**
     * 打开客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellMysqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MYSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellMysqlClient shellClient = new ShellMysqlClient(connect);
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
